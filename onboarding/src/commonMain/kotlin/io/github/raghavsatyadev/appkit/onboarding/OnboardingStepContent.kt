@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics

/** Renders the interactive body of [step], reading and writing the answers of [state]. */
@Composable
fun OnboardingStepBody(
  step: OnboardingStep,
  state: OnboardingFlowState,
  modifier: Modifier = Modifier,
) {
  OnboardingStepBody(
    step = step,
    answers = state.answers,
    onSelectOption = state::selectOption,
    modifier = modifier,
    onUpdateAnswers = state::updateAnswers,
  )
}

/**
 * Renders the interactive body for any [OnboardingStep]. Text and custom steps need
 * [onUpdateAnswers]; without it their input is dropped.
 */
@Composable
fun OnboardingStepBody(
  step: OnboardingStep,
  answers: OnboardingAnswers,
  onSelectOption: (stepId: String, optionId: String, multiSelect: Boolean) -> Unit,
  modifier: Modifier = Modifier,
  onUpdateAnswers: ((OnboardingAnswers) -> OnboardingAnswers) -> Unit = {},
) {
  when (step) {
    is OnboardingStep.ChoiceStep ->
      OnboardingChoiceStepBody(
        step = step,
        selectedOptionIds = answers.selectedOptions(step.id),
        onSelectOption = { optionId -> onSelectOption(step.id, optionId, step.multiSelect) },
        modifier = modifier,
      )
    is OnboardingStep.SetupStep -> OnboardingSetupStepBody(step = step, modifier = modifier)
    is OnboardingStep.TextInputStep ->
      OnboardingTextInputStepBody(step, answers, onUpdateAnswers, modifier)
    is OnboardingStep.TaskStep -> OnboardingTaskStepBody(step = step, modifier = modifier)
    is OnboardingStep.PermissionStep ->
      OnboardingPermissionStepBody(step = step, modifier = modifier)
    is OnboardingStep.CustomStep -> {
      val scope = CustomScope(answers, onUpdateAnswers)
      Column(modifier.fillMaxWidth()) { step.content(scope) }
    }
    is OnboardingStep.WalkthroughStep ->
      OnboardingWalkthroughStepBody(step = step, modifier = modifier)
    is OnboardingStep.ReadyStep -> OnboardingReadyStepBody(step = step, modifier = modifier)
  }
}

private class CustomScope(
  override val answers: OnboardingAnswers,
  private val onUpdate: ((OnboardingAnswers) -> OnboardingAnswers) -> Unit,
) : OnboardingCustomScope {
  override fun updateAnswers(transform: (OnboardingAnswers) -> OnboardingAnswers) =
    onUpdate(transform)
}

/** Single- or multi-select expressive cards for [OnboardingStep.ChoiceStep]. */
@Composable
fun OnboardingChoiceStepBody(
  step: OnboardingStep.ChoiceStep,
  selectedOptionIds: Set<String>,
  onSelectOption: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = rememberAppHaptics()
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    step.options.forEach { option ->
      val isSelected = option.id in selectedOptionIds
      OnboardingChoiceCard(
        option = option,
        selected = isSelected,
        multiSelect = step.multiSelect,
        onClick = {
          haptics.tick()
          onSelectOption(option.id)
        },
      )
    }
  }
}

