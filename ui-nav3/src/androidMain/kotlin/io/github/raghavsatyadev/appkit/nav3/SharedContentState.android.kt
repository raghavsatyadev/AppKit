package io.github.raghavsatyadev.appkit.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable

/**
 * Plain state for now. `SharedContentConfig(DeferredTransitionBehavior.SeekToTarget)` exists only
 * from androidx compose animation 1.14.0-alpha02; Compose Multiplatform 1.13.0 resolves 1.13.0 on
 * Android. Once the catalog moves to 1.14+, return
 * `rememberSharedContentState(key, config = SharedContentConfig(DeferredTransitionBehavior.SeekToTarget))`
 * so container transforms follow a predictive-back swipe.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
actual fun SharedTransitionScope.rememberSeekableSharedContentState(
  key: Any
): SharedTransitionScope.SharedContentState = rememberSharedContentState(key = key)
