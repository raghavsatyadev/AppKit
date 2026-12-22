package io.github.raghavsatyadev.appkit.lan

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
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
    emitAll(
      search().retryWhen { cause, _ ->
        if (cause is IOException) {
          delay(5.seconds)
          true
        } else {
          false
        }
      }
    )
  }

  private fun search(): Flow<List<DiscoveredService>> = callbackFlow {
    val found = ConcurrentHashMap<String, DiscoveredService>()
    val resolveJobs = ConcurrentHashMap<String, Job>()
    // Call while holding `found`, so an older list can't be sent after a newer one.
    fun send() = trySend(found.values.sortedBy { it.name })
    val listener =
      object : NsdManager.DiscoveryListener {
        override fun onServiceFound(info: NsdServiceInfo) {
          val name = info.serviceName
          val job =
            launch {
              val resolved = resolve(info) ?: return@launch
              synchronized(found) {
                ensureActive()
                found[name] = resolved
                send()
              }
            }
          resolveJobs.put(name, job)?.cancel()
          job.invokeOnCompletion { resolveJobs.remove(name, job) }
        }

        override fun onServiceLost(info: NsdServiceInfo) {
          synchronized(found) {
            resolveJobs.remove(info.serviceName)?.cancel()
            if (found.remove(info.serviceName) != null) send()
          }
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
          close(IOException("NSD start failed: $errorCode"))
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

        override fun onDiscoveryStarted(serviceType: String) = Unit

        override fun onDiscoveryStopped(serviceType: String) = Unit
      }
    synchronized(found) { send() }
    nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
    awaitClose { runCatching { nsd.stopServiceDiscovery(listener) } }
  }

  private suspend fun resolve(info: NsdServiceInfo): DiscoveredService? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      withTimeoutOrNull(resolveTimeout) { resolveWithCallback(info) }
    } else {
      resolving.withLock {
        // A timed-out resolve can't be cancelled before Android 14 and keeps the only slot busy, so
        // wait for it instead of dropping the next service.
        repeat(LEGACY_ATTEMPTS) { attempt ->
          val outcome = withTimeoutOrNull(resolveTimeout) { resolveLegacy(info) } ?: return@withLock null
          if (outcome.alreadyActive && attempt < LEGACY_ATTEMPTS - 1) {
            delay(1.seconds)
          } else {
            return@withLock outcome.service
          }
        }
        null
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

  private data class LegacyResolveResult(
    val service: DiscoveredService?,
    val alreadyActive: Boolean = false,
  )

  @Suppress("DEPRECATION")
  private suspend fun resolveLegacy(info: NsdServiceInfo): LegacyResolveResult =
    suspendCancellableCoroutine { continuation ->
      nsd.resolveService(
        info,
        object : NsdManager.ResolveListener {
          override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            if (continuation.isActive) {
              continuation.resume(
                LegacyResolveResult(
                  service = null,
                  alreadyActive = errorCode == NsdManager.FAILURE_ALREADY_ACTIVE,
                )
              )
            }
          }

          override fun onServiceResolved(resolved: NsdServiceInfo) {
            val service = toService(resolved, listOfNotNull(resolved.host?.hostAddress))
            if (continuation.isActive) continuation.resume(LegacyResolveResult(service = service))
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
    const val LEGACY_ATTEMPTS = 10
    val EXECUTOR = Executors.newSingleThreadExecutor()
  }
}
