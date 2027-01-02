@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.raghavsatyadev.appkit.database

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSRecursiveLock
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.posix.memcpy

actual open class DatabaseIOException : Exception {
  actual constructor() : super()

  actual constructor(message: String?) : super(message)

  actual constructor(message: String?, cause: Throwable?) : super(message, cause)

  actual constructor(cause: Throwable?) : super(cause)
}

internal actual class DbLock {
  private val lock = NSRecursiveLock()

  actual fun <T> withLock(block: () -> T): T {
    lock.lock()
    return try {
      block()
    } finally {
      lock.unlock()
    }
  }
}

internal actual object DbFs {
  private val fm: NSFileManager
    get() = NSFileManager.defaultManager

  actual fun canonicalOrClean(path: String): String =
    if (path.length > 1) path.trimEnd('/') else path

  actual fun exists(path: String): Boolean = fm.fileExistsAtPath(path)

  actual fun length(path: String): Long {
    val attrs = fm.attributesOfItemAtPath(path, error = null) ?: return 0L
    return (attrs[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
  }

  actual fun lastModified(path: String): Long {
    val attrs = fm.attributesOfItemAtPath(path, error = null) ?: return 0L
    val date = attrs[NSFileModificationDate] as? NSDate ?: return 0L
    return (date.timeIntervalSince1970 * 1000.0).toLong()
  }

  actual fun parentOf(path: String): String? {
    val clean = canonicalOrClean(path)
    val idx = clean.lastIndexOf('/')
    return when {
      idx < 0 -> null
      idx == 0 -> "/"
      else -> clean.substring(0, idx)
    }
  }

  actual fun nameOf(path: String): String {
    val clean = canonicalOrClean(path)
    val idx = clean.lastIndexOf('/')
    return if (idx < 0) clean else clean.substring(idx + 1)
  }

  actual fun mkdirs(dirPath: String) {
    if (!fm.fileExistsAtPath(dirPath)) {
      fm.createDirectoryAtPath(
        path = dirPath,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
      )
    }
  }

  actual fun readLines(path: String): List<String> {
    val data = NSData.dataWithContentsOfFile(path) ?: return emptyList()
    return data.toKotlinByteArray().decodeToString().lines()
  }

  actual fun writeText(path: String, content: String) {
    parentOf(path)?.let(::mkdirs)
    val ok = content.encodeToByteArray().toFoundationData().writeToFile(path, atomically = true)
    if (!ok) throw DatabaseIOException("Could not write marker file at $path")
  }

  actual fun rename(fromPath: String, toPath: String): Boolean {
    parentOf(toPath)?.let(::mkdirs)
    if (fm.fileExistsAtPath(toPath)) {
      fm.removeItemAtPath(toPath, error = null)
    }
    return fm.moveItemAtPath(fromPath, toPath = toPath, error = null)
  }

  actual fun delete(path: String): Boolean =
    if (fm.fileExistsAtPath(path)) fm.removeItemAtPath(path, error = null) else false

  actual fun listSiblingsStartingWith(filePath: String, prefix: String): List<String> {
    val parent = parentOf(filePath) ?: return emptyList()
    val items = fm.contentsOfDirectoryAtPath(parent, error = null) ?: return emptyList()
    return items.mapNotNull { raw ->
      val name = raw as? String ?: return@mapNotNull null
      if (name.startsWith(prefix)) "$parent/$name" else null
    }
  }

  actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
}

internal fun ByteArray.toFoundationData(): NSData =
  if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

internal fun NSData.toKotlinByteArray(): ByteArray {
  val size = length.toInt()
  if (size == 0) return ByteArray(0)
  return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), bytes, length) } }
}
