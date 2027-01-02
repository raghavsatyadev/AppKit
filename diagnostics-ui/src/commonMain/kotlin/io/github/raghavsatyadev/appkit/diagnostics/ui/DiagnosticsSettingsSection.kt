package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.ReportKind
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.EnergySwitch
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme

/**
 * The diagnostics card for a Settings screen. In a dialog use [DiagnosticsDialog] instead, so the
 * card is not boxed inside the dialog's own container.
 */
@Composable
fun DiagnosticsSettingsSection(modifier: Modifier = Modifier) {
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      EnergySectionHeader(title = "Diagnostics & Logs")
      DiagnosticsSettingsContent()
    }
  }
}

/** The switch and report button with no container or title, wired to [DiagnosticsManager]. */
@Composable
internal fun DiagnosticsSettingsContent(modifier: Modifier = Modifier) {
  val state by DiagnosticsManager.state.collectAsState()

  DiagnosticsSettingsBody(
    isEnabled = state.isEnabled,
    localLogBytes = state.localLogBytes,
    statusMessage = state.lastStatusMessage,
    onEnabledChange = { DiagnosticsManager.setOptIn(it) },
    onReportBug = { DiagnosticsManager.openBugReport(ReportKind.BUG) },
    onClearLogs = { DiagnosticsManager.clearAllLocalData() },
    modifier = modifier,
  )
}

@Composable
internal fun DiagnosticsSettingsBody(
  isEnabled: Boolean,
  localLogBytes: Long,
  onEnabledChange: (Boolean) -> Unit,
  onReportBug: () -> Unit,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
  statusMessage: String? = null,
) {
  val hue = LocalAppEnergyHue.current
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .toggleable(value = isEnabled, role = Role.Switch, onValueChange = onEnabledChange),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(
          text = "Local crash & diagnostic logs",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            if (isEnabled) {
              "Stored only on this device (${formatBytes(localLogBytes)}). Never uploaded without your approval."
            } else {
              "Off. Enable to save crash traces & redacted logs locally for bug reports."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      EnergySwitch(
        checked = isEnabled,
        onCheckedChange = null,
        hue = hue,
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      EnergyButton(
        onClick = onReportBug,
        hue = hue,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Report Bug / Feedback")
      }
      if (isEnabled && localLogBytes > 0L) {
        EnergySecondaryButton(
          onClick = onClearLogs,
          hue = hue,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Clear Logs")
        }
      }
      if (!statusMessage.isNullOrBlank()) {
        Text(
          text = statusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Preview(name = "Diagnostics body light", showBackground = true)
@Composable
private fun DiagnosticsSettingsBodyLightPreview() {
  MaterialTheme(colorScheme = energyLightColorScheme(LocalAppEnergyHue.current)) {
    Surface { DiagnosticsSettingsBody(true, 48_000L, {}, {}, {}, Modifier.padding(16.dp)) }
  }
}

@Preview(name = "Diagnostics body dark, off", showBackground = true)
@Composable
private fun DiagnosticsSettingsBodyDarkPreview() {
  MaterialTheme(colorScheme = energyDarkColorScheme(LocalAppEnergyHue.current)) {
    Surface { DiagnosticsSettingsBody(false, 0L, {}, {}, {}, Modifier.padding(16.dp)) }
  }
}

private fun formatBytes(bytes: Long): String =
  when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> "${bytes / (1024L * 1024L)} MB"
  }
