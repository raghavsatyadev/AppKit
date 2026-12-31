@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/** Labels for [OnboardingFlowScaffold] and [CompactOnboardingScaffold]. */
data class OnboardingFlowLabels(
  val back: String = "Back",
  val next: String = "Continue",
  val skip: String = "Skip",
  val done: String = "Get started",
  val stepOf: (current: Int, count: Int) -> String = { current, count ->
    "Step $current of $count"
  },
  val required: String = "Required",
  val settingUp: String = "Setting up",
  val completed: String = "Done",
  val skipped: String = "Skipped",
  val needsAttention: String = "Action needed",
  /** Spoken by screen readers for a task that has not begun. */
  val notStarted: String = "Not started",
  val showSecret: String = "Show",
  val hideSecret: String = "Hide",
)

/** Labels of the surrounding scaffold, for the step bodies. */
internal val LocalOnboardingFlowLabels = staticCompositionLocalOf { OnboardingFlowLabels() }

/**
 * Adaptive Material 3 Expressive onboarding scaffold driven by [OnboardingFlowState].
 *
 * - Wide screens (`>= 720.dp`): media stage on the left and step content on the right, or one
 *   centred column when the step has no media.
 * - Phones (`< 720.dp`): hero media stage on top, scrollable content below, and anchored action
 *   bar.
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
  progressBar: (@Composable (currentIndex: Int, stepCount: Int, contentDescription: String, modifier: Modifier) -> Unit)? = null,
  primaryButton: (@Composable (label: String, enabled: Boolean, showArrow: Boolean, onClick: () -> Unit) -> Unit)? = null,
) {
  LaunchedEffect(Unit) { DiagnosticsManager.deferConsentPrompt() }
  val step = state.currentStep ?: return
  val haptics = rememberAppHaptics()
  val motionOn = animationsEnabled()

  val appHue = LocalAppEnergyHue.current
  EnergyScaffold(
    // Keeps the button and the focused text box above the keyboard.
    modifier = modifier.imePadding(),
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
        progressBar = progressBar,
      )
    },
    bottomBar = {
      OnboardingBottomBar(
        state = state,
        step = step,
        labels = labels,
        primaryButton = primaryButton,
        onAdvance = {
          if (state.isLastStep) haptics.confirm() else haptics.tick()
          state.advance()
        },
      )
    },
  ) { innerPadding ->
    StageLight(hue = { appHue }, gain = { 0.85f })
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
            fadeIn(androidx.compose.animation.core.snap()) togetherWith
              fadeOut(androidx.compose.animation.core.snap())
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
          CompositionLocalProvider(LocalOnboardingFlowLabels provides labels) {
            WideOnboardingPane(step = activeStep, state = state)
          }
        } else {
          CompositionLocalProvider(LocalOnboardingFlowLabels provides labels) {
            PhoneOnboardingPane(step = activeStep, state = state)
          }
        }
      }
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
                  value =
                    if (answers.selectedOption("goal") == "sync") "Paired devices" else "Solo",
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

@Preview(
  name = "Onboarding flow desktop dark",
  showBackground = true,
  widthDp = 960,
  heightDp = 640,
)
@Composable
private fun OnboardingFlowDesktopDarkPreview() {
  PreviewHost(darkTheme = true) { SampleAdaptiveOnboarding() }
}
