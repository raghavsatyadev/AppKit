package io.github.raghavsatyadev.appkit.lan

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A DNS-SD service found on the local network.
 *
 * @property name the instance name (usually the computer's name).
 * @property serviceType the DNS-SD type without `.local.`, for example `_myapp._tcp`.
 * @property host the preferred address (private IPv4 first), as text.
 * @property addresses every announced address, as text.
 * @property attributes the TXT record, decoded as UTF-8.
 */
data class DiscoveredService(
  val name: String,
  val serviceType: String,
  val host: String,
  val port: Int,
  val addresses: List<String> = listOf(host),
  val attributes: Map<String, String> = emptyMap(),
) {
  /** `host:port`, with IPv6 hosts in brackets. */
  val address: String
    get() = if (':' in host) "[$host]:$port" else "$host:$port"

  /** The stable id from the TXT record ([LanDiscovery.ID_KEY] by default), if announced. */
  fun id(key: String = LanDiscovery.ID_KEY): String? = attributes[key]?.trim()?.takeIf { it.isNotEmpty() }

  companion object {
    /**
     * Builds a service from raw resolver output, picking a usable address (IPv4 first, link-local
     * last); `null` when no address or port is usable.
     */
    fun of(
      name: String,
      serviceType: String,
      addresses: List<String>,
      port: Int,
      attributes: Map<String, String> = emptyMap(),
    ): DiscoveredService? {
      if (port !in 1..65_535) return null
      val usable = addresses.map { it.substringBefore('%').trim() }.filter { it.isNotEmpty() }.distinct()
      val sorted = usable.sortedBy { addressRank(it) }
      val host = sorted.firstOrNull() ?: return null
      return DiscoveredService(name, normalizeServiceType(serviceType), host, port, sorted, attributes)
    }

    private fun addressRank(ip: String): Int =
      when {
        ':' !in ip && ip.startsWith("169.254.") -> 2
        ':' !in ip -> 0
        ip.lowercase().startsWith("fe80") -> 3
        else -> 1
      }
  }
}

/** Services announcing one DNS-SD type on the local network. */
fun interface LanDiscovery {
  /** The services found so far, while collected. Starts with an empty list. */
  fun discover(): Flow<List<DiscoveredService>>

  companion object {
    /** TXT key that carries a stable id, so a moved computer is recognised again. */
    const val ID_KEY = "id"
  }
}

/** The service whose TXT [idKey] is [id] when it shows up within [timeout], else `null`. */
suspend fun LanDiscovery.find(
  id: String,
  timeout: Duration = 6.seconds,
  idKey: String = LanDiscovery.ID_KEY,
): DiscoveredService? =
  withTimeoutOrNull(timeout) {
    discover().mapNotNull { list -> list.firstOrNull { it.id(idKey) == id } }.firstOrNull()
  }

/** `_myapp._tcp.local.` / `_myapp._tcp.` / `_myapp._tcp` → `_myapp._tcp`. */
fun normalizeServiceType(type: String): String = type.trim().trimEnd('.').removeSuffix(".local").trimEnd('.')
