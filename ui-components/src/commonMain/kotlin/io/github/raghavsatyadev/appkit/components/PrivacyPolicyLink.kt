@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview

/** The hosted policy page of [product] on the portfolio site, the same address as in the stores. */
fun privacyPolicyUrl(product: String): String =
  "https://raghavsatyadev.github.io/projects/$product/privacy/"

/** Opens the privacy policy at [url] in the browser. A missing browser is ignored. */
@Composable
fun PrivacyPolicyLink(
  url: String,
  modifier: Modifier = Modifier,
  label: String = "Privacy policy",
) {
  val uriHandler = LocalUriHandler.current
  TextButton(
    onClick = { try { uriHandler.openUri(url) } catch (_: Exception) {} },
    shapes = ButtonDefaults.shapes(),
    modifier = modifier,
  ) {
    Icon(AppKitIcons.OpenInNew, null, Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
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
