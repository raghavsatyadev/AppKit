package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties

@Composable
fun DiagnosticsConsentDialog(
  appName: String,
  onEnable: () -> Unit,
  onDecline: () -> Unit,
) {
  AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties =
        DialogProperties(
          usePlatformDefaultWidth = false,
          dismissOnBackPress = false,
          dismissOnClickOutside = false,
        ),
    onDismissRequest = onDecline,
    title = { Text("Keep logs on this device?") },
    text = {
      Column {
        Text(
          text =
            "$appName can keep crash details and recent activity, so you can add them to a bug " +
              "report.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text =
            "Nothing is sent unless you send a report, and you see it first. You can change this " +
              "or clear the logs in Settings.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(onClick = onEnable) {
        Text("Keep logs")
      }
    },
    dismissButton = {
      TextButton(onClick = onDecline) {
        Text("Not now")
      }
    },
  )
}
