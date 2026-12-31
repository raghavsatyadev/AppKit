package io.github.raghavsatyadev.appkit.energy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.sin

/**
 * Interactive halftone 4-point star wave matrix (from Borealis Lab). Scales cells by dp, reacts to
 * taps with an expanding ripple, and pauses cleanly when [active] is false or reduced motion is on.
 */
@Composable
fun HalftoneSparkleSurface(
  modifier: Modifier = Modifier,
  active: Boolean = true,
  shape: CornerBasedShape = MaterialTheme.shapes.extraLarge,
  content: @Composable BoxScope.() -> Unit = {},
) {
  val shader = rememberEnergyShader(HALFTONE_SPARKLE_SHADER)
  val dark = isDarkEnergy
  val motion = animationsEnabled()
  val time = rememberContinuousEnergyTime(active = active, periodSeconds = 0f, maxFps = 60, initial = 0f)
  var touch by remember { mutableStateOf(Offset.Zero) }
  val touchEnergy = remember { mutableFloatStateOf(0f) }
  var tapNonce by remember { mutableIntStateOf(0) }

  LaunchedEffect(tapNonce, motion) {
    if (tapNonce == 0 || !motion) return@LaunchedEffect
    touchEnergy.floatValue = 1f
    var last = withFrameNanos { it }
    while (touchEnergy.floatValue > 0.005f) {
      val now = withFrameNanos { it }
      val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
      last = now
      touchEnergy.floatValue = (touchEnergy.floatValue - dt * 1.15f).coerceAtLeast(0f)
    }
    touchEnergy.floatValue = 0f
  }

  Box(
    modifier =
      modifier
        .clip(shape)
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            touch = offset
            tapNonce++
          }
        }
  ) {
    Canvas(Modifier.fillMaxSize()) {
      if (shader == null) {
        drawRect(
          Brush.linearGradient(
            if (dark) {
              listOf(
                Color(0xFF0A0D18),
                EnergyHue.Cobalt.core.copy(alpha = 0.25f),
                EnergyHue.Violet.core.copy(alpha = 0.22f),
                Color(0xFF0A0D18),
              )
            } else {
              listOf(
                Color(0xFFF6F8FF),
                EnergyHue.Cobalt.high.copy(alpha = 0.25f),
                EnergyHue.Coral.high.copy(alpha = 0.20f),
                Color(0xFFF6F8FF),
              )
            }
          )
        )
        val cell = 12.dp.toPx()
        val cols = (size.width / cell).toInt()
        val rows = (size.height / cell).toInt()
        val t = time.floatValue
        for (r in 0..rows) {
          val offsetX = if (r % 2 == 1) cell * 0.5f else 0f
          for (c in 0..cols) {
            val x = c * cell + offsetX
            val y = r * cell
            val w = 0.5f + 0.5f * sin(x * 0.02f - y * 0.015f + t * 1.5f)
            drawCircle(
              color = EnergyHue.Cobalt.high.copy(alpha = (0.15f + 0.45f * w).coerceIn(0f, 1f)),
              radius = cell * (0.10f + 0.14f * w),
              center = Offset(x, y),
            )
          }
        }
        return@Canvas
      }
      shader.set("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
      shader.set("uDp", density)
      shader.set("uTime", time.floatValue)
      shader.set("uTouch", touch.x, touch.y)
      shader.set("uTouchEnergy", touchEnergy.floatValue)
      shader.set("uDark", if (dark) 1f else 0f)
      drawRect(shader.brush)
    }
    content()
  }
}

/**
 * Floating elevated container surrounded by a soft 4-colour chromatic prism aura (from Borealis Lab).
 * Leave unclipped so the outer [haloPadding] bloom feathers smoothly around the panel.
 */
@Composable
fun PrismHaloPanel(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  haloPadding: Dp = 16.dp,
  intensity: Float = 1f,
  continuous: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  val shader = rememberEnergyShader(PRISM_HALO_SHADER)
  val dark = isDarkEnergy
  val time =
    if (continuous) {
      rememberContinuousEnergyTime(active = true, periodSeconds = 0f, maxFps = 60)
    } else {
      rememberEnergyTime(intensity)
    }
  val fallbackBg = MaterialTheme.colorScheme.surfaceContainerLow

  Box(
    modifier =
      modifier.drawBehind {
        val cornerPx = cornerRadius.toPx()
        if (shader == null) {
          drawRoundRect(fallbackBg, cornerRadius = CornerRadius(cornerPx))
          drawRoundRect(
            Brush.linearGradient(
              listOf(
                EnergyHue.Cobalt.core,
                EnergyHue.Coral.high,
                EnergyHue.Gold.core,
                EnergyHue.Emerald.core,
              )
            ),
            cornerRadius = CornerRadius(cornerPx),
            style = Stroke(1.8.dp.toPx()),
            alpha = intensity.coerceIn(0f, 1f),
          )
          return@drawBehind
        }
        val pad = haloPadding.toPx()
        val area = Size(size.width + pad * 2f, size.height + pad * 2f)
        shader.set("uRes", area.width, area.height)
        shader.set("uPad", pad)
        shader.set("uDp", density)
        shader.set("uCorner", cornerPx)
        shader.set("uTime", time.floatValue)
        shader.set("uIntensity", intensity)
        shader.set("uDark", if (dark) 1f else 0f)
        translate(-pad, -pad) { drawRect(shader.brush, size = area) }
      },
    content = content,
  )
}
