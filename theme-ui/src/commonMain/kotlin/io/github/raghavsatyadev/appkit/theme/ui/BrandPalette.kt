package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The few tones that make an app's brand, for light and dark. Everything else in the Material
 * scheme (containers, surfaces, outlines, inverse roles) is derived by [brandColorScheme], then
 * lifted to WCAG minimums by [withContrastFloor], so a palette only has to pick its accents.
 *
 * Surfaces default to a warm ivory light canvas and a dusk-indigo dark canvas: never pure white or
 * pure black, which glare and smear on OLED.
 */
@Immutable
data class BrandPalette(
  val primaryLight: Color,
  val primaryDark: Color,
  val secondaryLight: Color,
  val secondaryDark: Color,
  val tertiaryLight: Color,
  val tertiaryDark: Color,
  val errorLight: Color = Color(0xFFBA1A1A),
  val errorDark: Color = Color(0xFFFFB4AB),
  val surfaceLight: Color = Color(0xFFFAF9F6),
  val surfaceDark: Color = Color(0xFF13141D),
  val inkLight: Color = Color(0xFF1A1B22),
  val inkDark: Color = Color(0xFFE6E5EE),
) {
  companion object {
    /** AppKit's default: twilight indigo with a warm amber accent. */
    val Default =
      BrandPalette(
        primaryLight = Color(0xFF4A4FB8),
        primaryDark = Color(0xFFBEC2FF),
        secondaryLight = Color(0xFF5E5B7D),
        secondaryDark = Color(0xFFCAC4E8),
        tertiaryLight = Color(0xFF8A5A00),
        tertiaryDark = Color(0xFFFFCA4B),
      )
  }
}

/** The full Material scheme for [palette] in [darkTheme], with the contrast floor applied. */
fun brandColorScheme(palette: BrandPalette = BrandPalette.Default, darkTheme: Boolean): ColorScheme =
  if (darkTheme) darkScheme(palette) else lightScheme(palette)

private fun lightScheme(p: BrandPalette): ColorScheme {
  val s = p.surfaceLight
  val ink = p.inkLight
  fun container(c: Color) = lerp(c, Color.White, 0.80f)
  fun onContainer(c: Color) = lerp(c, Color.Black, 0.60f)
  fun step(t: Float) = lerp(s, ink, t)
  return lightColorScheme(
      primary = p.primaryLight,
      onPrimary = Color.White,
      primaryContainer = container(p.primaryLight),
      onPrimaryContainer = onContainer(p.primaryLight),
      inversePrimary = p.primaryDark,
      secondary = p.secondaryLight,
      onSecondary = Color.White,
      secondaryContainer = container(p.secondaryLight),
      onSecondaryContainer = onContainer(p.secondaryLight),
      tertiary = p.tertiaryLight,
      onTertiary = Color.White,
      tertiaryContainer = container(p.tertiaryLight),
      onTertiaryContainer = onContainer(p.tertiaryLight),
      error = p.errorLight,
      onError = Color.White,
      errorContainer = container(p.errorLight),
      onErrorContainer = onContainer(p.errorLight),
      background = s,
      onBackground = ink,
      surface = s,
      onSurface = ink,
      surfaceVariant = step(0.08f),
      onSurfaceVariant = step(0.72f),
      surfaceTint = p.primaryLight,
      inverseSurface = step(0.88f),
      inverseOnSurface = step(0.04f),
      outline = step(0.50f),
      outlineVariant = step(0.18f),
      scrim = Color.Black,
      surfaceBright = s,
      surfaceDim = step(0.10f),
      surfaceContainerLowest = Color.White,
      surfaceContainerLow = step(0.025f),
      surfaceContainer = step(0.045f),
      surfaceContainerHigh = step(0.065f),
      surfaceContainerHighest = step(0.085f),
    )
    .withContrastFloor()
}

private fun darkScheme(p: BrandPalette): ColorScheme {
  val s = p.surfaceDark
  val ink = p.inkDark
  fun container(c: Color) = lerp(c, s, 0.72f)
  fun onContainer(c: Color) = lerp(c, Color.White, 0.55f)
  fun on(c: Color) = lerp(c, Color.Black, 0.72f)
  fun step(t: Float) = lerp(s, ink, t)
  return darkColorScheme(
      primary = p.primaryDark,
      onPrimary = on(p.primaryDark),
      primaryContainer = container(p.primaryDark),
      onPrimaryContainer = onContainer(p.primaryDark),
      inversePrimary = p.primaryLight,
      secondary = p.secondaryDark,
      onSecondary = on(p.secondaryDark),
      secondaryContainer = container(p.secondaryDark),
      onSecondaryContainer = onContainer(p.secondaryDark),
      tertiary = p.tertiaryDark,
      onTertiary = on(p.tertiaryDark),
      tertiaryContainer = container(p.tertiaryDark),
      onTertiaryContainer = onContainer(p.tertiaryDark),
      error = p.errorDark,
      onError = on(p.errorDark),
      errorContainer = container(p.errorDark),
      onErrorContainer = onContainer(p.errorDark),
      background = s,
      onBackground = ink,
      surface = s,
      onSurface = ink,
      surfaceVariant = step(0.12f),
      onSurfaceVariant = step(0.78f),
      surfaceTint = p.primaryDark,
      inverseSurface = ink,
      inverseOnSurface = s,
      outline = step(0.52f),
      outlineVariant = step(0.18f),
      scrim = Color.Black,
      surfaceBright = step(0.16f),
      surfaceDim = s,
      surfaceContainerLowest = lerp(s, Color.Black, 0.30f),
      surfaceContainerLow = step(0.03f),
      surfaceContainer = step(0.05f),
      surfaceContainerHigh = step(0.08f),
      surfaceContainerHighest = step(0.11f),
    )
    .withContrastFloor()
}