@Composable
private fun OnboardingChoiceCard(
  option: OnboardingOption,
  selected: Boolean,
  multiSelect: Boolean,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val containerColor by
    animateColorAsState(
      targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "choiceContainer",
    )
  val borderColor by
    animateColorAsState(
      targetValue = if (selected) colors.primary else colors.outlineVariant,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "choiceBorder",
    )
  val titleColor = if (selected) colors.onPrimaryContainer else colors.onSurface
  val subtitleColor =
    if (selected) colors.onPrimaryContainer.copy(alpha = 0.82f) else colors.onSurfaceVariant

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .then(
          if (multiSelect) {
            Modifier.toggleable(
              value = selected,
              role = Role.Checkbox,
              onValueChange = { onClick() },
            )
          } else {
            Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
          }
        )
        .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
    shape = RoundedCornerShape(20.dp),
    color = containerColor,
    border = BorderStroke(width = if (selected) 2.dp else 1.dp, color = borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (option.icon != null) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHigh
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = option.icon,
            contentDescription = null,
            tint = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          itemVerticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = option.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
          )
          if (!option.badge.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (selected) colors.primary else colors.secondaryContainer,
            ) {
              Text(
                text = option.badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.onPrimary else colors.onSecondaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (option.subtitle.isNotBlank()) {
          Text(
            text = option.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = subtitleColor,
          )
        }
      }

      Box(
        modifier =
          Modifier.size(24.dp)
            .clip(if (multiSelect) RoundedCornerShape(8.dp) else CircleShape)
            .background(if (selected) colors.primary else colors.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            imageVector = OnboardingIcons.Check,
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}

/** Highlights and optional interactive demo slot for [OnboardingStep.WalkthroughStep]. */
@Composable
fun OnboardingWalkthroughStepBody(
  step: OnboardingStep.WalkthroughStep,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
    if (step.features.isNotEmpty()) OnboardingFeatureList(step.features)
    if (step.highlights.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          step.highlights.forEach { bullet ->
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.padding(top = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = OnboardingIcons.Check,
                  contentDescription = null,
                  tint = colors.onPrimaryContainer,
                  modifier = Modifier.size(13.dp),
                )
              }
              Text(
                text = bullet,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    if (step.interactiveDemo != null) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        step.interactiveDemo.invoke(Modifier.fillMaxWidth().padding(14.dp))
      }
    }
  }
}

/** Personalized summary rows for [OnboardingStep.ReadyStep]. */
@Composable
fun OnboardingReadyStepBody(
  step: OnboardingStep.ReadyStep,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  if (step.summaryItems.isEmpty()) return
  val hasIcons = step.summaryItems.any { it.icon != null }
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = colors.surfaceContainerLow,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      step.summaryItems.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // No stand-in check mark: the row may say that something is not set up.
          if (item.icon != null) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(colors.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          } else if (hasIcons) {
            Spacer(Modifier.size(34.dp))
          }
          Column(Modifier.weight(1f)) {
            Text(
              text = item.label,
              style = MaterialTheme.typography.labelMedium,
              color = colors.onSurfaceVariant,
            )
            Text(
              text = item.value,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = colors.onSurface,
            )
          }
        }
      }
    }
  }
}

@Preview(name = "Choice step light", showBackground = true)
@Composable
private fun OnboardingChoiceStepLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    OnboardingChoiceStepBody(
      step =
        OnboardingStep.ChoiceStep(
          id = "goal",
          title = "How will you use this app?",
          subtitle = "We'll tailor your setup checklist.",
          options =
            listOf(
              OnboardingOption(
                id = "daily",
                title = "Daily workflow",
                subtitle = "Fast one-tap actions from the hero screen",
                icon = OnboardingIcons.Sparkle,
                badge = "Popular",
              ),
              OnboardingOption(
                id = "sync",
                title = "Paired devices",
                subtitle = "Link phone and desktop over local Wi-Fi",
                icon = OnboardingIcons.Shield,
              ),
            ),
        ),
      selectedOptionIds = setOf("daily"),
      onSelectOption = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(name = "Ready step dark", showBackground = true)
@Composable
private fun OnboardingReadyStepDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    OnboardingReadyStepBody(
      step =
        OnboardingStep.ReadyStep(
          id = "ready",
          title = "You're all set",
          subtitle = "Everything is configured.",
          summaryItems =
            listOf(
              OnboardingSummaryHighlight("Primary mode", "Daily workflow", OnboardingIcons.Sparkle),
              OnboardingSummaryHighlight("Permissions", "All verified", OnboardingIcons.Shield),
            ),
        ),
      modifier = Modifier.padding(16.dp),
    )
  }
}
