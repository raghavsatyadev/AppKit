@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.appkit.nav3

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
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.raghavsatyadev.appkit.motion.AppMotion

/**
 * The SharedTransitionScope for container transforms across NavDisplay entries. Provide it from
 * the `SharedTransitionLayout` that wraps the app's NavDisplay; it is null in previews, where
 * [sharedContainer] does nothing.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

private const val GROWS = "appkit.containerTransform"

/** Entry metadata: a screen that grows out of the card that opened it. */
val growsFromCard: Map<String, Any> = mapOf(GROWS to true)

/** True when the top screen of this scene grows out of a card. */
fun Scene<*>.grows(): Boolean = entries.lastOrNull()?.metadata?.get(GROWS) == true

/**
 * Length of the container morph in [sharedContainer]; [NavTransitions.hold] keeps the screens still
 * for exactly this long so the hold matches the morph.
 */
const val CONTAINER_DURATION: Int = 400

/** Default corner of the small side (cards) of a container transform. */
val DefaultCardCorner: Dp = 24.dp

/**
 * A container transform: the card and the screen it opens mark their containers with the same
 * [key], and the screen grows out of the card. Back plays the same motion in reverse for the back
 * arrow, the Back key and the edge swipe alike (NavDisplay seeks it under the finger), because the
 * screens hold still meanwhile (see [NavTransitions.hold]) and only the shared bounds move.
 *
 * Each side keeps its own final layout, clipped by the moving bounds, so text never reflows
 * mid-flight. The [fullScreen] side rounds its corners from the card's to square as it opens.
 * [cardCorner] is the small side's real corner radius, passed on both sides so the morph starts and
 * ends on the true shape. [backdrop] paints the full-screen side while it is clipped (pass the
 * screen's background colour, e.g. `MaterialTheme.colorScheme.background`) so the list behind never
 * shows through. Does nothing outside the nav host (previews).
 */
@Composable
fun Modifier.sharedContainer(
  key: Any,
  fullScreen: Boolean = false,
  cardCorner: Dp = DefaultCardCorner,
  backdrop: Color = Color.Unspecified,
): Modifier =
  if (LocalSharedTransitionScope.current == null) this
  else sharedContainer(key, LocalNavAnimatedContentScope.current, fullScreen, cardCorner, backdrop)

/** [sharedContainer] for content that swaps inside one screen, driven by [visibility]. */
@Composable
fun Modifier.sharedContainer(
  key: Any,
  visibility: AnimatedVisibilityScope,
  fullScreen: Boolean = false,
  cardCorner: Dp = DefaultCardCorner,
  backdrop: Color = Color.Unspecified,
): Modifier {
  val transition = LocalSharedTransitionScope.current ?: return this
  // The screen stays opaque while it shrinks and fades only at the end, where the card fades
  // back in; on open the card fades out fast and the screen fades in.
  val enter = if (fullScreen) fadeIn(tween(150)) else fadeIn(tween(90, delayMillis = 240))
  val exit = if (fullScreen) fadeOut(tween(90, delayMillis = 240)) else fadeOut(tween(90))
  val corner by
    visibility.transition.animateDp(
      transitionSpec = { tween(CONTAINER_DURATION, easing = AppMotion.Emphasized) },
      label = "container corner",
    ) {
      if (fullScreen && it == EnterExitState.Visible) 0.dp else cardCorner
    }
  val containerShape = RoundedCornerShape(corner)
  return with(transition) {
    val sharedState = rememberSeekableSharedContentState(key = key)
    this@sharedContainer.sharedBounds(
        sharedContentState = sharedState,
        animatedVisibilityScope = visibility,
        enter = enter,
        exit = exit,
        boundsTransform =
          BoundsTransform { _, _ -> tween(CONTAINER_DURATION, easing = AppMotion.Emphasized) },
        resizeMode =
          SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
        clipInOverlayDuringTransition = OverlayClip(containerShape),
      )
      .skipToLookaheadSize()
      // A screen shrinking into its card is an opaque, crisply rounded surface the whole way. It
      // clips only while a matching card exists: a full screen with no shared partner stays square.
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
