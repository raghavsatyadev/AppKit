package io.github.raghavsatyadev.appkit.updater

/**
 * A published release newer (or not) than the installed app.
 *
 * @property version the tag without its leading "v" ("1.4.2").
 * @property tag the raw release tag ("v1.4.2").
 * @property downloadUrl the selected asset's HTTPS download URL; `null` when no asset matched.
 * @property sizeBytes the asset size GitHub reports, 0 when unknown.
 * @property assetName the selected asset's file name; `null` when no asset matched.
 */
data class AppUpdate(
  val version: String,
  val tag: String,
  val releaseNotes: String,
  val downloadUrl: String?,
  val sizeBytes: Long,
  val assetName: String?,
  val sha256: String? = null,
) {
  /** The release carries an asset this platform can install. */
  val hasAsset: Boolean
    get() = downloadUrl != null
}

/** One file attached to a GitHub release, handed to an asset selector. */
data class ReleaseAsset(val name: String, val downloadUrl: String, val sizeBytes: Long)

/** Common [ReleaseAsset] selectors. */
object AssetSelectors {
  /** The first `.apk` asset. */
  val apk: (List<ReleaseAsset>) -> ReleaseAsset? = { assets ->
    assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
  }

  /** The first asset whose name ends with any of [suffixes], checked in order of [suffixes]. */
  fun bySuffix(vararg suffixes: String): (List<ReleaseAsset>) -> ReleaseAsset? = { assets ->
    suffixes.firstNotNullOfOrNull { suffix ->
      assets.firstOrNull { it.name.endsWith(suffix, ignoreCase = true) }
    }
  }
}
