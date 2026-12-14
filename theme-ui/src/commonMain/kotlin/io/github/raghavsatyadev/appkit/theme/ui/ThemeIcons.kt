package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp 24dp Sun and Moon glyphs drawn in code, so the theme controls need no drawable resources
 * and work the same in CMP and plain AndroidX apps. Black paths: tint them with `Icon`.
 */
object ThemeIcons {
  /** A round sun with eight short rounded rays. */
  val Sun: ImageVector by lazy {
    ImageVector.Builder("AppKitSun", 24.dp, 24.dp, 24f, 24f)
      .path(fill = SolidColor(Color.Black)) {
        moveTo(12f, 7.5f)
        arcToRelative(4.5f, 4.5f, 0f, true, true, 0f, 9f)
        arcToRelative(4.5f, 4.5f, 0f, true, true, 0f, -9f)
        close()
      }
      .path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
      ) {
        // Vertical and horizontal rays.
        moveTo(12f, 2f)
        lineTo(12f, 4f)
        moveTo(12f, 20f)
        lineTo(12f, 22f)
        moveTo(2f, 12f)
        lineTo(4f, 12f)
        moveTo(20f, 12f)
        lineTo(22f, 12f)
        // Diagonal rays.
        moveTo(4.93f, 4.93f)
        lineTo(6.34f, 6.34f)
        moveTo(17.66f, 17.66f)
        lineTo(19.07f, 19.07f)
        moveTo(4.93f, 19.07f)
        lineTo(6.34f, 17.66f)
        moveTo(17.66f, 6.34f)
        lineTo(19.07f, 4.93f)
      }
      .build()
  }

  /** A crescent moon with a small sparkle. */
  val Moon: ImageVector by lazy {
    ImageVector.Builder("AppKitMoon", 24.dp, 24.dp, 24f, 24f)
      .path(fill = SolidColor(Color.Black)) {
        moveTo(20.5f, 14.2f)
        arcTo(8.5f, 8.5f, 0f, true, true, 9.8f, 3.5f)
        arcTo(6.8f, 6.8f, 0f, false, false, 20.5f, 14.2f)
        close()
      }
      .path(fill = SolidColor(Color.Black)) {
        moveTo(17.5f, 3f)
        lineTo(18.1f, 4.9f)
        lineTo(20f, 5.5f)
        lineTo(18.1f, 6.1f)
        lineTo(17.5f, 8f)
        lineTo(16.9f, 6.1f)
        lineTo(15f, 5.5f)
        lineTo(16.9f, 4.9f)
        close()
      }
      .build()
  }
}

/** Warm amber, the daylight accent of the theme controls. */
val DaylightAmber: Color = Color(0xFFFFB547)

/** Deep twilight indigo, the night accent of the theme controls. */
val TwilightIndigo: Color = Color(0xFF6E72E6)
