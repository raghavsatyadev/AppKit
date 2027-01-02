package io.github.raghavsatyadev.appkit.nav

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import io.github.raghavsatyadev.appkit.motion.AppMotion

/**
 * Pure Compose transition builders for `NavHost` and intra-screen `AnimatedContent`.
 *
 * Uses fixed-duration `tween` curves so `NavHost`'s `SeekableTransitionState` scrubs linearly with
 * finger displacement during Android predictive-back gestures without spring overshoot. Pass
 * `enabled = animationsEnabled()` (hoisted in the `@Composable` host) to snap to
 * `EnterTransition.None` / `ExitTransition.None` when in-app reduced motion (`LocalReduceMotion`)
 * is active (system animator duration scale `0` already completes Compose `tween`s immediately).
 */
object AppNavTransitions {
  /** Hierarchical forward push enter (Material shared-axis X). */
  fun pushEnter(enabled: Boolean = true): EnterTransition =
    if (!enabled) EnterTransition.None
    else slideInHorizontally(slideSpec) { it / SHIFT } + fadeIn(fadeInSpec)

  /** Hierarchical forward push exit (Material shared-axis X). */
  fun pushExit(enabled: Boolean = true): ExitTransition =
    if (!enabled) ExitTransition.None
    else slideOutHorizontally(slideSpec) { -it / SHIFT } + fadeOut(fadeOutSpec)

  /** Hierarchical back pop enter (exact reverse of [pushExit]). */
  fun popEnter(enabled: Boolean = true): EnterTransition =
    if (!enabled) EnterTransition.None
    else slideInHorizontally(slideSpec) { -it / SHIFT } + fadeIn(fadeInSpec)

  /** Hierarchical back pop exit (exact reverse of [pushEnter]). */
  fun popExit(enabled: Boolean = true): ExitTransition =
    if (!enabled) ExitTransition.None
    else slideOutHorizontally(slideSpec) { it / SHIFT } + fadeOut(fadeOutSpec)

  /** Predictive-back pop enter: matches [popEnter] so button, Back key, and swipe share one curve. */
  fun predictivePopEnter(enabled: Boolean = true): EnterTransition = popEnter(enabled)

  /** Predictive-back pop exit: matches [popExit] so button, Back key, and swipe share one curve. */
  fun predictivePopExit(enabled: Boolean = true): ExitTransition = popExit(enabled)

  fun forwardEnter(enabled: Boolean = true): EnterTransition = pushEnter(enabled)

  fun forwardExit(enabled: Boolean = true): ExitTransition = pushExit(enabled)

  fun backwardEnter(enabled: Boolean = true): EnterTransition = popEnter(enabled)

  fun backwardExit(enabled: Boolean = true): ExitTransition = popExit(enabled)

  /** Detail destination enter when morphing out of a card via [sharedContainer]. */
  fun containerEnter(enabled: Boolean = true): EnterTransition =
    if (!enabled) EnterTransition.None else fadeIn(tween(150))

  /** Underlying list exit while a detail card expands over [durationMillis]. */
  fun containerExit(
    durationMillis: Int = CONTAINER_DURATION,
    enabled: Boolean = true,
  ): ExitTransition =
    if (!enabled) ExitTransition.None
    else fadeOut(tween(HOLD_FADE_DURATION, delayMillis = (durationMillis - HOLD_FADE_DURATION).coerceAtLeast(0)))

  /**
   * Underlying list re-entry while a detail screen shrinks back into its card: keeps true
   * `alpha = 1.0f` with zero `0.99f` offscreen hardware-layer allocation.
   */
  val containerPopEnter: EnterTransition = EnterTransition.None

  fun containerPopEnter(enabled: Boolean = true): EnterTransition = EnterTransition.None

  /** Detail destination exit while shrinking back into its card over [durationMillis]. */
  fun containerPopExit(
    durationMillis: Int = CONTAINER_DURATION,
    enabled: Boolean = true,
  ): ExitTransition =
    if (!enabled) ExitTransition.None
    else fadeOut(tween(HOLD_FADE_DURATION, delayMillis = (durationMillis - HOLD_FADE_DURATION).coerceAtLeast(0)))

  /** Top-level peer tab enter (Material 3 Fade-Through). */
  fun tabEnter(enabled: Boolean = true): EnterTransition =
    if (!enabled) EnterTransition.None
    else fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.94f)

  /** Top-level peer tab exit (Material 3 Fade-Through). */
  fun tabExit(enabled: Boolean = true): ExitTransition =
    if (!enabled) ExitTransition.None else fadeOut(tween(90))

  fun fadeThroughEnter(enabled: Boolean = true): EnterTransition = tabEnter(enabled)

  fun fadeThroughExit(enabled: Boolean = true): ExitTransition = tabExit(enabled)

  /** Intra-screen `AnimatedContent` forward shared-axis X transform. */
  fun forward(enabled: Boolean = true): ContentTransform = pushEnter(enabled) togetherWith pushExit(enabled)

  /** Intra-screen `AnimatedContent` backward shared-axis X transform. */
  fun backward(enabled: Boolean = true): ContentTransform = popEnter(enabled) togetherWith popExit(enabled)

  /** Intra-screen `AnimatedContent` fade-through transform. */
  fun fadeThrough(enabled: Boolean = true): ContentTransform = tabEnter(enabled) togetherWith tabExit(enabled)

  private val slideSpec: FiniteAnimationSpec<IntOffset> =
    tween(AppMotion.SCRUB_MILLIS, easing = AppMotion.Emphasized)
  private val fadeInSpec = tween<Float>(220, delayMillis = 50)
  private val fadeOutSpec = tween<Float>(150)

  private const val SHIFT = 5
  private const val HOLD_FADE_DURATION = 80
}

typealias NavTransitions = AppNavTransitions
