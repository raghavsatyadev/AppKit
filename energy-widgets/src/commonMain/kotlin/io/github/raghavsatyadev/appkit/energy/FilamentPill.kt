package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/** One full lap of the four colours around the filament pill, in seconds. */
private const val FILAMENT_LAP_SECONDS = 10f

/**
 * The "ask anything" / search pill: a four-colour filament that unspools from the left the first
 * time it appears and dissolves towards the right. Leave the pill unclipped so the 18 dp bloom can
 * feather outside its border. Set [continuous] to false to pause after ~2.2 s when idle. Pass a
 * specific [cornerRadius] (e.g. `22.dp`) for multi-line inputs; leaving it unspecified caps the
 * radius at `min(height / 2, 28.dp)` so tall containers stay crisp rounded rectangles instead of
 * over-rounded ovals.
 */
@Composable
fun Modifier.filamentPill(
  continuous: Boolean = true,
  cornerRadius: Dp = Dp.Unspecified,
): Modifier {
  val shader = rememberEnergyShader(FILAMENT_SHADER)
  val motion = animationsEnabled()
  var opened by rememberSaveable { mutableStateOf(false) }
  val open = remember { Animatable(if (opened || !motion) 1f else 0f) }
  LaunchedEffect(Unit) {
    opened = true
    if (open.value < 1f) {
      open.animateTo(1f, tween(1_100, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)))
    }
  }
  val time =
    if (continuous) {
      rememberContinuousEnergyTime(active = true, periodSeconds = FILAMENT_LAP_SECONDS, maxFps = 60)
    } else {
      rememberEnergyTime()
    }
  val dark = isDarkEnergy
  val scheme = MaterialTheme.colorScheme
  val fill = scheme.surfaceContainerLowest
  val hairline = scheme.outlineVariant.copy(alpha = if (dark) 0.42f else 0.55f)
  return drawBehind {
    val maxR = minOf(size.width, size.height) / 2f
    val rPx =
      if (cornerRadius.isSpecified) cornerRadius.toPx().coerceAtMost(maxR)
      else minOf(maxR, 28.dp.toPx())
    val cr = CornerRadius(rPx)
    drawRoundRect(fill, cornerRadius = cr)
    drawRoundRect(hairline, cornerRadius = cr, style = Stroke(1.dp.toPx()))
    if (shader == null) {
      val colors =
        listOf(EnergyHue.Cobalt.core, EnergyHue.Coral.high, EnergyHue.Gold.core, Color.Transparent)
      drawRoundRect(
        Brush.horizontalGradient(colors),
        cornerRadius = cr,
        style = Stroke(2.dp.toPx()),
      )
      return@drawBehind
    }
    val pad = 18.dp.toPx()
    val area = Size(size.width + pad * 2f, size.height + pad * 2f)
    shader.set("uRes", area.width, area.height)
    shader.set("uPad", pad)
    shader.set("uDp", density)
    shader.set("uRadius", rPx)
    shader.set("uTime", time.floatValue)
    shader.set("uOpen", open.value)
    shader.set("uDark", if (dark) 1f else 0f)
    translate(-pad, -pad) { drawRect(shader.brush, size = area) }
  }
}
