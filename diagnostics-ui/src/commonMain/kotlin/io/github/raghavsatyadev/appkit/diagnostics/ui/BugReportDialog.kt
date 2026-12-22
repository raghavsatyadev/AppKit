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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

  AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    onDismissRequest = onDismiss,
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
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          ReportKind.entries.forEach { kind ->
            if (kind == ReportKind.CRASH && draft.crashReport == null) return@forEach
            FilterChip(
              selected = selectedKind == kind,
              onClick = { selectedKindName = kind.name },
              label = { Text(kind.label) },
            )
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Short title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("What happened? (steps to reproduce)") },
          minLines = 3,
          maxLines = 5,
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
          TextButton(onClick = { showPreview = !showPreview }) {
            Text(if (showPreview) "Hide issue preview" else "Preview exact GitHub issue")
          }
          if (showPreview) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHighest,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = payload.fullMarkdown,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                modifier = Modifier.padding(10.dp).heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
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
          OutlinedButton(
            enabled = !loadingLogs,
            onClick = { onCopyReport(payload) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Copy Redacted Report")
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = payload != null && !loadingLogs,
        onClick = { payload?.let(onSubmitGitHub) },
      ) {
        Text("Open GitHub Issue")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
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
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Checkbox(checked = checked, onCheckedChange = null)
    Text(text = label, style = MaterialTheme.typography.bodySmall)
  }
}

@Preview(name = "Bug report light", showBackground = true)
@Composable
private fun BugReportDialogLightPreview() {
  MaterialTheme(colorScheme = lightColorScheme()) {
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
  MaterialTheme(colorScheme = darkColorScheme()) {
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
