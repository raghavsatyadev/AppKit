package io.github.raghavsatyadev.appkit.database

internal expect class DbLock() {
  fun <T> withLock(block: () -> T): T
}

internal expect object DbFs {
  fun canonicalOrClean(path: String): String
  fun exists(path: String): Boolean
  fun length(path: String): Long
  fun lastModified(path: String): Long
  fun parentOf(path: String): String?
  fun nameOf(path: String): String
  fun mkdirs(dirPath: String)
  fun readLines(path: String): List<String>
  fun writeText(path: String, content: String)
  fun rename(fromPath: String, toPath: String): Boolean
  fun delete(path: String): Boolean
  fun listSiblingsStartingWith(filePath: String, prefix: String): List<String>
  fun nowMillis(): Long
}
