package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * AI-era toggle switch: smoked glass capsule with hairline when off; ignites with a hue-shifted
 * diagonal energy gradient and sliding luminous orb thumb when on.
 */
@Composable
fun EnergySwitch(
  checked: Boolean,
  onCheckedChange: ((Boolean) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val progress by animateFloatAsState(if (checked) 1f else 0f, EnergyMotionSpecs.spatial(fast = true), label = "sw")
  val fill = remember(hue) { hue.fill() }
  val trackOff = scheme.surfaceContainerHighest
  val hairline = scheme.outline.copy(alpha = 0.85f)
  val thumbOff = if (dark) Color(0xFFB5BECB) else Color(0xFF5A6572)
  val thumbOn = OnEnergy
  val thumbColor by animateColorAsState(if (checked) thumbOn else thumbOff, EnergyMotionSpecs.effects(fast = true), label = "sw-thumb")
  val alpha = if (enabled) 1f else 0.42f

  val baseMod =
    modifier
      .let { m -> if (onCheckedChange != null) m.minimumInteractiveComponentSize() else m }
      .size(width = 52.dp, height = 30.dp)
      .clip(CircleShape)
      .let { m ->
        if (onCheckedChange != null) {
          m.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
        } else {
          m
        }
      }

  Canvas(baseMod) {
    val r = CornerRadius(size.height / 2f)
    drawRoundRect(trackOff, cornerRadius = r, alpha = alpha)
    if (progress > 0.005f) {
      drawRoundRect(
        Brush.linearGradient(fill, Offset.Zero, Offset(size.width, size.height)),
        cornerRadius = r,
        alpha = progress * alpha,
      )
    }
    if (progress < 0.99f) {
      drawRoundRect(
        hairline,
        cornerRadius = r,
        style = Stroke(1.dp.toPx()),
        alpha = (1f - progress) * alpha,
      )
    }
    val pad = 4.dp.toPx()
    val thumbD = size.height - pad * 2f
    val minX = pad + thumbD / 2f
    val maxX = size.width - pad - thumbD / 2f
    val cx = minX + (maxX - minX) * progress
    val stretch = 1f + kotlin.math.sin(progress * kotlin.math.PI.toFloat()) * 0.16f
    val rx = (thumbD / 2f) * stretch
    val ry = thumbD / 2f
    drawRoundRect(
      color = thumbColor,
      topLeft = Offset(cx - rx, size.height / 2f - ry),
      size = Size(rx * 2f, ry * 2f),
      cornerRadius = CornerRadius(ry),
      alpha = alpha,
    )
  }
}

/** AI-era checkbox: smoked glass rounded square that fills with a glowing energy gradient when checked. */
@Composable
fun EnergyCheckbox(
  checked: Boolean,
  onCheckedChange: ((Boolean) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
) =
  EnergyTriStateCheckbox(
    state = if (checked) ToggleableState.On else ToggleableState.Off,
    onClick = onCheckedChange?.let { { it(!checked) } },
    modifier = modifier,
    enabled = enabled,
    hue = hue,
  )

/** AI-era tri-state checkbox (Off, On, Indeterminate). */
@Composable
fun EnergyTriStateCheckbox(
  state: ToggleableState,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val active = state != ToggleableState.Off
  val scheme = MaterialTheme.colorScheme
  val fill = remember(hue) { hue.fill() }
  val level by animateFloatAsState(if (active) 1f else 0f, EnergyMotionSpecs.effects(fast = true), label = "cb")
  val alpha = if (enabled) 1f else 0.42f
  val boxBg = scheme.surfaceContainerLow
  val hairline = scheme.outline.copy(alpha = 0.80f)

  val baseMod =
    modifier
      .let { m -> if (onClick != null) m.minimumInteractiveComponentSize() else m }
      .size(22.dp)
      .clip(RoundedCornerShape(7.dp))
      .let { m ->
        if (onClick != null) {
          m.triStateToggleable(state = state, enabled = enabled, role = Role.Checkbox, onClick = onClick)
        } else {
          m
        }
      }

  Canvas(baseMod) {
    val r = CornerRadius(7.dp.toPx())
    drawRoundRect(boxBg, cornerRadius = r, alpha = alpha)
    if (level > 0.005f) {
      drawRoundRect(
        Brush.linearGradient(fill, Offset.Zero, Offset(size.width, size.height)),
        cornerRadius = r,
        alpha = level * alpha,
      )
    }
    if (level < 0.99f) {
      drawRoundRect(hairline, cornerRadius = r, style = Stroke(1.25.dp.toPx()), alpha = (1f - level) * alpha)
    }
    if (level > 0.05f) {
      val sw = 2.2.dp.toPx()
      if (state == ToggleableState.Indeterminate) {
        drawLine(
          color = OnEnergy.copy(alpha = level * alpha),
          start = Offset(size.width * 0.26f, size.height * 0.5f),
          end = Offset(size.width * 0.74f, size.height * 0.5f),
          strokeWidth = sw,
          cap = StrokeCap.Round,
        )
      } else {
        val path =
          Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.52f)
            lineTo(size.width * 0.43f, size.height * 0.71f)
            lineTo(size.width * 0.77f, size.height * 0.31f)
          }
        drawPath(
          path = path,
          color = OnEnergy.copy(alpha = level * alpha),
          style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
    }
  }
}

/** AI-era radio button: glass ring that ignites with an energy gradient border and luminous core dot. */
@Composable
fun EnergyRadio(
  selected: Boolean,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val scheme = MaterialTheme.colorScheme
  val fill = remember(hue) { hue.fill() }
  val level by animateFloatAsState(if (selected) 1f else 0f, EnergyMotionSpecs.spatial(fast = true), label = "rb")
  val alpha = if (enabled) 1f else 0.42f
  val hairline = scheme.outline.copy(alpha = 0.80f)
  val boxBg = scheme.surfaceContainerLow

  val baseMod =
    modifier
      .let { m -> if (onClick != null) m.minimumInteractiveComponentSize() else m }
      .size(22.dp)
      .clip(CircleShape)
      .let { m ->
        if (onClick != null) {
          m.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
        } else {
          m
        }
      }

  Canvas(baseMod) {
    val rad = size.minDimension / 2f
    drawCircle(boxBg, radius = rad, alpha = alpha)
    if (level > 0.005f) {
      drawCircle(
        Brush.linearGradient(fill, Offset.Zero, Offset(size.width, size.height)),
        radius = rad - 1.dp.toPx(),
        style = Stroke(width = 2.dp.toPx()),
        alpha = level * alpha,
      )
      drawCircle(
        Brush.linearGradient(fill, Offset.Zero, Offset(size.width, size.height)),
        radius = rad * 0.48f * level,
        alpha = level * alpha,
      )
    }
    if (level < 0.99f) {
      drawCircle(hairline, radius = rad - 1.dp.toPx(), style = Stroke(1.25.dp.toPx()), alpha = (1f - level) * alpha)
    }
  }
}

/** Secondary smoked-glass pill action button (replaces Material FilledTonalButton / OutlinedButton). */
@Composable
fun EnergySecondaryButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  content: @Composable RowScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val ink = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.42f)
  val fill = remember(hue) { hue.fill() }
  CompositionLocalProvider(
    LocalContentColor provides ink,
    LocalTextStyle provides MaterialTheme.typography.labelLarge,
  ) {
    Row(
      modifier
        .minimumInteractiveComponentSize()
        .pressScale(pressed, 0.03f)
        .clip(CircleShape)
        .drawBehind {
          drawRect(scheme.surfaceContainerLow)
          if (pressed.value > 0.005f) energyFill(fill, pressed.value, pressed.value * 0.16f)
        }
        .border(1.dp, scheme.outlineVariant.copy(alpha = if (enabled) 0.65f else 0.3f), CircleShape)
        .clickable(press, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 44.dp)
        .padding(horizontal = 18.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content,
    )
  }
}

/** Borderless ghost text button with hue-tinted ink and soft glass press response (replaces TextButton). */
@Composable
fun EnergyGhostButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  danger: Boolean = false,
  content: @Composable RowScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val activeHue = if (danger) EnergyHue.Coral else hue
  val ink =
    when {
      !enabled -> scheme.onSurface.copy(alpha = 0.38f)
      dark -> activeHue.darkInk
      else -> activeHue.ink
    }
  CompositionLocalProvider(
    LocalContentColor provides ink,
    LocalTextStyle provides MaterialTheme.typography.labelLarge,
  ) {
    Row(
      modifier
        .minimumInteractiveComponentSize()
        .pressScale(pressed, 0.03f)
        .clip(CircleShape)
        .drawBehind {
          if (pressed.value > 0.005f) {
            drawRect(activeHue.core.copy(alpha = pressed.value * (if (dark) 0.14f else 0.10f)))
          }
        }
        .clickable(press, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 40.dp)
        .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content,
    )
  }
}

