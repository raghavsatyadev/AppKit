@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun PhoneOnboardingPane(
  step: OnboardingStep,
  state: OnboardingFlowState,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (step.media != null) {
      OnboardingMediaStage(
        media = step.media!!,
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().height(210.dp),
      )
    }
    Column(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(if (step.media == null) 24.dp else 16.dp),
    ) {
      OnboardingStepHeader(step = step)
      OnboardingStepBody(step = step, state = state)
    }
  }
}

@Composable
internal fun WideOnboardingPane(
  step: OnboardingStep,
  state: OnboardingFlowState,
) {
  if (step.media == null) {
    // One readable column whose edges line up with the main button below it.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(
        modifier =
          Modifier.widthIn(max = 584.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
      ) {
        OnboardingStepHeader(step = step)
        OnboardingStepBody(step = step, state = state)
      }
    }
    return
  }
  Row(
    modifier =
      Modifier.widthIn(max = 1120.dp).fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(32.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    OnboardingMediaStage(
      media = step.media!!,
      modifier = Modifier.weight(0.45f).fillMaxHeight().padding(vertical = 8.dp),
    )
    Column(
      modifier =
        Modifier.weight(0.55f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
      OnboardingStepHeader(step = step)
      OnboardingStepBody(step = step, state = state)
    }
  }
}

@Composable
internal fun OnboardingStepHeader(step: OnboardingStep, compact: Boolean = false) {
  val colors = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (!step.eyebrow.isNullOrBlank()) {
      Text(
        text = step.eyebrow!!,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = colors.primary,
      )
    }
    Text(
      text = step.title,
      style =
        if (compact) MaterialTheme.typography.titleMedium
        else MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.SemiBold,
      color = colors.onSurface,
      modifier = Modifier.semantics { heading() },
    )
    if (step.subtitle.isNotBlank()) {
      Text(
        text = step.subtitle,
        style =
          if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
        color = colors.onSurfaceVariant,
      )
    }
  }
}
