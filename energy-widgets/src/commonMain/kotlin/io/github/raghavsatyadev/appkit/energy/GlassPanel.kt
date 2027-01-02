package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The quiet surface everything stands on: smoked glass at night, frost by day, with a hairline
 * edge. Give it a [hue] only when it holds the thing the screen is about: light then pools along
 * its lower edge, as strong as [glow]. A tappable panel gives a little and its edge lights up under
 * the finger.
 */
@Composable
fun GlassPanel(
  modifier: Modifier = Modifier,
  shape: CornerBasedShape = MaterialTheme.shapes.extraLarge,
  color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
  contentColor: Color = Color.Unspecified,
  onClick: (() -> Unit)? = null,
  onClickLabel: String? = null,
  hue: EnergyHue? = null,
  glow: () -> Float = { 1f },
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  val ink =
    contentColor.takeOrElse { contentColorFor(color).takeOrElse { MaterialTheme.colorScheme.onSurface } }
  val press = interactionSource ?: remember { MutableInteractionSource() }
  val pressed = if (onClick != null) rememberPress(press) else null
  var m = modifier
  // A caller that passes its own source animates the press itself.
  if (pressed != null && interactionSource == null) m = m.pressScale(pressed, 0.02f)
  m = m.clip(shape).drawBehind { drawRect(color) }
  val appHue = LocalAppEnergyHue.current
  if (hue != null || pressed != null) {
    m =
      m.rimGlow(hue ?: appHue, shape) {
        (if (hue != null) glow() else 0f) + (pressed?.value ?: 0f) * 0.7f
      }
  }
  val borderBrush =
    if (hue != null && isDarkEnergy) {
      Brush.verticalGradient(
        listOf(
          Color.White.copy(alpha = 0.14f),
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f),
          hue.high.copy(alpha = 0.48f),
        )
      )
    } else if (hue != null) {
      Brush.verticalGradient(
        listOf(
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
          hue.core.copy(alpha = 0.35f),
        )
      )
    } else {
      Brush.verticalGradient(
        listOf(
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f),
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f),
        )
      )
    }
  m = m.border(1.dp, borderBrush, shape)
  if (onClick != null) {
    m = m.clickable(press, indication = null, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
  }
  CompositionLocalProvider(LocalContentColor provides ink) {
    Box(m, propagateMinConstraints = true) { content() }
  }
}

/** Light along the inside of the lower edge. Costs nothing while [gain] is 0. */
@Composable
private fun Modifier.rimGlow(hue: EnergyHue, shape: CornerBasedShape, gain: () -> Float): Modifier {
  val shader = rememberEnergyShader(RIM_GLOW_SHADER)
  val dark = isDarkEnergy
  val now = rememberGlidingHue(hue)
  return drawBehind {
    val g = gain()
    if (g < 0.01f) return@drawBehind
    val h = now()
    if (shader == null) {
      drawRect(
        Brush.verticalGradient(
          0.35f to Color.Transparent,
          0.85f to h.mid.copy(alpha = (0.24f * g).coerceIn(0f, 1f)),
          1f to h.core.copy(alpha = ((if (dark) 0.42f else 0.28f) * g).coerceIn(0f, 1f)),
        )
      )
      return@drawBehind
    }
    val rtl = layoutDirection == LayoutDirection.Rtl
    val ts = shape.topStart.toPx(size, this)
    val te = shape.topEnd.toPx(size, this)
    val be = shape.bottomEnd.toPx(size, this)
    val bs = shape.bottomStart.toPx(size, this)
    shader.set("uRes", size.width, size.height)
    if (rtl) shader.set("uCorners", te, ts, bs, be) else shader.set("uCorners", ts, te, be, bs)
    shader.set("uDp", density)
    shader.set("uTime", 0f)
    shader.set("uGain", g)
    shader.set("uDark", if (dark) 1f else 0f)
    shader.set(h)
    drawRect(shader.brush)
  }
}

/**
 * A control. Off it is glass; [on] it fills with energy. The fill flows from [hue]'s core to its
 * neighbour, and slides along a little under the finger.
 */
@Composable
fun EnergyKey(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  on: Boolean = false,
  hue: EnergyHue = LocalAppEnergyHue.current,
  shape: CornerBasedShape = CircleShape,
  role: Role = Role.Button,
  enabled: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val level = animateFloatAsState(if (on) 1f else 0f, EnergyMotionSpecs.effects(), label = "key-level")
  val fill = remember(hue) { hue.fill() }
  val glass = scheme.surfaceContainerLow
  val ink =
    when {
      !enabled -> scheme.onSurface.copy(alpha = 0.38f)
      on -> OnEnergy
      else -> scheme.onSurface
    }
  CompositionLocalProvider(LocalContentColor provides ink) {
    Row(
      modifier
        .minimumInteractiveComponentSize()
        .pressScale(pressed, 0.04f)
        .clip(shape)
        .drawBehind {
          drawRect(glass)
          energyFill(fill, pressed.value, level.value * (if (enabled) 1f else 0.4f))
        }
        .border(1.dp, scheme.outlineVariant.copy(alpha = if (on) 0f else if (enabled) 0.55f else 0.28f), shape)
        .clickable(press, indication = null, enabled = enabled, role = role, onClick = onClick),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content,
    )
  }
}

/** Fills the area with an energy gradient on the diagonal. [shift] 0 to 1 slides it along. */
fun DrawScope.energyFill(colors: List<Color>, shift: Float = 0f, alpha: Float = 1f) {
  if (alpha < 0.005f) return
  val move = size.width * 0.35f * shift
  drawRect(
    Brush.linearGradient(
      colors,
      Offset(-size.width * 0.05f - move, 0f),
      Offset(size.width * 1.05f - move, size.height),
    ),
    alpha = alpha,
  )
}

/** An energy fill for Material's own buttons: pair it with a transparent container colour. */
@Composable
fun Modifier.energyFill(shape: Shape = CircleShape, hue: EnergyHue = LocalAppEnergyHue.current): Modifier {
  val colors = remember(hue) { hue.fill() }
  return clip(shape).drawBehind { energyFill(colors) }
}

@Composable
fun rememberPress(source: MutableInteractionSource): State<Float> {
  val pressed by source.collectIsPressedAsState()
  return animateFloatAsState(if (pressed) 1f else 0f, EnergyMotionSpecs.spatial(fast = true), label = "press")
}

fun Modifier.pressScale(pressed: State<Float>, by: Float): Modifier = graphicsLayer {
  scaleX = 1f - by * pressed.value
  scaleY = 1f - by * pressed.value
}
