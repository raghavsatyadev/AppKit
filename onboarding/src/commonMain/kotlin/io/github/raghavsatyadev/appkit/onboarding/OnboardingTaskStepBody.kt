@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.components.rememberAppHaptics
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/** Live task list with a completion moment for [OnboardingStep.TaskStep]. */
@Composable
fun OnboardingTaskStepBody(step: OnboardingStep.TaskStep, modifier: Modifier = Modifier) {
  val onEnter by rememberUpdatedState(step.onEnter)
  LaunchedEffect(step.id) { onEnter?.invoke() }

  val haptics = rememberAppHaptics()
  var wasDone by remember(step.id) { mutableStateOf(step.isDone) }
  LaunchedEffect(step.isDone) {
    if (step.isDone && !wasDone) haptics.confirm()
    wasDone = step.isDone
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
    step.tasks.forEach { task -> OnboardingTaskRow(task) }
    AnimatedVisibility(
      visible = step.isDone && step.completedTitle != null,
      enter =
        if (animationsEnabled()) {
          fadeIn() + expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
        } else fadeIn(snap()),
    ) {
      OnboardingTaskCompletion(step.completedTitle.orEmpty(), step.completedMessage)
    }
  }
}

@Composable
private fun OnboardingTaskRow(task: OnboardingTask) {
  val colors = MaterialTheme.colorScheme
  val haptics = rememberAppHaptics()
  val status = task.status
  val spokenState = status.spokenState(LocalOnboardingFlowLabels.current)
  val attention = (status as? OnboardingSetupStatus.NeedsAttention)?.message
  val detail = attention ?: task.detail
  val sizeMotion =
    if (animationsEnabled()) {
      Modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
    } else Modifier
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .semantics(mergeDescendants = false) { stateDescription = spokenState }
        .then(sizeMotion),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Centred on the first title line at any font size.
    val titleLine =
      with(LocalDensity.current) { MaterialTheme.typography.titleMedium.lineHeight.toDp() }
    Box(Modifier.heightIn(min = titleLine), contentAlignment = Alignment.Center) {
      OnboardingTaskIndicator(status)
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = task.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color =
          if (status is OnboardingSetupStatus.Pending) colors.onSurfaceVariant
          else colors.onSurface,
      )
      if (!detail.isNullOrBlank()) {
        Text(
          text = detail,
          style = MaterialTheme.typography.bodyMedium,
          color = if (attention != null) colors.error else colors.onSurfaceVariant,
        )
      }
      if (status is OnboardingSetupStatus.InProgress && task.progress != null) {
        val shown by
          animateFloatAsState(
            targetValue = task.progress.coerceIn(0f, 1f),
            animationSpec =
              if (animationsEnabled()) MaterialTheme.motionScheme.slowEffectsSpec() else snap(),
            label = "taskProgress",
          )
        EnergyBar(
          progress = { shown },
          hue = LocalAppEnergyHue.current,
          thickness = 8.dp,
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
      }
      val canAct =
        status is OnboardingSetupStatus.Pending || status is OnboardingSetupStatus.NeedsAttention
      if (canAct && task.actionLabel != null && task.onAction != null) {
        EnergySecondaryButton(
          onClick = {
            haptics.tick()
            task.onAction.invoke()
          },
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Text(task.actionLabel)
        }
      }
    }
  }
}

@Composable
private fun OnboardingTaskIndicator(status: OnboardingSetupStatus) {
  val colors = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val popSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
  AnimatedContent(
    targetState = status,
    contentKey = { it::class },
    transitionSpec = {
      if (motionOn) (scaleIn(popSpec, initialScale = 0.4f) + fadeIn()) togetherWith fadeOut()
      else fadeIn(snap()) togetherWith fadeOut(snap())
    },
    label = "taskIndicator",
  ) { shown ->
    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
      when (shown) {
        OnboardingSetupStatus.Completed ->
          Box(
            Modifier.size(28.dp).clip(CircleShape).background(Brush.linearGradient(EnergyHue.Emerald.fill())),
            contentAlignment = Alignment.Center,
          ) {
            Icon(OnboardingIcons.Check, contentDescription = null, tint = OnEnergy, modifier = Modifier.size(17.dp))
          }
        is OnboardingSetupStatus.NeedsAttention ->
          TaskBadge(OnboardingIcons.Warning, EnergyHue.Coral.core, OnEnergy)
        OnboardingSetupStatus.InProgress ->
          EnergyOpenRing(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
        OnboardingSetupStatus.Skipped ->
          Box(
            Modifier.size(24.dp)
              .clip(CircleShape)
              .background(colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              Modifier.size(width = 10.dp, height = 2.dp)
                .clip(CircleShape)
                .background(colors.onSurfaceVariant)
            )
          }
        OnboardingSetupStatus.Pending ->
          Box(Modifier.size(24.dp).border(2.dp, colors.outlineVariant, CircleShape))
      }
    }
  }
}

@Composable
private fun TaskBadge(icon: ImageVector, container: Color, content: Color) {
  Box(
    Modifier.size(28.dp).clip(CircleShape).background(container),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(17.dp))
  }
}

@Composable
private fun OnboardingTaskCompletion(title: String, message: String?) {
  GlassPanel(
    hue = EnergyHue.Emerald,
    glow = { 0.8f },
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
  ) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
      if (!message.isNullOrBlank()) Text(message, style = MaterialTheme.typography.bodyMedium)
    }
  }
}

private fun OnboardingSetupStatus.spokenState(labels: OnboardingFlowLabels): String =
  when (this) {
    OnboardingSetupStatus.Pending -> labels.notStarted
    OnboardingSetupStatus.InProgress -> labels.settingUp
    OnboardingSetupStatus.Completed -> labels.completed
    OnboardingSetupStatus.Skipped -> labels.skipped
    is OnboardingSetupStatus.NeedsAttention -> labels.needsAttention
  }

private fun sampleTaskStep(done: Boolean) =
  OnboardingStep.TaskStep(
    id = "model",
    title = "Getting the model ready",
    subtitle = "This happens once.",
    tasks =
      listOf(
        OnboardingTask("space", "Check free space", status = OnboardingSetupStatus.Completed),
        OnboardingTask(
          id = "download",
          title = "Download",
          detail = if (done) null else "412 of 980 MB",
          status = if (done) OnboardingSetupStatus.Completed else OnboardingSetupStatus.InProgress,
          progress = 0.42f,
        ),
        OnboardingTask(
          id = "test",
          title = "Try one sentence",
          status = if (done) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
        ),
      ),
    completedTitle = "Ready to use",
    completedMessage = "Everything now runs on this device.",
  )

@Preview(name = "Task step running light", showBackground = true)
@Composable
private fun OnboardingTaskStepRunningPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    OnboardingTaskStepBody(sampleTaskStep(done = false), Modifier.padding(16.dp))
  }
}

@Preview(name = "Task step done dark", showBackground = true)
@Composable
private fun OnboardingTaskStepDonePreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    OnboardingTaskStepBody(sampleTaskStep(done = true), Modifier.padding(16.dp))
  }
}
