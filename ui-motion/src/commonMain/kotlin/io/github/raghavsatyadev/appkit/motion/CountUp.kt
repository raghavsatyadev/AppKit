package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Count-up spring stiffness: settles visually in about half a second for any figure size. */
const val COUNT_UP_STIFFNESS: Float = 120f

/**
 * Counts smoothly from 0 up to [target] on first mount, and rolls from the figure on screen
 * whenever [target] changes (never back to 0 when a lazy item scrolls off and returns). With
 * animations off it shows the final value at once. Critically damped: never overshoots the real
 * figure, and a retarget mid-roll keeps its velocity.
 */
@Composable
fun animateCountUp(
  target: Double,
  start: Boolean = true,
  stiffness: Float = COUNT_UP_STIFFNESS,
): State<Float> {
  val enabled = animationsEnabled()
  var hasAnimated by rememberSaveable { mutableStateOf(false) }
  val anim = remember { Animatable(if (!enabled || hasAnimated) target.toFloat() else 0f) }
  LaunchedEffect(target, start, enabled) {
    if (!start) return@LaunchedEffect
    hasAnimated = true
    if (!enabled) {
      anim.snapTo(target.toFloat())
    } else {
      anim.animateTo(
        target.toFloat(),
        spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = stiffness,
          visibilityThreshold = 0.5f,
        ),
      )
    }
  }
  return anim.asState()
}

/** [animateCountUp] for whole numbers. */
@Composable
fun animateCountUp(target: Int, start: Boolean = true): State<Float> =
  animateCountUp(target.toDouble(), start)
