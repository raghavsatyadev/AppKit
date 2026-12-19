@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager

/**
 * Compact onboarding scaffold tuned for Wear OS and very narrow viewports (`< 300.dp`). Uses a
 * single scrollable column, compact hero media, and full-width pill action buttons.
 */
@Composable
fun CompactOnboardingScaffold(
  state: OnboardingFlowState,
  modifier: Modifier = Modifier,
  labels: OnboardingFlowLabels = OnboardingFlowLabels(),
  onSkip: (() -> Unit)? = null,
  handleSystemBack: Boolean = true,
) {
  LaunchedEffect(Unit) { DiagnosticsManager.deferConsentPrompt() }
  val step = state.currentStep ?: return
  val haptics = rememberAppHaptics()
  if (handleSystemBack) OnboardingSystemBack(state)
  val permission = state.pendingPermission
  val ctaLabel =
    permission?.actionLabel
      ?: step.primaryActionLabel
      ?: if (state.isLastStep) labels.done else labels.next

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .systemBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    OnboardingSegmentedProgress(
      currentIndex = state.currentStepIndex,
      stepCount = state.stepCount,
      contentDescription =
        labels.stepOf(state.currentStepIndex + 1, state.stepCount.coerceAtLeast(1)),
      modifier = Modifier.fillMaxWidth(0.7f),
    )

    if (step.media != null) {
      OnboardingMediaStage(
        media = step.media!!,
        compact = true,
        modifier = Modifier.fillMaxWidth().height(92.dp),
      )
    }

    OnboardingStepHeader(step = step, compact = true)

    CompositionLocalProvider(LocalOnboardingFlowLabels provides labels) {
      OnboardingStepBody(step = step, state = state)
    }

    val blockingReason = state.blockingReason
    if (permission == null && !state.canAdvance && !blockingReason.isNullOrBlank()) {
      Text(
        text = blockingReason,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }

    Button(
      onClick = {
        if (state.isLastStep && permission == null) haptics.confirm() else haptics.tick()
        if (permission != null) permission.onRequest() else state.advance()
      },
      enabled = permission != null || state.canAdvance,
      shapes = ButtonDefaults.shapes(),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(ctaLabel)
    }

    if (permission != null && !permission.required) {
      TextButton(
        onClick = {
          haptics.tick()
          state.advance()
        },
        shapes = ButtonDefaults.shapes(),
      ) {
        Text(permission.notNowLabel)
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (state.canGoBack) {
        TextButton(
          onClick = {
            haptics.tick()
            state.back()
          },
          shapes = ButtonDefaults.shapes(),
        ) {
          Text(labels.back)
        }
      }
      if (onSkip != null && !state.isLastStep) {
        TextButton(
          onClick = {
            haptics.tick()
            onSkip()
          },
          shapes = ButtonDefaults.shapes(),
        ) {
          Text(labels.skip)
        }
      }
    }
  }
}

@Preview(
  name = "Compact onboarding Wear dark",
  showBackground = true,
  widthDp = 240,
  heightDp = 320,
)
@Composable
private fun CompactOnboardingWearDarkPreview() {
  PreviewHost(darkTheme = true) {
    val state =
      rememberOnboardingFlowState(onComplete = {}) {
        listOf(
          OnboardingStep.WalkthroughStep(
            id = "wear_intro",
            eyebrow = "Watch setup",
            title = "Remote shutter",
            subtitle = "Tap the watch to snap photos on your phone.",
            media = OnboardingMedia.Graphic { DeviceLinkGraphic(it) },
            primaryActionLabel = "Pair now",
          )
        )
      }
    CompactOnboardingScaffold(state = state, onSkip = {})
  }
}
