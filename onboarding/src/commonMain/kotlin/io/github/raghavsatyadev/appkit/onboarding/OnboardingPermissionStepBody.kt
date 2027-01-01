@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy

/** Read-only rows with an icon, a title and one plain sentence each. */
@Composable
fun OnboardingFeatureList(features: List<OnboardingFeature>, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val hue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
    features.forEach { feature ->
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (feature.icon != null) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(hue.core.copy(alpha = if (dark) 0.20f else 0.12f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = feature.icon,
              contentDescription = null,
              tint = if (dark) hue.darkInk else hue.ink,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = feature.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
          )
          if (feature.description.isNotBlank()) {
            Text(
              text = feature.description,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

/**
 * Why a permission is needed and whether it is granted, for [OnboardingStep.PermissionStep]. The
 * request itself sits on the scaffold's main button.
 */
@Composable
fun OnboardingPermissionStepBody(
  step: OnboardingStep.PermissionStep,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
    OnboardingFeatureList(step.reasons)
    AnimatedVisibility(visible = step.granted) {
      GlassPanel(
        hue = EnergyHue.Emerald,
        glow = { 0.72f },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            OnboardingIcons.Check,
            contentDescription = null,
            tint = if (dark) EnergyHue.Emerald.darkInk else EnergyHue.Emerald.ink,
            modifier = Modifier.size(20.dp),
          )
          Text(step.grantedLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
      }
    }
    if (!step.granted && step.deniedMessage != null) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = step.deniedMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.error,
          modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (step.onOpenSettings != null) {
          EnergySecondaryButton(onClick = step.onOpenSettings) {
            Text(step.settingsLabel)
          }
        }
      }
    }
  }
}

private fun samplePermissionStep(granted: Boolean) =
  OnboardingStep.PermissionStep(
    id = "camera",
    title = "Let the app use your camera",
    subtitle = "It records only while the dashcam screen is on.",
    reasons =
      listOf(
        OnboardingFeature("Video stays here", "Nothing is uploaded.", OnboardingIcons.Shield),
        OnboardingFeature("You start it", "Recording never begins alone.", OnboardingIcons.Play),
      ),
    granted = granted,
    actionLabel = "Allow camera",
    onRequest = {},
    deniedMessage = if (granted) null else "Android will not ask again. Turn it on in Settings.",
    onOpenSettings = {},
  )

@Preview(name = "Permission denied light", showBackground = true)
@Composable
private fun OnboardingPermissionDeniedPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    OnboardingPermissionStepBody(samplePermissionStep(granted = false), Modifier.padding(16.dp))
  }
}

@Preview(name = "Permission granted dark", showBackground = true)
@Composable
private fun OnboardingPermissionGrantedPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    OnboardingPermissionStepBody(samplePermissionStep(granted = true), Modifier.padding(16.dp))
  }
}
