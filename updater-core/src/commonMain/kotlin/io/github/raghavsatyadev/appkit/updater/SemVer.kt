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
    val preA = prereleaseParts(a)
    val preB = prereleaseParts(b)
    if (preA.isEmpty() && preB.isEmpty()) return 0
    if (preA.isEmpty()) return 1
    if (preB.isEmpty()) return -1
    for (i in 0 until minOf(preA.size, preB.size)) {
      val pa = preA[i]
      val pb = preB[i]
      if (pa == pb) continue
      val numA = pa.toLongOrNull()
      val numB = pb.toLongOrNull()
      return when {
        numA != null && numB != null -> numA.compareTo(numB)
        numA != null -> -1
        numB != null -> 1
        else -> pa.compareTo(pb)
      }
    }
    return preA.size.compareTo(preB.size)
  }

  private fun prereleaseParts(version: String): List<String> {
    val noBuild = clean(version).substringBefore('+')
    val idx = noBuild.indexOf('-')
    return if (idx < 0) emptyList() else noBuild.substring(idx + 1).split('.').filter { it.isNotEmpty() }
  }

  /** [candidate] is a later version than [current]. */
  fun isNewerVersion(candidate: String, current: String): Boolean = compare(candidate, current) > 0
}
