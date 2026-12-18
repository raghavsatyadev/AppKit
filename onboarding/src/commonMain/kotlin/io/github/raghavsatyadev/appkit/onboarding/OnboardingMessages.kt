package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Immutable

/** Texts that say why a step cannot continue yet. Override to translate or reword them. */
@Immutable
data class OnboardingMessages(
  val chooseOptions: (count: Int) -> String = { count ->
    if (count == 1) "Choose an option to continue" else "Choose at least $count options to continue"
  },
  val finishSetup: (remaining: Int) -> String = { remaining ->
    if (remaining == 1) "Complete the required setup item to continue"
    else "Complete $remaining required setup items to continue"
  },
  val fillField: (label: String) -> String = { label -> "Fill in \"$label\" to continue" },
  val waitForTasks: String = "This continues when everything above is done",
  val permissionNeeded: String = "This permission is needed to continue",
)

/** Why [step] cannot continue with these [answers], or `null` when it can. */
internal fun OnboardingMessages.blockingReason(
  step: OnboardingStep,
  answers: OnboardingAnswers,
): String? =
  when (step) {
    is OnboardingStep.ChoiceStep -> {
      val needed = step.minSelection.coerceAtLeast(if (step.required) 1 else 0)
      if (answers.selectedOptions(step.id).size >= needed) null else chooseOptions(needed)
    }
    is OnboardingStep.SetupStep -> {
      val remaining =
        step.items.count { it.required && it.status !is OnboardingSetupStatus.Completed }
      if (remaining == 0) null else finishSetup(remaining)
    }
    is OnboardingStep.TextInputStep -> fieldReason(step, answers) ?: checkReason(step.check)
    is OnboardingStep.TaskStep -> if (step.required && !step.isDone) waitForTasks else null
    is OnboardingStep.PermissionStep ->
      if (step.required && !step.granted) permissionNeeded else null
    is OnboardingStep.CustomStep -> step.blockingReason(answers)
    is OnboardingStep.WalkthroughStep,
    is OnboardingStep.ReadyStep -> null
  }

private fun OnboardingMessages.fieldReason(
  step: OnboardingStep.TextInputStep,
  answers: OnboardingAnswers,
): String? =
  step.fields.firstNotNullOfOrNull { field ->
    val value = answers.fieldValue(step.id, field)
    when {
      value.isNotBlank() -> field.validate(value)
      field.required -> fillField(field.label)
      else -> null
    }
  }

private fun OnboardingMessages.checkReason(check: OnboardingSetupItem?): String? =
  if (check != null && check.required && check.status !is OnboardingSetupStatus.Completed) {
    finishSetup(1)
  } else null
