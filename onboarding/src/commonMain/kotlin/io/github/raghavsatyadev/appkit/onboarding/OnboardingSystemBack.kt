package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * System Back (button, gesture, desktop Esc) goes to the previous onboarding step. Disabled on the
 * first step, so the host's own Back (pop to Settings, or leave the app) answers it there.
 */
@Composable
internal fun OnboardingSystemBack(state: OnboardingFlowState) {
  // Previews and hosts without a dispatcher have no system Back to handle.
  if (LocalNavigationEventDispatcherOwner.current == null) return
  NavigationBackHandler(
    state = rememberNavigationEventState(NavigationEventInfo.None),
    isBackEnabled = state.canGoBack,
    onBackCompleted = { state.back() },
  )
}
