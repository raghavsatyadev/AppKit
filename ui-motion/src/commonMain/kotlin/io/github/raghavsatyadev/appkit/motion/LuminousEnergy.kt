package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * This colour with its hue turned by [hueDeltaDegrees] and its value lifted by [lightnessLift], so a
 * bright highlight shifts 10 to 20 degrees into a neighbouring hue instead of turning into a flat,
 * chalky tint. Pure HSV maths: no platform colour space needed.
 */
fun Color.hueShiftedLuminance(hueDeltaDegrees: Float = 16f, lightnessLift: Float = 0.10f): Color {
  val maxC = max(red, max(green, blue))
  val minC = min(red, min(green, blue))
  val delta = maxC - minC
  var h =
    when {
      delta == 0f -> 0f
      maxC == red -> 60f * (((green - blue) / delta) % 6f)
      maxC == green -> 60f * (((blue - red) / delta) + 2f)
      else -> 60f * (((red - green) / delta) + 4f)
    }
  if (h < 0f) h += 360f
  val s = if (maxC == 0f) 0f else delta / maxC
  val nh = ((h + hueDeltaDegrees) % 360f + 360f) % 360f
  val ns = (s * 0.90f).coerceIn(0f, 1f)
  val nv = (maxC + lightnessLift).coerceIn(0f, 1f)
  val c = nv * ns
  val x = c * (1f - abs((nh / 60f) % 2f - 1f))
  val m = nv - c
  val (r, g, b) =
    when {
      nh < 60f -> Triple(c, x, 0f)
      nh < 120f -> Triple(x, c, 0f)
      nh < 180f -> Triple(0f, c, x)
      nh < 240f -> Triple(0f, x, c)
      nh < 300f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
  return Color(
    red = (r + m).coerceIn(0f, 1f),
    green = (g + m).coerceIn(0f, 1f),
    blue = (b + m).coerceIn(0f, 1f),
    alpha = alpha,
  )
}

/**
 * A calm luminous border for a card doing live work (syncing, scanning, an agent running): a
 * gradient of [seed] and its two hue-shifted neighbours slowly orbits the [shape], over a faint
 * matching wash. [darkTheme] picks the wash and stroke strength. Allocates no animation when
 * [active] is false, and draws a still tinted border when animations are off.
 */
fun Modifier.luminousEnergyBorder(
  active: Boolean,
  shape: Shape,
  seed: Color,
  darkTheme: Boolean = seed.luminance() > 0.5f,
  strokeWidth: Dp = 1.5.dp,
): Modifier = composed {
  if (!active) return@composed this
  val warm = remember(seed) { seed.hueShiftedLuminance(15f, 0.12f) }
  val cool = remember(seed) { seed.hueShiftedLuminance(-15f, 0.06f) }
  val phase: State<Float>? =
    if (animationsEnabled()) {
      rememberInfiniteTransition(label = "luminousEnergy")
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing), RepeatMode.Restart),
          label = "luminousPhase",
        )
    } else {
      null
    }
  val washAlpha = if (darkTheme) 0.08f else 0.06f
  val borderAlpha = if (darkTheme) 0.72f else 0.55f
  drawWithContent {
    val outline = shape.createOutline(size, layoutDirection, this)
    val angle = (phase?.value ?: 0.15f) * 2.0 * PI
    val dx = (cos(angle) * size.width * 0.45).toFloat()
    val dy = (sin(angle) * size.height * 0.45).toFloat()
    val center = Offset(size.width / 2f, size.height / 2f)
    val start = Offset(center.x - dx, center.y - dy)
    val end = Offset(center.x + dx, center.y + dy)
    drawOutline(
      outline = outline,
      brush =
        Brush.linearGradient(
          colors =
            listOf(
              warm.copy(alpha = washAlpha),
              seed.copy(alpha = washAlpha * 0.55f),
              cool.copy(alpha = washAlpha * 0.9f),
            ),
          start = start,
          end = end,
        ),
    )
    drawContent()
    drawOutline(
      outline = outline,
      brush =
        Brush.linearGradient(
          colors =
            listOf(
              seed.copy(alpha = borderAlpha * 0.35f),
              warm.copy(alpha = borderAlpha),
              cool.copy(alpha = borderAlpha * 0.85f),
              seed.copy(alpha = borderAlpha * 0.35f),
            ),
          start = start,
          end = end,
        ),
      style = Stroke(width = strokeWidth.toPx()),
    )
  }
}

/**
 * An active or idle status dot. Active: a crisp [activeColor] core with a calm breathing halo (a
 * still halo when animations are off). Idle: a quiet [idleColor] dot.
 */
@Composable
fun LuminousStatusDot(
  active: Boolean,
  activeColor: Color,
  idleColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 16.dp,
) {
  val animate = active && animationsEnabled()
  Box(modifier.size(size), contentAlignment = Alignment.Center) {
    if (active) {
      val halo: State<Float>? =
        if (animate) {
          rememberInfiniteTransition(label = "statusDotHalo")
            .animateFloat(
              initialValue = 0f,
              targetValue = 1f,
              animationSpec =
                infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
              label = "haloPulse",
            )
        } else {
          null
        }
      Box(
        Modifier.size(size * 0.625f)
          .graphicsLayer {
            val p = halo?.value ?: 0.35f
            val s = 1f + p * 0.85f
            scaleX = s
            scaleY = s
            alpha = if (halo != null) (1f - p) * 0.45f else 0.25f
          }
          .clip(CircleShape)
          .background(activeColor)
      )
    }
    Box(
      Modifier.size(size * 0.5625f)
        .clip(CircleShape)
        .background(if (active) activeColor else idleColor)
    )
  }
}
