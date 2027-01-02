package io.github.raghavsatyadev.appkit.database

import android.content.Context
import android.util.Log
import java.io.File

/**
 * An [EncryptedDatabaseDriver] whose key is held by the Android Keystore.
 *
 * An app with more than one encrypted database must give each its own [keyAlias], [keyFileName] and
 * [unreadableDirName]. Never change these names once released: users' data opens only with them.
 *
 * @param plainFile the unencrypted database of an older version, or null when there never was one.
 * @param unreadableDirName folder in [Context.getNoBackupFilesDir] that receives a database whose
 *   key is lost.
 */
fun EncryptedDatabaseDriver(
  context: Context,
  plainFile: File?,
  keyAlias: String = "app_database_key",
  keyFileName: String = "app_database.key",
  unreadableDirName: String = "unreadable_database",
): EncryptedDatabaseDriver =
  createJvmEncryptedDriver(
    keyStore = KeystoreDatabaseKeyStore(context, keyAlias, keyFileName),
    plainFile = plainFile,
    unreadableDir = File(context.noBackupFilesDir, unreadableDirName),
  )

internal actual fun logInfo(message: String) {
  Log.i(TAG, message)
}

internal actual fun logError(message: String) {
  Log.e(TAG, message)
}

private const val TAG = "EncryptedDatabase"
