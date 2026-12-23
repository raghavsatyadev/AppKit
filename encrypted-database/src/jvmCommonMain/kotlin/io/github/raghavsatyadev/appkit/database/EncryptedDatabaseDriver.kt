package io.github.raghavsatyadev.appkit.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import io.github.pasichdev.sealite.Sealite
import io.github.pasichdev.sealite.SealiteDriver
import io.github.pasichdev.sealite.SealiteKey
import java.io.File
import java.io.IOException

/**
 * A Room driver for one SQLCipher-encrypted database file, made by the platform's
 * `EncryptedDatabaseDriver(...)` function. Pass it to `RoomDatabase.Builder.setDriver`, and give
 * Room a file name other than [plainFile]'s.
 *
 * The database is prepared on the first [open]: the key is loaded from [keyStore], and the data of
 * an older unencrypted database is moved across. Doing this lazily keeps it on Room's query
 * dispatcher, off the main thread. A failed preparation is not remembered, so the next open tries
 * again. There is no fallback to an unencrypted database.
 *
 * Call [prepare] first to do this work, and see its errors, before Room opens the database: Room
 * opens a failing database twice, which would show an unlock prompt twice.
 *
 * The key cannot leave the device, so exclude the encrypted file from backup and device transfer.
 *
 * @param plainFile the unencrypted database of an older version. It is deleted after its data was
 *   copied and checked. One that did not come from that copy is kept in [unreadableDir]. It does
 *   not need to exist; null when the app never had one.
 * @param unreadableDir receives a database whose key is lost.
 */
