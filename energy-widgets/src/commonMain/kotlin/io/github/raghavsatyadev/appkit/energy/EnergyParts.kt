package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** Material's filled button with an energy fill. Turned off, it is plain glass. */
@Composable
fun EnergyButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  content: @Composable RowScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val level = animateFloatAsState(if (enabled) 1f else 0f, EnergyMotionSpecs.effects(), label = "button-level")
  val fill = remember(hue) { hue.fill() }
  val ink = if (enabled) OnEnergy else scheme.onSurface.copy(alpha = 0.45f)
  CompositionLocalProvider(
    LocalContentColor provides ink,
    LocalTextStyle provides MaterialTheme.typography.labelLarge,
  ) {
    Row(
      modifier
        .minimumInteractiveComponentSize()
        .pressScale(pressed, 0.04f)
        .clip(CircleShape)
        .drawBehind {
          drawRect(scheme.surfaceContainerHigh)
          energyFill(fill, pressed.value, level.value)
        }
        .clickable(press, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp)
        .padding(horizontal = 22.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content,
    )
  }
}

/** An icon drawn in its hue with a soft pool of light behind it. On a filled key it takes the key's ink. */
@Composable
fun EnergyIcon(
  painter: Painter,
  hue: EnergyHue,
  onKey: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 24.dp,
) {
  val dark = isDarkEnergy
  val level = animateFloatAsState(if (onKey) 0f else 1f, EnergyMotionSpecs.effects(), label = "icon-level")
  val colors = if (dark) listOf(hue.core, hue.high) else listOf(hue.core, hue.ink)
  val ink = OnEnergy
  Box(
    modifier
      .drawBehind {
        val reach = this.size.width * 1.15f
        drawCircle(
          Brush.radialGradient(
            listOf(hue.core.copy(alpha = if (dark) 0.42f else 0.26f), Color.Transparent),
            center,
            reach,
          ),
          reach,
          alpha = level.value,
        )
      }
      .size(size)
      .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
      .drawWithContent {
        drawContent()
        drawRect(ink, blendMode = BlendMode.SrcIn)
        drawRect(Brush.linearGradient(colors), alpha = level.value, blendMode = BlendMode.SrcAtop)
      }
  ) {
    Icon(painter, null, Modifier.size(size))
  }
}

/** A loader: one soft body of energy that keeps changing shape. Runs only while it is shown. */
@Composable
fun EnergyBlob(modifier: Modifier = Modifier, size: Dp = 56.dp, hue: EnergyHue = LocalAppEnergyHue.current) {
  val shader = rememberEnergyShader(BLOB_SHADER)
  val time = rememberContinuousEnergyTime(active = true, periodSeconds = 0f, maxFps = 60, initial = 0f)
  Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
    if (shader == null) {
      drawCircle(
        Brush.linearGradient(listOf(hue.high, hue.mid, hue.core)),
        this.size.minDimension * (0.36f + 0.04f * sin(time.floatValue * 2.4f)),
      )
      return@Canvas
    }
    shader.set("uRes", this.size.width, this.size.height)
    shader.set("uTime", time.floatValue)
    shader.set(hue)
    drawRect(shader.brush)
  }
}

/** Signature four-point AI-era spark icon, optionally spinning slowly or tinted with a single colour. */
@Composable
fun FourPointSparkIcon(
  modifier: Modifier = Modifier,
  size: Dp = 20.dp,
  spectral: Boolean = true,
  tint: Color = EnergyHue.Cobalt.core,
  spinDegPerSec: Float = 0f,
) {
  val time =
    rememberContinuousEnergyTime(
      active = spinDegPerSec != 0f,
      periodSeconds = if (spinDegPerSec != 0f) 360f / kotlin.math.abs(spinDegPerSec) else 0f,
      maxFps = 60,
      initial = 0f,
    )
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val r = minOf(w, h) * 0.48f
    val pinch = r * 0.20f
    val path =
      Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx + pinch, cy - pinch, cx + r, cy)
        quadraticTo(cx + pinch, cy + pinch, cx, cy + r)
        quadraticTo(cx - pinch, cy + pinch, cx - r, cy)
        quadraticTo(cx - pinch, cy - pinch, cx, cy - r)
        close()
      }
    val angle = if (spinDegPerSec != 0f) time.floatValue * spinDegPerSec else 0f
    rotate(angle) {
      if (spectral) {
        drawPath(
          path = path,
          brush =
            Brush.linearGradient(
              listOf(
                EnergyHue.Cobalt.core,
                EnergyHue.Coral.high,
                EnergyHue.Gold.core,
                EnergyHue.Emerald.core,
              )
            ),
        )
      } else {
        drawPath(path = path, color = tint)
      }
    }
  }
}
