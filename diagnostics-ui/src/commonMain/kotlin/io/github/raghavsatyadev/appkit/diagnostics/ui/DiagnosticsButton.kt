@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.appkit.diagnostics.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * A top-bar icon button that opens the opt-in diagnostics switch and the bug report entry point
 * ([DiagnosticsSettingsSection]) in a dialog. The tooltip and the button's spoken name are
 * [label]; pass translated strings from the app.
 */
@Composable
fun DiagnosticsButton(
  modifier: Modifier = Modifier,
  label: String = "Diagnostics & feedback",
  closeLabel: String = "Close",
  tooltipPosition: TooltipAnchorPosition = TooltipAnchorPosition.Below,
) {
  var open by remember { mutableStateOf(false) }
  TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(tooltipPosition),
    tooltip = { PlainTooltip { Text(label) } },
    state = rememberTooltipState(),
    modifier = modifier,
  ) {
    IconButton(onClick = { open = true }, shapes = IconButtonDefaults.shapes()) {
      Icon(BugReportIcon, contentDescription = label)
    }
  }
  if (open) {
    AlertDialog(
      onDismissRequest = { open = false },
      confirmButton = { TextButton(onClick = { open = false }) { Text(closeLabel) } },
      text = { DiagnosticsSettingsSection() },
    )
  }
}

/** A rounded outline bug, drawn in code so the library ships no drawable resources. */
val BugReportIcon: ImageVector by lazy {
  ImageVector.Builder(
      name = "BugReport",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    )
    .path(
      fill = null,
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 2f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round,
    ) {
      // Body.
      moveTo(12f, 20f)
      curveTo(9.2f, 20f, 7f, 17.8f, 7f, 15f)
      verticalLineTo(11f)
      curveTo(7f, 9.3f, 8.3f, 8f, 10f, 8f)
      horizontalLineTo(14f)
      curveTo(15.7f, 8f, 17f, 9.3f, 17f, 11f)
      verticalLineTo(15f)
      curveTo(17f, 17.8f, 14.8f, 20f, 12f, 20f)
      close()
      // Head and feelers.
      moveTo(9f, 8f)
      verticalLineTo(7f)
      arcToRelative(3f, 3f, 0f, false, true, 6f, 0f)
      verticalLineTo(8f)
      moveTo(9.5f, 4.5f)
      lineTo(8f, 3f)
      moveTo(14.5f, 4.5f)
      lineTo(16f, 3f)
      // Legs.
      moveTo(7f, 12f)
      horizontalLineTo(4f)
      moveTo(17f, 12f)
      horizontalLineTo(20f)
      moveTo(7f, 16f)
      lineTo(4.5f, 18f)
      moveTo(17f, 16f)
      lineTo(19.5f, 18f)
      moveTo(12f, 12f)
      verticalLineTo(16f)
    }
    .build()
}

@Preview(name = "Diagnostics button light", showBackground = true)
@Composable
private fun DiagnosticsButtonLightPreview() {
  MaterialTheme(colorScheme = lightColorScheme()) { Surface { DiagnosticsButton() } }
}

@Preview(name = "Diagnostics button dark", showBackground = true)
@Composable
private fun DiagnosticsButtonDarkPreview() {
  MaterialTheme(colorScheme = darkColorScheme()) { Surface { DiagnosticsButton() } }
}
