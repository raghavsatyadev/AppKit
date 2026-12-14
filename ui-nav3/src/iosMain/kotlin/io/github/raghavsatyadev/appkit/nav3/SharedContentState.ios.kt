package io.github.raghavsatyadev.appkit.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
actual fun SharedTransitionScope.rememberSeekableSharedContentState(
  key: Any
): SharedTransitionScope.SharedContentState = rememberSharedContentState(key = key)
