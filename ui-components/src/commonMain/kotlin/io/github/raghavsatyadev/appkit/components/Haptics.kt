package io.github.raghavsatyadev.appkit.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.time.TimeSource

/** The app's Settings "Haptics" switch. Provide false to silence every [AppHaptics] call. */
@Suppress("CompositionLocalAllowlist")
val LocalHapticsOn = staticCompositionLocalOf { true }

/** Shortest gap between two haptics; a burst inside it plays once. */
const val HAPTIC_COALESCE_MILLIS: Long = 60L

/** Haptics by meaning, so every screen uses the same feel. Silent when the user turned them off. */
@Stable
class AppHaptics(private val feedback: HapticFeedback, private val on: Boolean) {
  private var lastPlayed = TimeSource.Monotonic.markNow()
  private var hasPlayed = false

  /** Plays [type] unless haptics are off or another one played under 60 ms ago. */
  fun play(type: HapticFeedbackType) {
    if (!on) return
    // Coalesce bursts so rapid taps or gesture transitions never stall the vibrator IPC.
    if (hasPlayed && lastPlayed.elapsedNow().inWholeMilliseconds < HAPTIC_COALESCE_MILLIS) return
    hasPlayed = true
    lastPlayed = TimeSource.Monotonic.markNow()
    feedback.performHapticFeedback(type)
  }

  /** Done: paid, saved, finished onboarding. */
  fun confirm() = play(HapticFeedbackType.Confirm)

  /** Undo, delete, a failed hand-off. */
  fun reject() = play(HapticFeedbackType.Reject)

  /** Added or toggled one item. */
  fun tick() = play(HapticFeedbackType.TextHandleMove)

  /** A drag or swipe passed its threshold. */
  fun threshold() = play(HapticFeedbackType.GestureThresholdActivate)

  /** A switch turned on or off. */
  fun toggle(on: Boolean) = play(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
}

@Composable
fun rememberAppHaptics(): AppHaptics {
  val feedback = LocalHapticFeedback.current
  val on = LocalHapticsOn.current
  return remember(feedback, on) { AppHaptics(feedback, on) }
}
