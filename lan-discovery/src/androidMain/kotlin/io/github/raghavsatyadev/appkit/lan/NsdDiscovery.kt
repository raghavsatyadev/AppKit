package io.github.raghavsatyadev.appkit.lan

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [LanDiscovery] for [serviceType] (`_myapp._tcp`) with Android's [NsdManager], which handles
 * multicast itself. Resolves with `registerServiceInfoCallback` on Android 14+ (all addresses) and
 * the serialized legacy `resolveService` before. With [access], searches only once the local
 * network question was answered, and not at all when it was refused.
 */
class NsdDiscovery(
  private val nsd: NsdManager,
  serviceType: String,
  private val access: LocalNetworkAccess? = null,
  private val resolveTimeout: Duration = 5.seconds,
) : LanDiscovery {
  private val type = normalizeServiceType(serviceType)

  // Before Android 14 the manager resolves one service at a time.
  private val resolving = Mutex()

  override fun discover(): Flow<List<DiscoveredService>> = flow {
    if (access != null) {
      access.awaitAnswer()
      if (!access.granted()) {
        emit(emptyList())
        return@flow
      }
    }
    emitAll(search())
  }

  private fun search(): Flow<List<DiscoveredService>> = callbackFlow {
    val found = ConcurrentHashMap<String, DiscoveredService>()
    fun send() = trySend(found.values.sortedBy { it.name })
    val listener =
      object : NsdManager.DiscoveryListener {
        override fun onServiceFound(info: NsdServiceInfo) {
          launch {
            found[info.serviceName] = resolve(info) ?: return@launch
            send()
          }
        }

        override fun onServiceLost(info: NsdServiceInfo) {
          if (found.remove(info.serviceName) != null) send()
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

        override fun onDiscoveryStarted(serviceType: String) = Unit

        override fun onDiscoveryStopped(serviceType: String) = Unit
      }
    send()
    nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
    awaitClose { runCatching { nsd.stopServiceDiscovery(listener) } }
  }

  private suspend fun resolve(info: NsdServiceInfo): DiscoveredService? =
    withTimeoutOrNull(resolveTimeout) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        resolveWithCallback(info)
      } else {
        resolving.withLock { resolveLegacy(info) }
      }
    }

  /** Android 14+ only; callers check the SDK level. */
  private suspend fun resolveWithCallback(info: NsdServiceInfo): DiscoveredService? {
    val result = CompletableDeferred<DiscoveredService?>()
    val callback =
      object : NsdManager.ServiceInfoCallback {
        override fun onServiceUpdated(resolved: NsdServiceInfo) {
          toService(resolved, resolved.hostAddresses.mapNotNull { it.hostAddress })
            ?.let(result::complete)
        }

        override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
          result.complete(null)
        }

        override fun onServiceLost() = Unit

        override fun onServiceInfoCallbackUnregistered() = Unit
      }
    nsd.registerServiceInfoCallback(info, EXECUTOR, callback)
    return try {
      result.await()
    } finally {
      runCatching { nsd.unregisterServiceInfoCallback(callback) }
    }
  }

  @Suppress("DEPRECATION")
  private suspend fun resolveLegacy(info: NsdServiceInfo): DiscoveredService? =
    suspendCancellableCoroutine { continuation ->
      nsd.resolveService(
        info,
        object : NsdManager.ResolveListener {
          override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            if (continuation.isActive) continuation.resume(null)
          }

          override fun onServiceResolved(resolved: NsdServiceInfo) {
            val service = toService(resolved, listOfNotNull(resolved.host?.hostAddress))
            if (continuation.isActive) continuation.resume(service)
          }
        },
      )
    }

  private fun toService(resolved: NsdServiceInfo, addresses: List<String>): DiscoveredService? =
    DiscoveredService.of(
      name = resolved.serviceName,
      serviceType = type,
      addresses = addresses,
      port = resolved.port,
      attributes =
        resolved.attributes.orEmpty().map { (key, value) ->
          key.lowercase() to (value?.decodeToString() ?: "")
        }.toMap(),
    )

  private companion object {
    val EXECUTOR = Executors.newSingleThreadExecutor()
  }
}