/** Circular smoked-glass or glowing energy orb icon button (replaces M3 IconButton / FilledIconButton). */
@Composable
fun EnergyIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  filled: Boolean = false,
  hue: EnergyHue = LocalAppEnergyHue.current,
  size: Dp = 44.dp,
  content: @Composable () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val fill = remember(hue) { hue.fill() }
  val ink =
    when {
      !enabled -> scheme.onSurface.copy(alpha = 0.38f)
      filled -> OnEnergy
      else -> scheme.onSurface
    }
  CompositionLocalProvider(LocalContentColor provides ink) {
    Box(
      modifier
        .minimumInteractiveComponentSize()
        .size(size)
        .pressScale(pressed, 0.06f)
        .clip(CircleShape)
        .drawBehind {
          drawRect(scheme.surfaceContainerLow)
          if (filled && enabled) energyFill(fill, pressed.value, 1f)
          else if (pressed.value > 0.005f) energyFill(fill, pressed.value, pressed.value * 0.22f)
        }
        .border(
          1.dp,
          scheme.outlineVariant.copy(alpha = if (filled && enabled) 0f else 0.55f),
          CircleShape,
        )
        .clickable(press, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

/** Ultra-fine luminous hairline divider (replaces Material HorizontalDivider). */
@Composable
fun EnergyDivider(modifier: Modifier = Modifier, hue: EnergyHue? = null) {
  val base = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
  val accent = hue?.high?.copy(alpha = 0.45f) ?: base
  Box(
    modifier
      .fillMaxWidth()
      .height(1.dp)
      .background(
        Brush.horizontalGradient(listOf(Color.Transparent, accent, base, Color.Transparent))
      )
  )
}
