@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.ui.ThemeIcons
import kotlinx.coroutines.launch

/** The words on the [OnboardingScaffold] bottom bar; apps pass their translated strings. */
data class OnboardingLabels(
  val skip: String = "Skip",
  val next: String = "Continue",
  val done: String = "Get started",
  /** Read for the page dots, given the 1-based page and the page count. */
  val page: (current: Int, count: Int) -> String = { current, count -> "Page $current of $count" },
)

/**
 * First-run pages with Skip, page dots and Continue / Get started. Skippable at every step:
 * [onDone] runs for both Skip and the last page, so the app marks setup done either way. The
 * bottom bar ticks a haptic on Continue and a confirm on the last page. [page] draws each page;
 * [OnboardingScene] fits the usual picture, title and body intro page.
 */
@Composable
fun OnboardingScaffold(
  pageCount: Int,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
  pagerState: PagerState = rememberPagerState { pageCount.coerceAtLeast(1) },
  labels: OnboardingLabels = OnboardingLabels(),
  page: @Composable (index: Int) -> Unit,
) {
  if (pageCount <= 0) {
    return
  }
  val scope = rememberCoroutineScope()
  val haptics = rememberAppHaptics()
  val last = pagerState.currentPage >= pageCount - 1
  Scaffold(
    modifier = modifier,
    bottomBar = {
      Row(
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(onClick = onDone, shapes = ButtonDefaults.shapes()) { Text(labels.skip) }
        PageDots(
          current = pagerState.currentPage.coerceIn(0, pageCount - 1),
          count = pageCount,
          describe = labels.page,
          modifier = Modifier.padding(horizontal = 8.dp),
        )
        Button(
          onClick = {
            if (last) {
              haptics.confirm()
              onDone()
            } else {
              haptics.tick()
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            }
          },
          shapes = ButtonDefaults.shapes(),
        ) {
          Text(if (last) labels.done else labels.next)
        }
      }
    },
  ) { padding ->
    HorizontalPager(
      pagerState,
      Modifier.fillMaxSize()
        .statusBarsPadding()
        .padding(bottom = padding.calculateBottomPadding()),
    ) { index ->
      page(index)
    }
  }
}

/**
 * A simple onboarding page: [art] (for example [OnboardingIconArt] or a Lottie) above
 * a title and a body, centred.
 */
@Composable
fun OnboardingScene(
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  art: @Composable () -> Unit,
) {
  Column(
    modifier.fillMaxSize().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
  ) {
    art()
    Text(
      title,
      style = MaterialTheme.typography.headlineMedium,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 480.dp),
    )
    Text(
      body,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 480.dp),
    )
  }
}

/** An [icon] on a slowly drifting cookie shape, the default art for an [OnboardingScene]. */
@Composable
fun OnboardingIconArt(icon: ImageVector, modifier: Modifier = Modifier) {
  Box(modifier, contentAlignment = Alignment.Center) {
    DriftingShape(color = MaterialTheme.colorScheme.primaryContainer, size = 220.dp)
    Icon(
      icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.size(80.dp),
    )
  }
}

/** Page dots: the current one grows into a cookie shape in the primary colour. */
@Composable
private fun PageDots(
  current: Int,
  count: Int,
  describe: (Int, Int) -> String,
  modifier: Modifier = Modifier,
) {
  if (count <= 0) return
  val label = describe(current + 1, count)
  val cookie = MaterialShapes.Cookie9Sided.toShape()
  val circle = MaterialShapes.Circle.toShape()
  Row(
    modifier.semantics { contentDescription = label },
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(count) { i ->
      val on = i == current
      val size by
        animateDpAsState(
          if (on) 14.dp else 8.dp,
          MaterialTheme.motionScheme.fastSpatialSpec(),
          label = "dot",
        )
      val colour by
        animateColorAsState(
          if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
          MaterialTheme.motionScheme.fastEffectsSpec(),
          label = "dotColour",
        )
      Box(Modifier.size(size).clip(if (on) cookie else circle).background(colour))
    }
  }
}

@Composable
private fun OnboardingSample(initialPage: Int) {
  val pager = rememberPagerState(initialPage) { 3 }
  OnboardingScaffold(pageCount = 3, onDone = {}, pagerState = pager) { index ->
    when (index) {
      0 ->
        OnboardingScene("Welcome", "A short intro to what the app does.") {
          OnboardingIconArt(AppKitIcons.Info)
        }
      1 ->
        OnboardingScene("Light or dark", "Pick the look you like; change it any time.") {
          OnboardingIconArt(ThemeIcons.Moon)
        }
      else ->
        OnboardingScene("All set", "You can run this again from Settings.") {
          OnboardingIconArt(ThemeIcons.Sun)
        }
    }
  }
}

@Preview(name = "Onboarding light", showBackground = true)
@Composable
private fun OnboardingLightPreview() {
  PreviewHost(darkTheme = false) { OnboardingSample(initialPage = 0) }
}

@Preview(name = "Onboarding dark, last page", showBackground = true)
@Composable
private fun OnboardingDarkPreview() {
  PreviewHost(darkTheme = true) { OnboardingSample(initialPage = 2) }
}
