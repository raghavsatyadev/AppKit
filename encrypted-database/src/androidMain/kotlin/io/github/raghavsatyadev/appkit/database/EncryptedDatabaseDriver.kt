package io.github.raghavsatyadev.appkit.database

import android.content.Context
import android.util.Log
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import io.github.pasichdev.sealite.Sealite
import io.github.pasichdev.sealite.SealiteDriver
import io.github.pasichdev.sealite.SealiteKey
import java.io.File
import java.io.IOException

/**
 * A Room driver for one SQLCipher-encrypted database file. Pass it to
 * `RoomDatabase.Builder.setDriver`, and give Room a file name other than [plainFile]'s.
 *
 * The database is prepared on the first [open]: the key is loaded from the Android Keystore, and the
 * data of an older unencrypted database is moved across. Doing this lazily keeps it on Room's query
 * dispatcher, off the main thread. A failed preparation is not remembered, so the next open tries
 * again. There is no fallback to an unencrypted database.
 *
 * The key cannot leave the device, so exclude the encrypted file from backup and device transfer.
 *
 * An app with more than one encrypted database must give each its own [keyAlias], [keyFileName] and
 * [unreadableDirName]. Never change these names once released: users' data opens only with them.
 *
 * @param plainFile the unencrypted database of an older version. It is deleted after its data was
 *   copied and checked. It does not need to exist; null when the app never had one.
 * @param unreadableDirName folder in [Context.getNoBackupFilesDir] that receives a database whose
 *   key is lost.
 */
class EncryptedDatabaseDriver(
  context: Context,
  private val plainFile: File?,
  keyAlias: String = "app_database_key",
  keyFileName: String = "app_database.key",
  unreadableDirName: String = "unreadable_database",
) : SQLiteDriver {
  private val keyStore = DatabaseKeyStore(context, keyAlias, keyFileName)
  private val unreadableDir = File(context.noBackupFilesDir, unreadableDirName)
  private var driver: SealiteDriver? = null

  @Suppress("INAPPLICABLE_JVM_NAME")
  @get:JvmName("hasConnectionPool")
  override val hasConnectionPool: Boolean
    get() = false

  override fun open(fileName: String): SQLiteConnection = prepared(File(fileName)).open(fileName)

  @Synchronized
  private fun prepared(encryptedFile: File): SealiteDriver =
    driver ?: prepare(encryptedFile).also { driver = it }

  private fun prepare(encryptedFile: File): SealiteDriver {
    require(encryptedFile != plainFile) { "The encrypted database needs its own file name" }
    val keyBytes = loadKey(encryptedFile)
    val key = SealiteKey.raw(keyBytes)
    try {
      if (Sealite.check(encryptedFile.path, key) == Sealite.CheckResult.WrongKey) {
        setAside(encryptedFile)
      }
      if (plainFile != null) {
        if (!encryptedFile.exists()) migratePlainDatabase(plainFile, encryptedFile, key)
        deleteDatabaseFiles(plainFile)
      }
      return SealiteDriver(key)
    } finally {
      key.close()
      keyBytes.fill(0)
    }
  }

  private fun loadKey(encryptedFile: File): ByteArray =
    keyStore.load()
      ?: run {
        if (encryptedFile.exists()) setAside(encryptedFile)
        keyStore.create()
      }

  /**
   * Copies the unencrypted database into [encryptedFile]. The copy gets its final name only after
   * it was compared with the original, so an existing [encryptedFile] is always complete.
   */
  private fun migratePlainDatabase(plainFile: File, encryptedFile: File, key: SealiteKey) {
    val stagingFile = File(encryptedFile.path + STAGING_SUFFIX)
    deleteDatabaseFiles(stagingFile)
    deleteInterruptedCopies(stagingFile)
    if (plainFile.length() == 0L) return

    Sealite.encryptPlaintext(plainFile.path, stagingFile.path, key)
    verifyCopy(plainFile, stagingFile, key)
    for (suffix in SIDE_FILE_SUFFIXES) File(stagingFile.path + suffix).delete()
    if (!stagingFile.renameTo(encryptedFile)) {
      throw IOException("Could not move the encrypted database into place")
    }
    Log.i(TAG, "Moved the data into the encrypted database")
  }

  private fun verifyCopy(plainFile: File, copy: File, key: SealiteKey) {
    SealiteDriver(key).use { copyDriver ->
      copyDriver.open(copy.path).use { connection ->
        connection.prepare("ATTACH DATABASE ? AS plain KEY ''").use {
          it.bindText(1, plainFile.path)
          it.step()
        }
        val tables = buildList {
          connection
            .prepare("SELECT name FROM plain.sqlite_master WHERE type = 'table'")
            .use { while (it.step()) add(it.getText(0)) }
        }
        for (table in tables) {
          val name = "\"" + table.replace("\"", "\"\"") + "\""
          val rows = connection.longOf("SELECT COUNT(*) FROM plain.$name")
          val copied = connection.longOf("SELECT COUNT(*) FROM main.$name")
          check(rows == copied) { "Encrypted copy of $table has $copied of $rows rows" }
        }
        for (count in SCHEMA_CHECKS) {
          val original = connection.longOf(count.format("plain"))
          val copied = connection.longOf(count.format("main"))
          check(original == copied) { "Encrypted copy has a different schema" }
        }
      }
    }
  }

  /** Keeps a database that no key opens any more, so nothing is destroyed, and starts afresh. */
  private fun setAside(encryptedFile: File) {
    Log.e(TAG, "The encrypted database cannot be read; starting a new one")
    unreadableDir.mkdirs()
    for (suffix in listOf("") + SIDE_FILE_SUFFIXES) {
      val file = File(encryptedFile.path + suffix)
      val target = File(unreadableDir, file.name)
      target.delete()
      if (file.exists() && !file.renameTo(target)) {
        throw IOException("Could not set the unreadable database aside")
      }
    }
  }

  /** A copy cut off by a killed process leaves `.<name>.sealite-*` files behind. */
  private fun deleteInterruptedCopies(stagingFile: File) {
    stagingFile.parentFile
      ?.listFiles { file -> file.name.startsWith(".${stagingFile.name}.sealite-") }
      ?.forEach(File::delete)
  }

  private fun deleteDatabaseFiles(file: File) {
    // The main file goes last: while it is there, the next start tries the clean-up again.
    for (suffix in SIDE_FILE_SUFFIXES + LOCK_SUFFIX + "") File(file.path + suffix).delete()
  }

  private fun SQLiteConnection.longOf(sql: String): Long =
    prepare(sql).use {
      it.step()
      it.getLong(0)
    }

  private companion object {
    const val TAG = "EncryptedDatabase"
    const val STAGING_SUFFIX = ".migrating"
    const val LOCK_SUFFIX = ".lck"
    val SIDE_FILE_SUFFIXES = listOf("-wal", "-shm", "-journal")
    val SCHEMA_CHECKS =
      listOf(
        "SELECT COUNT(*) FROM %s.sqlite_master",
        "PRAGMA %s.user_version",
      )
  }
}
