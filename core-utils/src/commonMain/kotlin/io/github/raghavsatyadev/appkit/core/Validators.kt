package io.github.raghavsatyadev.appkit.core

/** Input checks shared by forms; each returns `true` when [value] is acceptable. */
object Validators {
  private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
  private val HOSTNAME = Regex("^(?=.{1,253}$)([A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)(\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$")
  private val SEMVER = Regex("^v?\\d+(\\.\\d+){0,2}([-+][0-9A-Za-z.-]+)?$")

  fun isNotBlank(value: String?): Boolean = !value.isNullOrBlank()

  fun hasLength(value: String?, range: IntRange): Boolean = (value?.length ?: 0) in range

  fun isEmail(value: String?): Boolean = value != null && EMAIL.matches(value.trim())

  /** An absolute `http`/`https` URL with a host (and [httpsOnly], only `https`). */
  fun isWebUrl(value: String?, httpsOnly: Boolean = false): Boolean {
    val text = value?.trim() ?: return false
    val scheme = text.substringBefore("://", "").lowercase()
    if (scheme != "https" && (httpsOnly || scheme != "http")) return false
    val authority = text.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
    val host = authority.substringAfterLast('@').let { if (it.startsWith('[')) it else it.substringBefore(':') }
    return host.isNotEmpty() && (isHostname(host) || isIpv4(host) || host.startsWith('['))
  }

  fun isHostname(value: String?): Boolean = value != null && HOSTNAME.matches(value)

  fun isIpv4(value: String?): Boolean {
    val parts = value?.split('.') ?: return false
    return parts.size == 4 &&
      parts.all { p -> p.isNotEmpty() && p.length <= 3 && p.all(Char::isDigit) && p.toInt() in 0..255 && (p == "0" || !p.startsWith('0')) }
  }

  /** A private (RFC 1918) or link-local IPv4 address: a LAN device. */
  fun isPrivateIpv4(value: String?): Boolean {
    if (!isIpv4(value)) return false
    val (a, b) = value!!.split('.').map(String::toInt)
    return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168) || (a == 169 && b == 254)
  }

  fun isPort(value: Int?): Boolean = value != null && value in 1..65_535

  fun isPort(value: String?): Boolean = isPort(value?.trim()?.toIntOrNull())

  /** `host:port` with a valid host (name, IPv4 or bracketed IPv6) and port. */
  fun isHostPort(value: String?): Boolean {
    val text = value?.trim() ?: return false
    val host = text.substringBeforeLast(':', "")
    val port = text.substringAfterLast(':', "")
    if (!isPort(port)) return false
    return isIpv4(host) || isHostname(host) || (host.startsWith('[') && host.endsWith(']'))
  }

  fun isSemVer(value: String?): Boolean = value != null && SEMVER.matches(value.trim())

  /** At least [minLength] characters and not all the same character. */
  fun isPasswordStrong(value: String?, minLength: Int = 10): Boolean =
    value != null && value.length >= minLength && value.toSet().size > 1
}
