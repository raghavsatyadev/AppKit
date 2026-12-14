package io.github.raghavsatyadev.appkit.updater

/** Where the self-updater is; only [Idle] shows nothing. */
sealed interface AppUpdateState {
  data object Idle : AppUpdateState

  /** A check the user asked for is running; checks on start run quietly. */
  data object Checking : AppUpdateState

  /** The user's check found nothing newer than [version], the installed one. */
  data class UpToDate(val version: String) : AppUpdateState

  /** A newer release, [version] without the leading "v", and its [notes] from GitHub. */
  data class Available(val version: String, val notes: String, val update: AppUpdate? = null) :
    AppUpdateState

  /** The release's package is downloading; [progress] is 0 to 1, or `null` when the size is unknown. */
  data class Downloading(val version: String, val progress: Float?) : AppUpdateState

  /**
   * The package is downloaded, but the platform needs the user to allow installs from this app
   * first. [AppUpdates.install] again installs it once allowed.
   */
  data class NeedsPermission(val version: String) : AppUpdateState

  /** The check or the download failed (offline, GitHub down, no matching asset in the release). */
  data class Failed(val reason: String? = null) : AppUpdateState
}
