package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
  role: Role = Role.Checkbox,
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
        .minimumInteractiveComponentSize()
        .pressScale(pressed, 0.04f)
        .clip(CircleShape)
        .drawBehind {
          drawRect(scheme.surfaceContainerLow)
          energyFill(fill, pressed.value, level.value * (if (enabled) 1f else 0.4f))
        }
        .border(1.dp, scheme.outline.copy(alpha = if (selected) 0f else if (enabled) 0.78f else 0.38f), CircleShape)
        .selectable(
          selected = selected,
          interactionSource = press,
          indication = null,
          enabled = enabled,
          role = role,
          onClick = onClick,
        )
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
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
            .defaultMinSize(minHeight = 44.dp)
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
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  hue: EnergyHue = LocalAppEnergyHue.current,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  shape: Shape = RoundedCornerShape(16.dp),
  bordered: Boolean = true,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  val focusRequester = remember { FocusRequester() }
  val focusLevel by animateFloatAsState(if (focused) 1f else 0f, EnergyMotionSpecs.effects(fast = true), label = "tf")
  val activeHue = if (isError) EnergyHue.Coral else hue
  val fill = remember(activeHue) { activeHue.fill() }
  val borderWidth = if (focused || isError) 1.5.dp else 1.dp
  val resolvedMinLines = if (singleLine) 1 else minLines.coerceAtLeast(1)
  val resolvedMaxLines = maxLines.coerceAtLeast(resolvedMinLines)
  val isMultiline = !singleLine || resolvedMinLines > 1
  val accessibleLabel = label?.takeIf { it.isNotBlank() } ?: placeholder?.takeIf { it.isNotBlank() }
  val errorMessage = supportingText?.takeIf { it.isNotBlank() } ?: "Invalid input"
  val placeholderColor = scheme.onSurfaceVariant.copy(alpha = if (dark) 0.80f else 0.90f)

  val fieldContainerModifier =
    Modifier.layoutId("field")
      .clip(shape)
      .drawBehind {
        drawRect(scheme.surfaceContainerLow)
        if (focusLevel > 0.005f || isError) {
          val g = if (isError) 0.10f else focusLevel * 0.08f
          drawRect(activeHue.core.copy(alpha = g))
        }
      }
      .let { m ->
        when {
          !bordered -> m
          focused || isError -> m.border(borderWidth, Brush.linearGradient(fill), shape)
          else -> m.border(1.dp, scheme.outline.copy(alpha = 0.80f), shape)
        }
      }
      .pointerInput(enabled) {
        if (enabled) {
          detectTapGestures { focusRequester.requestFocus() }
        }
      }
      .padding(
        start = if (leadingIcon != null) 8.dp else 14.dp,
        end = if (trailingIcon != null) 6.dp else 14.dp,
      )

  Layout(
    modifier = modifier,
    content = {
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
          modifier =
            Modifier.layoutId("label")
              .padding(start = 4.dp)
              .pointerInput(enabled) {
                if (enabled) {
                  detectTapGestures { focusRequester.requestFocus() }
                }
              },
        )
      }

      Row(
        modifier = fieldContainerModifier,
        verticalAlignment = if (isMultiline) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        leadingIcon?.let {
          Box(modifier = if (isMultiline) Modifier.padding(top = 10.dp) else Modifier) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { it() }
          }
        }
        if (!prefix.isNullOrEmpty()) {
          Text(
            text = prefix,
            style = textStyle,
            color = scheme.onSurfaceVariant,
            modifier = if (isMultiline) Modifier.padding(top = 12.dp) else Modifier,
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .focusRequester(focusRequester)
              .semantics {
                if (accessibleLabel != null) contentDescription = accessibleLabel
                if (isError) error(errorMessage)
              },
          enabled = enabled,
          readOnly = readOnly,
          singleLine = singleLine,
          minLines = resolvedMinLines,
          maxLines = resolvedMaxLines,
          keyboardOptions = keyboardOptions,
          keyboardActions = keyboardActions,
          visualTransformation = visualTransformation,
          interactionSource = interaction,
          textStyle =
            textStyle.copy(
              color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.45f)
            ),
          cursorBrush = SolidColor(if (dark) activeHue.darkInk else activeHue.ink),
          decorationBox = { inner ->
            Box(
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(vertical = 12.dp),
              contentAlignment = if (isMultiline) Alignment.TopStart else Alignment.CenterStart,
            ) {
              if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
                Text(
                  text = placeholder,
                  style = textStyle,
                  color = placeholderColor,
                  maxLines = if (singleLine) 1 else resolvedMaxLines,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              inner()
            }
          },
        )
        if (!suffix.isNullOrEmpty()) {
          Text(
            text = suffix,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            modifier = if (isMultiline) Modifier.padding(top = 12.dp) else Modifier,
          )
        }
        trailingIcon?.let {
          Box(modifier = if (isMultiline) Modifier.padding(top = 6.dp) else Modifier) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { it() }
          }
        }
      }

      if (!supportingText.isNullOrBlank()) {
        Text(
          text = supportingText,
          style = MaterialTheme.typography.bodySmall,
          color =
            if (isError) if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink
            else scheme.onSurfaceVariant,
          modifier = Modifier.layoutId("supporting").padding(start = 4.dp),
        )
      }
    },
  ) { measurables, constraints ->
    val gapPx = 5.dp.roundToPx()
    val defaultMinFieldPx = 48.dp.roundToPx()
    val loose = constraints.copy(minWidth = 0, minHeight = 0)

    val labelPlaceable = measurables.firstOrNull { it.layoutId == "label" }?.measure(loose)
    val topUsed = if (labelPlaceable != null) labelPlaceable.height + gapPx else 0

    val suppMaxH =
      if (constraints.hasBoundedHeight) (constraints.maxHeight - topUsed).coerceAtLeast(0)
      else Constraints.Infinity
    val suppPlaceable =
      measurables
        .firstOrNull { it.layoutId == "supporting" }
        ?.measure(loose.copy(maxHeight = suppMaxH))
    val bottomUsed = if (suppPlaceable != null) suppPlaceable.height + gapPx else 0

    val maxFieldH =
      if (constraints.hasBoundedHeight) (constraints.maxHeight - topUsed - bottomUsed).coerceAtLeast(0)
      else Constraints.Infinity
    val minFieldH =
      (constraints.minHeight - topUsed - bottomUsed)
        .coerceAtLeast(defaultMinFieldPx)
        .coerceAtMost(maxFieldH)
    val fieldMinW = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val fieldPlaceable =
      measurables
        .first { it.layoutId == "field" }
        .measure(
          Constraints(
            minWidth = fieldMinW,
            maxWidth = constraints.maxWidth,
            minHeight = minFieldH,
            maxHeight = maxFieldH,
          )
        )

    val totalW =
      maxOf(
        constraints.minWidth,
        labelPlaceable?.width ?: 0,
        fieldPlaceable.width,
        suppPlaceable?.width ?: 0,
      )
    val totalH =
      (topUsed + fieldPlaceable.height + bottomUsed).coerceIn(
        constraints.minHeight,
        constraints.maxHeight,
      )

    layout(totalW, totalH) {
      labelPlaceable?.placeRelative(0, 0)
      fieldPlaceable.placeRelative(0, topUsed)
      suppPlaceable?.placeRelative(0, topUsed + fieldPlaceable.height + gapPx)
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
  Canvas(
    modifier.size(size).semantics {
      progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f)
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
