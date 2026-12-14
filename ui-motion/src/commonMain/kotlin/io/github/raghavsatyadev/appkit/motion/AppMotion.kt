package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.MotionDurationScale

/**
 * True when the user chose to reduce motion in the app. Read it through [animationsEnabled], which
 * also covers the device's own setting.
 */
@Suppress("CompositionLocalAllowlist") val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * False when motion should be reduced: the device has animations off (animator duration scale 0) or
 * [LocalReduceMotion] is set. Compose animations end at once by themselves when the device has
 * animations off; this flag is for motion Compose does not time (an infinite loop, a shimmer) and
 * for choosing a short fade over spatial motion.
 */
@Composable
fun animationsEnabled(): Boolean {
  val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
  return scale > 0f && !LocalReduceMotion.current
}

/**
 * Motion tokens that need no Material dependency, so Wear OS and TV apps share them. The springs
 * mirror the Material 3 Expressive motion scheme: spatial springs (containers) may bounce a little,
 * effects springs (colour, alpha, values read as data) never overshoot.
 */
object AppMotion {
  /** Material's emphasized curve, for a container transform. */
  val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

  /** Material's emphasized decelerate curve: quick to arrive, gentle to settle. */
  val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

  /** Material's emphasized accelerate curve: for content leaving the screen. */
  val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

  /** Container motion (cards, panes, buttons). May bounce a little. */
  fun <T> spatial(fast: Boolean = false): FiniteAnimationSpec<T> =
    if (fast) spring(dampingRatio = 0.6f, stiffness = 800f)
    else spring(dampingRatio = 0.8f, stiffness = 380f)

  /** Slow container motion, for large surfaces. */
  fun <T> slowSpatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)

  /** Colour, alpha and values read as data. Critically damped: never overshoots. */
  fun <T> effects(fast: Boolean = false): FiniteAnimationSpec<T> =
    spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = if (fast) 3800f else 1600f,
    )

  /** Slow effects, for numbers and progress ends. */
  fun <T> slowEffects(): FiniteAnimationSpec<T> =
    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 800f)

  /** [spatial], or a snap when [enabled] is false. */
  fun <T> spatialOrSnap(enabled: Boolean, fast: Boolean = false): FiniteAnimationSpec<T> =
    if (enabled) spatial(fast) else snap()

  /** [effects], or a snap when [enabled] is false. */
  fun <T> effectsOrSnap(enabled: Boolean, fast: Boolean = false): FiniteAnimationSpec<T> =
    if (enabled) effects(fast) else snap()

  /**
   * For a container that grows into a whole screen. Duration-based rather than a spring:
   * predictive back seeks the transition, and a tween maps the finger to the same frame every time.
   */
  fun <T> screenTransformSpec(): FiniteAnimationSpec<T> =
    tween(durationMillis = SCREEN_TRANSFORM_MILLIS, easing = Emphasized)

  /** For motion a gesture drives, such as predictive back: linear, so it stays under the finger. */
  fun <T> scrubSpec(): FiniteAnimationSpec<T> =
    tween(durationMillis = SCRUB_MILLIS, easing = LinearEasing)

  /** For a slow decorative loop that never stops: one linear period, loops without a jump. */
  fun <T> driftSpec(): InfiniteRepeatableSpec<T> =
    infiniteRepeatable(tween(durationMillis = DRIFT_PERIOD_MILLIS, easing = LinearEasing))

  /** How long a screen transform runs. */
  const val SCREEN_TRANSFORM_MILLIS: Int = 260

  /** How long a scrubbed transition runs at full gesture length. */
  const val SCRUB_MILLIS: Int = 350

  /** One full turn of a [driftSpec] loop. */
  const val DRIFT_PERIOD_MILLIS: Int = 60_000

  /** Delay before a loading indicator shows, so fast loads never flash one. */
  const val LOADING_DELAY_MILLIS: Long = 400L
}
