package io.github.raghavsatyadev.appkit.energy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

enum class AuroraShape(internal val shaderSource: String) {
  /** Rises from the bottom edge. */
  HORIZON(AURORA_HORIZON_SHADER),
  /** A planet's edge in the bottom-right corner. */
  ARC(AURORA_ARC_SHADER),
  /** Behind something in the upper part of the area, gone before the bottom. */
  HALO(AURORA_HALO_SHADER),
}

/** Aurora behind the content. [lift] is how far it reaches, 0 to 1. [gain] and [hue] are read while drawing. */
@Composable
fun Modifier.aurora(
  hue: () -> EnergyHue,
  shape: AuroraShape,
  time: FloatState,
  lift: Float = 0.5f,
  gain: () -> Float = { 1f },
): Modifier {
  val shader = rememberEnergyShader(shape.shaderSource)
  val dark = isDarkEnergy
  return drawBehind { drawAurora(shader, hue(), shape, time.floatValue, lift, gain(), dark) }
}

private fun DrawScope.drawAurora(
  shader: EnergyShader?,
  hue: EnergyHue,
  shape: AuroraShape,
  time: Float,
  lift: Float,
  gain: Float,
  dark: Boolean,
  area: Size = size,
) {
  // Text sits on this light: keep it dim at night and pastel by day.
  val shown = gain * if (dark) 0.58f else 0.42f
  if (shown < 0.004f) return
  if (shader == null) {
    val colors =
      listOf(
        hue.core.copy(alpha = shown),
        hue.mid.copy(alpha = shown * 0.65f),
        hue.high.copy(alpha = shown * 0.35f),
        Color.Transparent,
      )
    val brush =
      when (shape) {
        AuroraShape.HORIZON ->
          Brush.verticalGradient(colors.reversed(), area.height * (1f - lift), area.height)
        AuroraShape.ARC ->
          Brush.radialGradient(colors, Offset(area.width, area.height * 1.1f), (area.width * lift).coerceAtLeast(1f))
        AuroraShape.HALO ->
          Brush.radialGradient(colors, Offset(area.width / 2f, area.height * lift), (area.height * 0.5f).coerceAtLeast(1f))
      }
    drawRect(brush, size = area)
    return
  }
  shader.set("uRes", area.width.coerceAtLeast(1f), area.height.coerceAtLeast(1f))
  shader.set("uTime", time)
  shader.set("uLift", lift)
  shader.set("uGain", shown)
  shader.set("uDark", if (dark) 1f else 0f)
  shader.set(hue)
  drawRect(shader.brush, size = area)
}

/** The light behind a whole screen. One widget at a time owns it, see [StageLight]. */
@Stable
class EnergyStage {
  internal var hue by mutableStateOf<(() -> EnergyHue)?>(null)
  internal var gain by mutableStateOf<() -> Float>({ 1f })
}

val LocalEnergyStage = staticCompositionLocalOf<EnergyStage?> { null }

/** Lights the screen behind the caller in [hue], for as long as the caller is on screen. */
@Composable
fun StageLight(hue: () -> EnergyHue, gain: () -> Float = { 1f }) {
  val stage = LocalEnergyStage.current ?: return
  val nowHue by rememberUpdatedState(hue)
  val nowGain by rememberUpdatedState(gain)
  DisposableEffect(stage) {
    val mine: () -> EnergyHue = { nowHue() }
    stage.hue = mine
    stage.gain = { nowGain() }
    onDispose { if (stage.hue === mine) stage.hue = null }
  }
}

/** How much of the screen, from the top, a [StageLight] covers. */
private const val STAGE_SHARE = 0.62f

@Composable
internal fun Modifier.stageLight(stage: EnergyStage): Modifier {
  val shader = rememberEnergyShader(AURORA_HALO_SHADER)
  val time = rememberEnergyTime(stage.hue != null)
  val dark = isDarkEnergy
  return drawBehind {
    val hue = stage.hue ?: return@drawBehind
    drawAurora(
      shader = shader,
      hue = hue(),
      shape = AuroraShape.HALO,
      time = time.floatValue,
      lift = 0.42f,
      gain = stage.gain() * 1.5f,
      dark = dark,
      area = Size(size.width, size.height * STAGE_SHARE),
    )
  }
}
