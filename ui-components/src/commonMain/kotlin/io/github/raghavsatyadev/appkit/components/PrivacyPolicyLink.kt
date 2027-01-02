package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton

/** The hosted policy page of [product] on the portfolio site, the same address as in the stores. */
fun privacyPolicyUrl(product: String): String =
  "https://raghavsatyadev.github.io/projects/$product/privacy/"

/** Opens the privacy policy at [url] in the browser; reports failures via [onOpenUrlFailed]. */
@Composable
fun PrivacyPolicyLink(
  url: String,
  modifier: Modifier = Modifier,
  label: String = "Privacy policy",
  onOpenUrlFailed: ((String, Throwable) -> Unit)? = null,
) {
  val uriHandler = LocalUriHandler.current
  EnergyGhostButton(
    onClick = {
      try {
        uriHandler.openUri(url)
      } catch (t: Throwable) {
        println("AppKit: failed to open privacy policy URL ($url): ${t.message}")
        onOpenUrlFailed?.invoke(url, t)
      }
    },
    modifier = modifier,
  ) {
    Icon(AppKitIcons.OpenInNew, null, Modifier.size(18.dp))
    Spacer(Modifier.size(8.dp))
    Text(label)
  }
}

@Preview(name = "Privacy link", showBackground = true)
@Composable
private fun PrivacyPolicyLinkPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    PrivacyPolicyLink(privacyPolicyUrl("jobfinder"))
  }
}
