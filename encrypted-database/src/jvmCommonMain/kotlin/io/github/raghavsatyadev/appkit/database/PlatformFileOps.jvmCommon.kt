package io.github.raghavsatyadev.appkit.database

import java.io.File
import java.io.IOException

actual typealias DatabaseIOException = IOException

internal actual class DbLock {
  private val monitor = Any()

  actual fun <T> withLock(block: () -> T): T = synchronized(monitor, block)
}

internal actual object DbFs {
  actual fun canonicalOrClean(path: String): String = File(path).path

  actual fun exists(path: String): Boolean = File(path).exists()

  actual fun length(path: String): Long = File(path).length()

  actual fun lastModified(path: String): Long = File(path).lastModified()

  actual fun parentOf(path: String): String? = File(path).parentFile?.path

  actual fun nameOf(path: String): String = File(path).name

  actual fun mkdirs(dirPath: String) {
    File(dirPath).mkdirs()
  }

  actual fun readLines(path: String): List<String> = File(path).readLines()

  actual fun writeText(path: String, content: String) {
    File(path).writeText(content)
  }

  actual fun rename(fromPath: String, toPath: String): Boolean =
    File(fromPath).renameTo(File(toPath))

  actual fun delete(path: String): Boolean = File(path).delete()

  actual fun listSiblingsStartingWith(filePath: String, prefix: String): List<String> =
    File(filePath)
      .parentFile
      ?.listFiles { file -> file.name.startsWith(prefix) }
      ?.map { it.path }
      .orEmpty()

  actual fun nowMillis(): Long = System.currentTimeMillis()
}

internal fun createJvmEncryptedDriver(
  keyStore: DatabaseKeyStore,
  plainFile: File?,
  unreadableDir: File,
): EncryptedDatabaseDriver =
  EncryptedDatabaseDriver(
    keyStore = keyStore,
    plainFilePath = plainFile?.path,
    unreadableDirPath = unreadableDir.path,
  )