class EncryptedDatabaseDriver
internal constructor(
  private val keyStore: DatabaseKeyStore,
  private val plainFile: File?,
  private val unreadableDir: File,
) : SQLiteDriver {
  private var driver: SealiteDriver? = null

  @Suppress("INAPPLICABLE_JVM_NAME")
  @get:JvmName("hasConnectionPool")
  override val hasConnectionPool: Boolean
    get() = false

  override fun open(fileName: String): SQLiteConnection = prepared(File(fileName)).open(fileName)

  /**
   * Loads the key and moves an older plain database across, as the first [open] would. Later opens
   * reuse the result, so they ask for nothing. Throws [DatabaseKeyStoreException] when the key
   * cannot be read now; calling it again tries again. Blocks: call it off the main thread.
   */
  fun prepare(fileName: String) {
    prepared(File(fileName))
  }

  /**
   * Gives up on a database whose key is missing ([DatabaseKeyStoreException.Reason.KEY_MISSING]):
   * moves it into the `unreadable_database` folder, so the next open starts an empty one. Only call
   * this after the user agreed. Does nothing when the database can be opened after all.
   */
  @Synchronized
  fun startEmpty(fileName: String) {
    if (driver == null) driver = prepareWith(File(fileName), mayReplace = true)
  }

  @Synchronized
  private fun prepared(encryptedFile: File): SealiteDriver =
    driver
      ?: prepareWith(encryptedFile, mayReplace = keyStore.lostKeyIsFinal).also { driver = it }

  private fun prepareWith(encryptedFile: File, mayReplace: Boolean): SealiteDriver {
    require(encryptedFile != plainFile) { "The encrypted database needs its own file name" }
    val keyBytes = loadKey(encryptedFile, mayReplace)
    val key = SealiteKey.raw(keyBytes)
    try {
      if (plainFile != null) {
        if (!encryptedFile.exists()) migratePlainDatabase(plainFile, encryptedFile, key)
        removePlainDatabase(plainFile, encryptedFile)
      }
      return SealiteDriver(key)
    } finally {
      key.close()
      keyBytes.fill(0)
    }
  }

  private fun loadKey(encryptedFile: File, mayReplace: Boolean): ByteArray {
    if (!encryptedFile.exists()) return keyStore.load() ?: keyStore.create()
    keyStore.loadFor { opens(encryptedFile, it) }?.let { return it }
    if (!mayReplace) {
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.KEY_MISSING,
        "No stored key opens the encrypted database",
      )
    }
    // The new key comes first: if saving it fails, the old database is still in its place.
    val key = keyStore.load() ?: keyStore.create()
    try {
      setAside(encryptedFile, "The encrypted database cannot be read; starting a new one")
    } catch (e: IOException) {
      key.fill(0)
      throw e
    }
    return key
  }

  private fun opens(encryptedFile: File, keyBytes: ByteArray): Boolean {
    val copy = keyBytes.copyOf()
    try {
      return SealiteKey.raw(copy).use {
        Sealite.check(encryptedFile.path, it) != Sealite.CheckResult.WrongKey
      }
    } finally {
      copy.fill(0)
    }
  }

  /**
   * Copies the unencrypted database into [encryptedFile]. The copy gets its final name only after
   * it was compared with the original, so an existing [encryptedFile] is always complete.
   */
  private fun migratePlainDatabase(plainFile: File, encryptedFile: File, key: SealiteKey) {
    encryptedFile.parentFile?.mkdirs()
    val stagingFile = File(encryptedFile.path + STAGING_SUFFIX)
    deleteDatabaseFiles(stagingFile)
    deleteInterruptedCopies(stagingFile)
    if (isEmpty(plainFile)) return

    Sealite.encryptPlaintext(plainFile.path, stagingFile.path, key)
    verifyCopy(plainFile, stagingFile, key)
    for (suffix in SIDE_FILE_SUFFIXES) File(stagingFile.path + suffix).delete()
    // Proves later that this exact plain file was copied, should its deletion be cut off.
    migratedMarker(encryptedFile).writeText("${fingerprint(plainFile)}\n${walFile(plainFile).length()}")
    if (!stagingFile.renameTo(encryptedFile)) {
      throw IOException("Could not move the encrypted database into place")
    }
    logInfo("Moved the data into the encrypted database")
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

  /**
   * Deletes [plainFile] once its data is in [encryptedFile]. A plain database that was written after
   * that copy (by an older version of the app) holds data found nowhere else, so it is kept.
   */
  private fun removePlainDatabase(plainFile: File, encryptedFile: File) {
    val marker = migratedMarker(encryptedFile)
    if (isEmpty(plainFile) || isCopied(plainFile, marker)) {
      deleteDatabaseFiles(plainFile)
    } else {
      setAside(plainFile, "Keeping an unencrypted database that was not copied")
    }
    if (!plainFile.exists()) marker.delete()
  }

  private fun migratedMarker(encryptedFile: File) = File(encryptedFile.path + MARKER_SUFFIX)

  /** The write-ahead log is deleted before the database itself, so it may be gone already. */
  private fun isCopied(plainFile: File, marker: File): Boolean {
    if (!marker.exists()) return false
    val lines = marker.readLines()
    val wal = walFile(plainFile)
    return lines.getOrNull(0) == fingerprint(plainFile) &&
      (!wal.exists() || lines.getOrNull(1) == wal.length().toString())
  }

  private fun isEmpty(plainFile: File): Boolean =
    plainFile.length() == 0L && walFile(plainFile).length() == 0L

  private fun walFile(database: File) = File(database.path + "-wal")

  private fun fingerprint(file: File): String = "${file.length()} ${file.lastModified()}"

  /** Moves a database that is not used any more out of the way, so nothing is destroyed. */
  private fun setAside(database: File, reason: String) {
    logError(reason)
    val bucket = File(unreadableDir, System.currentTimeMillis().toString())
    bucket.mkdirs()
    for (suffix in listOf("") + SIDE_FILE_SUFFIXES) {
      val file = File(database.path + suffix)
      val target = File(bucket, file.name)
      if (file.exists() && !file.renameTo(target)) {
        throw IOException("Could not move the old database aside")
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
    const val STAGING_SUFFIX = ".migrating"
    const val MARKER_SUFFIX = ".migrated"
    const val LOCK_SUFFIX = ".lck"
    val SIDE_FILE_SUFFIXES = listOf("-wal", "-shm", "-journal")
    val SCHEMA_CHECKS =
      listOf(
        "SELECT COUNT(*) FROM %s.sqlite_master",
        "PRAGMA %s.user_version",
      )
  }
}
