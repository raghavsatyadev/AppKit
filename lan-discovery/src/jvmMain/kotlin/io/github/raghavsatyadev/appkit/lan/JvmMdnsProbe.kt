package io.github.raghavsatyadev.appkit.lan

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * Direct UDP mDNS prober. Sends RFC 6762 PTR queries for [serviceTypes] with the unicast-response
 * (`QU`) bit set, so responders reply straight to an ephemeral socket: no port 5353 bind, no
 * conflict with the system's own responder, and no stale system cache.
 */
class JvmMdnsProbe(
  private val serviceTypes: List<String>,
  private val unicastTimeoutMs: Int = 700,
  private val multicastTimeoutMs: Int = 550,
) {
  /** Asks [host] directly; the fastest way to read a known device's current port and TXT. */
  suspend fun query(host: String): List<DiscoveredService> =
    withContext(Dispatchers.IO) {
      runCatching {
          val address = InetAddress.getByName(host)
          DatagramSocket().use { socket ->
            for (type in serviceTypes) {
              val query = MdnsPacketCodec.buildPtrQuery(type)
              socket.send(DatagramPacket(query, query.size, address, MDNS_PORT))
            }
            collect(socket, unicastTimeoutMs.toLong(), fallbackSenderIp = host)
          }
        }
        .getOrDefault(emptyList())
    }

  /** Asks the whole link through the mDNS multicast group. */
  suspend fun discoverMulticast(): List<DiscoveredService> =
    withContext(Dispatchers.IO) {
      runCatching {
          val group = InetAddress.getByName(MDNS_MULTICAST_GROUP)
          DatagramSocket().use { socket ->
            for (type in serviceTypes) {
              val query = MdnsPacketCodec.buildPtrQuery(type)
              socket.send(DatagramPacket(query, query.size, group, MDNS_PORT))
            }
            collect(socket, multicastTimeoutMs.toLong(), fallbackSenderIp = null)
          }
        }
        .getOrDefault(emptyList())
    }

  /** A [LanDiscovery] that probes the multicast group every [interval]. */
  fun asDiscovery(interval: Duration = 3.seconds): LanDiscovery = LanDiscovery {
    flow<List<DiscoveredService>> {
        // One entry per service and address, with the rounds it has missed.
        val tracked = LinkedHashMap<String, Pair<DiscoveredService, Int>>()
        emit(emptyList())
        while (true) {
          val round = discoverMulticast().associateBy { "${it.serviceType}:${it.name}:${it.address}" }
          for ((key, service) in round) tracked[key] = service to 0
          val iterator = tracked.entries.iterator()
          while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in round) {
              val missed = entry.value.second + 1
              if (missed >= 3) iterator.remove()
              else entry.setValue(entry.value.first to missed)
            }
          }
          emit(tracked.values.map { it.first }.sortedWith(compareBy({ it.name }, { it.serviceType }, { it.address })))
          delay(interval)
        }
      }
      .distinctUntilChanged()
  }

  private fun collect(socket: DatagramSocket, budgetMs: Long, fallbackSenderIp: String?): List<DiscoveredService> {
    val found = LinkedHashMap<String, DiscoveredService>()
    val deadline = System.nanoTime() + budgetMs * 1_000_000L
    val buffer = ByteArray(BUFFER_SIZE)
    while (true) {
      val remainingMs = ((deadline - System.nanoTime()) / 1_000_000L).toInt()
      if (remainingMs <= 0) break
      socket.soTimeout = remainingMs.coerceAtMost(250)
      val reply = DatagramPacket(buffer, buffer.size)
      try {
        socket.receive(reply)
      } catch (_: SocketTimeoutException) {
        continue
      }
      val senderIp = reply.address?.hostAddress ?: fallbackSenderIp
      for (svc in MdnsPacketCodec.parseResponse(reply.data, reply.length, senderIp, serviceTypes)) {
        val key = "${svc.serviceType}:${svc.name}:${svc.address}"
        val existing = found[key]
        if (existing == null || existing.attributes.size < svc.attributes.size) found[key] = svc
      }
    }
    return found.values.toList()
  }

  private companion object {
    const val MDNS_PORT = 5353
    const val MDNS_MULTICAST_GROUP = "224.0.0.251"
    const val BUFFER_SIZE = 9000
  }
}
