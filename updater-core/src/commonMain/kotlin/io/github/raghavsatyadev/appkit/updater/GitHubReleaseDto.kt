package io.github.raghavsatyadev.appkit.updater

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The parts of GitHub's `releases/latest` answer the updater reads. */
@Serializable
internal data class GitHubReleaseDto(
  @SerialName("tag_name") val tagName: String,
  val body: String? = null,
  val draft: Boolean = false,
  val prerelease: Boolean = false,
  val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
  val name: String,
  @SerialName("browser_download_url") val downloadUrl: String,
  val size: Long = 0,
  val digest: String? = null,
)
