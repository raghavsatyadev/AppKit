package io.github.raghavsatyadev.appkit.sample

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sample (demo) mode: the app runs on fake data so a store reviewer or a new user can look around
 * without signing in or granting permissions. The app decides what "sample data" means; this only
 * tracks whether the mode is on.
 */
interface SampleMode {
  /** True while the app shows sample data. */
  val active: StateFlow<Boolean>

  /** Turns sample mode on. */
  suspend fun start()

  /** Turns sample mode off and returns the app to real data. */
  suspend fun exit()
}

/**
 * A [SampleMode] kept in memory, with optional hooks to persist the flag or swap data sources.
 * [onStart] and [onExit] run before [active] changes, so collectors see the new data at once.
 */
open class InMemorySampleMode(
  initiallyActive: Boolean = false,
  private val onStart: suspend () -> Unit = {},
  private val onExit: suspend () -> Unit = {},
) : SampleMode {
  private val state = MutableStateFlow(initiallyActive)
  override val active: StateFlow<Boolean> = state.asStateFlow()

  override suspend fun start() {
    if (state.value) return
    onStart()
    state.value = true
  }

  override suspend fun exit() {
    if (!state.value) return
    onExit()
    state.value = false
  }
}

/** Sample mode that is never on: for release builds or apps without one. */
object NoSampleMode : SampleMode {
  override val active: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

  override suspend fun start() = Unit

  override suspend fun exit() = Unit
}
