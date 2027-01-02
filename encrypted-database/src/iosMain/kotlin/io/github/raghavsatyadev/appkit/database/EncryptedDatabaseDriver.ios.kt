package io.github.raghavsatyadev.appkit.database

import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSLog
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDomainMask

/**
 * An [EncryptedDatabaseDriver] whose 32-byte SQLCipher key is stored in the iOS Keychain
 * (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`) under [appId] and [keyAccount].
 *
 * An app with more than one encrypted database must give each its own [keyAccount] and
 * [unreadableDirPath]. Never change [appId] or [keyAccount] once released: users' data opens only
 * with them.
 *
 * @param plainFilePath full path to an older unencrypted database file to migrate in place and
 *   remove after row-count & schema verification, or null when there never was one.
 * @param appId Keychain `kSecAttrService` identifier (defaults to the app's bundle identifier).
 * @param keyAccount Keychain `kSecAttrAccount` identifier for this database.
 * @param unreadableDirPath folder that receives a database whose key was permanently lost.
 */
fun EncryptedDatabaseDriver(
  plainFilePath: String? = null,
  appId: String = defaultIosBundleId(),
  keyAccount: String = "app_database_key",
  unreadableDirPath: String = defaultIosUnreadableDir(),
): EncryptedDatabaseDriver =
  EncryptedDatabaseDriver(
    keyStore = IosKeychainDatabaseKeyStore(service = appId, account = keyAccount),
    plainFilePath = plainFilePath,
    unreadableDirPath = unreadableDirPath,
  )

private fun defaultIosBundleId(): String =
  NSBundle.mainBundle.bundleIdentifier?.takeIf { it.isNotBlank() } ?: "appkit.database"

private fun defaultIosUnreadableDir(): String {
  val base =
    (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String)
      ?.takeIf { it.isNotBlank() }
      ?: NSTemporaryDirectory().trimEnd('/')
  return "$base/unreadable_database"
}

@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun logInfo(message: String) {
  NSLog("EncryptedDatabase [INFO]: %@", message as NSString)
}

@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun logError(message: String) {
  NSLog("EncryptedDatabase [ERROR]: %@", message as NSString)
}
