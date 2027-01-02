@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.appkit.nav

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/**
 * The [SharedTransitionScope] for container transforms across `NavHost` destinations. Provide it
 * from the `SharedTransitionLayout` wrapping the app's `NavHost`; null in previews, where
 * [sharedContainer] is a no-op.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * The active destination's [AnimatedVisibilityScope] (`AnimatedContentScope` inside
 * `composable<Route> { ... }`), allowing deep card/grid composables to call 1..4-arg
 * [Modifier.sharedContainer] without prop-drilling.
 */
val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** Provides [scope] as [LocalNavAnimatedVisibilityScope] for descendants of a `NavHost` entry. */
@Composable
fun ProvideNavVisibility(
  scope: AnimatedVisibilityScope,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides scope, content = content)
}

/** Default duration (ms) of container-transform shared bounds morphs. */
const val CONTAINER_DURATION: Int = 400

/** Default corner radius of the card side of a container transform. */
val DefaultCardCorner: Dp = 24.dp

/**
 * Pure Compose container transform paired with `NavHost`'s `SeekableTransitionState`.
 *
 * The card and the detail screen mark their containers with the same [key]; `NavHost` scrubs the
 * real `Transition` clock during predictive-back edge swipes so `rememberSharedContentState(key)`
 * and the animated corner radius track the finger 1:1 with zero `SeekToTarget` or `0.99f` alpha
 * offscreen-layer workarounds. Pair detail destinations with [AppNavTransitions.containerEnter],
 * [AppNavTransitions.containerExit], [AppNavTransitions.containerPopEnter] (`EnterTransition.None`),
 * and [AppNavTransitions.containerPopExit].
 */
@Composable
fun Modifier.sharedContainer(
  key: Any,
  animatedVisibilityScope: AnimatedVisibilityScope? = LocalNavAnimatedVisibilityScope.current,
  fullScreen: Boolean = false,
  cardCorner: Dp = DefaultCardCorner,
  backdrop: Color = Color.Unspecified,
  durationMillis: Int = CONTAINER_DURATION,
): Modifier {
  val transition = LocalSharedTransitionScope.current ?: return this
  val visibility = animatedVisibilityScope ?: return this
  if (!animationsEnabled()) return this

  val fadeDelay = (durationMillis - 160).coerceAtLeast(0)
  val enter = if (fullScreen) fadeIn(tween(150)) else fadeIn(tween(90, delayMillis = fadeDelay))
  val exit = if (fullScreen) fadeOut(tween(90, delayMillis = fadeDelay)) else fadeOut(tween(90))
  val corner by
    visibility.transition.animateDp(
      transitionSpec = { tween(durationMillis, easing = AppMotion.Emphasized) },
      label = "containerCorner",
    ) { state ->
      if (fullScreen && state == EnterExitState.Visible) 0.dp else cardCorner
    }
  val containerShape = RoundedCornerShape(corner)
  return with(transition) {
    val sharedState = rememberSharedContentState(key = key)
    this@sharedContainer
      .sharedBounds(
        sharedContentState = sharedState,
        animatedVisibilityScope = visibility,
        enter = enter,
        exit = exit,
        boundsTransform =
          BoundsTransform { _, _ -> tween(durationMillis, easing = AppMotion.Emphasized) },
        resizeMode =
          SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
        clipInOverlayDuringTransition = OverlayClip(containerShape),
      )
      .skipToLookaheadSize()
      .then(
        if (fullScreen) {
          Modifier.graphicsLayer {
              shape = containerShape
              clip = sharedState.isMatchFound && corner > 0.dp
            }
            .then(if (backdrop.isSpecified) Modifier.background(backdrop) else Modifier)
        } else {
          Modifier
        }
      )
  }
}
