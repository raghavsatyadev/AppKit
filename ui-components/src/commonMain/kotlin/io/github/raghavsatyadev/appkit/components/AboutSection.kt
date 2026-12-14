package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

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
  extra: (@Composable () -> Unit)? = null,
) {
  val uri = LocalUriHandler.current
  val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)
  Column(modifier) {
    Text(
      labels.title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
    if (versionName != null) {
      ListItem(
        headlineContent = { Text(labels.version) },
        supportingContent = { Text(versionName) },
        leadingContent = { Icon(AppKitIcons.Info, null) },
        colors = transparent,
      )
    }
    ListItem(
      headlineContent = { Text(labels.privacyPolicy) },
      supportingContent = { Text(labels.privacyPolicyHint) },
      trailingContent = { Icon(AppKitIcons.OpenInNew, null) },
      modifier =
        Modifier.fillMaxWidth().clickable(role = Role.Button) {
          try { uri.openUri(privacyPolicyUrl) } catch (_: Exception) {}
        },
      colors = transparent,
    )
    if (onCheckForUpdates != null) {
      ListItem(
        headlineContent = { Text(labels.checkForUpdates) },
        trailingContent = { Icon(AppKitIcons.ChevronRight, null) },
        modifier =
          Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onCheckForUpdates),
        colors = transparent,
      )
    }
    extra?.invoke()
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
