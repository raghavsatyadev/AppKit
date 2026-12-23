package io.github.raghavsatyadev.appkit.database

import java.io.File
import java.util.logging.Logger

private val osName: String = System.getProperty("os.name").orEmpty()
private val isWindows: Boolean = osName.startsWith("Windows")
private val isLinux: Boolean = osName.startsWith("Linux")

/**
 * Whether [EncryptedDatabaseDriver] has a usable system key store on this computer.
 *
 * On Windows this is always true (DPAPI). On Linux it probes the D-Bus Secret Service default
 * collection lazily with a bounded timeout and caches the result without showing an unlock prompt.
 * Elsewhere keep a new database on the plain driver.
 */
val encryptedDatabaseAvailable: Boolean by lazy {
  when {
    isWindows -> true
    isLinux -> SecretServiceDatabaseKeyStore.isAvailable()
    else -> false
  }
}

/**
 * An [EncryptedDatabaseDriver] for Windows (DPAPI in [keyDir]) or Linux (the system Secret Service
 * keyring over D-Bus, keyed by [appId] and [keyFileName]).
 *
 * Check [encryptedDatabaseAvailable] before encrypting a brand-new database; once an encrypted
 * database file already exists on disk, always pass it to this driver rather than falling back to
 * plain, so a temporarily locked or unavailable keyring fails cleanly instead of opening an empty
 * database.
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
      isLinux -> SecretServiceDatabaseKeyStore(appId = appId, keyName = keyFileName)
      else -> error("No key store for the database on this system")
    }
  return EncryptedDatabaseDriver(
    keyStore = keyStore,
    plainFile = plainFile,
    unreadableDir = File(keyDir, "unreadable_database"),
  )
}

private val log = Logger.getLogger("appkit.database")

internal actual fun logInfo(message: String) = log.info(message)

internal actual fun logError(message: String) = log.severe(message)
