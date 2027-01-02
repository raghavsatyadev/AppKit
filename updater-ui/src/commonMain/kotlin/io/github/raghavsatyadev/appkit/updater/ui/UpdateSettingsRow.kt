package io.github.raghavsatyadev.appkit.updater.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergyRow
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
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

/** Stateless Settings row: title, current version, and an energy ring while [checking]. */
@Composable
fun UpdateSettingsRow(
  currentVersion: String,
  checking: Boolean,
  onCheck: () -> Unit,
  modifier: Modifier = Modifier,
  strings: UpdateStrings = UpdateStrings(),
) {
  EnergyRow(
    title = strings.settingsTitle,
    subtitle = if (checking) strings.settingsChecking else strings.settingsSubtitle(currentVersion),
    trailing =
      if (checking) {
        { EnergyOpenRing(size = 22.dp, strokeWidth = 2.5.dp) }
      } else null,
    onClick = onCheck,
    enabled = !checking,
    modifier = modifier,
  )
}

@Preview
@Composable
private fun UpdateSettingsRowPreview() {
  MaterialTheme(colorScheme = energyLightColorScheme(LocalAppEnergyHue.current)) {
    Surface { UpdateSettingsRow(currentVersion = "2.3.1", checking = false, onCheck = {}) }
  }
}

@Preview
@Composable
private fun UpdateSettingsRowCheckingDarkPreview() {
  MaterialTheme(colorScheme = energyDarkColorScheme(LocalAppEnergyHue.current)) {
    Surface { UpdateSettingsRow(currentVersion = "2.3.1", checking = true, onCheck = {}) }
  }
}
