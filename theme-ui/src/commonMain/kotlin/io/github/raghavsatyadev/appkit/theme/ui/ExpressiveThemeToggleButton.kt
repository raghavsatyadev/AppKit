@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ThemeRevealTrigger
import io.github.raghavsatyadev.appkit.theme.rememberThemeRevealTrigger

/**
 * The home screen's top-right theme toggle. An outlined Material 3 Expressive icon button whose
 * shape morphs on press, tinted warm amber by day and twilight indigo by night, showing the
 * theme on screen (Moon in dark, Sun in light). The glyphs swap with a turn, a scale and a fade;
 * the tap ticks a haptic and uncovers the new theme with the circular reveal from the button's centre.
 *
 * Place it inside an `ExpressiveAppTheme` (or any `ThemeRevealHost`); outside one the theme simply
 * switches at once.
 */
@Composable
fun ExpressiveThemeToggleButton(
  mode: AppThemeMode,
  onModeChange: (AppThemeMode) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  toLightLabel: String = "Switch to light theme",
  toDarkLabel: String = "Switch to dark theme",
  trigger: ThemeRevealTrigger = rememberThemeRevealTrigger(),
) {
  val haptics = LocalHapticFeedback.current
  val label = if (mode.isDark) toLightLabel else toDarkLabel
  val scheme = MaterialTheme.colorScheme
  val accent = if (mode.isDark) TwilightIndigo else DaylightAmber
  val container = accent.copy(alpha = if (mode.isDark) 0.22f else 0.20f).compositeOver(scheme.surfaceContainerHigh)
  val content = (if (mode.isDark) Color(0xFFDDDEFF) else Color(0xFF7A4A00)).atLeast(TextContrast, listOf(container))
  val border = accent.atLeast(UiContrast, listOf(scheme.surface, container))
  val motion = MaterialTheme.motionScheme
  TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
    tooltip = { PlainTooltip { Text(label) } },
    state = rememberTooltipState(),
    modifier = modifier,
  ) {
    OutlinedIconButton(
      onClick = {
        haptics.performHapticFeedback(
          if (mode.isDark) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
        )
        val target = mode.toggled()
        trigger.run(target) { onModeChange(target) }
      },
      shapes = IconButtonDefaults.shapes(),
      modifier = trigger.modifier,
      enabled = enabled,
      colors =
        IconButtonColors(
          containerColor = container,
          contentColor = content,
          disabledContainerColor = container.copy(alpha = 0.38f),
          disabledContentColor = content.copy(alpha = 0.38f),
        ),
      border = BorderStroke(1.dp, border.copy(alpha = if (enabled) 0.85f else 0.3f)),
    ) {
      ThemeGlyph(mode = mode, label = label, motion = motion)
    }
  }
}

/** The Sun (light) or Moon (dark) glyph, swapped with a turn, a scale and a fade. */
@Composable
internal fun ThemeGlyph(
  mode: AppThemeMode,
  label: String?,
  motion: MotionScheme,
  modifier: Modifier = Modifier,
  tint: Color? = null,
) {
  AnimatedContent(
    targetState = mode,
    modifier = modifier,
    transitionSpec = { glyphSwap(motion) },
    label = "themeGlyph",
  ) { shown ->
    val turn by
      transition.animateFloat(
        transitionSpec = { motion.defaultSpatialSpec() },
        label = "glyphTurn",
      ) { state ->
        when (state) {
          EnterExitState.PreEnter -> -90f
          EnterExitState.Visible -> 0f
          EnterExitState.PostExit -> 90f
        }
      }
    val icon = if (shown.isDark) ThemeIcons.Moon else ThemeIcons.Sun
    val iconModifier = Modifier.graphicsLayer { rotationZ = turn }
    if (tint != null) Icon(icon, contentDescription = label, modifier = iconModifier, tint = tint)
    else Icon(icon, contentDescription = label, modifier = iconModifier)
  }
}

private fun AnimatedContentTransitionScope<AppThemeMode>.glyphSwap(
  motion: MotionScheme
): ContentTransform =
  (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultEffectsSpec(), initialScale = 0.4f))
    .togetherWith(
      fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastEffectsSpec(), targetScale = 0.4f)
    )
    .using(SizeTransform(clip = false))

@Preview
@Composable
private fun ExpressiveThemeToggleButtonPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.DARK) }
  ExpressiveAppTheme(mode = mode) {
    Surface {
      Row(Modifier.padding(16.dp)) { ExpressiveThemeToggleButton(mode = mode, onModeChange = { mode = it }) }
    }
  }
}

@Preview
@Composable
private fun ExpressiveThemeToggleButtonLightPreview() {
  var mode by remember { mutableStateOf(AppThemeMode.LIGHT) }
  ExpressiveAppTheme(mode = mode) {
    Surface {
      Row(Modifier.padding(16.dp)) { ExpressiveThemeToggleButton(mode = mode, onModeChange = { mode = it }) }
    }
  }
}
