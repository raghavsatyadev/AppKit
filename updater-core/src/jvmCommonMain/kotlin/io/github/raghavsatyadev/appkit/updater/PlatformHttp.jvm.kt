package io.github.raghavsatyadev.appkit.updater

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000

private fun open(url: String, headers: Map<String, String>): HttpURLConnection =
  (URL(url).openConnection() as HttpURLConnection).apply {
    connectTimeout = CONNECT_TIMEOUT_MS
    readTimeout = READ_TIMEOUT_MS
    instanceFollowRedirects = true
    headers.forEach { (k, v) -> setRequestProperty(k, v) }
  }

internal actual suspend fun platformGetText(
  url: String,
  headers: Map<String, String>,
): HttpTextResponse =
  withContext(Dispatchers.IO) {
    val connection = open(url, headers)
    try {
      val code = connection.responseCode
      check(connection.url.protocol.equals("https", ignoreCase = true)) {
        "Refusing non-HTTPS redirect: ${connection.url.protocol}"
      }
      val stream = if (code in 200..299) connection.inputStream else connection.errorStream
      val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      HttpTextResponse(code, body)
    } finally {
      connection.disconnect()
    }
  }

internal actual suspend fun platformDownload(
  url: String,
  targetPath: String,
  expectedSize: Long,
  headers: Map<String, String>,
  onProgress: (done: Long, total: Long?) -> Unit,
) {
  withContext(Dispatchers.IO) {
    val target = File(targetPath)
    target.parentFile?.mkdirs()
    val part = File("$targetPath.part")
    val from = if (part.exists()) part.length() else 0L
    val connection =
      open(url, if (from > 0) headers + ("Range" to "bytes=$from-") else headers)
    try {
      val code = connection.responseCode
      check(connection.url.protocol.equals("https", ignoreCase = true)) {
        "Refusing non-HTTPS redirect: ${connection.url.protocol}"
      }
      if (code == 416) {
        // Only treat 416 as complete when we can verify the cached .part matches the expected size.
        if (expectedSize <= 0L || part.length() != expectedSize) {
          part.delete()
          throw UpdateHttpException(code, "Cached partial download mismatch")
        }
      } else {
        if (code != 200 && code != 206) throw UpdateHttpException(code, "Download answered $code")
        val resumed = code == 206
        var done = if (resumed) from else 0L
        val length = connection.contentLengthLong.takeIf { it > 0 }
        val total = length?.let { done + it } ?: expectedSize.takeIf { it > 0 }
        var lastEmitNs = 0L
        connection.inputStream.use { input ->
          FileOutputStream(part, resumed).use { out ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
              coroutineContext.ensureActive()
              val read = input.read(buffer)
              coroutineContext.ensureActive()
              if (read < 0) break
              out.write(buffer, 0, read)
              done += read
              val nowNs = System.nanoTime()
              if (nowNs - lastEmitNs >= 50_000_000L || (total != null && done >= total)) {
                lastEmitNs = nowNs
                onProgress(done, total)
              }
            }
          }
        }
      }
    } finally {
      connection.disconnect()
    }
    if (expectedSize > 0 && part.length() != expectedSize) {
      if (part.length() > expectedSize) part.delete()
      error("Incomplete download: ${part.length()} of $expectedSize bytes")
    }
    if (target.exists()) target.delete()
    if (!part.renameTo(target)) error("Could not move the download into place")
  }
}

internal actual suspend fun platformFileSha256(path: String): String =
  withContext(Dispatchers.IO) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    FileInputStream(File(path)).use { input ->
      while (true) {
        coroutineContext.ensureActive()
        val read = input.read(buffer)
        if (read < 0) break
        digest.update(buffer, 0, read)
      }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
  }

internal actual fun platformDeleteFile(path: String) {
  File(path).delete()
}
