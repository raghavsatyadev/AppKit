package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode

/**
 * Curated multi-stop gradients in two families: ten sampled from the Gradient Archive by @lutzvis,
 * and ten iridescent opals from the Opal Study by @guanmo_ai.
 *
 * [stops] are the full-strength colours, for artwork with no text on it. Behind text or icons use
 * [tonalBackdropBrush], which keeps the hues but limits their brightness.
 */
enum class AppGradientPalette(val stops: List<Color>, internal val isOpal: Boolean = false) {
  MidnightIce(
    listOf(
      Color(0xFF0D1A3D),
      Color(0xFF112369),
      Color(0xFF40425D),
      Color(0xFFCFE8F5),
      Color(0xFFD8ECF5),
    )
  ),
  SolarEmber(
    listOf(
      Color(0xFF150128),
      Color(0xFF37022C),
      Color(0xFFE87142),
      Color(0xFFF6AF57),
      Color(0xFFFBBE9F),
    )
  ),
  BotanicalLime(
    listOf(Color(0xFF062817), Color(0xFF219F55), Color(0xFFD8FB95), Color(0xFFE8F8DD))
  ),
  AmethystMist(
    listOf(Color(0xFF4F36B6), Color(0xFF954FD5), Color(0xFFF6F2F1), Color(0xFFF7EEEF))
  ),
  OceanCyan(listOf(Color(0xFF0F294A), Color(0xFF2B7DC2), Color(0xFF87D3F2), Color(0xFFD8F5F3))),
  TerracottaDusk(
    listOf(
      Color(0xFF130B3C),
      Color(0xFF2C1456),
      Color(0xFFCA5344),
      Color(0xFFEBAE39),
      Color(0xFFE7C5B1),
    )
  ),
  RoseCrimson(
    listOf(
      Color(0xFF812A3B),
      Color(0xFFB5376A),
      Color(0xFFCB6C74),
      Color(0xFFE093AA),
      Color(0xFFF8B4C1),
    )
  ),
  UltravioletSunset(
    listOf(
      Color(0xFF1B076A),
      Color(0xFF270B82),
      Color(0xFF451293),
      Color(0xFFDC88A2),
      Color(0xFFEB873C),
    )
  ),
  AuroraSage(
    listOf(
      Color(0xFF14404B),
      Color(0xFF8466B6),
      Color(0xFFC48CB0),
      Color(0xFFA0E27E),
      Color(0xFFA7F69B),
    )
  ),
  PeriwinkleSlate(
    listOf(
      Color(0xFF2A3560),
      Color(0xFF3B3362),
      Color(0xFF678FEE),
      Color(0xFFA0B1CE),
      Color(0xFFB8DDFA),
    )
  ),

  // Opal family: pearlescent light, two iridescent accents, obsidian dark.
  OpalDispersion(
    listOf(Color(0xFFF5F2EC), Color(0xFF6B3EFF), Color(0xFF22E6FF), Color(0xFF141724)),
    isOpal = true,
  ),
  PearlMeniscus(
    listOf(Color(0xFFF2F5FA), Color(0xFF34F2D8), Color(0xFF2C68FF), Color(0xFF101824)),
    isOpal = true,
  ),
  PrismAlabaster(
    listOf(Color(0xFFF8F2EC), Color(0xFFFF5C48), Color(0xFFE442AA), Color(0xFF181422)),
    isOpal = true,
  ),
  CyanCaustic(
    listOf(Color(0xFFEEF6F8), Color(0xFF00CCFF), Color(0xFF4C56FF), Color(0xFF0D1720)),
    isOpal = true,
  ),
  AmberSilica(
    listOf(Color(0xFFFAF4EA), Color(0xFFFF7A32), Color(0xFFFFE45C), Color(0xFF1A1318)),
    isOpal = true,
  ),
  VioletQuartz(
    listOf(Color(0xFFF4F0FA), Color(0xFF8040FF), Color(0xFFF444BA), Color(0xFF141024)),
    isOpal = true,
  ),
  RoseRefraction(
    listOf(Color(0xFFF8F0F4), Color(0xFFFF428A), Color(0xFF56E6FF), Color(0xFF1A111B)),
    isOpal = true,
  ),
  LunarOpal(
    listOf(Color(0xFFF1F4FA), Color(0xFF4E6EFF), Color(0xFF54F2FF), Color(0xFF101522)),
    isOpal = true,
  ),
  SolarPrism(
    listOf(Color(0xFFFAF5EC), Color(0xFFFFCC3E), Color(0xFFFF5244), Color(0xFF1A1216)),
    isOpal = true,
  ),
  ObsidianPearl(
    listOf(Color(0xFFF3F3F7), Color(0xFF34DAFF), Color(0xFF8A48FF), Color(0xFF11131D)),
    isOpal = true,
  );

