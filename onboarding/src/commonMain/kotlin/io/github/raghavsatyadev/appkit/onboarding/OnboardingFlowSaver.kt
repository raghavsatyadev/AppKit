package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * Saves the active step and answers as Bundle-safe lists, so they survive a navigation detour,
 * configuration change or process death. [create] builds the state from the restored answers.
 */
internal fun onboardingFlowStateSaver(
  create: (OnboardingAnswers) -> OnboardingFlowState
): Saver<OnboardingFlowState, Any> =
  listSaver(
    save = { state ->
      val answers = state.answers
      listOf(
        state.currentStepIndex,
        state.currentStep?.id.orEmpty(),
        // Each entry is the step id followed by its selected option ids.
        ArrayList(answers.selections.map { (stepId, ids) -> ArrayList(listOf(stepId) + ids) }),
        ArrayList(answers.flags.keys),
        ArrayList(answers.flags.values),
        ArrayList(answers.texts.keys),
        ArrayList(answers.texts.values),
      )
    },
    restore = { saved ->
      @Suppress("UNCHECKED_CAST") val selections = saved[2] as List<List<String>>
      @Suppress("UNCHECKED_CAST") val flagKeys = saved[3] as List<String>
      @Suppress("UNCHECKED_CAST") val flagValues = saved[4] as List<Boolean>
      @Suppress("UNCHECKED_CAST") val textKeys = saved[5] as List<String>
      @Suppress("UNCHECKED_CAST") val textValues = saved[6] as List<String>
      val answers =
        OnboardingAnswers(
          selections = selections.associate { it.first() to it.drop(1).toSet() },
          flags = flagKeys.zip(flagValues).toMap(),
          texts = textKeys.zip(textValues).toMap(),
        )
      create(answers).apply { restoreStep(index = saved[0] as Int, stepId = saved[1] as String) }
    },
  )
