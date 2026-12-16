package io.github.raghavsatyadev.appkit.lan

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

/** Where a server listens: the LAN address to announce on, and its port. */
data class LanEndpoint(val host: String, val port: Int)

/**
 * Announces a server on the LAN as one DNS-SD service type, following a `StateFlow<LanEndpoint?>`:
 * a new address or port replaces the announcement, `null` withdraws it. Implementations put a
 * stable id in the TXT record (key [LanDiscovery.ID_KEY]) so clients recognise the device after its
 * address changes. `LanAnnouncer` on desktop (mDNS), `NsdAnnouncer` on Android (NsdManager).
 */
interface LanAnnouncing : AutoCloseable {
  /** Follows the endpoint in [scope]; cancel the returned job to stop following and withdraw the announcement. */
  fun start(scope: CoroutineScope): Job

  /** Withdraws the current announcement; a later endpoint change announces again. */
  override fun close()
}
