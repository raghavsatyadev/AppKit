package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

/**
 * Shows [indicator] only when [loading] lasts longer than [delayMillis] (400 ms by default), so a
 * fast load never flashes a spinner. Material-free: pass any indicator (a Material
 * `LoadingIndicator`, a Wear `CircularProgressIndicator`, a shimmer).
 */
@Composable
fun DelayedLoadingIndicator(
  loading: Boolean,
  modifier: Modifier = Modifier,
  delayMillis: Long = AppMotion.LOADING_DELAY_MILLIS,
  contentAlignment: Alignment = Alignment.Center,
  indicator: @Composable () -> Unit,
) {
  val visible = rememberDelayedVisibility(loading, delayMillis)
  val animate = animationsEnabled()
  Box(modifier, contentAlignment = contentAlignment) {
    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(AppMotion.effectsOrSnap(animate)),
      exit = fadeOut(AppMotion.effectsOrSnap(animate, fast = true)),
    ) {
      indicator()
    }
  }
}

/** True once [active] has stayed true for [delayMillis]; false as soon as it turns false. */
@Composable
fun rememberDelayedVisibility(
  active: Boolean,
  delayMillis: Long = AppMotion.LOADING_DELAY_MILLIS,
): Boolean {
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(active, delayMillis) {
    if (active) {
      delay(delayMillis)
      visible = true
    } else {
      visible = false
    }
  }
  return visible && active
}
