package io.github.raghavsatyadev.appkit.updater.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.appkit.updater.AppUpdateState
import io.github.raghavsatyadev.appkit.updater.AppUpdates

/** A Settings row that runs a manual check; nothing when [updates] is disabled (Play/iOS). */
@Composable
fun UpdateSettingsRow(
  updates: AppUpdates,
  modifier: Modifier = Modifier,
  strings: UpdateStrings = UpdateStrings(),
) {
  if (!updates.isEnabled) return
  val state by updates.state.collectAsState()
  UpdateSettingsRow(
    currentVersion = updates.currentVersion,
    checking = state is AppUpdateState.Checking,
    onCheck = { updates.check(manual = true) },
    modifier = modifier,
    strings = strings,
  )
}

/** Stateless Settings row: title, current version, and a spinner while [checking]. */
@Composable
fun UpdateSettingsRow(
  currentVersion: String,
  checking: Boolean,
  onCheck: () -> Unit,
  modifier: Modifier = Modifier,
  strings: UpdateStrings = UpdateStrings(),
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(enabled = !checking, onClick = onCheck)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      Text(strings.settingsTitle, style = MaterialTheme.typography.bodyLarge)
      Text(
        if (checking) strings.settingsChecking else strings.settingsSubtitle(currentVersion),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (checking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
  }
}

@Preview
@Composable
private fun UpdateSettingsRowPreview() {
  MaterialTheme(colorScheme = lightColorScheme()) {
    Surface { UpdateSettingsRow(currentVersion = "2.3.1", checking = false, onCheck = {}) }
  }
}

@Preview
@Composable
private fun UpdateSettingsRowCheckingDarkPreview() {
  MaterialTheme(colorScheme = darkColorScheme()) {
    Surface { UpdateSettingsRow(currentVersion = "2.3.1", checking = true, onCheck = {}) }
  }
}
