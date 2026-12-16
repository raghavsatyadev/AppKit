package io.github.raghavsatyadev.appkit.lan

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * [LanAnnouncing] for [serviceType] (`_myapp._tcp`) with Android's [NsdManager], following
 * [endpoint]: a new port replaces the registration, `null` withdraws it, and cancelling the job
 * from [start] unregisters too. Put a stable id in [txt] (key [LanDiscovery.ID_KEY]) so clients
 * recognise the device after its address changes, or after Android renames a clashing instance
 * ("Name (2)").
 *
 * [LanEndpoint.host] is not used: Android announces the service on every network it is on. With
 * [access], announces only once the local network question was answered, and not at all when it
 * was refused.
 */
class NsdAnnouncer(
  private val nsd: NsdManager,
  serviceType: String,
  private val instanceName: String,
  private val endpoint: StateFlow<LanEndpoint?>,
  private val txt: Map<String, String> = emptyMap(),
  private val access: LocalNetworkAccess? = null,
) : LanAnnouncing {
  private val type = normalizeServiceType(serviceType)

  // NsdManager rejects a listener that is already registered, so each registration gets its own.
  private var active: TrackedRegistration? = null

  override fun start(scope: CoroutineScope): Job =
    scope.launch {
      if (access != null) {
        access.awaitAnswer()
        if (!access.granted()) return@launch
      }
      try {
        endpoint.collect { current ->
          withdraw()
          if (current != null) announce(current)
        }
      } finally {
        withdraw()
      }
    }

  @Synchronized
  private fun announce(at: LanEndpoint) {
    val created = TrackedRegistration()
    try {
      val info =
        NsdServiceInfo().apply {
          serviceName = instanceName
          serviceType = type
          port = at.port
          txt.forEach { (key, value) -> setAttribute(key, value) }
        }
      active = created
      nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, created)
    } catch (e: Exception) {
      if (active === created) active = null
      // Bad TXT entries or a busy manager; clients can still connect by address or QR code.
      Log.w(TAG, "Could not announce $type on the LAN", e)
    }
  }

  @Synchronized
  private fun withdraw() {
    val current = active ?: return
    active = null
    when (current.state) {
      RegState.REGISTERING -> current.state = RegState.WITHDRAW_PENDING
      RegState.REGISTERED -> {
        current.state = RegState.WITHDRAW_PENDING
        runCatching { nsd.unregisterService(current) }
      }
      RegState.WITHDRAW_PENDING -> Unit
    }
  }

  override fun close() = withdraw()

  private enum class RegState {
    REGISTERING,
    REGISTERED,
    WITHDRAW_PENDING,
  }

  private inner class TrackedRegistration : NsdManager.RegistrationListener {
    var state: RegState = RegState.REGISTERING

    override fun onServiceRegistered(info: NsdServiceInfo) {
      val shouldUnregister =
        synchronized(this@NsdAnnouncer) {
          if (state == RegState.WITHDRAW_PENDING || active !== this) {
            state = RegState.WITHDRAW_PENDING
            true
          } else {
            state = RegState.REGISTERED
            false
          }
        }
      if (shouldUnregister) {
        runCatching { nsd.unregisterService(this) }
      } else {
        Log.i(TAG, "Announced $type as ${info.serviceName}")
      }
    }

    override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
      Log.w(TAG, "Could not announce $type on the LAN (error $errorCode)")
      synchronized(this@NsdAnnouncer) {
        state = RegState.WITHDRAW_PENDING
        if (active === this) active = null
      }
    }

    override fun onServiceUnregistered(info: NsdServiceInfo) = Unit

    override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {
      Log.w(TAG, "Could not withdraw the LAN announcement (error $errorCode)")
    }
  }

  private companion object {
    const val TAG = "AppKitLan"
  }
}
