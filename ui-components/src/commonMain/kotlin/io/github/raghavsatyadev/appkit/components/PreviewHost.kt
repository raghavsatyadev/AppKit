package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.BrandPalette
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme

/**
 * Wraps a Compose preview in [ExpressiveAppTheme] and a themed [Surface]. Pass [darkTheme]
 * explicitly: there is no "follow the system" mode, so both the Android Studio and the desktop
 * preview renderers show the palette you asked for.
 */
@Composable
fun PreviewHost(
  darkTheme: Boolean = true,
  fillMaxSize: Boolean = true,
  palette: BrandPalette = BrandPalette.Default,
  colorScheme: ColorScheme? = null,
  content: @Composable () -> Unit,
) {
  ExpressiveAppTheme(
    mode = AppThemeMode.of(darkTheme),
    palette = palette,
    colorScheme = colorScheme,
  ) {
    Surface(
      modifier = if (fillMaxSize) Modifier.fillMaxSize() else Modifier,
      color = MaterialTheme.colorScheme.background,
      content = content,
    )
  }
}
