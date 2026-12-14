package io.github.raghavsatyadev.appkit.lan

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Finds a paired computer again when it can't be reached: while [lostId] emits an id (the paired
 * computer's, while disconnected; `null` while connected or unpaired), it looks for that id on the
 * network now and then and hands each sighting to [onFound], which saves the new address when the
 * computer moved (a new DHCP lease).
 */
class AddressKeeper(
  private val lostId: Flow<String?>,
  private val discovery: LanDiscovery,
  private val onFound: suspend (DiscoveredService) -> Unit,
  /** Whether a background search is allowed now (for example no system sheet would show). */
  private val allowed: () -> Boolean = { true },
  private val grace: Duration = 10.seconds,
  private val every: Duration = 1.minutes,
  private val idKey: String = LanDiscovery.ID_KEY,
) {
  fun start(scope: CoroutineScope): Job =
    scope.launch {
      lostId.distinctUntilChanged().collectLatest { id ->
        if (id == null) return@collectLatest
        delay(grace)
        while (true) {
          val found = if (allowed()) discovery.find(id, idKey = idKey) else null
          if (found != null) onFound(found)
          delay(every)
        }
      }
    }
}
