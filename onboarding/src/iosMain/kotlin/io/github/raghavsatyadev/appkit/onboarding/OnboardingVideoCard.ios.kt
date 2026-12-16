package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * iOS implementation of [OnboardingVideoCard]: renders the animated storyboard fallback cleanly.
 */
@Composable
actual fun OnboardingVideoCard(
  source: OnboardingVideoSource,
  modifier: Modifier,
  fallbackGraphic: (@Composable (Modifier) -> Unit)?,
) {
  OnboardingVideoStoryboardFallback(
    source = source,
    modifier = modifier,
    fallbackGraphic = fallbackGraphic,
  )
}
