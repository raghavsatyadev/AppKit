@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ThemeRevealTrigger
import io.github.raghavsatyadev.appkit.theme.rememberThemeRevealTrigger

private val TrackWidth = 60.dp
private val TrackHeight = 34.dp
private val ThumbSize = 26.dp
private val ThumbPressedSize = 30.dp
private val TrackPadding = 4.dp

/**
 * A Dark/Light pill switch. The track carries a daylight (sky to amber) or twilight (indigo to
 * violet) gradient; the thumb slides on the expressive spatial spring, grows while pressed, and
 * holds a Sun or Moon that turns as it swaps. Changing it ticks a haptic and plays the circular
 * theme reveal from the thumb.
 *
 * Pass a null [onModeChange] when a parent row handles the toggle (see [ExpressiveThemeSwitchRow]);
 * share the same [trigger] so the reveal still starts at the thumb.
 */
@Composable
fun ExpressiveThemeSwitch(
  mode: AppThemeMode,
  onModeChange: ((AppThemeMode) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  trigger: ThemeRevealTrigger = rememberThemeRevealTrigger(),
  interactionSource: MutableInteractionSource? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val haptics = LocalHapticFeedback.current
  val motion = MaterialTheme.motionScheme
  val scheme = MaterialTheme.colorScheme
  val dark = mode.isDark
  val thumbSize by animateDpAsState(if (pressed) ThumbPressedSize else ThumbSize, motion.fastSpatialSpec())
  val travel = TrackWidth - TrackPadding * 2 - ThumbSize
  val thumbOffset by animateDpAsState(if (dark) travel else 0.dp, motion.defaultSpatialSpec())
  val trackStart by animateColorAsState(if (dark) Color(0xFF262A6B) else Color(0xFF8CC8FF), motion.defaultEffectsSpec())
  val trackEnd by animateColorAsState(if (dark) Color(0xFF5B3F9E) else DaylightAmber, motion.defaultEffectsSpec())
  val thumbColor by animateColorAsState(if (dark) Color(0xFFE8E7F5) else Color(0xFFFFFDF6), motion.defaultEffectsSpec())
  val glyphTint = if (dark) Color(0xFF3A3E9A) else Color(0xFF9A5B00)
  val edge = scheme.outline.atLeast(UiContrast, listOf(scheme.surface))
  val toggle =
    if (onModeChange != null) {
      Modifier.minimumInteractiveComponentSize().toggleable(
        value = dark,
        enabled = enabled,
        role = Role.Switch,
        interactionSource = source,
        indication = null,
        onValueChange = {
          haptics.performHapticFeedback(if (dark) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
          val target = mode.toggled()
          trigger.run(target) { onModeChange(target) }
        },
      )
    } else Modifier
  Box(
    modifier =
      modifier
        .then(toggle)
        .width(TrackWidth)
        .height(TrackHeight)
        .clip(CircleShape)
        .background(Brush.horizontalGradient(listOf(trackStart, trackEnd)), CircleShape)
        .border(1.dp, edge.copy(alpha = if (enabled) 0.55f else 0.2f), CircleShape)
        .padding(TrackPadding),
    contentAlignment = Alignment.CenterStart,
  ) {
    Box(
      modifier =
        Modifier.offset(x = thumbOffset - (thumbSize - ThumbSize) / 2)
          .then(trigger.modifier)
          .requiredSize(thumbSize)
          .shadow(2.dp, CircleShape)
          .background(thumbColor, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      ThemeGlyph(
        mode = mode,
        label = null,
        motion = motion,
        modifier = Modifier.size(16.dp),
        tint = if (enabled) glyphTint else glyphTint.copy(alpha = 0.38f),
      )
    }
  }
}

/**
 * The Settings page's theme control: a self-contained tonal card with the [title] and a full-width
 * Light / Dark segmented pill so it never stacks a mismatched switch width against standard M3
 * `Switch` rows. Tapping a segment ticks a haptic and plays the circular theme reveal from the
 * tapped segment.
 */
@Composable
fun ExpressiveThemeSwitchRow(
  mode: AppThemeMode,
  onModeChange: (AppThemeMode) -> Unit,
  modifier: Modifier = Modifier,
  title: String = "Theme",
  lightLabel: String = "Light",
  darkLabel: String = "Dark",
  enabled: Boolean = true,
  leading: (@Composable () -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val motion = MaterialTheme.motionScheme
  val haptics = LocalHapticFeedback.current
  val lightTrigger = rememberThemeRevealTrigger()
  val darkTrigger = rememberThemeRevealTrigger()

  Surface(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    shape = RoundedCornerShape(20.dp),
    color = scheme.surfaceContainerLow,
    border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        leading?.invoke()
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = scheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .selectableGroup()
            .clip(CircleShape)
            .background(scheme.surfaceContainerHighest, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ThemeSegmentPill(
          target = AppThemeMode.LIGHT,
          label = lightLabel,
          selected = !mode.isDark,
          enabled = enabled,
          trigger = lightTrigger,
          motion = motion,
          modifier = Modifier.weight(1f),
          onSelect = {
            if (mode.isDark) {
              haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
              lightTrigger.run(AppThemeMode.LIGHT) { onModeChange(AppThemeMode.LIGHT) }
            }
          },
        )
        ThemeSegmentPill(
          target = AppThemeMode.DARK,
          label = darkLabel,
          selected = mode.isDark,
          enabled = enabled,
          trigger = darkTrigger,
          motion = motion,
          modifier = Modifier.weight(1f),
          onSelect = {
            if (!mode.isDark) {
              haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
              darkTrigger.run(AppThemeMode.DARK) { onModeChange(AppThemeMode.DARK) }
            }
          },
        )
      }
    }
  }
}

@Composable
private fun ThemeSegmentPill(
  target: AppThemeMode,
  label: String,
  selected: Boolean,
  enabled: Boolean,
  trigger: ThemeRevealTrigger,
  motion: androidx.compose.material3.MotionScheme,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val container by
    animateColorAsState(
      if (selected) scheme.primaryContainer else Color.Transparent,
      motion.defaultEffectsSpec(),
    )
  val content by
    animateColorAsState(
      if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
      motion.defaultEffectsSpec(),
    )
  val alpha = if (enabled) 1f else 0.38f
  Row(
    modifier =
      modifier
        .then(trigger.modifier)
        .heightIn(min = 48.dp)
        .clip(CircleShape)
        .background(container, CircleShape)
        .selectable(
          selected = selected,
          enabled = enabled,
          role = Role.RadioButton,
          onClick = onSelect,
        )
        .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ThemeGlyph(
      mode = target,
      label = null,
      motion = motion,
      modifier = Modifier.size(18.dp),
      tint = content.copy(alpha = alpha),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = content.copy(alpha = alpha),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Preview
@Composable
private fun ExpressiveThemeSwitchRowDarkPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.DARK) }
  ExpressiveAppTheme(mode = mode) {
    Surface { ExpressiveThemeSwitchRow(mode = mode, onModeChange = { mode = it }) }
  }
}

@Preview
@Composable
private fun ExpressiveThemeSwitchRowLightPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.LIGHT) }
  ExpressiveAppTheme(mode = mode) {
    Surface { ExpressiveThemeSwitchRow(mode = mode, onModeChange = { mode = it }) }
  }
}
