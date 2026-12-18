package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType

/**
 * Immutable snapshot of user choices, flags, and free-text entries gathered during an adaptive
 * onboarding journey.
 */
@Immutable
data class OnboardingAnswers(
  val selections: Map<String, Set<String>> = emptyMap(),
  val flags: Map<String, Boolean> = emptyMap(),
  val texts: Map<String, String> = emptyMap(),
  /**
   * Passwords, PINs and tokens. Held in memory only: never in saved state, [toString] or
   * [OnboardingSummary]. Use them in the step that asks for them and store them encrypted.
   */
  val secrets: Map<String, String> = emptyMap(),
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

  /** Current value of [field] in the [OnboardingStep.TextInputStep] called [stepId]. */
  fun fieldValue(stepId: String, field: OnboardingTextField): String =
    (if (field.secret) secrets else texts)[fieldKey(stepId, field.id)] ?: field.initialValue

  /** Sets [field] in the [OnboardingStep.TextInputStep] called [stepId]. */
  fun withFieldValue(stepId: String, field: OnboardingTextField, value: String): OnboardingAnswers {
    val entry = fieldKey(stepId, field.id) to value
    return if (field.secret) copy(secrets = secrets + entry) else copy(texts = texts + entry)
  }

  /** Same answers without [secrets], safe to store. */
  fun withoutSecrets(): OnboardingAnswers = copy(secrets = emptyMap())

  override fun toString(): String =
    "OnboardingAnswers(selections=$selections, flags=$flags, texts=$texts, secrets=${secrets.size})"

  companion object {
    /** Key of one text field in [texts] or [secrets]: `stepId.fieldId`. */
    fun fieldKey(stepId: String, fieldId: String): String = "$stepId.$fieldId"
  }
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

/** One text box inside [OnboardingStep.TextInputStep]. */
@Immutable
data class OnboardingTextField(
  val id: String,
  val label: String,
  val placeholder: String? = null,
  val helperText: String? = null,
  val initialValue: String = "",
  val required: Boolean = true,
  /** Hides the text and keeps it out of saved state (see [OnboardingAnswers.secrets]). */
  val secret: Boolean = false,
  val singleLine: Boolean = true,
  val keyboardType: KeyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
  /** Returns what is wrong with a non-blank value, or `null` when it is fine. */
  val validate: (String) -> String? = { null },
)

/** One job the app runs during [OnboardingStep.TaskStep]. */
@Immutable
data class OnboardingTask(
  val id: String,
  val title: String,
  val detail: String? = null,
  val status: OnboardingSetupStatus = OnboardingSetupStatus.Pending,
  /** `0f..1f` while in progress, or `null` when the length is unknown. */
  val progress: Float? = null,
  /** Start or retry button, shown while the task is pending or needs attention. */
  val actionLabel: String? = null,
  val onAction: (() -> Unit)? = null,
)

/** A read-only fact: what a feature does, or why a permission is needed. */
@Immutable
data class OnboardingFeature(
  val title: String,
  val description: String = "",
  val icon: ImageVector? = null,
)

/**
 * Gives [OnboardingStep.CustomStep] content its answers. Keep its state here, not in `remember`.
 */
@Stable
interface OnboardingCustomScope {
  val answers: OnboardingAnswers

  fun updateAnswers(transform: (OnboardingAnswers) -> OnboardingAnswers)
}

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

/** Sealed hierarchy of onboarding steps resolved dynamically by [OnboardingJourneyGraph]. */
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
    /** Read-only features with an icon, a title and a sentence. */
    val features: List<OnboardingFeature> = emptyList(),
  ) : OnboardingStep

  /** Text boxes, with an optional [check] such as "Test connection" below them. */
  data class TextInputStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val fields: List<OnboardingTextField>,
    val check: OnboardingSetupItem? = null,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep

  /** Work the app does while the user watches: each task animates to done, then a closing card. */
  data class TaskStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val tasks: List<OnboardingTask>,
    /** Blocks Continue until every task is completed or skipped. */
    val required: Boolean = true,
    val completedTitle: String? = null,
    val completedMessage: String? = null,
    /**
     * Runs each time the step appears, also after Back or rotation, so it must be safe to repeat.
     */
    val onEnter: (() -> Unit)? = null,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep {
    val isDone: Boolean
      get() = tasks.isNotEmpty() && tasks.all { it.status.isSatisfied }
  }

  /**
   * One permission on its own page. The main button asks for it and becomes Continue once
   * [granted]. When it is not [required], a "Not now" button moves on.
   */
  data class PermissionStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    val granted: Boolean,
    val actionLabel: String,
    val onRequest: () -> Unit,
    val reasons: List<OnboardingFeature> = emptyList(),
    val required: Boolean = false,
    val grantedLabel: String = "Allowed",
    val notNowLabel: String = "Not now",
    /** Set after a refusal; shown with a button to [onOpenSettings]. */
    val deniedMessage: String? = null,
    val settingsLabel: String = "Open settings",
    val onOpenSettings: (() -> Unit)? = null,
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
  ) : OnboardingStep

  /** Anything else. [content] sits under the title and reads and writes the shared answers. */
  data class CustomStep(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    /** Why Continue is off, or `null` to allow it. */
    val blockingReason: (OnboardingAnswers) -> String? = { null },
    override val eyebrow: String? = null,
    override val media: OnboardingMedia? = null,
    override val primaryActionLabel: String? = null,
    val content: @Composable OnboardingCustomScope.() -> Unit,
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

/**
 * Persistent summary stored by each app so onboarding can gate first launch and replay from
 * Settings.
 */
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
