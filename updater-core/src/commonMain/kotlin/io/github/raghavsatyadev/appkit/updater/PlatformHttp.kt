package io.github.raghavsatyadev.appkit.updater

/** A finished GET: the HTTP [code] and the body text (empty for errors without a body). */
internal data class HttpTextResponse(val code: Int, val body: String)

/** Thrown when GitHub or the download host answers with an unexpected status. */
class UpdateHttpException(val code: Int, message: String) : Exception(message)

/** GETs [url] as text. Network failures throw. */
internal expect suspend fun platformGetText(url: String, headers: Map<String, String>): HttpTextResponse

/**
 * Downloads [url] into [targetPath] through `<targetPath>.part`, resuming a partial `.part` with a
 * `Range` request. A cut-off file is never renamed into place. [onProgress] gets bytes done and the
 * total, `null` when unknown.
 */
internal expect suspend fun platformDownload(
  url: String,
  targetPath: String,
  expectedSize: Long,
  headers: Map<String, String>,
  onProgress: (done: Long, total: Long?) -> Unit,
)

/** Returns the lowercase hex SHA-256 digest of the file at [path]. */
internal expect suspend fun platformFileSha256(path: String): String

/** Deletes the file at [path] if it exists. */
internal expect fun platformDeleteFile(path: String)
