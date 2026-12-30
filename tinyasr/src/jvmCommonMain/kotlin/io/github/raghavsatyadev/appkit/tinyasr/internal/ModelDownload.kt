package io.github.raghavsatyadev.appkit.tinyasr.internal

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000
private const val BUFFER_BYTES = 64 * 1024
private const val PROGRESS_INTERVAL_NS = 100_000_000L

/** Downloads [url] into [target] and returns its size; [onProgress] gets bytes read and the total. */
internal suspend fun downloadTo(
  url: String,
  target: File,
  onProgress: suspend (read: Long, total: Long?) -> Unit,
): Long {
  val connection = URL(url).openConnection() as HttpURLConnection
  try {
    connection.connectTimeout = CONNECT_TIMEOUT_MS
    connection.readTimeout = READ_TIMEOUT_MS
    connection.instanceFollowRedirects = true
    // Otherwise Android asks for gzip by itself and hides the length.
    connection.setRequestProperty("Accept-Encoding", "identity")
    val code = connection.responseCode
    if (code != HttpURLConnection.HTTP_OK) throw IOException("Download failed: HTTP $code")
    val total = connection.contentLengthLong.takeIf { it > 0 }
    var lastProgress = 0L
    val size =
      connection.inputStream.copyToFile(target) { read ->
        val now = System.nanoTime()
        if (now - lastProgress >= PROGRESS_INTERVAL_NS || read == total) {
          lastProgress = now
          onProgress(read, total)
        }
      }
    if (total != null && size != total) throw IOException("Download ended early: $size of $total bytes")
    return size
  } finally {
    connection.disconnect()
  }
}

/** Extracts [archive] to [target] through a `.part` file, so [target] is complete or absent. */
internal suspend fun gunzip(archive: File, target: File) {
  val part = File(target.path + ".part")
  try {
    // Reading to the end also checks the archive's CRC and length.
    archive.inputStream().use { GZIPInputStream(it, BUFFER_BYTES).copyToFile(part) {} }
    // File, not java.nio.file.Files: that needs API 26. Windows won't rename over a file.
    target.delete()
    if (!part.renameTo(target)) throw IOException("Could not move ${target.name} into place")
  } finally {
    part.delete()
  }
}

/** Copies and closes this stream, checking for cancellation between buffers. */
private suspend fun InputStream.copyToFile(target: File, onRead: suspend (Long) -> Unit): Long {
  var size = 0L
  use { input ->
    FileOutputStream(target).use { out ->
      val buffer = ByteArray(BUFFER_BYTES)
      while (true) {
        currentCoroutineContext().ensureActive()
        val read = input.read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
        size += read
        onRead(size)
      }
      out.fd.sync()
    }
  }
  return size
}
