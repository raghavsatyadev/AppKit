package io.github.raghavsatyadev.appkit.updater

import kotlinx.serialization.json.Json

/**
 * Reads a repository's latest GitHub release and downloads its asset, with no HTTP library: Android
 * and desktop use `HttpURLConnection`; iOS has no self-update and throws.
 *
 * @param owner the GitHub user or org ("raghavsatyadev").
 * @param repo the repository ("JobFinder").
 * @param userAgent sent with every request; GitHub rejects requests without one.
 * @param assetSelector picks the installable file from the release's assets.
 * @param includePrereleases offer pre-releases too (drafts never).
 * @param apiBaseUrl override for GitHub Enterprise or tests; must be HTTPS.
 */
class GitHubReleasesClient(
  private val owner: String,
  private val repo: String,
  private val userAgent: String,
  private val assetSelector: (List<ReleaseAsset>) -> ReleaseAsset? = AssetSelectors.apk,
  private val includePrereleases: Boolean = false,
  private val apiBaseUrl: String = "https://api.github.com",
) {
  private val json = Json { ignoreUnknownKeys = true }

  private val latestUrl: String
    get() =
      if (includePrereleases) "$apiBaseUrl/repos/$owner/$repo/releases?per_page=10"
      else "$apiBaseUrl/repos/$owner/$repo/releases/latest"

  /**
   * The latest published release, or `null` when the repository has none (GitHub answers 404).
   * Other failures throw.
   */
  suspend fun latestRelease(): AppUpdate? {
    requireHttps(latestUrl)
    val response =
      platformGetText(
        latestUrl,
        mapOf("Accept" to "application/vnd.github+json", "User-Agent" to userAgent),
      )
    if (response.code == 404) return null
    if (response.code !in 200..299) {
      throw UpdateHttpException(response.code, "GitHub answered ${response.code}")
    }
    val release =
      if (includePrereleases) {
        json
          .decodeFromString<List<GitHubReleaseDto>>(response.body)
          .filter { !it.draft }
          .maxWithOrNull { a, b -> SemVer.compare(a.tagName, b.tagName) }
      } else {
        json.decodeFromString<GitHubReleaseDto>(response.body).takeIf { !it.draft && !it.prerelease }
      } ?: return null
    return release.toAppUpdate()
  }

  /** The latest release when it is newer than [currentVersion], else `null`. */
  suspend fun newerThan(currentVersion: String): AppUpdate? =
    latestRelease()?.takeIf { SemVer.isNewerVersion(it.tag, currentVersion) }

  /**
   * Downloads [update]'s asset to [targetPath] (HTTPS only), resuming an earlier partial download.
   * [onProgress] gets 0..1, or `null` when the size is unknown.
   */
  suspend fun download(update: AppUpdate, targetPath: String, onProgress: (Float?) -> Unit = {}) {
    val url = requireNotNull(update.downloadUrl) { "Release ${update.tag} has no matching asset" }
    requireHttps(url)
    platformDownload(url, targetPath, update.sizeBytes, mapOf("User-Agent" to userAgent)) { done, total ->
      val size = total ?: update.sizeBytes.takeIf { it > 0 }
      onProgress(size?.let { (done.toFloat() / it).coerceIn(0f, 1f) })
    }
    val expectedSha = update.sha256?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    if (expectedSha != null) {
      val actualSha = platformFileSha256(targetPath)
      if (!actualSha.equals(expectedSha, ignoreCase = true)) {
        platformDeleteFile(targetPath)
        error("Downloaded file checksum mismatch")
      }
    }
  }

  private fun GitHubReleaseDto.toAppUpdate(): AppUpdate {
    val asset =
      assetSelector(assets.map { ReleaseAsset(it.name, it.downloadUrl, it.size) })
    val sha256 =
      asset?.let { chosen ->
        assets
          .firstOrNull { it.downloadUrl == chosen.downloadUrl }
          ?.digest
          ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
          ?.substring(7)
          ?.trim()
          ?.lowercase()
          ?.takeIf { it.isNotEmpty() }
      }
    return AppUpdate(
      version = SemVer.clean(tagName),
      tag = tagName,
      releaseNotes = body.orEmpty(),
      downloadUrl = asset?.downloadUrl,
      sizeBytes = asset?.sizeBytes ?: 0L,
      assetName = asset?.name,
      sha256 = sha256,
    )
  }

  private fun requireHttps(url: String) {
    require(url.startsWith("https://", ignoreCase = true)) { "Only HTTPS URLs are allowed: $url" }
  }
}
