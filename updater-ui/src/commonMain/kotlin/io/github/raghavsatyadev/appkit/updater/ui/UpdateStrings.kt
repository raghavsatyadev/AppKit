package io.github.raghavsatyadev.appkit.updater.ui

/** Every text the update UI shows; override any of them to translate or rephrase. */
data class UpdateStrings(
  val checkingTitle: String = "Checking for updates",
  val upToDateTitle: String = "You're up to date",
  val upToDateBody: (version: String) -> String = { "Version $it is the latest." },
  val availableTitle: (version: String) -> String = { "Version $it is available" },
  val releaseNotesLabel: String = "What's new",
  val downloadingTitle: (version: String) -> String = { "Downloading version $it" },
  val permissionTitle: String = "Allow installs",
  val permissionBody: String =
    "Allow this app to install updates in the screen that opened, then come back and tap Install.",
  val failedTitle: String = "Update failed",
  val failedBody: String = "Check your connection and try again.",
  val install: String = "Install",
  val retry: String = "Try again",
  val later: String = "Later",
  val close: String = "Close",
  val cancel: String = "Cancel",
  val settingsTitle: String = "App updates",
  val settingsSubtitle: (currentVersion: String) -> String = { "Version $it · tap to check" },
  val settingsChecking: String = "Checking…",
)
