package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.diagnostics.CrashReport
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel

@Composable
fun CrashReportDialog(
  appName: String,
  crashReport: CrashReport,
  onReportOnGitHub: () -> Unit,
  onCopyTrace: () -> Unit,
  onDismissAndDelete: () -> Unit,
  onSafeReset: (() -> Unit)? = null,
) {
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
      ),
    onDismissRequest = onDismissAndDelete,
    hue = EnergyHue.Coral,
    title = {
      Text(
        text = "$appName closed unexpectedly",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "A local crash log was captured from the previous session. Nothing has been uploaded. " +
              "You can review and submit it as a GitHub issue, copy it locally, or delete it.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (crashReport.isCrashLoop) {
          EnergyBadge(hue = EnergyHue.Coral, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Repeated crashes detected within 30 seconds.",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }

        GlassPanel(
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            if (crashReport.formattedTime.isNotBlank()) {
              Text(
                text = crashReport.formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(4.dp))
            }
            Text(
              text = crashReport.summary,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.error,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
            if (crashReport.stackTrace.isNotBlank()) {
              Spacer(Modifier.height(8.dp))
              Text(
                text = crashReport.stackTrace.take(900),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.heightIn(max = 160.dp),
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EnergySecondaryButton(onClick = onCopyTrace, hue = EnergyHue.Coral, modifier = Modifier.weight(1f)) {
            Text("Copy log")
          }
          if (crashReport.isCrashLoop && onSafeReset != null) {
            EnergySecondaryButton(onClick = onSafeReset, hue = EnergyHue.Coral, modifier = Modifier.weight(1f)) {
              Text("Reset cache")
            }
          }
        }
      }
    },
    confirmButton = {
      EnergyButton(onClick = onReportOnGitHub, hue = EnergyHue.Coral) {
        Text("Review & Report")
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = onDismissAndDelete, danger = true) {
        Text("Delete & Dismiss")
      }
    },
  )
}
