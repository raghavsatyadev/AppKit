package io.github.raghavsatyadev.appkit.database

import java.io.File
import java.util.logging.Logger

/**
 * Whether [EncryptedDatabaseDriver] works on this computer. Only Windows so far: elsewhere keep the
 * database on the plain driver.
 */
val encryptedDatabaseAvailable: Boolean =
  System.getProperty("os.name").orEmpty().startsWith("Windows")

/**
 * An [EncryptedDatabaseDriver] for Windows, whose key is sealed with DPAPI for this Windows user in
 * [keyDir]. Check [encryptedDatabaseAvailable] first.
 *
 * Never change [appId], [keyDir] or [keyFileName] once released: users' data opens only with them.
 *
 * @param appId keeps other apps of this user from reading the key by accident.
 * @param plainFile the unencrypted database of an older version, or null when there never was one.
 * @param keyDir the key's folder. A database whose key is lost goes to `unreadable_database` in it.
 */
fun EncryptedDatabaseDriver(
  appId: String,
  plainFile: File?,
  keyDir: File,
  keyFileName: String = "database-key.dpapi",
): EncryptedDatabaseDriver {
  check(encryptedDatabaseAvailable) { "No key store for the database on this system" }
  return EncryptedDatabaseDriver(
    keyStore = DpapiDatabaseKeyStore(File(keyDir, keyFileName), appId),
    plainFile = plainFile,
    unreadableDir = File(keyDir, "unreadable_database"),
  )
}

private val log = Logger.getLogger("appkit.database")

internal actual fun logInfo(message: String) = log.info(message)

internal actual fun logError(message: String) = log.severe(message)
