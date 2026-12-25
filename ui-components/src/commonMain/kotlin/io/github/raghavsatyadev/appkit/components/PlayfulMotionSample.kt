@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.FlyToTargetHost
import io.github.raghavsatyadev.appkit.motion.LocalReduceMotion
import io.github.raghavsatyadev.appkit.motion.animateCountUp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.motion.flySource
import io.github.raghavsatyadev.appkit.motion.flyTarget
import io.github.raghavsatyadev.appkit.motion.rememberFlyToTargetState
import kotlin.math.roundToInt

private data class ShelfSample(
  val title: String,
  val start: Int,
  val goal: Int,
  val entries: List<Pair<String, String>>,
)

private val shelfSamples =
  listOf(
    ShelfSample(
      title = "Reading",
      start = 45,
      goal = 150,
      entries = listOf("Morning chapter" to "20", "Commute" to "15", "Before bed" to "10"),
    ),
    ShelfSample(
      title = "Movement",
      start = 90,
      goal = 200,
      entries = listOf("Walk to work" to "40", "Stairs" to "20", "Evening ride" to "30"),
    ),
    ShelfSample(
      title = "Practice",
      start = 60,
      goal = 120,
      entries = listOf("Scales" to "15", "New piece" to "30", "Ear training" to "15"),
    ),
  )

private val logAmounts = listOf(15, 30)

/**
 * The playful motion pieces together: a [ShelfPager] of cards with a list that follows the centred
 * one, and log buttons whose amount flies into that card before its bar and total move.
 */
@Composable
fun PlayfulMotionSampleScreen(modifier: Modifier = Modifier) {
  val flyState = rememberFlyToTargetState()
  val pagerState = rememberPagerState { shelfSamples.size }
  val totals =
    rememberSaveable(
      saver =
        listSaver<SnapshotStateList<Int>, Int>(
          save = { it.toList() },
          restore = { it.toMutableStateList() },
        )
    ) {
      shelfSamples.map { it.start }.toMutableStateList()
    }
  val motion = animationsEnabled()
  FlyToTargetHost(modifier = modifier, state = flyState, hapticsEnabled = LocalHapticsOn.current) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
      ShelfPager(
        items = shelfSamples,
        pagerState = pagerState,
        key = { _, sample -> sample.title },
      ) { index, sample, isCentered ->
        ShelfSampleCard(index, sample, totals[index], isCentered)
      }
      Spacer(Modifier.height(16.dp))
      AnimatedContent(
        targetState = pagerState.settledPage,
        transitionSpec = {
          (fadeIn(AppMotion.effectsOrSnap(motion)) +
              slideInVertically(AppMotion.spatialOrSnap(motion)) { it / 10 })
            .togetherWith(fadeOut(AppMotion.effectsOrSnap(motion, fast = true)))
        },
        label = "shelfEntries",
      ) { page ->
        EntryList(shelfSamples[page].entries)
      }
      Spacer(Modifier.height(16.dp))
      Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        logAmounts.forEach { amount ->
          val sourceKey = "log-$amount"
          Button(
            onClick = {
              // Fixed at the tap, so swiping mid-flight never credits another card.
              val card = pagerState.currentPage
              flyState.launch(
                sourceKey = sourceKey,
                targetKey = "shelf-$card",
                onLand = { totals[card] = totals[card] + amount },
              ) {
                AmountToken(amount)
              }
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.weight(1f).flySource(sourceKey, flyState),
          ) {
            Text("+$amount")
          }
        }
      }
    }
  }
}

@Preview(name = "Playful motion light", showBackground = true)
@Composable
private fun PlayfulMotionSampleLightPreview() {
  // Motion off, so the still preview shows the final totals instead of the start of a count-up.
  CompositionLocalProvider(LocalReduceMotion provides true) {
    PreviewHost(darkTheme = false) { PlayfulMotionSampleScreen() }
  }
}

@Preview(name = "Playful motion dark", showBackground = true)
@Composable
private fun PlayfulMotionSampleDarkPreview() {
  CompositionLocalProvider(LocalReduceMotion provides true) {
    PreviewHost(darkTheme = true) { PlayfulMotionSampleScreen() }
  }
}

@Composable
private fun ShelfSampleCard(index: Int, sample: ShelfSample, total: Int, isCentered: Boolean) {
  val colors = MaterialTheme.colorScheme
  val (container: Color, content: Color) =
    when (index % 3) {
      0 -> colors.primaryContainer to colors.onPrimaryContainer
      1 -> colors.secondaryContainer to colors.onSecondaryContainer
      else -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
  val score = animateCountUp(total)
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isCentered) 4.dp else 0.dp),
  ) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(sample.title, style = MaterialTheme.typography.titleMedium)
      Row(verticalAlignment = Alignment.Bottom) {
        ScoreText(score)
        Text(
          " of ${sample.goal} points",
          Modifier.padding(bottom = 8.dp),
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      LinearProgressIndicator(
        progress = { (score.value / sample.goal).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(10.dp).flyTarget("shelf-$index"),
        color = content,
        trackColor = content.copy(alpha = 0.2f),
      )
    }
  }
}

/** A leaf of its own, so a count-up frame recomposes only the number, not the card. */
@Composable
private fun ScoreText(score: State<Float>) {
  val shown by remember(score) { derivedStateOf { score.value.roundToInt() } }
  Text(
    "$shown",
    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
    fontWeight = FontWeight.Bold,
  )
}

@Composable
private fun EntryList(entries: List<Pair<String, String>>) {
  Column(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    entries.forEachIndexed { index, (name, points) ->
      Surface(
        shape = getSegmentedItemShape(index, entries.size),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
          Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
          Text(points, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
        }
      }
    }
  }
}

/** A plain Box: a Surface in the overlay would block taps beneath the flying pill. */
@Composable
private fun AmountToken(amount: Int) {
  Box(
    Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
      .padding(horizontal = 16.dp, vertical = 8.dp)
  ) {
    Text(
      "+$amount",
      color = MaterialTheme.colorScheme.onPrimary,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
  }
}
