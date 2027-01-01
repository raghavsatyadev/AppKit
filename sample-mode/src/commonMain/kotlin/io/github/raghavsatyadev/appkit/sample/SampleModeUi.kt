package io.github.raghavsatyadev.appkit.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme

/** Labels for the sample-mode UI; pass localized strings from the app's resources. */
data class SampleModeStrings(
  val bannerText: String = "You are looking at sample data",
  val exitLabel: String = "Exit",
  val entryTitle: String = "Try with sample data",
  val entryDescription: String = "Look around with made-up data. Nothing is saved.",
  val entryAction: String = "Start sample mode",
)

/**
 * A slim bar shown at the top of the app while sample mode is on. Hide it when [active] is false;
 * it renders nothing then, so it can sit in the layout unconditionally.
 */
@Composable
fun SampleModeBanner(
  active: Boolean,
  onExit: () -> Unit,
  modifier: Modifier = Modifier,
  strings: SampleModeStrings = SampleModeStrings(),
) {
  if (!active) return
  GlassPanel(
    modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    shape = RoundedCornerShape(0.dp),
    hue = EnergyHue.Gold,
    glow = { 0.55f },
  ) {
    Row(
      modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.bannerText,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(8.dp))
      EnergyGhostButton(onClick = onExit, hue = EnergyHue.Gold) { Text(strings.exitLabel) }
    }
  }
}

/** A card that offers sample mode, for a sign-in, onboarding or empty screen. */
@Composable
fun SampleModeEntry(
  onStart: () -> Unit,
  modifier: Modifier = Modifier,
  strings: SampleModeStrings = SampleModeStrings(),
) {
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    hue = LocalAppEnergyHue.current,
    glow = { 0.3f },
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(strings.entryTitle, style = MaterialTheme.typography.titleMedium)
      Text(
        strings.entryDescription,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      EnergySecondaryButton(onClick = onStart, modifier = Modifier.align(Alignment.End)) {
        Text(strings.entryAction)
      }
    }
  }
}

@Composable
private fun PreviewSurface(dark: Boolean, content: @Composable () -> Unit) {
  val scheme =
    if (dark) energyDarkColorScheme(EnergyHue.Cobalt) else energyLightColorScheme(EnergyHue.Cobalt)
  MaterialTheme(colorScheme = scheme) {
    CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
      Column(
        Modifier.background(scheme.background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        content()
      }
    }
  }
}

@Preview
@Composable
private fun SampleModeLightPreview() {
  PreviewSurface(dark = false) {
    SampleModeBanner(active = true, onExit = {})
    SampleModeEntry(onStart = {})
  }
}

@Preview
@Composable
private fun SampleModeDarkPreview() {
  PreviewSurface(dark = true) {
    SampleModeBanner(active = true, onExit = {})
    SampleModeEntry(onStart = {})
  }
}
