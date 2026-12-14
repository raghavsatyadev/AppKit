package io.github.raghavsatyadev.appkit.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A self-updater. Builds that must not update themselves (Play Store `ProdRelease`, iOS, desktop
 * stores) bind [NoOpAppUpdates], or no instance at all, so no update UI and no update check run.
 */
interface AppUpdates {
  val state: StateFlow<AppUpdateState>

  /** The installed version, as shown in Settings. */
  val currentVersion: String

  /** `false` for [NoOpAppUpdates]: hide every update control. */
  val isEnabled: Boolean
    get() = true

  /**
   * Looks for a newer release. [manual] `false` is the check on start: rate-limited, and it shows
   * something only when there is an update.
   */
  fun check(manual: Boolean)

  /** Downloads the newer release, if not yet, and opens the platform installer on it. */
  fun install()

  /** Closes the dialog; the update is offered again on a later check. */
  fun dismiss()
}

/** An [AppUpdates] that never finds anything: Play Store, iOS and store-managed desktop builds. */
class NoOpAppUpdates(override val currentVersion: String) : AppUpdates {
  private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
  override val state: StateFlow<AppUpdateState> = _state.asStateFlow()
  override val isEnabled: Boolean
    get() = false

  override fun check(manual: Boolean) = Unit

  override fun install() = Unit

  override fun dismiss() = Unit
}
