@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** The colour role of a [StatusPill]. */
enum class StatusTone {
  Positive,
  Negative,
  Neutral,
  Active,
  /** Out of the way: archived or otherwise done with. */
  Muted,
}

/** A short state label on a container colour, such as a job or backup status. */
@Composable
fun StatusPill(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val (container: Color, onContainer: Color) =
    when (tone) {
      StatusTone.Positive -> colors.primaryContainer to colors.onPrimaryContainer
      StatusTone.Negative -> colors.errorContainer to colors.onErrorContainer
      StatusTone.Neutral -> colors.tertiaryContainer to colors.onTertiaryContainer
      StatusTone.Active -> colors.secondaryContainer to colors.onSecondaryContainer
      StatusTone.Muted -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
  Surface(
    shape = MaterialTheme.shapes.small,
    color = container,
    contentColor = onContainer,
    modifier = modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
  }
}

@Composable
private fun StatusPillSamples() {
  Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    StatusPill("Done", StatusTone.Positive)
    StatusPill("Failed", StatusTone.Negative)
    StatusPill("Queued", StatusTone.Neutral)
    StatusPill("Running", StatusTone.Active)
    StatusPill("Archived", StatusTone.Muted)
  }
}

@Preview(name = "Status pills light", showBackground = true)
@Composable
private fun StatusPillLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) { StatusPillSamples() }
}

@Preview(name = "Status pills dark", showBackground = true)
@Composable
private fun StatusPillDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) { StatusPillSamples() }
}
