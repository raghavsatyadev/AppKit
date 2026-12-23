package io.github.raghavsatyadev.appkit.database

import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicReference
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.errors.NoReply
import org.freedesktop.dbus.errors.NotSupported
import org.freedesktop.dbus.exceptions.DBusExecutionException
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant

/**
 * Keeps the random 32-byte database key in the Linux Secret Service default collection over D-Bus
 * (`org.freedesktop.secrets`, e.g. GNOME Keyring, KWallet, KeePassXC).
 *
 * Uses `dh-ietf1024-sha256-aes128-cbc-pkcs7` session encryption on the bus (falling back to `plain`
 * only if the daemon rejects DH with `NotSupported`). All D-Bus operations and unlock prompts use
 * bounded timeouts. Any bus, daemon, lock or timeout failure throws [DatabaseKeyStoreException] so
 * callers never mistake a locked or unavailable keyring for a lost key. The session bus must have a
 * file path address (`unix:path=`, as systemd sets up); `unix:abstract=` counts as unavailable.
 */
internal class SecretServiceDatabaseKeyStore(
  private val appId: String,
  private val keyName: String,
  private val label: String = "$appId database key",
  private val callTimeoutMs: Long = DEFAULT_CALL_TIMEOUT_MS,
  private val promptTimeoutMs: Long = DEFAULT_PROMPT_TIMEOUT_MS,
  private val busAddress: String? = null,
) : DatabaseKeyStore {

  /** Room for two prompts: one for the collection and one for the item. */
  private val outerTimeoutMs = 2 * (callTimeoutMs + promptTimeoutMs)

  private val attributes: Map<String, String> = mapOf("app_id" to appId, "key_name" to keyName)

  // Another keyring, or another tab or database of the same one, may still hold the key.
  override val lostKeyIsFinal: Boolean
    get() = false

  override fun load(): ByteArray? = loadFor { true }

  /**
   * Looks through every collection, so a changed default keyring does not hide the key. Unlocked
   * items come first, so a prompt appears only when the key is not among them.
   */
  override fun loadFor(opens: (ByteArray) -> Boolean): ByteArray? =
    withKeyringConnection(outerTimeoutMs) { conn ->
      val service = serviceProxy(conn)
      val tried = mutableSetOf<String>()
      findKey(conn, service, service.searchItems(attributes), tried, opens)?.let {
        return@withKeyringConnection it
      }
      // Some keyrings (KeePassXC) leave the items of a locked collection out of the search.
      val collectionPath = requireDefaultCollection(service)
      ensureUnlocked(conn, service, collectionPath, COLLECTION_INTERFACE)
      val key = findKey(conn, service, service.searchItems(attributes), tried, opens)
      // It may have locked itself again during the search, which would look like a missing key.
      if (key == null && isLocked(conn, collectionPath, COLLECTION_INTERFACE)) throw lockedException()
      key
    }

  private fun findKey(
    conn: DBusConnection,
    service: SecretServiceInterface,
    found: SearchItemsResult,
    tried: MutableSet<String>,
    opens: (ByteArray) -> Boolean,
  ): ByteArray? {
    for (itemPath in found.unlocked + found.locked) {
      if (!tried.add(itemPath.path)) continue
      ensureUnlocked(conn, service, itemPath, ITEM_INTERFACE)
      val key = withSession(conn, service) { cipher -> readSecretBytes(conn, itemPath, cipher) }
      when {
        key == null -> {
          if (isLocked(conn, itemPath, ITEM_INTERFACE)) throw lockedException()
          logError("A database key in the system keyring is not readable; leaving it there")
        }
        opens(key) -> return key
        else -> key.fill(0)
      }
    }
    return null
  }

  override fun create(): ByteArray {
    val key = ByteArray(DATABASE_KEY_BYTES).also(SecureRandom()::nextBytes)
    val encoded = Base64.getEncoder().encode(key)
    try {
      withKeyringConnection(outerTimeoutMs) { conn ->
        val service = serviceProxy(conn)
        val collectionPath = requireDefaultCollection(service)
        ensureUnlocked(conn, service, collectionPath, COLLECTION_INTERFACE)

        val collection =
          conn.getRemoteObject(
            SECRET_SERVICE_BUS,
            collectionPath.path,
            SecretCollectionInterface::class.java,
          )
        withSession(conn, service) { cipher ->
          val secret = cipher.encrypt(encoded)
          val properties: Map<String, Variant<*>> =
            mapOf(
              PROP_ITEM_LABEL to Variant(label),
              PROP_ITEM_ATTRIBUTES to Variant(attributes, "a{ss}"),
            )
          // Never replaces an item: an old key may still open a copy of the database.
          val created =
            try {
              collection.createItem(properties, secret, false)
            } finally {
              secret.value.fill(0)
            }
          val itemPath =
            when {
              created.prompt.path != NO_PATH -> {
                val result = awaitPrompt(conn, created.prompt.path)
                (result.value as? DBusPath)?.takeIf { it.path != NO_PATH }
              }
              else -> created.item.takeIf { it.path != NO_PATH }
            }
          // Without a path, look for the item: other items with these attributes may exist.
          val candidates = itemPath?.let(::listOf) ?: collection.searchItems(attributes)
          val isSaved = candidates.any { path ->
            val stored = readSecretBytes(conn, path, cipher)
            stored.contentEquals(key).also { stored?.fill(0) }
          }
          if (!isSaved) {
            throw DatabaseKeyStoreException(
              DatabaseKeyStoreException.Reason.UNAVAILABLE,
              "The system keyring did not save the database key",
            )
          }
        }
      }
      return key
    } catch (t: Throwable) {
      key.fill(0)
      throw t
    } finally {
      encoded.fill(0)
    }
  }

  private fun readSecretBytes(
    conn: DBusConnection,
    itemPath: DBusPath,
    cipher: SecretSessionCipher,
  ): ByteArray? {
    val item = conn.getRemoteObject(SECRET_SERVICE_BUS, itemPath.path, SecretItemInterface::class.java)
    val secret = item.getSecret(cipher.sessionPath)
    val plaintext = cipher.decrypt(secret)
    return try {
      // The MIME decoder skips a line break added by an edit or an import in a keyring app.
      val decoded = Base64.getMimeDecoder().decode(plaintext)
      if (decoded.size == DATABASE_KEY_BYTES) {
        decoded
      } else {
        decoded.fill(0)
        null
      }
    } catch (_: IllegalArgumentException) {
      null
    } finally {
      plaintext.fill(0)
      secret.value.fill(0)
    }
  }

  private fun requireDefaultCollection(service: SecretServiceInterface): DBusPath {
    val path = service.readAlias(DEFAULT_ALIAS)
    if (!isUsableCollection(path)) {
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.UNAVAILABLE,
        "No default keyring collection is available in the system Secret Service",
      )
    }
    return path
  }

  private fun ensureUnlocked(
    conn: DBusConnection,
    service: SecretServiceInterface,
    objectPath: DBusPath,
    iface: String,
  ) {
    if (!isLocked(conn, objectPath, iface)) return
    val result = service.unlock(listOf(objectPath))
    if (result.prompt.path != NO_PATH) {
      awaitPrompt(conn, result.prompt.path)
    }
    if (isLocked(conn, objectPath, iface)) {
      throw lockedException()
    }
  }

  private fun lockedException() =
    DatabaseKeyStoreException(
      DatabaseKeyStoreException.Reason.LOCKED,
      "System keyring is locked",
    )

  private fun isLocked(conn: DBusConnection, objectPath: DBusPath, iface: String): Boolean {
    val props = conn.getRemoteObject(SECRET_SERVICE_BUS, objectPath.path, Properties::class.java)
    return props.Get<Boolean>(iface, PROP_LOCKED)
  }

  private fun awaitPrompt(conn: DBusConnection, promptPath: String): Variant<*> {
    val completed = CompletableFuture<SecretPromptInterface.Completed>()
    val handle =
      conn.addSigHandler(SecretPromptInterface.Completed::class.java) { signal ->
        if (signal.path == promptPath) completed.complete(signal)
      }
    val prompt =
      conn.getRemoteObject(SECRET_SERVICE_BUS, promptPath, SecretPromptInterface::class.java)
    return try {
      prompt.prompt("")
      val signal = completed.get(promptTimeoutMs, TimeUnit.MILLISECONDS)
      if (signal.dismissed) {
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.LOCKED,
          "System keyring unlock prompt was dismissed",
        )
      }
      signal.result
    } catch (e: TimeoutException) {
      runCatching { prompt.dismiss() }
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.TIMEOUT,
        "Timed out waiting to unlock the system keyring",
        e,
      )
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()
      runCatching { prompt.dismiss() }
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.TIMEOUT,
        "Interrupted while waiting to unlock the system keyring",
        e,
      )
    } catch (e: ExecutionException) {
      throw mapDbusFailure(e.cause ?: e)
    } finally {
      runCatching { handle.close() }
    }
  }

  private fun <T> withSession(
    conn: DBusConnection,
    service: SecretServiceInterface,
    block: (SecretSessionCipher) -> T,
  ): T {
    val cipher = openSession(service)
    return try {
      block(cipher)
    } finally {
      cipher.close()
      runCatching {
        conn
          .getRemoteObject(
            SECRET_SERVICE_BUS,
            cipher.sessionPath.path,
            SecretSessionInterface::class.java,
          )
          .closeSession()
      }
    }
  }

  private fun openSession(service: SecretServiceInterface): SecretSessionCipher {
    val (clientPriv, clientPub) = SecretSessionCipher.generateClientKeyPair()
    return try {
      val result = service.openSession(SecretSessionCipher.ALGO_DH, Variant(clientPub))
      val serverPub =
        variantBytes(result.output)
          ?: throw DatabaseKeyStoreException(
            DatabaseKeyStoreException.Reason.UNAVAILABLE,
            "Unexpected DH public key from Secret Service",
          )
      val aesKey = SecretSessionCipher.deriveAesKey(clientPriv, serverPub)
      SecretSessionCipher(result.result, aesKey)
    } catch (_: NotSupported) {
      val plain = service.openSession(SecretSessionCipher.ALGO_PLAIN, Variant(""))
      SecretSessionCipher(plain.result, null)
    } catch (e: DBusExecutionException) {
      if (e.type?.contains("NotSupported", ignoreCase = true) == true) {
        val plain = service.openSession(SecretSessionCipher.ALGO_PLAIN, Variant(""))
        SecretSessionCipher(plain.result, null)
      } else {
        throw e
      }
    }
  }

  /** dbus-java hands an `ay` inside a variant over as a list or an array, depending on the version. */
  private fun variantBytes(variant: Variant<*>): ByteArray? =
    when (val value = variant.value) {
      is ByteArray -> value
      is List<*> -> value.filterIsInstance<Byte>().toByteArray().takeIf { it.size == value.size }
      is Array<*> -> value.filterIsInstance<Byte>().toByteArray().takeIf { it.size == value.size }
      is Variant<*> -> variantBytes(value)
      else -> null
    }?.takeIf { it.isNotEmpty() }

  private fun serviceProxy(conn: DBusConnection): SecretServiceInterface =
    conn.getRemoteObject(SECRET_SERVICE_BUS, SECRET_SERVICE_PATH, SecretServiceInterface::class.java)

  private fun <T> withKeyringConnection(timeoutMs: Long, block: (DBusConnection) -> T): T {
    val connRef = AtomicReference<DBusConnection?>()
    val executor =
      Executors.newSingleThreadExecutor { r ->
        Thread(r, "appkit-secret-service").apply { isDaemon = true }
      }
    try {
      val future =
        executor.submit<T> {
          val conn = openConnection(callTimeoutMs, busAddress)
          connRef.set(conn)
          try {
            block(conn)
          } finally {
            connRef.set(null)
            runCatching { conn.close() }
          }
        }
      return try {
        future.get(timeoutMs, TimeUnit.MILLISECONDS)
      } catch (e: TimeoutException) {
        future.cancel(true)
        runCatching { connRef.getAndSet(null)?.close() }
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.TIMEOUT,
          "Timed out communicating with the system keyring",
          e,
        )
      } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        future.cancel(true)
        runCatching { connRef.getAndSet(null)?.close() }
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.TIMEOUT,
          "Interrupted while communicating with the system keyring",
          e,
        )
      } catch (e: ExecutionException) {
        val cause = e.cause ?: e
        if (cause is DatabaseKeyStoreException) throw cause
        throw mapDbusFailure(cause)
      }
    } finally {
      executor.shutdownNow()
    }
  }

  companion object {
    private const val DEFAULT_ALIAS = "default"
    internal const val PROBE_TIMEOUT_MS = 2_500L
    internal const val DEFAULT_CALL_TIMEOUT_MS = 10_000L
    internal const val DEFAULT_PROMPT_TIMEOUT_MS = 60_000L

    /**
     * Checks whether the session D-Bus and a Secret Service default collection are reachable,
     * within [timeoutMs], without triggering any unlock prompt.
     */
    fun isAvailable(timeoutMs: Long = PROBE_TIMEOUT_MS, busAddress: String? = null): Boolean {
      val connRef = AtomicReference<DBusConnection?>()
      val executor =
        Executors.newSingleThreadExecutor { r ->
          Thread(r, "appkit-secret-service-probe").apply { isDaemon = true }
        }
      return try {
        val future =
          executor.submit<Boolean> {
            val conn = openConnection(timeoutMs, busAddress)
            connRef.set(conn)
            try {
              val service =
                conn.getRemoteObject(
                  SECRET_SERVICE_BUS,
                  SECRET_SERVICE_PATH,
                  SecretServiceInterface::class.java,
                )
              isUsableCollection(service.readAlias(DEFAULT_ALIAS))
            } finally {
              connRef.set(null)
              runCatching { conn.close() }
            }
          }
        future.get(timeoutMs, TimeUnit.MILLISECONDS)
      } catch (e: TimeoutException) {
        runCatching { connRef.getAndSet(null)?.close() }
        logInfo("Linux Secret Service probe timed out after ${timeoutMs}ms; database encryption unavailable")
        false
      } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        false
      } catch (e: Exception) {
        val root = (e as? ExecutionException)?.cause ?: e
        logInfo("Linux Secret Service unavailable (${root.javaClass.simpleName}: ${root.message})")
        false
      } finally {
        executor.shutdownNow()
      }
    }

    private fun isUsableCollection(path: DBusPath): Boolean =
      path.path.isNotBlank() && path.path != NO_PATH && path.path != SESSION_COLLECTION_PATH

    private fun openConnection(timeoutMs: Long, busAddress: String?): DBusConnection {
      val builder =
        if (busAddress != null) DBusConnectionBuilder.forAddress(busAddress)
        else DBusConnectionBuilder.forSessionBus()
      return builder
        .withShared(false)
        .transportConfig()
        .withTimeout(timeoutMs.toInt().coerceAtLeast(500))
        .back()
        .build()
    }

    private fun mapDbusFailure(cause: Throwable): DatabaseKeyStoreException {
      val reason =
        when {
          cause is NoReply || cause is TimeoutException -> DatabaseKeyStoreException.Reason.TIMEOUT
          (cause as? DBusExecutionException)?.type?.contains("IsLocked") == true ->
            DatabaseKeyStoreException.Reason.LOCKED
          else -> DatabaseKeyStoreException.Reason.UNAVAILABLE
        }
      return DatabaseKeyStoreException(
        reason,
        "Could not reach the system keyring: ${cause.message ?: cause.javaClass.simpleName}",
        cause,
      )
    }
  }
}
