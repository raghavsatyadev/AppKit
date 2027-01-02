package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyRow
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel

/** One row of [RelatedAppsSection]. [androidPackage] is null for apps without an Android build. */
data class RelatedAppItem(
  val id: String,
  val name: String,
  val subtitle: String,
  val url: String,
  val androidPackage: String? = null,
)

/** The sibling apps an app can point to; each passes the ones it works well with. */
object EcosystemApps {
  val ReleaseDeck =
    RelatedAppItem(
      id = "releasedeck",
      name = "ReleaseDeck",
      subtitle = "Keep GitHub-released apps updated in one list",
      url = "https://github.com/raghavsatyadev/ReleaseDeck",
      androidPackage = "io.github.raghavsatyadev.releasedeck",
    )
  val OpenPlayer =
    RelatedAppItem(
      id = "openplayer",
      name = "OpenPlayer",
      subtitle = "Offline-first Android music player for local and self-hosted libraries",
      url = "https://github.com/raghavsatyadev/OpenPlayer",
      androidPackage = "io.github.raghavsatyadev.openplayer",
    )
  val OpenEQ =
    RelatedAppItem(
      id = "openeq",
      name = "OpenEQ",
      subtitle = "Parametric EQ studio for IEMs and USB, Bluetooth, or LAN DACs",
      url = "https://github.com/raghavsatyadev/OpenEQ",
      androidPackage = "io.github.raghavsatyadev.openeq",
    )
  val MediaServerSetupKit =
    RelatedAppItem(
      id = "media-server-setup-kit",
      name = "MediaServerSetupKit",
      subtitle = "Local-network home media server setup for Windows and Android",
      url = "https://github.com/raghavsatyadev/media-server-setup-kit",
    )
  val WardenPlus =
    RelatedAppItem(
      id = "wardenplus",
      name = "WardenPlus",
      subtitle = "Temporarily hides USB debugging when banking apps open",
      url = "https://github.com/raghavsatyadev/WardenPlus",
      androidPackage = "io.github.raghavsatyadev.wardenplus",
    )
  val DeskDeck =
    RelatedAppItem(
      id = "deskdeck",
      name = "DeskDeck",
      subtitle = "Wake, unlock, and launch Windows apps from your phone over Wi-Fi",
      url = "https://github.com/raghavsatyadev/DeskDeck",
    )
  val PhoneBackup =
    RelatedAppItem(
      id = "phonebackup",
      name = "PhoneBackup",
      subtitle = "Back up Android folders to your PC over Wi-Fi or USB",
      url = "https://github.com/raghavsatyadev/PhoneBackup",
      androidPackage = "io.github.raghavsatyadev.phonebackup",
    )
  val DashLink =
    RelatedAppItem(
      id = "dashlink",
      name = "DashLink",
      subtitle = "Turn a spare Android phone into a local-network dashcam",
      url = "https://github.com/raghavsatyadev/DashLink",
      androidPackage = "io.github.raghavsatyadev.dashlink",
    )
  val JobFinder =
    RelatedAppItem(
      id = "jobfinder",
      name = "JobFinder",
      subtitle = "Local-AI job watcher with desktop server and Android companion",
      url = "https://github.com/raghavsatyadev/JobFinder",
      androidPackage = "io.github.raghavsatyadev.jobfinder",
    )
  val TVFreedom =
    RelatedAppItem(
      id = "tvfreedom",
      name = "TVFreedom",
      subtitle = "Disable ads and bloat on Android TV or Google TV from your phone",
      url = "https://github.com/raghavsatyadev/TVFreedom",
      androidPackage = "io.github.raghavsatyadev.tvfreedom",
    )
  val GrammarFix =
    RelatedAppItem(
      id = "grammarfix",
      name = "GrammarFix",
      subtitle = "On-device text check and rewrite in any Android app",
      url = "https://github.com/raghavsatyadev/GrammarFix",
      androidPackage = "io.github.raghavsatyadev.grammarfix",
    )
  val AndroidWorld =
    RelatedAppItem(
      id = "androidworld",
      name = "AndroidWorld",
      subtitle = "Desktop Android device manager with local MCP server",
      url = "https://github.com/raghavsatyadev/AndroidWorld",
    )
  val BulkYoutubeSearch =
    RelatedAppItem(
      id = "bulkyoutubesearch",
      name = "BulkYoutubeSearch",
      subtitle = "Find and review YouTube videos for a list of songs",
      url = "https://github.com/raghavsatyadev/BulkYoutubeSearch",
      androidPackage = "io.github.raghavsatyadev.bys",
    )
}

/**
 * Links to sibling apps at the end of a settings list. A tap calls [onOpenApp] when given (for
 * example to launch an installed app), else opens the item's page. Shows nothing for an empty list.
 */
@Composable
fun RelatedAppsSection(
  apps: List<RelatedAppItem>,
  modifier: Modifier = Modifier,
  title: String = "Works well with",
  onOpenApp: ((RelatedAppItem) -> Unit)? = null,
  onOpenUrlFailed: ((String, Throwable) -> Unit)? = null,
) {
  if (apps.isEmpty()) return
  val uri = LocalUriHandler.current
  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
      if (title.isNotBlank()) {
        EnergySectionHeader(
          title = title,
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        )
      }
      apps.forEachIndexed { idx, app ->
        if (idx > 0) EnergyDivider(Modifier.padding(horizontal = 16.dp))
        EnergyRow(
          title = app.name,
          subtitle = app.subtitle,
          trailing = {
            Icon(
              AppKitIcons.OpenInNew,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          },
          onClick = {
            if (onOpenApp != null) {
              onOpenApp(app)
            } else {
              try {
                uri.openUri(app.url)
              } catch (t: Throwable) {
                println("AppKit: failed to open related app URL (${app.url}): ${t.message}")
                onOpenUrlFailed?.invoke(app.url, t)
              }
            }
          },
        )
      }
    }
  }
}

@Preview(name = "Related apps light", showBackground = true)
@Composable
private fun RelatedAppsSectionLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    RelatedAppsSection(listOf(EcosystemApps.OpenEQ, EcosystemApps.MediaServerSetupKit))
  }
}

@Preview(name = "Related apps dark", showBackground = true)
@Composable
private fun RelatedAppsSectionDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    RelatedAppsSection(listOf(EcosystemApps.OpenPlayer, EcosystemApps.ReleaseDeck))
  }
}
