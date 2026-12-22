package io.github.raghavsatyadev.appkit.lan

import java.net.InetAddress
import java.util.logging.Level
import java.util.logging.Logger
import javax.jmdns.JmDNS
import javax.jmdns.ServiceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Announces a server on the LAN over mDNS as [serviceType] (`_myapp._tcp`), following [endpoint]:
 * a new address or port replaces the announcement, `null` withdraws it. Put a stable id in [txt]
 * (key [LanDiscovery.ID_KEY]) so clients recognise the computer after its address changes.
 *
 * macOS: through the system's own Bonjour (`dns-sd -R`), which owns port 5353 there; a second
 * responder in the app goes unseen. Elsewhere: JmDNS bound to the endpoint's address.
 */
class LanAnnouncer(
  serviceType: String,
  private val instanceName: String,
  private val endpoint: StateFlow<LanEndpoint?>,
  private val txt: Map<String, String> = emptyMap(),
) : LanAnnouncing {
  private val type = normalizeServiceType(serviceType)
  private val log = Logger.getLogger("appkit.lan")
  private var dns: JmDNS? = null
  private var dnsSd: Process? = null

  override fun start(scope: CoroutineScope): Job =
    scope.launch(Dispatchers.IO) {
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
    if (isMac) return announceMac(at)
    try {
      val created = JmDNS.create(InetAddress.getByName(at.host), instanceName)
      try {
        created.registerService(serviceInfo(at.port))
      } catch (e: Exception) {
        runCatching { created.close() }
        throw e
      }
      dns = created
      log.info("Announced $type on ${at.host}:${at.port}")
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      // Clients can still connect by address or QR code.
      log.log(Level.WARNING, "Could not announce $type on the LAN", e)
    }
  }

  /** `dns-sd -R` keeps the record registered while it runs. */
  private fun announceMac(at: LanEndpoint) {
    try {
      val command =
        listOf(DNS_SD, "-R", instanceName, type, "local", at.port.toString()) +
          txt.map { (key, value) -> "$key=$value" }
      dnsSd =
        ProcessBuilder(command)
          .redirectErrorStream(true)
          .redirectOutput(ProcessBuilder.Redirect.DISCARD)
          .start()
      log.info("Announced $type on port ${at.port} through Bonjour")
    } catch (e: Exception) {
      log.log(Level.WARNING, "Could not announce $type on the LAN", e)
    }
  }

  @Synchronized
  private fun withdraw() {
    dnsSd?.destroy()
    dnsSd = null
    val current = dns ?: return
    dns = null
    try {
      current.unregisterAllServices()
      current.close()
    } catch (e: Exception) {
      log.log(Level.WARNING, "Could not withdraw the LAN announcement", e)
    }
  }

  override fun close() = withdraw()

  /** The JmDNS record: [instanceName] as the instance, [txt] as the TXT record. */
  fun serviceInfo(port: Int): ServiceInfo = ServiceInfo.create("$type.local.", instanceName, port, 0, 0, txt)

  private companion object {
    const val DNS_SD = "/usr/bin/dns-sd"
    val isMac: Boolean = System.getProperty("os.name").orEmpty().lowercase().startsWith("mac")
  }
}
