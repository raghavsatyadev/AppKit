@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun OnboardingTopBar(
  currentIndex: Int,
  stepCount: Int,
  canGoBack: Boolean,
  labels: OnboardingFlowLabels,
  onBack: () -> Unit,
  onSkip: (() -> Unit)?,
  trailing: (@Composable () -> Unit)?,
  progressBar: (@Composable (currentIndex: Int, stepCount: Int, contentDescription: String, modifier: Modifier) -> Unit)? = null,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (canGoBack) {
      IconButton(onClick = onBack) {
        Icon(imageVector = OnboardingIcons.ArrowBack, contentDescription = labels.back)
      }
    } else {
      Spacer(Modifier.size(48.dp))
    }

    val progressDescription = labels.stepOf(currentIndex + 1, stepCount.coerceAtLeast(1))
    if (progressBar != null) {
      progressBar(currentIndex, stepCount, progressDescription, Modifier.weight(1f))
    } else {
      OnboardingSegmentedProgress(
        currentIndex = currentIndex,
        stepCount = stepCount,
        contentDescription = progressDescription,
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (onSkip != null) {
        TextButton(onClick = onSkip, shapes = ButtonDefaults.shapes()) {
          Text(labels.skip, maxLines = 1, softWrap = false)
        }
      }
      trailing?.invoke()
    }
  }
}

/** Animated segmented progress bar that adapts smoothly as branching changes [stepCount]. */
@Composable
fun OnboardingSegmentedProgress(
  currentIndex: Int,
  stepCount: Int,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val safeCount = stepCount.coerceAtLeast(1)
  Row(
    modifier = modifier.semantics { this.contentDescription = contentDescription },
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(safeCount) { index ->
      val isActive = index == currentIndex
      val isCompleted = index < currentIndex
      val weight by
        animateFloatAsState(
          targetValue = if (isActive) 2.2f else 1f,
          animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
          label = "segmentWeight",
        )
      val barColor by
        animateColorAsState(
          targetValue =
            when {
              isActive -> colors.primary
              isCompleted -> colors.primary.copy(alpha = 0.55f)
              else -> colors.surfaceContainerHighest
            },
          animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
          label = "segmentColor",
        )
      Box(
        modifier =
          Modifier.weight(weight).height(6.dp).clip(RoundedCornerShape(999.dp)).background(barColor)
      )
    }
  }
}

@Composable
internal fun OnboardingBottomBar(
  state: OnboardingFlowState,
  step: OnboardingStep,
  labels: OnboardingFlowLabels,
  onAdvance: () -> Unit,
  primaryButton: (@Composable (label: String, enabled: Boolean, showArrow: Boolean, onClick: () -> Unit) -> Unit)? = null,
) {
  val colors = MaterialTheme.colorScheme
  val permission = state.pendingPermission
  val ctaLabel =
    permission?.actionLabel
      ?: step.primaryActionLabel
      ?: if (state.isLastStep) labels.done else labels.next

  Column(
    modifier =
      Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    val reason = state.blockingReason
    if (!reason.isNullOrBlank() && permission == null) {
      Text(
        text = reason,
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    val onPrimaryClick = permission?.onRequest ?: onAdvance
    val primaryEnabled = permission != null || state.canAdvance
    val showArrow = !state.isLastStep && permission == null
    if (primaryButton != null) {
      primaryButton(ctaLabel, primaryEnabled, showArrow, onPrimaryClick)
    } else {
      Button(
        onClick = onPrimaryClick,
        enabled = primaryEnabled,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(min = 52.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = ctaLabel,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (showArrow) {
            Icon(
              imageVector = OnboardingIcons.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
    if (permission != null && !permission.required) {
      TextButton(onClick = onAdvance, shapes = ButtonDefaults.shapes()) {
        Text(permission.notNowLabel)
      }
    }
  }
}
