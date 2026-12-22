package io.github.raghavsatyadev.appkit.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable

/** Seeks the shared bounds to their target while a predictive-back swipe is in progress. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
actual fun SharedTransitionScope.rememberSeekableSharedContentState(
  key: Any
): SharedTransitionScope.SharedContentState =
  rememberSharedContentState(
    key = key,
    config = SharedContentConfig(SharedTransitionScope.DeferredTransitionBehavior.SeekToTarget),
  )
