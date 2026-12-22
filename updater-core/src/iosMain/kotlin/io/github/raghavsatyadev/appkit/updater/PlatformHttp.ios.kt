package io.github.raghavsatyadev.appkit.updater

// iOS apps update through the App Store; bind NoOpAppUpdates there.

internal actual suspend fun platformGetText(
  url: String,
  headers: Map<String, String>,
): HttpTextResponse = throw UnsupportedOperationException("GitHub self-update is not available on iOS")

internal actual suspend fun platformDownload(
  url: String,
  targetPath: String,
  expectedSize: Long,
  headers: Map<String, String>,
  onProgress: (done: Long, total: Long?) -> Unit,
): Unit = throw UnsupportedOperationException("GitHub self-update is not available on iOS")

internal actual suspend fun platformFileSha256(path: String): String =
  throw UnsupportedOperationException("GitHub self-update is not available on iOS")

internal actual fun platformDeleteFile(path: String) = Unit
