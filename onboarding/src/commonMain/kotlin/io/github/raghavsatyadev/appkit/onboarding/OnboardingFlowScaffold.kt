@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/** Labels for [OnboardingFlowScaffold] and [CompactOnboardingScaffold]. */
data class OnboardingFlowLabels(
  val back: String = "Back",
  val next: String = "Continue",
  val skip: String = "Skip",
  val done: String = "Get started",
  val stepOf: (current: Int, count: Int) -> String = { current, count -> "Step $current of $count" },
)

/**
 * Adaptive Material 3 Expressive onboarding scaffold driven by [OnboardingFlowState].
 *
 * - Wide screens (`>= 720.dp`): two-pane split with the media stage on the left and step content +
 *   actions on the right.
 * - Phones (`< 720.dp`): hero media stage on top, scrollable content below, and anchored action bar.
 * - Animated segmented progress indicator adapts smoothly whenever branching adds or removes steps.
 * - System Back steps to the previous page unless [handleSystemBack] is false.
 */
@Composable
fun OnboardingFlowScaffold(
  state: OnboardingFlowState,
  modifier: Modifier = Modifier,
  labels: OnboardingFlowLabels = OnboardingFlowLabels(),
  onSkip: (() -> Unit)? = null,
  handleSystemBack: Boolean = true,
  topBarTrailing: (@Composable () -> Unit)? = null,
) {
  val step = state.currentStep ?: return
  val haptics = rememberAppHaptics()
  val motionOn = animationsEnabled()

  Scaffold(
    modifier = modifier,
    topBar = {
      OnboardingTopBar(
        currentIndex = state.currentStepIndex,
        stepCount = state.stepCount,
        canGoBack = state.canGoBack,
        labels = labels,
        onBack = {
          haptics.tick()
          state.back()
        },
        onSkip =
          if (onSkip != null && !state.isLastStep) {
            {
              haptics.tick()
              onSkip()
            }
          } else null,
        trailing = topBarTrailing,
      )
    },
    bottomBar = {
      OnboardingBottomBar(
        state = state,
        step = step,
        labels = labels,
        onAdvance = {
          if (state.isLastStep) haptics.confirm() else haptics.tick()
          state.advance()
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWide = maxWidth >= 720.dp
      // Subcomposed, so it registers after the host's own Back handlers and answers first.
      if (handleSystemBack) OnboardingSystemBack(state)
      AnimatedContent(
        targetState = step,
        transitionSpec = {
          if (!motionOn) {
            fadeIn() togetherWith fadeOut()
          } else {
            val dir = state.lastDirection
            (slideInHorizontally { fullWidth -> dir * (fullWidth / 4) } + fadeIn()) togetherWith
              (slideOutHorizontally { fullWidth -> -dir * (fullWidth / 4) } + fadeOut())
          }
        },
        contentKey = { it.id },
        label = "onboardingStepTransition",
        modifier = Modifier.fillMaxSize(),
      ) { activeStep ->
        if (isWide) {
          WideOnboardingPane(
            step = activeStep,
            answers = state.answers,
            onSelectOption = state::selectOption,
          )
        } else {
          PhoneOnboardingPane(
            step = activeStep,
            answers = state.answers,
            onSelectOption = state::selectOption,
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingTopBar(
  currentIndex: Int,
  stepCount: Int,
  canGoBack: Boolean,
  labels: OnboardingFlowLabels,
  onBack: () -> Unit,
  onSkip: (() -> Unit)?,
  trailing: (@Composable () -> Unit)?,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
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

    OnboardingSegmentedProgress(
      currentIndex = currentIndex,
      stepCount = stepCount,
      contentDescription = labels.stepOf(currentIndex + 1, stepCount.coerceAtLeast(1)),
      modifier = Modifier.weight(1f),
    )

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
          Modifier.weight(weight)
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(barColor)
      )
    }
  }
}

@Composable
private fun OnboardingBottomBar(
  state: OnboardingFlowState,
  step: OnboardingStep,
  labels: OnboardingFlowLabels,
  onAdvance: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val ctaLabel =
    step.primaryActionLabel ?: if (state.isLastStep) labels.done else labels.next

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    val reason = state.blockingReason
    if (!reason.isNullOrBlank()) {
      Text(
        text = reason,
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    Button(
      onClick = onAdvance,
      enabled = state.canAdvance,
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
        if (!state.isLastStep) {
          Icon(
            imageVector = OnboardingIcons.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PhoneOnboardingPane(
  step: OnboardingStep,
  answers: OnboardingAnswers,
  onSelectOption: (String, String, Boolean) -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      OnboardingStepHeader(step = step)
      OnboardingStepBody(step = step, answers = answers, onSelectOption = onSelectOption)
    }
  }
}

@Composable
private fun WideOnboardingPane(
  step: OnboardingStep,
  answers: OnboardingAnswers,
  onSelectOption: (String, String, Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.widthIn(max = 1120.dp)
        .fillMaxSize()
        .padding(horizontal = 32.dp, vertical = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(32.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (step.media != null) {
      OnboardingMediaStage(
        media = step.media!!,
        modifier = Modifier.weight(0.45f).fillMaxHeight().padding(vertical = 8.dp),
      )
    }
    Column(
      modifier =
        Modifier.weight(if (step.media != null) 0.55f else 1f)
          .fillMaxHeight()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
      OnboardingStepHeader(step = step)
      OnboardingStepBody(step = step, answers = answers, onSelectOption = onSelectOption)
    }
  }
}

@Composable
internal fun OnboardingStepHeader(step: OnboardingStep, compact: Boolean = false) {
  val colors = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (!step.eyebrow.isNullOrBlank()) {
      Text(
        text = step.eyebrow!!.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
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

@Composable
private fun SampleAdaptiveOnboarding() {
  val state =
    rememberOnboardingFlowState(
      initialAnswers = OnboardingAnswers().withOption("goal", "sync"),
      onComplete = {},
    ) { answers ->
      buildList {
        add(
          OnboardingStep.ChoiceStep(
            id = "goal",
            eyebrow = "Welcome",
            title = "Pick your primary setup",
            subtitle = "Your choice adapts the next steps automatically.",
            media =
              OnboardingMedia.Graphic {
                PulsingRadarGraphic(it, centerIcon = OnboardingIcons.Sparkle)
              },
            options =
              listOf(
                OnboardingOption(
                  id = "sync",
                  title = "Connect devices",
                  subtitle = "Pair over Wi-Fi with automatic discovery",
                  icon = OnboardingIcons.Sparkle,
                  badge = "Recommended",
                ),
                OnboardingOption(
                  id = "solo",
                  title = "This device only",
                  subtitle = "Skip pairing and jump right in",
                  icon = OnboardingIcons.Shield,
                ),
              ),
          )
        )
        if (answers.selectedOption("goal") == "sync") {
          add(
            OnboardingStep.SetupStep(
              id = "pair",
              eyebrow = "In-flow setup",
              title = "Ready your connection",
              subtitle = "Complete the prerequisite right here.",
              media = OnboardingMedia.Graphic { DeviceLinkGraphic(it) },
              items =
                listOf(
                  OnboardingSetupItem(
                    id = "lan",
                    title = "Local network",
                    subtitle = "Allows instant discovery on your Wi-Fi.",
                    actionLabel = "Allow access",
                    status = OnboardingSetupStatus.Completed,
                    required = true,
                    onAction = {},
                  )
                ),
            )
          )
        }
        add(
          OnboardingStep.ReadyStep(
            id = "ready",
            eyebrow = "All set",
            title = "Ready to go",
            subtitle = "You can replay this guide anytime from Settings.",
            media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
            summaryItems =
              listOf(
                OnboardingSummaryHighlight(
                  label = "Mode",
                  value = if (answers.selectedOption("goal") == "sync") "Paired devices" else "Solo",
                )
              ),
          )
        )
      }
    }
  OnboardingFlowScaffold(state = state, onSkip = {})
}

@Preview(name = "Onboarding flow phone light", showBackground = true, widthDp = 412, heightDp = 840)
@Composable
private fun OnboardingFlowPhoneLightPreview() {
  PreviewHost(darkTheme = false) { SampleAdaptiveOnboarding() }
}

@Preview(name = "Onboarding flow desktop dark", showBackground = true, widthDp = 960, heightDp = 640)
@Composable
private fun OnboardingFlowDesktopDarkPreview() {
  PreviewHost(darkTheme = true) { SampleAdaptiveOnboarding() }
}
