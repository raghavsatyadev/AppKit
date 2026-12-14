package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.IntSize
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/**
 * Whether the bars that make way for a list show: a floating tab bar, a top bar, a list header.
 * Scrolling down through [connection] hides them, scrolling up brings them back. A small jitter of
 * the finger ([turnPx] of travel) does not flick them. Attach [connection] with
 * `Modifier.nestedScroll` on a parent of the scrolling list.
 */
@Stable
class HideOnScroll(private val turnPx: Float = DEFAULT_TURN_PX) {
  var visible by mutableStateOf(true)
    private set

  // How far the finger or wheel went in one direction since it last turned.
  private var travel = 0f

  /** Shows the bars again, for example when the list changes or the screen opens. */
  fun show() {
    travel = 0f
    visible = true
  }

  val connection: NestedScrollConnection =
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val dy = available.y
        if (dy == 0f) return Offset.Zero
        travel = if (dy < 0 == travel < 0) travel + dy else dy
        when {
          travel < -turnPx -> visible = false
          travel > turnPx -> visible = true
        }
        return Offset.Zero
      }
    }

  private companion object {
    const val DEFAULT_TURN_PX = 24f
  }
}

@Composable fun rememberHideOnScroll(): HideOnScroll = remember { HideOnScroll() }

/** The frame's [HideOnScroll], or null where nothing hides (previews). */
@Suppress("CompositionLocalAllowlist")
val LocalHideOnScroll = staticCompositionLocalOf<HideOnScroll?> { null }

/** Slides [content] away (folding towards the top) when [visible] is false. */
@Composable
fun ScrollAwayBar(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val animate = animationsEnabled()
  AnimatedVisibility(
    visible = visible,
    modifier = modifier,
    enter =
      expandVertically(AppMotion.spatialOrSnap<IntSize>(animate), expandFrom = Alignment.Top) +
        fadeIn(AppMotion.effectsOrSnap(animate)),
    exit =
      shrinkVertically(AppMotion.spatialOrSnap<IntSize>(animate), shrinkTowards = Alignment.Top) +
        fadeOut(AppMotion.effectsOrSnap(animate, fast = true)),
  ) {
    content()
  }
}
