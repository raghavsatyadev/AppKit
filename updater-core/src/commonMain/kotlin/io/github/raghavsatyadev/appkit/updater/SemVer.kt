package io.github.raghavsatyadev.appkit.updater

/** Release tags ("v0.0.64") against an app's `versionName` ("0.0.63"), number by number. */
object SemVer {
  /** The tag without its leading "v". */
  fun clean(tag: String): String = tag.trim().removePrefix("v").removePrefix("V")

  /** The numeric parts of [version]; suffixes like "-beta" or "+build" are left out. */
  fun versionParts(version: String): List<Int> =
    clean(version).substringBefore('-').substringBefore('+').split('.').map { part ->
      part.takeWhile(Char::isDigit).toIntOrNull() ?: 0
    }

  /** Negative, zero or positive as [a] is older than, equal to or newer than [b]. */
  fun compare(a: String, b: String): Int {
    val x = versionParts(a)
    val y = versionParts(b)
    for (i in 0 until maxOf(x.size, y.size)) {
      val diff = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
      if (diff != 0) return diff
    }
    return 0
  }

  /** [candidate] is a later version than [current]. */
  fun isNewerVersion(candidate: String, current: String): Boolean = compare(candidate, current) > 0
}
