package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long one item takes to fade and rise in. */
const val ENTRANCE_DURATION_MILLIS: Int = 180
private const val STAGGER_STEP_MILLIS = 40
private const val STAGGER_MAX_DELAY_MILLIS = 120

/** Only the first few above-the-fold items stagger in; deeper items appear at once on scroll. */
const val MAX_STAGGER_ITEMS: Int = 6
private val EntranceOffset = 16.dp

/**
 * The delay before item [index] starts to enter. Steps are capped, so the whole cascade ends within
 * about 300 ms however many items there are: past that, the last item would feel late.
 */
fun staggerDelayMillis(index: Int): Int =
  (index.coerceAtLeast(0) * STAGGER_STEP_MILLIS).coerceAtMost(STAGGER_MAX_DELAY_MILLIS)

/**
 * Fades and lifts [content] in when [play] is true, after [staggerDelayMillis] for [index]. Pass
 * [play] = true only for items composed on the first open, so it never runs on scroll. With
 * animations off the content is simply there.
 */
@Composable
fun StaggeredEntrance(
  index: Int,
  play: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val animate = play && animationsEnabled() && !LocalInspectionMode.current
  val progress = remember { Animatable(if (animate) 0f else 1f) }
  LaunchedEffect(Unit) {
    if (progress.value < 1f) {
      progress.animateTo(
        targetValue = 1f,
        animationSpec =
          tween(
            durationMillis = ENTRANCE_DURATION_MILLIS,
            delayMillis = staggerDelayMillis(index),
            easing = AppMotion.EmphasizedDecelerate,
          ),
      )
    }
  }
  val offset = with(LocalDensity.current) { EntranceOffset.toPx() }
  Box(
    modifier =
      modifier.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offset
      }
  ) {
    content()
  }
}

/**
 * Rises and fades an above-the-fold item in once, [index] steps after the first. Items beyond the
 * first screenful, or returning into a lazy list's viewport, appear at once with no blank delay.
 */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
  val enabled = animationsEnabled() && !LocalInspectionMode.current
  var entered by rememberSaveable { mutableStateOf(false) }
  val skip = remember(enabled, index) { !enabled || entered || index >= MAX_STAGGER_ITEMS }
  if (skip) return this
  val alpha = remember { Animatable(0f) }
  val offset = remember { Animatable(1f) }
  LaunchedEffect(Unit) {
    entered = true
    delay(staggerDelayMillis(index).toLong())
    launch { alpha.animateTo(1f, AppMotion.effects()) }
    offset.animateTo(0f, AppMotion.spatial())
  }
  return graphicsLayer {
    this.alpha = alpha.value.coerceIn(0f, 1f)
    translationY = offset.value * 24f * density
    val s = (0.97f + 0.03f * (1f - offset.value)).coerceIn(0.94f, 1.01f)
    scaleX = s
    scaleY = s
  }
}
