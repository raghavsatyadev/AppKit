@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.StatusPill
import io.github.raghavsatyadev.appkit.components.StatusTone
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics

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
  val haptics = rememberAppHaptics()
  val isDone = item.status is OnboardingSetupStatus.Completed
  val narrow = isNarrowWindow()

  Surface(
    modifier =
      Modifier.fillMaxWidth().animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
    shape = RoundedCornerShape(22.dp),
    color = if (isDone) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerLow,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when (item.status) {
            is OnboardingSetupStatus.Completed -> colors.primary.copy(alpha = 0.45f)
            is OnboardingSetupStatus.NeedsAttention -> colors.error.copy(alpha = 0.65f)
            else -> colors.outlineVariant
          },
      ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (item.icon != null && !narrow) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (isDone) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = item.icon,
              contentDescription = null,
              tint = if (isDone) colors.primary else colors.onSurfaceVariant,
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
              Text(
                text = LocalOnboardingFlowLabels.current.required,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
              )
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
          Button(
            onClick = {
              haptics.tick()
              item.onAction()
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(item.actionLabel)
          }
        } else {
          FilledTonalButton(
            onClick = {
              haptics.tick()
              item.onAction()
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(item.actionLabel)
          }
        }
      }
    }
  }
}

/**
 * True on a watch or at a large font size, where an icon and a pill beside the text leave it no
 * width.
 */
@Composable
private fun isNarrowWindow(): Boolean {
  val widthPx = LocalWindowInfo.current.containerSize.width
  val density = LocalDensity.current
  return widthPx > 0 && with(density) { widthPx.toDp() } / density.fontScale < 280.dp
}

@Composable
private fun OnboardingSetupStatusPill(status: OnboardingSetupStatus) {
  val labels = LocalOnboardingFlowLabels.current
  val (label, tone) =
    when (status) {
      // The button already says what can be done, and an optional item is not waiting on anyone.
      OnboardingSetupStatus.Pending -> return
      OnboardingSetupStatus.InProgress -> labels.settingUp to StatusTone.Active
      OnboardingSetupStatus.Completed -> labels.completed to StatusTone.Positive
      OnboardingSetupStatus.Skipped -> labels.skipped to StatusTone.Muted
      is OnboardingSetupStatus.NeedsAttention -> labels.needsAttention to StatusTone.Negative
    }
  StatusPill(text = label, tone = tone)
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
