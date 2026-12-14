package io.github.raghavsatyadev.appkit.lan

/**
 * Pure RFC 1035 / RFC 6762 mDNS PTR query encoder and response decoder.
 *
 * A direct unicast query (`QU=1`) to `<host>:5353` gets a live answer in milliseconds, which helps
 * where a system mDNS cache is slow or stale (Windows `adb`, for example).
 */
object MdnsPacketCodec {
  private const val TYPE_A = 1
  private const val TYPE_PTR = 12
  private const val TYPE_TXT = 16
  private const val TYPE_AAAA = 28
  private const val TYPE_SRV = 33
  private const val CLASS_IN_QU = 0x8001
  private const val HEADER_SIZE = 12
  private const val MAX_NAME_STEPS = 64

  /** A DNS query for `PTR <serviceType>` with the RFC 6762 unicast-response bit set. */
  fun buildPtrQuery(serviceType: String): ByteArray {
    val labels = fqdn(serviceType).trim('.').split('.').filter { it.isNotEmpty() }
    val out = ArrayList<Byte>(64)
    // Header: ID=0, Flags=0, QDCOUNT=1, ANCOUNT=0, NSCOUNT=0, ARCOUNT=0
    repeat(4) { out.add(0) }
    out.add(0)
    out.add(1)
    repeat(6) { out.add(0) }
    for (label in labels) {
      val bytes = label.encodeToByteArray()
      out.add(bytes.size.toByte())
      for (b in bytes) out.add(b)
    }
    out.add(0) // root terminator
    out.add(((TYPE_PTR ushr 8) and 0xFF).toByte())
    out.add((TYPE_PTR and 0xFF).toByte())
    out.add(((CLASS_IN_QU ushr 8) and 0xFF).toByte())
    out.add((CLASS_IN_QU and 0xFF).toByte())
    return out.toByteArray()
  }

  /**
   * Parses PTR, SRV, A, AAAA and TXT records into services. Only instances of [serviceTypes]
   * (`_x._tcp`, any suffix) are returned; `null` accepts every type. [senderIp] stands in when the
   * response has no address record for the SRV target.
   */
  fun parseResponse(
    packet: ByteArray,
    length: Int = packet.size,
    senderIp: String? = null,
    serviceTypes: Collection<String>? = null,
  ): List<DiscoveredService> {
    if (length < HEADER_SIZE) return emptyList()
    val wanted = serviceTypes?.map { normalizeServiceType(it).lowercase() }
    val qdCount = u16(packet, 4)
    val total = u16(packet, 6) + u16(packet, 8) + u16(packet, 10)
    var offset = HEADER_SIZE
    repeat(qdCount) {
      val (_, next) = readName(packet, length, offset) ?: return emptyList()
      offset = next + 4
      if (offset > length) return emptyList()
    }

    val srvByInstance = LinkedHashMap<String, SrvRecord>()
    val ipsByHost = LinkedHashMap<String, MutableList<String>>()
    val txtByInstance = LinkedHashMap<String, Map<String, String>>()
    val ptrInstances = LinkedHashSet<String>()

    repeat(total) {
      val (name, afterName) = readName(packet, length, offset) ?: return@repeat
      if (afterName + 10 > length) return@repeat
      val type = u16(packet, afterName)
      val rdLength = u16(packet, afterName + 8)
      val rdStart = afterName + 10
      val rdEnd = rdStart + rdLength
      if (rdEnd > length) return@repeat
      when (type) {
        TYPE_PTR -> readName(packet, length, rdStart)?.first?.let { ptrInstances += it }
        TYPE_SRV ->
          if (rdLength >= 6) {
            val port = u16(packet, rdStart + 4)
            readName(packet, length, rdStart + 6)?.first?.let {
              srvByInstance[name] = SrvRecord(port, it.lowercase())
            }
          }
        TYPE_A ->
          if (rdLength == 4) {
            val ip = (0 until 4).joinToString(".") { u8(packet, rdStart + it).toString() }
            ipsByHost.getOrPut(name.lowercase()) { mutableListOf() } += ip
          }
        TYPE_AAAA ->
          if (rdLength == 16) {
            val ip = (0 until 8).joinToString(":") { u16(packet, rdStart + it * 2).toString(16) }
            ipsByHost.getOrPut(name.lowercase()) { mutableListOf() } += ip
          }
        TYPE_TXT -> txtByInstance[name] = parseTxt(packet, rdStart, rdEnd)
      }
      offset = rdEnd
    }

    return (srvByInstance.keys + ptrInstances).distinct().mapNotNull { fullName ->
      val srv = srvByInstance[fullName] ?: return@mapNotNull null
      val serviceType = serviceTypeOf(fullName) ?: return@mapNotNull null
      if (wanted != null && serviceType.lowercase() !in wanted) return@mapNotNull null
      val ips = ipsByHost[srv.targetHost].orEmpty().ifEmpty { listOfNotNull(senderIp) }
      DiscoveredService.of(
        name = fullName.substringBefore(".$serviceType"),
        serviceType = serviceType,
        addresses = ips,
        port = srv.port,
        attributes = txtByInstance[fullName].orEmpty(),
      )
    }
  }

  private data class SrvRecord(val port: Int, val targetHost: String)

  /** `<instance>._x._tcp.local` → `_x._tcp`; `null` when the name has no `_x._tcp/_udp` part. */
  private fun serviceTypeOf(fullName: String): String? {
    val labels = fullName.trimEnd('.').split('.')
    val protoIndex = labels.indexOfLast { it.equals("_tcp", true) || it.equals("_udp", true) }
    if (protoIndex < 1 || !labels[protoIndex - 1].startsWith("_")) return null
    return "${labels[protoIndex - 1]}.${labels[protoIndex]}"
  }

  private fun fqdn(serviceType: String): String = "${normalizeServiceType(serviceType)}.local"

  /** TXT entries `key=value` (a bare `key` maps to ""); keys are lower-cased per RFC 6763. */
  private fun parseTxt(packet: ByteArray, start: Int, end: Int): Map<String, String> {
    val entries = LinkedHashMap<String, String>()
    var pos = start
    while (pos < end) {
      val len = u8(packet, pos++)
      if (len == 0) continue
      if (pos + len > end) break
      val entry = packet.decodeToString(pos, pos + len)
      pos += len
      val key = entry.substringBefore('=').lowercase()
      if (key.isNotEmpty() && key !in entries) entries[key] = entry.substringAfter('=', "")
    }
    return entries
  }

  private fun readName(packet: ByteArray, length: Int, start: Int): Pair<String, Int>? {
    val labels = ArrayList<String>(4)
    var pos = start
    var jumped = false
    var endPos = start
    var steps = 0
    while (pos < length && steps++ < MAX_NAME_STEPS) {
      val len = u8(packet, pos)
      if (len == 0) {
        if (!jumped) endPos = pos + 1
        return labels.joinToString(".") to endPos
      }
      if ((len and 0xC0) == 0xC0) {
        if (pos + 1 >= length) return null
        val ptr = ((len and 0x3F) shl 8) or u8(packet, pos + 1)
        if (!jumped) {
          endPos = pos + 2
          jumped = true
        }
        pos = ptr
      } else {
        pos++
        if (pos + len > length) return null
        labels += packet.decodeToString(pos, pos + len)
        pos += len
      }
    }
    return null
  }

  private fun u8(bytes: ByteArray, index: Int): Int = bytes[index].toInt() and 0xFF

  private fun u16(bytes: ByteArray, index: Int): Int = (u8(bytes, index) shl 8) or u8(bytes, index + 1)
}
