package io.github.raghavsatyadev.appkit.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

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
  Surface(
    modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
  ) {
    Row(
      modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.bannerText,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(8.dp))
      TextButton(onClick = onExit) { Text(strings.exitLabel) }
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
  OutlinedCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(strings.entryTitle, style = MaterialTheme.typography.titleMedium)
      Text(
        strings.entryDescription,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      TextButton(onClick = onStart, modifier = Modifier.align(Alignment.End)) {
        Text(strings.entryAction)
      }
    }
  }
}

@Composable
private fun PreviewSurface(dark: Boolean, content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
    Surface { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() } }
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
