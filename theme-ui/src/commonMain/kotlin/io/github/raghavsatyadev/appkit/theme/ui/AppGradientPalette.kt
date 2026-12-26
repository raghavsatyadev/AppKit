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
 * Curated multi-stop gradients, sampled from the Gradient Archive by @lutzvis.
 *
 * [stops] are the full-strength colours, for artwork with no text on it. Behind text or icons use
 * [tonalBackdropBrush], which keeps the hues but limits their brightness.
 */
enum class AppGradientPalette(val stops: List<Color>) {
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
  );

  /**
   * A soft diagonal wash to draw over a theme surface, behind content. Light mode mixes the
   * palette's brighter stops into pale tints; dark mode dims its deeper stops. The brightness limit
   * holds at any [alpha], so text in the theme's `onSurface` and `onSurfaceVariant` keeps at least
   * 4.5:1 on schemes with ordinary near-white or near-black surfaces.
   *
   * [isDark] must match the surface underneath. Remember the result when calling from a composable.
   */
  fun tonalBackdropBrush(isDark: Boolean, alpha: Float = DefaultBackdropAlpha): Brush {
    val strength = alpha.coerceIn(0f, 1f)
    // Navy mixed to a tint, or cream dimmed to a shade, turns grey: leave those stops out.
    val tones =
      if (isDark) stops.filter { it.luminance() <= MaxDarkSource }.map { it.dimmed() }
      else stops.filter { it.luminance() >= MinLightSource }.map { it.paled() }
    return Brush.linearGradient(tones.map { it.copy(alpha = strength) })
  }

  companion object {
    /** Default strength of [tonalBackdropBrush]: visible as a tint, still clearly the surface. */
    const val DefaultBackdropAlpha = 0.6f
  }
}

// Every palette has at least two stops on each side of these limits, which a gradient needs.
private const val MaxDarkSource = 0.5f
private const val MinLightSource = 0.1f

// Backdrop brightness that leaves 4.5:1 for secondary text on either side.
private const val MaxDarkTone = 0.045f
private const val MinLightTone = 0.72f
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
private fun GradientPaletteSwatches(isDark: Boolean) {
  ExpressiveAppTheme(mode = AppThemeMode.of(isDark)) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppGradientPalette.entries.forEach { palette ->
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
  GradientPaletteSwatches(isDark = false)
}

@Preview(name = "Gradient palettes dark", showBackground = true)
@Composable
private fun AppGradientPaletteDarkPreview() {
  GradientPaletteSwatches(isDark = true)
}
