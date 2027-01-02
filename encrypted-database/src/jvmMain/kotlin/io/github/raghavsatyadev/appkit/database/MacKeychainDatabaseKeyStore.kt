package io.github.raghavsatyadev.appkit.database

import java.io.File
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Keeps the random 32-byte database key in this macOS user's login Keychain as a generic password
 * under [service] (`appId`) and [account] (`keyFileName`), invoking `/usr/bin/security` with `-i`
 * on standard input so key material never appears in process arguments.
 */
internal class MacKeychainDatabaseKeyStore(
  private val service: String,
  private val account: String,
  private val label: String = "$service database key",
) : DatabaseKeyStore {

  override val lostKeyIsFinal: Boolean
    get() = false

  override fun load(): ByteArray? {
    val result = runSecurity(listOf("find-generic-password", "-s", service, "-a", account, "-w"))
    return when (result.exitCode) {
      0 -> {
        val raw = result.stdout.trim()
        val decoded =
          try {
            Base64.getMimeDecoder().decode(raw)
          } catch (_: IllegalArgumentException) {
            null
          }
        if (decoded != null && decoded.size == DATABASE_KEY_BYTES) {
          decoded
        } else {
          decoded?.fill(0)
          null
        }
      }
      EXIT_ITEM_NOT_FOUND -> null
      EXIT_USER_CANCELED,
      EXIT_AUTH_FAILED,
      EXIT_INTERACTION_NOT_ALLOWED ->
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.LOCKED,
          "macOS Keychain is locked or access was denied (${result.exitCode})",
        )
      else ->
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "macOS Keychain returned exit code ${result.exitCode}: ${result.stderr.trim()}",
        )
    }
  }

  override fun create(): ByteArray {
    val key = ByteArray(DATABASE_KEY_BYTES).also(SecureRandom()::nextBytes)
    val encoded = Base64.getEncoder().encodeToString(key)
    try {
      val safeService = escapeInteractiveArg(service)
      val safeAccount = escapeInteractiveArg(account)
      val safeLabel = escapeInteractiveArg(label)
      val command =
        "add-generic-password -U -s \"$safeService\" -a \"$safeAccount\" -l \"$safeLabel\" -w \"$encoded\"\n"
      val result = runSecurity(listOf("-i"), stdin = command)
      if (result.exitCode != 0) {
        val reason =
          if (
            result.exitCode == EXIT_USER_CANCELED ||
              result.exitCode == EXIT_AUTH_FAILED ||
              result.exitCode == EXIT_INTERACTION_NOT_ALLOWED
          ) {
            DatabaseKeyStoreException.Reason.LOCKED
          } else {
            DatabaseKeyStoreException.Reason.UNAVAILABLE
          }
        throw DatabaseKeyStoreException(
          reason,
          "macOS Keychain did not save the database key (${result.exitCode})",
        )
      }
      val stored = load()
      val verified = stored != null && stored.contentEquals(key)
      stored?.fill(0)
      if (!verified) {
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "macOS Keychain key verification failed after write",
        )
      }
      return key
    } catch (t: Throwable) {
      key.fill(0)
      throw t
    }
  }

  private data class SecurityResult(val exitCode: Int, val stdout: String, val stderr: String)

  private fun runSecurity(args: List<String>, stdin: String? = null): SecurityResult {
    if (!isAvailable()) {
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.UNAVAILABLE,
        "$SECURITY_BIN is not available on this macOS system",
      )
    }
    val process =
      try {
        ProcessBuilder(listOf(SECURITY_BIN) + args).start()
      } catch (e: Exception) {
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "Could not start $SECURITY_BIN",
          e,
        )
      }
    try {
      process.outputStream.use { out ->
        if (stdin != null) {
          out.write(stdin.toByteArray(Charsets.UTF_8))
          out.flush()
        }
      }
      var stdout = ""
      var stderr = ""
      val outReader =
        Thread({ stdout = runCatching { process.inputStream.bufferedReader().readText() }.getOrDefault("") }, "mac-keychain-out")
          .apply {
            isDaemon = true
            start()
          }
      val errReader =
        Thread({ stderr = runCatching { process.errorStream.bufferedReader().readText() }.getOrDefault("") }, "mac-keychain-err")
          .apply {
            isDaemon = true
            start()
          }
      if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        outReader.join(1_000)
        errReader.join(1_000)
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.TIMEOUT,
          "Timed out waiting for macOS Keychain",
        )
      }
      outReader.join(1_000)
      errReader.join(1_000)
      return SecurityResult(process.exitValue(), stdout, stderr)
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()
      process.destroyForcibly()
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.TIMEOUT,
        "Interrupted while waiting for macOS Keychain",
        e,
      )
    }
  }

  private fun escapeInteractiveArg(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ")

  companion object {
    private const val SECURITY_BIN = "/usr/bin/security"
    private const val TIMEOUT_SECONDS = 20L
    /** `security` exit code for `errSecItemNotFound`. */
    private const val EXIT_ITEM_NOT_FOUND = 44
    /** `security` exit codes for locked keychain / user cancel / interaction disallowed. */
    private const val EXIT_INTERACTION_NOT_ALLOWED = 36
    private const val EXIT_AUTH_FAILED = 51
    private const val EXIT_USER_CANCELED = 128

    fun isAvailable(): Boolean = File(SECURITY_BIN).canExecute()
  }
}