  /**
   * A soft diagonal wash to draw over a theme surface, behind content. Light mode mixes the
   * palette's brighter stops into pale tints; dark mode dims its deeper stops. Opals keep both
   * accents in either mode: a shimmer beside the pearl in light, a glow by the obsidian in dark.
   * The brightness limit holds at any [alpha], so text in the theme's `onSurface`,
   * `onSurfaceVariant` and `primary` keeps at least 4.5:1 on schemes from [brandColorScheme] or
   * [withContrastFloor] with ordinary near-white or near-black surfaces.
   *
   * [isDark] must match the surface underneath. Remember the result when calling from a composable.
   */
  fun tonalBackdropBrush(isDark: Boolean, alpha: Float = DefaultBackdropAlpha): Brush {
    val strength = alpha.coerceIn(0f, 1f)
    // Navy mixed to a tint, or cream dimmed to a shade, turns grey: leave those stops out.
    // Opal accents are saturated enough to dim cleanly, so only the pearl is dropped in dark.
    val tones =
      if (isDark) darkSources().map { it.dimmed() }
      else stops.filter { it.luminance() >= MinLightSource }.map { it.paled() }
    return Brush.linearGradient(tones.map { it.copy(alpha = strength) })
  }

  private fun darkSources(): List<Color> =
    if (isOpal) stops.drop(1) else stops.filter { it.luminance() <= MaxDarkSource }

  companion object {
    /** Default strength of [tonalBackdropBrush]: visible as a tint, still clearly the surface. */
    const val DefaultBackdropAlpha = 0.6f
  }
}

// Every palette has at least two stops on each side of these limits, which a gradient needs.
private const val MaxDarkSource = 0.5f
private const val MinLightSource = 0.1f

// Backdrop brightness that leaves 4.5:1 for secondary and primary text on either side.
private const val MaxDarkTone = 0.045f
private const val MinLightTone = 0.78f
private const val ToneSteps = 40

private fun Color.dimmed(): Color = toneToward(Color.Black) { it.luminance() <= MaxDarkTone }

private fun Color.paled(): Color = toneToward(Color.White) { it.luminance() >= MinLightTone }

/** The first mix of this colour toward [target] that satisfies [accept]. */
private inline fun Color.toneToward(target: Color, accept: (Color) -> Boolean): Color {
  for (step in 0 until ToneSteps) {
    val mixed = lerp(this, target, step / ToneSteps.toFloat())
    if (accept(mixed)) return mixed
  }
  return target
}

@Composable
private fun GradientPaletteSwatches(isDark: Boolean, opal: Boolean) {
  ExpressiveAppTheme(mode = AppThemeMode.of(isDark)) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppGradientPalette.entries.filter { it.isOpal == opal }.forEach { palette ->
          Text(
            text = palette.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
              Modifier.fillMaxWidth()
                .background(palette.tonalBackdropBrush(isDark), RoundedCornerShape(16.dp))
                .padding(16.dp),
          )
        }
      }
    }
  }
}

@Preview(name = "Gradient palettes light", showBackground = true)
@Composable
private fun AppGradientPaletteLightPreview() {
  GradientPaletteSwatches(isDark = false, opal = false)
}

@Preview(name = "Gradient palettes dark", showBackground = true)
@Composable
private fun AppGradientPaletteDarkPreview() {
  GradientPaletteSwatches(isDark = true, opal = false)
}

@Preview(name = "Opal palettes light", showBackground = true)
@Composable
private fun AppGradientPaletteOpalLightPreview() {
  GradientPaletteSwatches(isDark = false, opal = true)
}

@Preview(name = "Opal palettes dark", showBackground = true)
@Composable
private fun AppGradientPaletteOpalDarkPreview() {
  GradientPaletteSwatches(isDark = true, opal = true)
}
