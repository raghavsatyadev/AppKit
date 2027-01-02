package io.github.raghavsatyadev.appkit.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import io.github.pasichdev.sealite.Sealite
import io.github.pasichdev.sealite.SealiteDriver
import io.github.pasichdev.sealite.SealiteKey
import kotlin.jvm.JvmName

/**
 * A Room driver for one SQLCipher-encrypted database file, made by the platform's
 * `EncryptedDatabaseDriver(...)` function. Pass it to `RoomDatabase.Builder.setDriver`, and give
 * Room a file name other than [plainFilePath].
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
 */
class EncryptedDatabaseDriver
internal constructor(
  private val keyStore: DatabaseKeyStore,
  plainFilePath: String?,
  private val unreadableDirPath: String,
) : SQLiteDriver {
  private val plainPath: String? = plainFilePath?.let(DbFs::canonicalOrClean)
  private val lock = DbLock()
  private var driver: SealiteDriver? = null

  @Suppress("INAPPLICABLE_JVM_NAME")
  @get:JvmName("hasConnectionPool")
  override val hasConnectionPool: Boolean
    get() = false

  override fun open(fileName: String): SQLiteConnection = prepared(fileName).open(fileName)

  /**
   * Loads the key and moves an older plain database across, as the first [open] would. Later opens
   * reuse the result, so they ask for nothing. Throws [DatabaseKeyStoreException] when the key
   * cannot be read now; calling it again tries again. Blocks: call it off the main thread.
   */
  fun prepare(fileName: String) {
    prepared(fileName)
  }

  /**
   * Gives up on a database whose key is missing ([DatabaseKeyStoreException.Reason.KEY_MISSING]):
   * moves it into the `unreadable_database` folder, so the next open starts an empty one. Only call
   * this after the user agreed. Does nothing when the database can be opened after all.
   */
  fun startEmpty(fileName: String) {
    lock.withLock {
      if (driver == null) driver = prepareWith(DbFs.canonicalOrClean(fileName), mayReplace = true)
    }
  }

  private fun prepared(fileName: String): SealiteDriver =
    lock.withLock {
      driver
        ?: prepareWith(DbFs.canonicalOrClean(fileName), mayReplace = keyStore.lostKeyIsFinal).also {
          driver = it
        }
    }

  private fun prepareWith(encryptedPath: String, mayReplace: Boolean): SealiteDriver {
    require(encryptedPath != plainPath) { "The encrypted database needs its own file name" }
    val keyBytes = loadKey(encryptedPath, mayReplace)
    val key = SealiteKey.raw(keyBytes)
    try {
      if (plainPath != null) {
        if (!DbFs.exists(encryptedPath)) migratePlainDatabase(plainPath, encryptedPath, key)
        removePlainDatabase(plainPath, encryptedPath)
      }
      return SealiteDriver(key)
    } finally {
      key.close()
      keyBytes.fill(0)
    }
  }

  private fun loadKey(encryptedPath: String, mayReplace: Boolean): ByteArray {
    if (!DbFs.exists(encryptedPath)) return keyStore.load() ?: keyStore.create()
    keyStore.loadFor { opens(encryptedPath, it) }?.let { return it }
    if (!mayReplace) {
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.KEY_MISSING,
        "No stored key opens the encrypted database",
      )
    }
    // The new key comes first: if saving it fails, the old database is still in its place.
    val key = keyStore.load() ?: keyStore.create()
    try {
      setAside(encryptedPath, "The encrypted database cannot be read; starting a new one")
    } catch (e: DatabaseIOException) {
      key.fill(0)
      throw e
    }
    return key
  }

  private fun opens(encryptedPath: String, keyBytes: ByteArray): Boolean {
    val copy = keyBytes.copyOf()
    try {
      return SealiteKey.raw(copy).use {
        Sealite.check(encryptedPath, it) != Sealite.CheckResult.WrongKey
      }
    } finally {
      copy.fill(0)
    }
  }

  /**
   * Copies the unencrypted database into [encryptedPath]. The copy gets its final name only after
   * it was compared with the original, so an existing [encryptedPath] is always complete.
   */
  private fun migratePlainDatabase(plainPath: String, encryptedPath: String, key: SealiteKey) {
    DbFs.parentOf(encryptedPath)?.let(DbFs::mkdirs)
    val stagingPath = encryptedPath + STAGING_SUFFIX
    deleteDatabaseFiles(stagingPath)
    deleteInterruptedCopies(stagingPath)
    if (isEmpty(plainPath)) return

    Sealite.encryptPlaintext(plainPath, stagingPath, key)
    verifyCopy(plainPath, stagingPath, key)
    for (suffix in SIDE_FILE_SUFFIXES) DbFs.delete(stagingPath + suffix)
    // Proves later that this exact plain file was copied, should its deletion be cut off.
    DbFs.writeText(
      migratedMarker(encryptedPath),
      "${fingerprint(plainPath)}\n${DbFs.length(walFile(plainPath))}",
    )
    if (!DbFs.rename(stagingPath, encryptedPath)) {
      throw DatabaseIOException("Could not move the encrypted database into place")
    }
    logInfo("Moved the data into the encrypted database")
  }

  private fun verifyCopy(plainPath: String, copyPath: String, key: SealiteKey) {
    SealiteDriver(key).use { copyDriver ->
      copyDriver.open(copyPath).use { connection ->
        connection.prepare("ATTACH DATABASE ? AS plain KEY ''").use {
          it.bindText(1, plainPath)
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
        for (schemaSql in SCHEMA_CHECKS) {
          val original = connection.longOf(schemaSql("plain"))
          val copied = connection.longOf(schemaSql("main"))
          check(original == copied) { "Encrypted copy has a different schema" }
        }
      }
    }
  }

  /**
   * Deletes [plainPath] once its data is in [encryptedPath]. A plain database that was written
   * after that copy (by an older version of the app) holds data found nowhere else, so it is kept.
   */
  private fun removePlainDatabase(plainPath: String, encryptedPath: String) {
    val marker = migratedMarker(encryptedPath)
    if (isEmpty(plainPath) || isCopied(plainPath, marker)) {
      deleteDatabaseFiles(plainPath)
    } else {
      setAside(plainPath, "Keeping an unencrypted database that was not copied")
    }
    if (!DbFs.exists(plainPath)) DbFs.delete(marker)
  }

  private fun migratedMarker(encryptedPath: String): String = encryptedPath + MARKER_SUFFIX

  /** The write-ahead log is deleted before the database itself, so it may be gone already. */
  private fun isCopied(plainPath: String, markerPath: String): Boolean {
    if (!DbFs.exists(markerPath)) return false
    val lines = DbFs.readLines(markerPath)
    val wal = walFile(plainPath)
    return lines.getOrNull(0) == fingerprint(plainPath) &&
      (!DbFs.exists(wal) || lines.getOrNull(1) == DbFs.length(wal).toString())
  }

  private fun isEmpty(plainPath: String): Boolean =
    DbFs.length(plainPath) == 0L && DbFs.length(walFile(plainPath)) == 0L

  private fun walFile(databasePath: String): String = databasePath + "-wal"

  private fun fingerprint(path: String): String =
    "${DbFs.length(path)} ${DbFs.lastModified(path)}"

  /** Moves a database that is not used any more out of the way, so nothing is destroyed. */
  private fun setAside(databasePath: String, reason: String) {
    logError(reason)
    val bucket = "$unreadableDirPath/${DbFs.nowMillis()}"
    DbFs.mkdirs(bucket)
    for (suffix in listOf("") + SIDE_FILE_SUFFIXES) {
      val path = databasePath + suffix
      val target = "$bucket/${DbFs.nameOf(path)}"
      if (DbFs.exists(path) && !DbFs.rename(path, target)) {
        throw DatabaseIOException("Could not move the old database aside")
      }
    }
  }

  /** A copy cut off by a killed process leaves `.<name>.sealite-*` files behind. */
  private fun deleteInterruptedCopies(stagingPath: String) {
    val prefix = ".${DbFs.nameOf(stagingPath)}.sealite-"
    DbFs.listSiblingsStartingWith(stagingPath, prefix).forEach(DbFs::delete)
  }

  private fun deleteDatabaseFiles(path: String) {
    // The main file goes last: while it is there, the next start tries the clean-up again.
    for (suffix in SIDE_FILE_SUFFIXES + LOCK_SUFFIX + "") DbFs.delete(path + suffix)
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
    val SCHEMA_CHECKS: List<(String) -> String> =
      listOf(
        { schema -> "SELECT COUNT(*) FROM $schema.sqlite_master" },
        { schema -> "PRAGMA $schema.user_version" },
      )
  }
}
