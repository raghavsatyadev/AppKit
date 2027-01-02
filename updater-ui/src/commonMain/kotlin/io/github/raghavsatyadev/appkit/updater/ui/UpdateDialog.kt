package io.github.raghavsatyadev.appkit.updater.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import io.github.raghavsatyadev.appkit.updater.AppUpdateState
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import kotlin.math.roundToInt

/** Shows [updates]' state as a dialog; nothing for [AppUpdateState.Idle] or a disabled updater. */
@Composable
fun UpdateDialog(
  updates: AppUpdates,
  modifier: Modifier = Modifier,
  strings: UpdateStrings = UpdateStrings(),
  showReleaseNotes: Boolean = true,
) {
  if (!updates.isEnabled) return
  val state by updates.state.collectAsState()
  UpdateDialog(
    state = state,
    onInstall = updates::install,
    onRetry = { updates.check(manual = true) },
    onDismiss = updates::dismiss,
    modifier = modifier,
    strings = strings,
    showReleaseNotes = showReleaseNotes,
  )
}

/** Stateless update dialog for [state]; nothing for [AppUpdateState.Idle]. */
@Composable
fun UpdateDialog(
  state: AppUpdateState,
  onInstall: () -> Unit,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  strings: UpdateStrings = UpdateStrings(),
  showReleaseNotes: Boolean = true,
) {
  if (state is AppUpdateState.Idle) return
  val hue = if (state is AppUpdateState.Failed) EnergyHue.Coral else LocalAppEnergyHue.current
  EnergyDialog(
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = state !is AppUpdateState.Downloading,
      ),
    onDismissRequest = onDismiss,
    hue = hue,
    modifier = modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    title = { Text(title(state, strings)) },
    text = { Body(state, strings, showReleaseNotes, hue) },
    confirmButton = {
      when (state) {
        is AppUpdateState.Available,
        is AppUpdateState.NeedsPermission -> EnergyButton(onClick = onInstall, hue = hue) { Text(strings.install) }
        is AppUpdateState.Failed -> EnergyButton(onClick = onRetry, hue = hue) { Text(strings.retry) }
        is AppUpdateState.UpToDate -> EnergyGhostButton(onClick = onDismiss, hue = hue) { Text(strings.close) }
        else -> Unit
      }
    },
    dismissButton = {
      when (state) {
        is AppUpdateState.Available,
        is AppUpdateState.NeedsPermission,
        is AppUpdateState.Failed -> EnergyGhostButton(onClick = onDismiss, hue = hue) { Text(strings.later) }
        is AppUpdateState.Checking,
        is AppUpdateState.Downloading -> EnergyGhostButton(onClick = onDismiss, hue = hue) { Text(strings.cancel) }
        else -> Unit
      }
    },
  )
}

private fun title(state: AppUpdateState, strings: UpdateStrings): String =
  when (state) {
    AppUpdateState.Idle,
    AppUpdateState.Checking -> strings.checkingTitle
    is AppUpdateState.UpToDate -> strings.upToDateTitle
    is AppUpdateState.Available -> strings.availableTitle(state.version)
    is AppUpdateState.Downloading -> strings.downloadingTitle(state.version)
    is AppUpdateState.NeedsPermission -> strings.permissionTitle
    is AppUpdateState.Failed -> strings.failedTitle
  }

@Composable
private fun Body(
  state: AppUpdateState,
  strings: UpdateStrings,
  showReleaseNotes: Boolean,
  hue: EnergyHue,
) {
  when (state) {
    AppUpdateState.Idle -> Unit
    AppUpdateState.Checking ->
      Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        EnergyOpenRing(size = 40.dp, hue = hue)
      }
    is AppUpdateState.UpToDate -> Text(strings.upToDateBody(state.version))
    is AppUpdateState.Available ->
      if (showReleaseNotes && state.notes.isNotBlank()) {
        val linkColor = MaterialTheme.colorScheme.primary
        val formattedNotes =
          remember(state.notes, linkColor) { formatReleaseNotes(state.notes, linkColor) }
        if (formattedNotes.isNotEmpty()) {
          Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
            Text(
              strings.releaseNotesLabel,
              style = MaterialTheme.typography.titleSmall,
              modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(formattedNotes, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    is AppUpdateState.Downloading -> {
      val raw = state.progress
      if (raw == null) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
          EnergyOpenRing(size = 40.dp, hue = hue)
        }
      } else {
        val clamped = raw.coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EnergyBar(progress = { clamped }, hue = hue, thickness = 8.dp)
          Text(
            text = "${(clamped * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    is AppUpdateState.NeedsPermission -> Text(strings.permissionBody)
    is AppUpdateState.Failed -> Text(state.reason ?: strings.failedBody)
  }
}

@Preview
@Composable
private fun UpdateDialogAvailablePreview() {
  MaterialTheme(colorScheme = energyLightColorScheme(LocalAppEnergyHue.current)) {
    UpdateDialog(
      state =
        AppUpdateState.Available(
          "2.4.0",
          "## What's Changed\n- **Faster start** and smoother transitions\n- Fixed sync on Wi-Fi changes\n\n**Full Changelog**: https://github.com/raghavsatyadev/CashbackPicker/compare/v2.3.0...v2.4.0",
        ),
      onInstall = {},
      onRetry = {},
      onDismiss = {},
    )
  }
}

@Preview
@Composable
private fun UpdateDialogDownloadingDarkPreview() {
  MaterialTheme(colorScheme = energyDarkColorScheme(LocalAppEnergyHue.current)) {
    Surface {
      UpdateDialog(
        state = AppUpdateState.Downloading("2.4.0", 0.42f),
        onInstall = {},
        onRetry = {},
        onDismiss = {},
      )
    }
  }
}
