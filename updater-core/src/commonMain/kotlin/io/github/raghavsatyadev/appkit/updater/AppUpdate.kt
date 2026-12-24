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
  private val abiToken =
    Regex(
      "(?<![A-Za-z0-9])(arm64-v8a|armeabi-v7a|x86_64|x86)(?![A-Za-z0-9])",
      RegexOption.IGNORE_CASE,
    )
  private val universalToken =
    Regex("(?<![A-Za-z0-9])universal(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)

  /** The `.apk` asset that fits this device, see [apkForAbis]. */
  val apk: (List<ReleaseAsset>) -> ReleaseAsset? = { assets ->
    apkForAbis(platformSupportedAbis())(assets)
  }

  /**
   * The `.apk` asset passing [nameFilter] that fits [supportedAbis] (most preferred first): the
   * first ABI with its own APK, else a universal APK (named "universal" or with no ABI in its
   * name), else none, so an incompatible APK is never picked. With no [supportedAbis], a universal
   * APK, else the first APK.
   */
  fun apkForAbis(
    supportedAbis: List<String> = platformSupportedAbis(),
    nameFilter: (String) -> Boolean = { true },
  ): (List<ReleaseAsset>) -> ReleaseAsset? = { assets ->
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) && nameFilter(it.name) }
    val universal =
      apks.firstOrNull {
        universalToken.containsMatchIn(it.name) || !abiToken.containsMatchIn(it.name)
      }
    if (supportedAbis.isEmpty()) {
      universal ?: apks.firstOrNull()
    } else {
      supportedAbis.firstNotNullOfOrNull { abi ->
        apks.firstOrNull { abiToken.find(it.name)?.value.equals(abi, ignoreCase = true) }
      } ?: universal
    }
  }

  /** The first asset whose name ends with any of [suffixes], checked in order of [suffixes]. */
  fun bySuffix(vararg suffixes: String): (List<ReleaseAsset>) -> ReleaseAsset? = { assets ->
    suffixes.firstNotNullOfOrNull { suffix ->
      assets.firstOrNull { it.name.endsWith(suffix, ignoreCase = true) }
    }
  }
}
