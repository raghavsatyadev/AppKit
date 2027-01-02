package io.github.raghavsatyadev.appkit.database

import java.io.File
import java.util.logging.Logger

private val osName: String = System.getProperty("os.name").orEmpty()
private val isWindows: Boolean = osName.startsWith("Windows", ignoreCase = true)
private val isMac: Boolean =
  osName.startsWith("Mac", ignoreCase = true) || osName.startsWith("Darwin", ignoreCase = true)
private val isLinux: Boolean = osName.startsWith("Linux", ignoreCase = true)

/**
 * Whether [EncryptedDatabaseDriver] has a usable system key store on this computer.
 *
 * On Windows (DPAPI) and macOS (login Keychain) this is true. On Linux it probes the D-Bus Secret
 * Service default collection lazily with a bounded timeout and caches the result without showing an
 * unlock prompt. Never fall back silently to an unencrypted database when false or when opening
 * throws [DatabaseKeyStoreException].
 */
val encryptedDatabaseAvailable: Boolean by lazy {
  when {
    isWindows -> true
    isMac -> true
    isLinux -> SecretServiceDatabaseKeyStore.isAvailable()
    else -> false
  }
}

/**
 * An [EncryptedDatabaseDriver] for Windows (DPAPI in [keyDir]), macOS (the login Keychain under
 * [appId] and [keyFileName]), or Linux (the system Secret Service keyring over D-Bus, keyed by
 * [appId] and [keyFileName]).
 *
 * Once an encrypted database file exists on disk, always open it through this driver so a
 * temporarily locked or unavailable keyring fails closed with [DatabaseKeyStoreException] instead
 * of opening an unencrypted database.
 *
 * Never change [appId], [keyDir] or [keyFileName] once released: users' data opens only with them.
 *
 * @param appId keeps other apps of this user from reading the key by accident.
 * @param plainFile the unencrypted database of an older version, or null when there never was one.
 * @param keyDir the key's folder on Windows, and where `unreadable_database` lives on all desktop
 *   systems if a key is permanently lost.
 */
fun EncryptedDatabaseDriver(
  appId: String,
  plainFile: File?,
  keyDir: File,
  keyFileName: String = "database-key.dpapi",
): EncryptedDatabaseDriver {
  val keyStore: DatabaseKeyStore =
    when {
      isWindows -> DpapiDatabaseKeyStore(File(keyDir, keyFileName), appId)
      isMac -> MacKeychainDatabaseKeyStore(service = appId, account = keyFileName)
      isLinux -> SecretServiceDatabaseKeyStore(appId = appId, keyName = keyFileName)
      else ->
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "No supported system key store for the database on $osName",
        )
    }
  return createJvmEncryptedDriver(
    keyStore = keyStore,
    plainFile = plainFile,
    unreadableDir = File(keyDir, "unreadable_database"),
  )
}

private val log = Logger.getLogger("appkit.database")

internal actual fun logInfo(message: String) = log.info(message)

internal actual fun logError(message: String) = log.severe(message)
