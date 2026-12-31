package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue

/**
 * The opt-in diagnostics switch and bug report button in a dialog titled [title]. Pass translated
 * strings from the app.
 */
@Composable
fun DiagnosticsDialog(
  onDismissRequest: () -> Unit,
  title: String = "Diagnostics & Logs",
  closeLabel: String = "Close",
) {
  DiagnosticsAlertDialog(onDismissRequest, title, closeLabel) { DiagnosticsSettingsContent() }
}

@Composable
private fun DiagnosticsAlertDialog(
  onDismissRequest: () -> Unit,
  title: String,
  closeLabel: String,
  content: @Composable () -> Unit,
) {
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismissRequest,
    hue = LocalAppEnergyHue.current,
    confirmButton = { EnergyGhostButton(onClick = onDismissRequest) { Text(closeLabel) } },
    title = { Text(title) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        content()
      }
    },
  )
}

@Preview(name = "Diagnostics dialog light", showBackground = true)
@Composable
private fun DiagnosticsDialogLightPreview() {
  MaterialTheme(colorScheme = lightColorScheme()) {
    DiagnosticsAlertDialog({}, "Diagnostics & Logs", "Close") {
      DiagnosticsSettingsBody(true, 48_000L, {}, {}, {})
    }
  }
}

@Preview(name = "Diagnostics dialog dark", showBackground = true)
@Composable
private fun DiagnosticsDialogDarkPreview() {
  MaterialTheme(colorScheme = darkColorScheme()) {
    DiagnosticsAlertDialog({}, "Diagnostics & Logs", "Close") {
      DiagnosticsSettingsBody(false, 0L, {}, {}, {})
    }
  }
}
