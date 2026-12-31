package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * AI-era interactive pill chip (replaces Material FilterChip, AssistChip, InputChip, ToggleButton).
 * Smoked glass with hairline when unselected; glowing diagonal energy fill when selected.
 */
@Composable
fun EnergyChip(
  onClick: () -> Unit,
  selected: Boolean = false,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  label: @Composable () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val press = remember { MutableInteractionSource() }
  val pressed = rememberPress(press)
  val level = animateFloatAsState(if (selected) 1f else 0f, EnergyMotionSpecs.effects(fast = true), label = "chip")
  val fill = remember(hue) { hue.fill() }
  val ink =
    when {
      !enabled -> scheme.onSurface.copy(alpha = 0.38f)
      selected -> OnEnergy
      else -> scheme.onSurface
    }
  CompositionLocalProvider(
    LocalContentColor provides ink,
    LocalTextStyle provides MaterialTheme.typography.labelLarge,
  ) {
    Row(
      modifier
        .pressScale(pressed, 0.04f)
        .clip(CircleShape)
        .drawBehind {
          drawRect(scheme.surfaceContainerLow)
          energyFill(fill, pressed.value, level.value * (if (enabled) 1f else 0.4f))
        }
        .border(1.dp, scheme.outlineVariant.copy(alpha = if (selected) 0f else 0.58f), CircleShape)
        .clickable(press, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .defaultMinSize(minHeight = 38.dp)
        .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      leadingIcon?.invoke()
      label()
      trailingIcon?.invoke()
    }
  }
}

/**
 * Single smoked-glass capsule with a gliding energy selection pill (replaces Material
 * SingleChoiceSegmentedButtonRow / ButtonGroup / ToggleButton rows).
 */
@Composable
fun EnergySegmentedRow(
  options: List<String>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  if (options.isEmpty()) return
  val scheme = MaterialTheme.colorScheme
  val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
  val lead = animateFloatAsState(safeIndex.toFloat(), EnergyMotionSpecs.spatial(fast = true), label = "seg-lead")
  val follow = animateFloatAsState(safeIndex.toFloat(), EnergyMotionSpecs.spatial(), label = "seg-follow")
  val fill = remember(hue) { hue.fill() }

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(CircleShape)
        .drawBehind { drawRect(scheme.surfaceContainerLow) }
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.55f), CircleShape)
        .padding(4.dp)
        .selectableGroup()
        .drawBehind {
          val step = size.width / options.size.toFloat()
          val rtl = layoutDirection == LayoutDirection.Rtl
          fun x(i: Float) = (if (rtl) options.size - 1 - i else i) * step
          val left = minOf(x(lead.value), x(follow.value))
          val right = maxOf(x(lead.value), x(follow.value)) + step
          drawRoundRect(
            brush = Brush.linearGradient(fill, Offset(left, 0f), Offset(right, size.height)),
            topLeft = Offset(left, 0f),
            size = Size((right - left).coerceAtLeast(1f), size.height),
            cornerRadius = CornerRadius(size.height / 2f),
          )
        },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    options.forEachIndexed { index, text ->
      val selected = index == safeIndex
      val fg by
        animateColorAsState(
          if (selected) OnEnergy else scheme.onSurfaceVariant,
          EnergyMotionSpecs.effects(fast = true),
          label = "seg-fg-$index",
        )
      Box(
        modifier =
          Modifier.weight(1f)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
            .defaultMinSize(minHeight = 40.dp)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = text,
          style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, letterSpacing = (-0.1).sp),
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          color = fg,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/**
 * AI-era glass input field (replaces Material OutlinedTextField / TextField).
 * Smoked glass surface with crisp hairline that ignites into a glowing hue-shifted border on focus.
 */
@Composable
fun EnergyTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String? = null,
  supportingText: String? = null,
  prefix: String? = null,
  suffix: String? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  singleLine: Boolean = true,
  maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  hue: EnergyHue = LocalAppEnergyHue.current,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  val focusLevel by animateFloatAsState(if (focused) 1f else 0f, EnergyMotionSpecs.effects(fast = true), label = "tf")
  val activeHue = if (isError) EnergyHue.Coral else hue
  val fill = remember(activeHue) { activeHue.fill() }
  val shape = RoundedCornerShape(16.dp)
  val borderWidth = if (focused || isError) 1.5.dp else 1.dp

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
        color =
          when {
            isError -> if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink
            focused -> if (dark) activeHue.darkInk else activeHue.ink
            else -> scheme.onSurfaceVariant
          },
        modifier = Modifier.padding(start = 4.dp),
      )
    }

    val fieldModifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .drawBehind {
          drawRect(scheme.surfaceContainerLow)
          if (focusLevel > 0.005f || isError) {
            val g = if (isError) 0.10f else focusLevel * 0.08f
            drawRect(activeHue.core.copy(alpha = g))
          }
        }
        .let { m ->
          if (focused || isError) {
            m.border(borderWidth, Brush.linearGradient(fill), shape)
          } else {
            m.border(1.dp, scheme.outlineVariant.copy(alpha = 0.6f), shape)
          }
        }
        .defaultMinSize(minHeight = 48.dp)
        .padding(horizontal = 14.dp, vertical = 12.dp)

    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = fieldModifier,
      enabled = enabled,
      readOnly = readOnly,
      singleLine = singleLine,
      maxLines = maxLines,
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      interactionSource = interaction,
      textStyle =
        textStyle.copy(
          color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.45f)
        ),
      cursorBrush = SolidColor(if (dark) activeHue.darkInk else activeHue.core),
      decorationBox = { inner ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          leadingIcon?.let {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { it() }
          }
          if (!prefix.isNullOrEmpty()) {
            Text(prefix, style = textStyle, color = scheme.onSurfaceVariant)
          }
          Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
              Text(
                placeholder,
                style = textStyle,
                color = scheme.onSurfaceVariant.copy(alpha = 0.50f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            inner()
          }
          if (!suffix.isNullOrEmpty()) {
            Text(suffix, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
          }
          trailingIcon?.let {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { it() }
          }
        }
      },
    )

    if (!supportingText.isNullOrBlank()) {
      Text(
        text = supportingText,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink else scheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
      )
    }
  }
}

/**
 * Crisp circular energy progress ring (replaces Material CircularProgressIndicator /
 * CircularWavyProgressIndicator). Sweeps in a hue-shifted gradient over a quiet glass track.
 */
@Composable
fun EnergyRingProgress(
  progress: () -> Float,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  strokeWidth: Dp = 4.dp,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val track = MaterialTheme.colorScheme.surfaceContainerHighest
  val colors = barColors(hue, isDarkEnergy)
  val clamped = progress().coerceIn(0f, 1f)
  Canvas(
    modifier.size(size).semantics {
      progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
    }
  ) {
    val sw = strokeWidth.toPx()
    val inset = sw / 2f
    val arcSize = Size(this.size.width - sw, this.size.height - sw)
    val topLeft = Offset(inset, inset)
    val stroke = Stroke(width = sw, cap = StrokeCap.Round)
    drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
    val p = progress().coerceIn(0f, 1f)
    if (p > 0.005f) {
      drawArc(
        brush = Brush.sweepGradient(colors + colors.first()),
        startAngle = -90f,
        sweepAngle = 360f * p,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = stroke,
      )
    }
  }
}
