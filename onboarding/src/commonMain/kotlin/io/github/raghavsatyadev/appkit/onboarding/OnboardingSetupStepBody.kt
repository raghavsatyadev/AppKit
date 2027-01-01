@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyMotionSpecs
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy

/** In-flow setup checklist cards for [OnboardingStep.SetupStep]. */
@Composable
fun OnboardingSetupStepBody(
  step: OnboardingStep.SetupStep,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    step.items.forEach { item -> OnboardingSetupItemCard(item = item) }
  }
}

@Composable
internal fun OnboardingSetupItemCard(item: OnboardingSetupItem) {
  val colors = MaterialTheme.colorScheme
  val appHue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  val haptics = rememberAppHaptics()
  val isDone = item.status is OnboardingSetupStatus.Completed
  val isBusy = item.status is OnboardingSetupStatus.InProgress
  val isAttention = item.status is OnboardingSetupStatus.NeedsAttention
  val fontScale = LocalDensity.current.fontScale

  val cardHue =
    when {
      isDone -> EnergyHue.Emerald
      isAttention -> EnergyHue.Coral
      else -> null
    }

  GlassPanel(
    modifier = Modifier.fillMaxWidth().animateContentSize(EnergyMotionSpecs.spatial(fast = true)),
    shape = RoundedCornerShape(22.dp),
    hue = cardHue,
    glow = { if (cardHue != null) 0.55f else 0f },
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val narrow = maxWidth / fontScale < 280.dp
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (item.icon != null && !narrow) {
            val iconHue = cardHue ?: appHue
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(iconHue.core.copy(alpha = if (dark) 0.20f else 0.12f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = if (dark) iconHue.darkInk else iconHue.ink,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
              itemVerticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
              )
              if (item.required && !isDone) {
                EnergyBadge(hue = appHue) {
                  Text(
                    text = LocalOnboardingFlowLabels.current.required,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
            }
            Text(
              text = item.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )
            if (narrow) {
              OnboardingSetupStatusPill(status = item.status)
            }
          }
          if (!narrow) {
            OnboardingSetupStatusPill(status = item.status)
          }
        }

        val attentionMessage = (item.status as? OnboardingSetupStatus.NeedsAttention)?.message
        val note = attentionMessage ?: item.helperHint
        if (!note.isNullOrBlank()) {
          Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = if (attentionMessage != null) colors.error else colors.onSurfaceVariant,
          )
        }

        if (!isDone) {
          if (item.required) {
            EnergyButton(
              onClick = {
                haptics.tick()
                item.onAction()
              },
              enabled = !isBusy,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(item.actionLabel)
            }
          } else {
            EnergySecondaryButton(
              onClick = {
                haptics.tick()
                item.onAction()
              },
              enabled = !isBusy,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(item.actionLabel)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingSetupStatusPill(status: OnboardingSetupStatus) {
  val labels = LocalOnboardingFlowLabels.current
  val appHue = LocalAppEnergyHue.current
  val (label, hue) =
    when (status) {
      OnboardingSetupStatus.Pending -> return
      OnboardingSetupStatus.InProgress -> labels.settingUp to appHue
      OnboardingSetupStatus.Completed -> labels.completed to EnergyHue.Emerald
      OnboardingSetupStatus.Skipped -> labels.skipped to null
      is OnboardingSetupStatus.NeedsAttention -> labels.needsAttention to EnergyHue.Coral
    }
  EnergyBadge(hue = hue) { Text(label, maxLines = 1, softWrap = false) }
}

@Preview(name = "Setup step light", showBackground = true)
@Composable
private fun OnboardingSetupStepLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    OnboardingSetupStepBody(
      step =
        OnboardingStep.SetupStep(
          id = "setup",
          title = "Quick setup",
          subtitle = "Grant prerequisites in-flow.",
          items =
            listOf(
              OnboardingSetupItem(
                id = "perm",
                title = "Local network access",
                subtitle = "Discovers your desktop companion automatically.",
                actionLabel = "Grant permission",
                status = OnboardingSetupStatus.Pending,
                required = true,
                icon = OnboardingIcons.Shield,
                onAction = {},
              ),
              OnboardingSetupItem(
                id = "notif",
                title = "Status alerts",
                subtitle = "Notifies you when transfers finish.",
                actionLabel = "Enable",
                status = OnboardingSetupStatus.Completed,
                onAction = {},
              ),
            ),
        ),
      modifier = Modifier.padding(16.dp),
    )
  }
}
