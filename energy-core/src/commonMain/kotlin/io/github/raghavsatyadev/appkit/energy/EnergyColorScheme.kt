package io.github.raghavsatyadev.appkit.energy

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Pure OLED black (`#000000`) Google AI-Era dark colour scheme with subtly hue-tinted smoked glass
 * panels, crisp hairlines, and balanced non-harsh error tones.
 */
fun energyDarkColorScheme(
  hue: EnergyHue,
  secondary: EnergyHue = EnergyHue.Cobalt,
  tertiary: EnergyHue = EnergyHue.Gold,
): ColorScheme {
  val low = lerp(Color(0xFF0A0D12), hue.core, 0.045f)
  val base = lerp(Color(0xFF0E1319), hue.core, 0.06f)
  val high = lerp(Color(0xFF151C24), hue.core, 0.075f)
  val highest = lerp(Color(0xFF1E2731), hue.core, 0.09f)
  val outlineVar = lerp(Color(0xFF28323D), hue.mid, 0.14f)
  val outline = lerp(Color(0xFF455362), hue.mid, 0.18f)
  val primaryContainer = lerp(Color(0xFF0A0F14), hue.core, 0.15f)
  val secondaryContainer = lerp(Color(0xFF0B1018), secondary.core, 0.15f)
  val tertiaryContainer = lerp(Color(0xFF151109), tertiary.core, 0.16f)

  return darkColorScheme(
    primary = hue.darkInk,
    onPrimary = OnEnergy,
    primaryContainer = primaryContainer,
    onPrimaryContainer = lerp(Color.White, hue.darkInk, 0.25f),
    secondary = secondary.darkInk,
    onSecondary = OnEnergy,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = lerp(Color.White, secondary.darkInk, 0.25f),
    tertiary = tertiary.darkInk,
    onTertiary = OnEnergy,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = lerp(Color.White, tertiary.darkInk, 0.25f),
    background = Color.Black,
    onBackground = Color(0xFFF3F6FA),
    surface = Color.Black,
    onSurface = Color(0xFFF3F6FA),
    surfaceVariant = high,
    onSurfaceVariant = Color(0xFF9EAAB8),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF05070A),
    surfaceContainerLow = low,
    surfaceContainer = base,
    surfaceContainerHigh = high,
    surfaceContainerHighest = highest,
    outline = outline,
    outlineVariant = outlineVar,
    inverseSurface = Color(0xFFF2F5F9),
    inverseOnSurface = Color(0xFF0C1016),
    inversePrimary = hue.ink,
    error = Color(0xFFFF7A8A),
    onError = Color(0xFF2B0008),
    errorContainer = Color(0xFF3A1019),
    onErrorContainer = Color(0xFFFFCCD3),
    scrim = Color.Black,
  )
}

/**
 * Pure luminous paper (`#FFFFFF`) Google AI-Era light colour scheme with faintly hue-tinted frost
 * glass panels, crisp hairlines, and high-contrast ink.
 */
fun energyLightColorScheme(
  hue: EnergyHue,
  secondary: EnergyHue = EnergyHue.Cobalt,
  tertiary: EnergyHue = EnergyHue.Gold,
): ColorScheme {
  val low = lerp(Color(0xFFF4F7FA), hue.core, 0.032f)
  val base = lerp(Color(0xFFEDF2F7), hue.core, 0.045f)
  val high = lerp(Color(0xFFE4EBF2), hue.core, 0.055f)
  val highest = lerp(Color(0xFFD9E3EC), hue.core, 0.07f)
  val outlineVar = lerp(Color(0xFFCFD9E3), hue.core, 0.09f)
  val outline = lerp(Color(0xFF778494), hue.ink, 0.12f)
  val primaryContainer = lerp(Color(0xFFF5FAFF), hue.high, 0.24f)
  val secondaryContainer = lerp(Color(0xFFF5F8FF), secondary.high, 0.24f)
  val tertiaryContainer = lerp(Color(0xFFFFFAF0), tertiary.high, 0.26f)

  return lightColorScheme(
    primary = hue.ink,
    onPrimary = Color.White,
    primaryContainer = primaryContainer,
    onPrimaryContainer = lerp(Color(0xFF081018), hue.ink, 0.45f),
    secondary = secondary.ink,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = lerp(Color(0xFF081018), secondary.ink, 0.45f),
    tertiary = tertiary.ink,
    onTertiary = Color.White,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = lerp(Color(0xFF1A1004), tertiary.ink, 0.45f),
    background = Color.White,
    onBackground = Color(0xFF0A0F15),
    surface = Color.White,
    onSurface = Color(0xFF0A0F15),
    surfaceVariant = high,
    onSurfaceVariant = Color(0xFF4F5D6E),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = low,
    surfaceContainer = base,
    surfaceContainerHigh = high,
    surfaceContainerHighest = highest,
    outline = outline,
    outlineVariant = outlineVar,
    inverseSurface = Color(0xFF11161E),
    inverseOnSurface = Color(0xFFF2F6FA),
    inversePrimary = hue.high,
    error = Color(0xFFC22732),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E8),
    onErrorContainer = Color(0xFF4A0810),
    scrim = Color.Black,
  )
}
