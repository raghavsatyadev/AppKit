package io.github.raghavsatyadev.appkit.lan

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * Android 17's local network permission. Without it, every discovery opens the system's "Choose a
 * device" sheet, so ask once (request [PERMISSION] when [needed]) before looking for computers, call
 * [onAnswered] with the result, and search in the background only when [granted].
 */
class LocalNetworkAccess(private val context: Context) {
  /** `true` on Android 17 and later, where the permission exists. */
  val needed: Boolean = Build.VERSION.SDK_INT >= LOCAL_NETWORK_SDK

  private val answered = MutableStateFlow(!needed || granted())

  fun granted(): Boolean =
    !needed || context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

  /** The user answered the request (either way); discovery may start. */
  fun onAnswered() {
    answered.value = true
  }

  /** Waits until the user answered, or returns at once when nothing is asked. */
  suspend fun awaitAnswer() {
    answered.first { it }
  }

  companion object {
    /** `Manifest.permission.ACCESS_LOCAL_NETWORK`, as a literal so older compile SDKs work. */
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    private const val LOCAL_NETWORK_SDK = 37
  }
}
