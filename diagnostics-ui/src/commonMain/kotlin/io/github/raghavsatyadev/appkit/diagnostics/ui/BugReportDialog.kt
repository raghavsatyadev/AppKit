package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.diagnostics.BugReportDraft
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.GitHubIssuePayload
import io.github.raghavsatyadev.appkit.diagnostics.ReportKind
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyCheckbox
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BugReportDialog(
  draft: BugReportDraft,
  logsOptedIn: Boolean,
  onSubmitGitHub: (GitHubIssuePayload) -> Unit,
  onCopyReport: (GitHubIssuePayload) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedKindName by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(draft.kind.name)
    }
  val selectedKind = ReportKind.entries.firstOrNull { it.name == selectedKindName } ?: draft.kind
  var title by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(draft.initialTitle)
    }
  var description by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(draft.initialDescription)
    }
  var includeDeviceInfo by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(true)
    }
  var includeCrashTrace by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(draft.crashReport != null)
    }
  var includeLogs by
    rememberSaveable(draft.kind, draft.initialTitle, draft.initialDescription) {
      mutableStateOf(logsOptedIn && draft.crashReport != null)
    }
  var showPreview by remember { mutableStateOf(false) }
  var recentLogs by remember(draft, logsOptedIn) { mutableStateOf<List<String>>(emptyList()) }
  var logsLoaded by remember(draft, logsOptedIn) { mutableStateOf(false) }

  LaunchedEffect(draft, logsOptedIn, includeLogs) {
    if (logsOptedIn && includeLogs && !logsLoaded) {
      recentLogs = withContext(Dispatchers.Default) { DiagnosticsManager.recentRedactedLogs() }
      logsLoaded = true
    }
  }
  val loadingLogs = logsOptedIn && includeLogs && !logsLoaded

  val payload =
    remember(selectedKind, title, description, draft.crashReport, includeDeviceInfo, includeCrashTrace, includeLogs, recentLogs) {
      DiagnosticsManager.buildIssuePayloadWithLogs(
        kind = selectedKind,
        title = title,
        userDescription = description,
        crashReport = draft.crashReport,
        includeDeviceInfo = includeDeviceInfo,
        includeCrashTrace = includeCrashTrace,
        includeLogs = includeLogs,
        recentLogs = recentLogs,
      )
    }

  val hue = LocalAppEnergyHue.current
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    onDismissRequest = onDismiss,
    hue = hue,
    title = { Text("Report Bug or Feedback") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "Everything stays local until you tap Open GitHub Issue. Paths, emails, LAN IPs, and tokens are redacted.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReportKind.entries.forEach { kind ->
            if (kind == ReportKind.CRASH && draft.crashReport == null) return@forEach
            EnergyChip(
              selected = selectedKind == kind,
              onClick = { selectedKindName = kind.name },
              hue = hue,
              role = Role.RadioButton,
              label = { Text(kind.label) },
            )
          }
        }

        EnergyTextField(
          value = title,
          onValueChange = { title = it },
          label = "Short title",
          singleLine = true,
          hue = hue,
          modifier = Modifier.fillMaxWidth(),
        )

        EnergyTextField(
          value = description,
          onValueChange = { description = it },
          label = "What happened? (steps to reproduce)",
          singleLine = false,
          minLines = 3,
          maxLines = 5,
          hue = hue,
          modifier = Modifier.fillMaxWidth(),
        )

        CheckboxRow(
          label = "Include app version & OS info",
          checked = includeDeviceInfo,
          onCheckedChange = { includeDeviceInfo = it },
        )

        if (draft.crashReport != null) {
          CheckboxRow(
            label = "Include redacted crash stack trace",
            checked = includeCrashTrace,
            onCheckedChange = { includeCrashTrace = it },
          )
        }

        if (logsOptedIn) {
          CheckboxRow(
            label = "Include recent local logs (redacted)",
            checked = includeLogs,
            onCheckedChange = { includeLogs = it },
          )
        } else {
          Text(
            text = "Local diagnostic logging is off (opt-in in Settings to attach logs).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (payload != null) {
          EnergyGhostButton(onClick = { showPreview = !showPreview }, hue = hue) {
            Text(if (showPreview) "Hide issue preview" else "Preview exact GitHub issue")
          }
          if (showPreview) {
            GlassPanel(
              color = MaterialTheme.colorScheme.surfaceContainerHighest,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = payload.fullMarkdown,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          if (payload.wasTruncated) {
            Text(
              text = "Note: Full logs exceed URL length and will also be copied to your clipboard for pasting.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(Modifier.height(2.dp))
          EnergySecondaryButton(
            enabled = !loadingLogs,
            onClick = { onCopyReport(payload) },
            hue = hue,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Copy Redacted Report")
          }
        }
      }
    },
    confirmButton = {
      EnergyButton(
        enabled = payload != null && !loadingLogs,
        onClick = { payload?.let(onSubmitGitHub) },
        hue = hue,
      ) {
        Text("Open GitHub Issue")
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = onDismiss, hue = hue) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun CheckboxRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Checkbox)
        .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    EnergyCheckbox(checked = checked, onCheckedChange = null)
    Text(text = label, style = MaterialTheme.typography.bodySmall)
  }
}

@Preview(name = "Bug report light", showBackground = true)
@Composable
private fun BugReportDialogLightPreview() {
  MaterialTheme(colorScheme = energyLightColorScheme(LocalAppEnergyHue.current)) {
    Surface {
      BugReportDialog(
        draft = BugReportDraft(ReportKind.BUG, "Button misaligned", "Seen on settings screen."),
        logsOptedIn = true,
        onSubmitGitHub = {},
        onCopyReport = {},
        onDismiss = {},
      )
    }
  }
}

@Preview(name = "Bug report dark", showBackground = true)
@Composable
private fun BugReportDialogDarkPreview() {
  MaterialTheme(colorScheme = energyDarkColorScheme(LocalAppEnergyHue.current)) {
    Surface {
      BugReportDialog(
        draft = BugReportDraft(ReportKind.FEEDBACK),
        logsOptedIn = false,
        onSubmitGitHub = {},
        onCopyReport = {},
        onDismiss = {},
      )
    }
  }
}
