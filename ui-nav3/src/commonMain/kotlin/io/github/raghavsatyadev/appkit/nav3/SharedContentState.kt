package io.github.raghavsatyadev.appkit.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable

/**
 * A shared content state that follows a predictive-back swipe. Navigation 3 1.3+ on Android runs
 * predictive back as a deferred transition, and by default (FollowContainer) a shared element only
 * copies the scene's own scale and offset, so grow/shrink screens sit frozen until release. Android
 * uses SeekToTarget to move the bounds with the gesture's progress; desktop and iOS have no
 * deferred transitions and keep the plain state.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
expect fun SharedTransitionScope.rememberSeekableSharedContentState(
  key: Any
): SharedTransitionScope.SharedContentState
