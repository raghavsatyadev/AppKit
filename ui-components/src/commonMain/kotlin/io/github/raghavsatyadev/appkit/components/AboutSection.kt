package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyRow
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue

/** The words [AboutSection] shows; apps pass their translated strings. */
data class AboutLabels(
  val title: String = "About",
  val privacyPolicy: String = "Privacy policy",
  val privacyPolicyHint: String = "What the app stores and sends",
  val checkForUpdates: String = "Check for updates",
  val version: String = "Version",
)

/**
 * "About" at the end of a settings list: the app version, the privacy policy link and, in builds
 * that update themselves, "Check for updates". [extra] adds rows such as diagnostics or licences.
 */
@Composable
fun AboutSection(
  privacyPolicyUrl: String,
  modifier: Modifier = Modifier,
  versionName: String? = null,
  labels: AboutLabels = AboutLabels(),
  onCheckForUpdates: (() -> Unit)? = null,
  onOpenUrlFailed: ((String, Throwable) -> Unit)? = null,
  extra: (@Composable () -> Unit)? = null,
) {
  val uri = LocalUriHandler.current
  val appHue = LocalAppEnergyHue.current
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
  ) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
      if (labels.title.isNotBlank()) {
        EnergySectionHeader(
          title = labels.title,
          hue = appHue,
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        )
      }
      if (versionName != null) {
        EnergyRow(
          title = labels.version,
          subtitle = versionName,
          leading = {
            Icon(
              AppKitIcons.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          },
        )
        EnergyDivider(Modifier.padding(horizontal = 16.dp))
      }
      EnergyRow(
        title = labels.privacyPolicy,
        subtitle = labels.privacyPolicyHint,
        trailing = {
          Icon(
            AppKitIcons.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        },
        onClick = {
          try {
            uri.openUri(privacyPolicyUrl)
          } catch (t: Throwable) {
            println("AppKit: failed to open privacy policy URL ($privacyPolicyUrl): ${t.message}")
            onOpenUrlFailed?.invoke(privacyPolicyUrl, t)
          }
        },
      )
      if (onCheckForUpdates != null) {
        EnergyDivider(Modifier.padding(horizontal = 16.dp))
        EnergyRow(
          title = labels.checkForUpdates,
          trailing = {
            Icon(
              AppKitIcons.ChevronRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          },
          onClick = onCheckForUpdates,
        )
      }
      extra?.invoke()
    }
  }
}

@Preview(name = "About light", showBackground = true)
@Composable
private fun AboutSectionLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    AboutSection(privacyPolicyUrl("phonebackup"), versionName = "1.4.0", onCheckForUpdates = {})
  }
}

@Preview(name = "About dark", showBackground = true)
@Composable
private fun AboutSectionDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    AboutSection(privacyPolicyUrl("phonebackup"), versionName = "1.4.0")
  }
}
