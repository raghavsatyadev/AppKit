package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Pure branching graph that returns the ordered sequence of [OnboardingStep]s for the user's
 * current [OnboardingAnswers].
 */
fun interface OnboardingJourneyGraph {
  fun resolveSteps(answers: OnboardingAnswers): List<OnboardingStep>
}

/**
 * Stateful controller for an adaptive branching onboarding flow.
 *
 * Re-evaluates [graph] whenever [answers] change, keeping the active step index in bounds,
 * validating required choices and required setup items before advancing, and tracking navigation
 * direction for expressive slide transitions.
 */
@Stable
class OnboardingFlowState(
  private val graph: OnboardingJourneyGraph,
  initialAnswers: OnboardingAnswers = OnboardingAnswers(),
  private val messages: OnboardingMessages = OnboardingMessages(),
  private val onComplete: (OnboardingAnswers) -> Unit,
) {
  var answers: OnboardingAnswers by mutableStateOf(initialAnswers)
    private set

  private var rawStepIndex: Int by mutableIntStateOf(0)

  /** `+1` when moving forward, `-1` when navigating back. */
  var lastDirection: Int by mutableIntStateOf(1)
    private set

  /** Dynamically resolved step sequence for the current [answers]. */
  val steps: List<OnboardingStep> by derivedStateOf { graph.resolveSteps(answers) }

  /** Total number of steps in the currently resolved path. */
  val stepCount: Int
    get() = steps.size

  /** Current step index, safely clamped when branching shrinks the path. */
  val currentStepIndex: Int
    get() = if (steps.isEmpty()) 0 else rawStepIndex.coerceIn(0, steps.lastIndex)

  /** Currently displayed [OnboardingStep], or `null` if the graph returned no steps. */
  val currentStep: OnboardingStep?
    get() = steps.getOrNull(currentStepIndex)

  /** Normalized `0f..1f` completion fraction across the currently resolved path. */
  val progress: Float
    get() =
      if (steps.isEmpty()) 1f
      else ((currentStepIndex + 1).toFloat() / steps.size.toFloat()).coerceIn(0f, 1f)

  val canGoBack: Boolean
    get() = currentStepIndex > 0

  val isLastStep: Boolean
    get() = steps.isNotEmpty() && currentStepIndex >= steps.lastIndex

  /** True when the current step satisfies all required choices or required setup items. */
  val canAdvance: Boolean
    get() = blockingReason == null

  /** Human-readable reason preventing advancement on the current step, or `null` when ready. */
  val blockingReason: String?
    get() = currentStep?.let { messages.blockingReason(it, answers) }

  /** The step's own request, which takes over the main button until it is granted. */
  internal val pendingPermission: OnboardingStep.PermissionStep?
    get() = (currentStep as? OnboardingStep.PermissionStep)?.takeIf { !it.granted }

  /** Records a choice tap for [stepId] and keeps the active index valid if the path changed. */
  fun selectOption(stepId: String, optionId: String, multiSelect: Boolean = false) {
    answers =
      if (multiSelect) answers.withToggledOption(stepId, optionId)
      else answers.withOption(stepId, optionId)
    clampIndex()
  }

  /** Records a boolean flag under [stepId]. */
  fun setFlag(stepId: String, value: Boolean) {
    answers = answers.withFlag(stepId, value)
    clampIndex()
  }

  /** Records a text entry under [stepId]. */
  fun setText(stepId: String, value: String) {
    answers = answers.withText(stepId, value)
    clampIndex()
  }

  /** Applies an arbitrary immutable update to [answers]. */
  fun updateAnswers(transform: (OnboardingAnswers) -> OnboardingAnswers) {
    answers = transform(answers)
    clampIndex()
  }

  /**
   * Advances to the next step or invokes `onComplete` on the final step. Returns `false` if
   * [canAdvance] is currently false.
   */
  fun advance(): Boolean {
    if (!canAdvance) return false
    if (steps.isEmpty() || isLastStep) {
      onComplete(answers)
      return true
    }
    lastDirection = 1
    rawStepIndex = (currentStepIndex + 1).coerceAtMost(steps.lastIndex)
    return true
  }

  /** Navigates to the previous step. Returns `false` if already on the first step. */
  fun back(): Boolean {
    if (!canGoBack) return false
    lastDirection = -1
    rawStepIndex = (currentStepIndex - 1).coerceAtLeast(0)
    return true
  }

  /** Jumps directly to a step by [stepId] if present in the current resolved path. */
  fun jumpTo(stepId: String): Boolean {
    val targetIndex = steps.indexOfFirst { it.id == stepId }
    if (targetIndex < 0) return false
    lastDirection = if (targetIndex >= currentStepIndex) 1 else -1
    rawStepIndex = targetIndex
    return true
  }

  /** Resets the flow to step 0 and clears recorded answers. */
  fun reset(newAnswers: OnboardingAnswers = OnboardingAnswers()) {
    lastDirection = -1
    answers = newAnswers
    rawStepIndex = 0
  }

  /** Builds a persistable [OnboardingSummary] for [OnboardingPreferences.saveSummary]. */
  fun toSummary(primaryGoalStepId: String? = null, completed: Boolean = true): OnboardingSummary =
    OnboardingSummary(
      hasCompletedOnboarding = completed,
      primaryGoalId = primaryGoalStepId?.let { answers.selectedOption(it) },
      completedStepIds = steps.map { it.id },
      answers = answers.withoutSecrets(),
    )

  /** Returns to a saved position, preferring [stepId] in case the path changed meanwhile. */
  internal fun restoreStep(index: Int, stepId: String) {
    val target =
      steps.indexOfFirst { it.id == stepId }.takeIf { it >= 0 }
        ?: if (steps.isEmpty()) 0 else index.coerceIn(0, steps.lastIndex)
    val missingSecretIndex =
      (0 until target).firstOrNull { i ->
        val step = steps[i] as? OnboardingStep.TextInputStep ?: return@firstOrNull false
        step.fields.any { field ->
          field.secret && field.required && answers.fieldValue(step.id, field).isBlank()
        }
      }
    rawStepIndex = missingSecretIndex ?: target
  }

  private fun clampIndex() {
    if (steps.isNotEmpty() && rawStepIndex > steps.lastIndex) {
      rawStepIndex = steps.lastIndex
    }
  }
}

