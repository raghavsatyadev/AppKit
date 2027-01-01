@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.SystemBarsFollow
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost

/** Expressive corner scale: a step rounder than baseline Material 3. */
val ExpressiveShapes: Shapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

/**
 * The AppKit app root: Material 3 Expressive theme on [palette] (or an explicit [colorScheme]),
 * Google Sans Flex typography, the expressive motion scheme, system bars that follow [mode], and a
 * [ThemeRevealHost] so the theme toggles can play the circular reveal. There is no "follow system"
 * mode: the app always shows the theme the user picked.
 */
@Composable
fun ExpressiveAppTheme(
  mode: AppThemeMode,
  palette: BrandPalette = BrandPalette.Default,
  colorScheme: ColorScheme? = null,
  shapes: Shapes = ExpressiveShapes,
  content: @Composable () -> Unit,
) {
  val dark = mode.isDark
  val scheme = colorScheme ?: remember(palette, dark) { brandColorScheme(palette, dark) }
  SystemBarsFollow(darkTheme = dark)
  MaterialExpressiveTheme(
    colorScheme = scheme,
    motionScheme = MotionScheme.expressive(),
    shapes = shapes,
    typography = expressiveTypography(darkTheme = dark),
  ) {
    CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
      ThemeRevealHost(themeKey = mode) { content() }
    }
  }
}
