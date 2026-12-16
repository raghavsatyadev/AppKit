package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Immutable snapshot of user choices, flags, and free-text entries gathered during an adaptive
 * onboarding journey.
 */
@Immutable
data class OnboardingAnswers(
  val selections: Map<String, Set<String>> = emptyMap(),
  val flags: Map<String, Boolean> = emptyMap(),
  val texts: Map<String, String> = emptyMap(),
) {
  /** First selected option ID for [stepId], or `null` if none is chosen yet. */
  fun selectedOption(stepId: String): String? = selections[stepId]?.firstOrNull()

  /** All selected option IDs for [stepId] (empty if none chosen). */
  fun selectedOptions(stepId: String): Set<String> = selections[stepId].orEmpty()

  /** Boolean flag recorded under [stepId], or [default] when unset. */
  fun flag(stepId: String, default: Boolean = false): Boolean = flags[stepId] ?: default

  /** Text value recorded under [stepId], or `null` when unset. */
  fun text(stepId: String): String? = texts[stepId]

  /** Replaces the selection for [stepId] with a single [optionId]. */
  fun withOption(stepId: String, optionId: String): OnboardingAnswers =
    copy(selections = selections + (stepId to setOf(optionId)))

  /** Toggles [optionId] in the multi-select set for [stepId]. */
  fun withToggledOption(stepId: String, optionId: String): OnboardingAnswers {
    val current = selections[stepId].orEmpty()
    val updated = if (optionId in current) current - optionId else current + optionId
    return copy(selections = selections + (stepId to updated))
  }

  /** Replaces the selection set for [stepId] with [optionIds]. */
  fun withOptions(stepId: String, optionIds: Set<String>): OnboardingAnswers =
    copy(selections = selections + (stepId to optionIds))

  /** Sets a boolean [value] for [stepId]. */
  fun withFlag(stepId: String, value: Boolean): OnboardingAnswers =
    copy(flags = flags + (stepId to value))

  /** Sets a text [value] for [stepId]. */
  fun withText(stepId: String, value: String): OnboardingAnswers =
    copy(texts = texts + (stepId to value))
}

/** Live completion state of an in-flow prerequisite inside a [OnboardingStep.SetupStep]. */
@Immutable
sealed interface OnboardingSetupStatus {
  data object Pending : OnboardingSetupStatus

  data object InProgress : OnboardingSetupStatus

  data object Completed : OnboardingSetupStatus

  data object Skipped : OnboardingSetupStatus

  data class NeedsAttention(val message: String) : OnboardingSetupStatus

  /** True when the item is done or explicitly skipped. */
  val isSatisfied: Boolean
    get() = this is Completed || this is Skipped
}

/** A selectable option card inside [OnboardingStep.ChoiceStep]. */
@Immutable
data class OnboardingOption(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val icon: ImageVector? = null,
  val badge: String? = null,
)

/** An in-flow prerequisite row inside [OnboardingStep.SetupStep]. */
@Immutable
data class OnboardingSetupItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val actionLabel: String,
  val status: OnboardingSetupStatus = OnboardingSetupStatus.Pending,
  val required: Boolean = false,
  val helperHint: String? = null,
  val icon: ImageVector? = null,
  val onAction: () -> Unit,
)

/** Summary highlight pill/row displayed on [OnboardingStep.ReadyStep]. */
@Immutable
data class OnboardingSummaryHighlight(
  val label: String,
  val value: String,
  val icon: ImageVector? = null,
)

/** Descriptor for an inline looping onboarding clip or storyboard preview. */
@Immutable
data class OnboardingVideoSource(
  val uri: String,
  val title: String = "",
  val subtitle: String = "",
  val durationLabel: String? = null,
)

/** Visual stage payload rendered by [OnboardingMediaStage]. */
@Immutable
sealed interface OnboardingMedia {
  data class Graphic(val content: @Composable (Modifier) -> Unit) : OnboardingMedia

  data class Video(
    val source: OnboardingVideoSource,
    val caption: String? = null,
    val fallbackGraphic: (@Composable (Modifier) -> Unit)? = null,
  ) : OnboardingMedia

  data class Interactive(val content: @Composable (Modifier) -> Unit) : OnboardingMedia
}

/**
 * Sealed hierarchy of onboarding steps resolved dynamically by [OnboardingJourneyGraph].
 */
@Immutable
sealed interface OnboardingStep {
  val id: String
  val title: String
  val subtitle: String
  val eyebrow: String?
  val media: OnboardingMedia?
  val primaryActionLabel: String?

  /** Single- or multi-select cards whose answers shape downstream steps. */
  data class ChoiceStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val options: List<OnboardingOption>,
    val multiSelect: Boolean = false,
    val required: Boolean = true,
    val minSelection: Int = if (required) 1 else 0,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep

  /** In-flow setup checklist so core prerequisites are configured inside onboarding itself. */
  data class SetupStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val items: List<OnboardingSetupItem>,
    val allowSkipOptional: Boolean = true,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep

  /** Media-first visual walkthrough with concise highlights and an optional interactive demo. */
  data class WalkthroughStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val highlights: List<String> = emptyList(),
    val interactiveDemo: (@Composable (Modifier) -> Unit)? = null,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep

  /** Personalized completion step leading straight into the app's focused hero home screen. */
  data class ReadyStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val summaryItems: List<OnboardingSummaryHighlight> = emptyList(),
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String = "Get started",
  ) : OnboardingStep
}

/** Persistent summary stored by each app so onboarding can gate first launch and replay from Settings. */
@Immutable
data class OnboardingSummary(
  val hasCompletedOnboarding: Boolean = false,
  val primaryGoalId: String? = null,
  val completedStepIds: List<String> = emptyList(),
  val answers: OnboardingAnswers = OnboardingAnswers(),
)

/**
 * Persistence contract implemented by each app (DataStore, Multiplatform Settings, etc.) to track
 * completion, chosen goal, and allow "Replay Setup Guide" from Settings.
 */
interface OnboardingPreferences {
  suspend fun readSummary(): OnboardingSummary

  suspend fun saveSummary(summary: OnboardingSummary)

  suspend fun resetOnboarding()
}