/**
 * Remembers an [OnboardingFlowState] driven by [graph]. The active step and answers are saveable:
 * they survive configuration changes, and navigation detours when the host keeps saveable state for
 * covered screens (Nav3's `rememberSaveableStateHolderNavEntryDecorator`). Saved answers win over
 * [initialAnswers].
 */
@Composable
fun rememberOnboardingFlowState(
  graph: OnboardingJourneyGraph,
  initialAnswers: OnboardingAnswers = OnboardingAnswers(),
  messages: OnboardingMessages = OnboardingMessages(),
  onComplete: (OnboardingAnswers) -> Unit,
): OnboardingFlowState {
  val latestGraph by rememberUpdatedState(graph)
  val latestOnComplete by rememberUpdatedState(onComplete)
  val create = { answers: OnboardingAnswers ->
    OnboardingFlowState(
      graph = OnboardingJourneyGraph { current -> latestGraph.resolveSteps(current) },
      initialAnswers = answers,
      messages = messages,
      onComplete = { finalAnswers -> latestOnComplete(finalAnswers) },
    )
  }
  return rememberSaveable(saver = onboardingFlowStateSaver(create)) { create(initialAnswers) }
}

/** Convenience overload accepting a lambda [resolveSteps] directly. */
@Composable
fun rememberOnboardingFlowState(
  initialAnswers: OnboardingAnswers = OnboardingAnswers(),
  messages: OnboardingMessages = OnboardingMessages(),
  onComplete: (OnboardingAnswers) -> Unit,
  resolveSteps: (OnboardingAnswers) -> List<OnboardingStep>,
): OnboardingFlowState =
  rememberOnboardingFlowState(
    graph = OnboardingJourneyGraph(resolveSteps),
    initialAnswers = initialAnswers,
    messages = messages,
    onComplete = onComplete,
  )
