package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.GitHubIssuePayload
import kotlinx.coroutines.delay

private const val CONSENT_PROMPT_DELAY_MS = 1_500L

/**
 * Drop-in host composable that displays the opt-in consent prompt, pending crash dialog, and
 * manual bug/feedback dialog whenever active in [DiagnosticsManager].
 */
@Composable
fun DiagnosticsHost(
  onSafeReset: (() -> Unit)? = null,
  onSubmitGitHubOverride: ((GitHubIssuePayload) -> Unit)? = null,
) {
  val state by DiagnosticsManager.state.collectAsState()
  val appName = DiagnosticsManager.currentConfig()?.appName ?: "This app"

  if (state.showConsentPrompt) {
    // Gives a setup guide time to appear and hold the prompt back, so it never flashes over it.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
      delay(CONSENT_PROMPT_DELAY_MS)
      settled = true
    }
    if (!settled) return
    DiagnosticsConsentDialog(
      appName = appName,
      onEnable = { DiagnosticsManager.setOptIn(true) },
      onDecline = { DiagnosticsManager.dismissConsentPrompt() },
    )
    return
  }

  val crash = state.pendingCrash
  if (crash != null) {
    CrashReportDialog(
      appName = appName,
      crashReport = crash,
      onReportOnGitHub = { DiagnosticsManager.promotePendingCrashToBugReport() },
      onCopyTrace = {
        DiagnosticsManager.buildIssuePayload(
          kind = io.github.raghavsatyadev.appkit.diagnostics.ReportKind.CRASH,
          title = "[Crash] ${crash.summary.take(80)}",
          userDescription = "",
          crashReport = crash,
          includeDeviceInfo = true,
          includeCrashTrace = true,
          includeLogs = state.isEnabled,
        )?.let { DiagnosticsManager.copyReportToClipboard(it) }
      },
      onDismissAndDelete = { DiagnosticsManager.dismissAndDeletePendingCrash() },
      onSafeReset = onSafeReset,
    )
    return
  }

  val draft = state.activeBugReport
  if (draft != null) {
    BugReportDialog(
      draft = draft,
      logsOptedIn = state.isEnabled,
      onSubmitGitHub = { payload ->
        if (onSubmitGitHubOverride != null) {
          onSubmitGitHubOverride(payload)
        } else {
          DiagnosticsManager.submitToGitHub(payload)
        }
      },
      onCopyReport = { DiagnosticsManager.copyReportToClipboard(it) },
      onDismiss = { DiagnosticsManager.closeBugReport() },
    )
  }
}
