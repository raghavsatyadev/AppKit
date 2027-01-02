package io.github.raghavsatyadev.appkit.nav

import kotlinx.serialization.json.Json

@PublishedApi
internal const val NULL_NAV_SENTINEL = "__appkit_null__"

@PublishedApi
internal val DefaultNavJson: Json = Json {
  ignoreUnknownKeys = true
  encodeDefaults = true
}

private const val HEX = "0123456789ABCDEF"

/**
 * Pure RFC-3986 UTF-8 percent-encoder so JSON route arguments round-trip identically across Android
 * `Uri`, JVM, and iOS `NSURL` without `URLEncoder`'s `+`-for-space corruption.
 */
@PublishedApi
internal fun encodeNavComponent(value: String): String {
  if (value.isEmpty()) return ""
  val bytes = value.encodeToByteArray()
  val sb = StringBuilder(bytes.size + 16)
  for (b in bytes) {
    val c = b.toInt() and 0xFF
    val unreserved =
      (c in 'A'.code..'Z'.code) ||
        (c in 'a'.code..'z'.code) ||
        (c in '0'.code..'9'.code) ||
        c == '-'.code ||
        c == '.'.code ||
        c == '_'.code ||
        c == '~'.code
    if (unreserved) {
      sb.append(c.toChar())
    } else {
      sb.append('%')
      sb.append(HEX[c ushr 4])
      sb.append(HEX[c and 0x0F])
    }
  }
  return sb.toString()
}

@PublishedApi
internal fun decodeNavComponent(encoded: String): String {
  if (encoded.isEmpty() || '%' !in encoded) return encoded
  val out = ByteArray(encoded.length)
  var outIdx = 0
  var i = 0
  while (i < encoded.length) {
    val ch = encoded[i]
    if (ch == '%' && i + 2 < encoded.length) {
      val hi = hexDigit(encoded[i + 1])
      val lo = hexDigit(encoded[i + 2])
      if (hi >= 0 && lo >= 0) {
        out[outIdx++] = ((hi shl 4) or lo).toByte()
        i += 3
        continue
      }
    }
    val utf8 = ch.toString().encodeToByteArray()
    utf8.copyInto(out, outIdx)
    outIdx += utf8.size
    i++
  }
  return out.decodeToString(0, outIdx)
}

private fun hexDigit(c: Char): Int =
  when (c) {
    in '0'..'9' -> c - '0'
    in 'A'..'F' -> c - 'A' + 10
    in 'a'..'f' -> c - 'a' + 10
    else -> -1
  }
