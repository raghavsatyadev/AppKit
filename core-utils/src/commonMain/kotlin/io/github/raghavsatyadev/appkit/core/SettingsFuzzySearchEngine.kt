package io.github.raghavsatyadev.appkit.core

import kotlin.math.max
import kotlin.math.min

/** The text of one searchable entry (a setting, a screen, a command). */
data class SearchFields(
  val title: String,
  val subtitle: String = "",
  val category: String = "",
  val keywords: List<String> = emptyList(),
)

/** One hit: [item] with a 0..1 [score]. */
data class FuzzySearchHit<T>(val item: T, val score: Float, val fields: SearchFields)

/** Hits split into strong [top] matches and weaker [related] ones, best first. */
data class FuzzySearchResult<T>(val top: List<FuzzySearchHit<T>>, val related: List<FuzzySearchHit<T>>) {
  val isEmpty: Boolean
    get() = top.isEmpty() && related.isEmpty()
}

/**
 * Typo-tolerant search for settings screens (ported from OpenPlayer): exact and prefix matches on
 * the title and keywords first, then substrings in title, keywords, subtitle and category, then
 * per-word Levenshtein similarity. Case and diacritics are ignored (`"Ecran"` finds `"Écran"`).
 * Pure Kotlin: runs on every target.
 */
object SettingsFuzzySearchEngine {
  const val TOP_THRESHOLD = 0.70f
  const val RELATED_THRESHOLD = 0.35f
  private val WHITESPACE = Regex("\\s+")

  fun <T> search(query: String, items: List<T>, fields: (T) -> SearchFields): FuzzySearchResult<T> {
    val normalizedQuery = normalize(query)
    if (normalizedQuery.isEmpty()) return FuzzySearchResult(emptyList(), emptyList())
    val queryTokens = normalizedQuery.split(WHITESPACE).filter { it.isNotBlank() }
    val hits =
      items
        .mapNotNull { item ->
          val f = fields(item)
          val score = score(normalizedQuery, queryTokens, f)
          if (score >= RELATED_THRESHOLD) FuzzySearchHit(item, score, f) else null
        }
        .sortedByDescending { it.score }
    return FuzzySearchResult(
      top = hits.filter { it.score >= TOP_THRESHOLD },
      related = hits.filter { it.score < TOP_THRESHOLD },
    )
  }

  /** The 0..1 score of [fields] for [query]. */
  fun score(query: String, fields: SearchFields): Float {
    val normalized = normalize(query)
    return score(normalized, normalized.split(WHITESPACE).filter { it.isNotBlank() }, fields)
  }

  private fun score(query: String, queryTokens: List<String>, fields: SearchFields): Float {
    val title = normalize(fields.title)
    val subtitle = normalize(fields.subtitle)
    val category = normalize(fields.category)
    val keywords = fields.keywords.map(::normalize)

    if (title == query) return 1.0f
    if (title.startsWith(query)) return 0.95f
    for (kw in keywords) {
      if (kw == query) return 0.92f
      if (kw.startsWith(query)) return 0.88f
    }
    if (title.contains(query)) return 0.85f
    if (keywords.any { it.contains(query) }) return 0.82f
    if (subtitle.contains(query)) return 0.75f
    if (category.isNotEmpty() && category.contains(query)) return 0.65f

    if (queryTokens.isEmpty()) return 0f
    val titleTokens = title.split(WHITESPACE)
    val keywordTokens = keywords.flatMap { it.split(WHITESPACE) }
    val subtitleTokens = if (subtitle.isBlank()) emptyList() else subtitle.split(WHITESPACE)
    var total = 0f
    for (token in queryTokens) {
      var best = 0f
      for (tt in titleTokens) {
        best =
          when {
            tt.startsWith(token) -> max(best, 0.8f)
            tt.contains(token) -> max(best, 0.7f)
            else -> similarity(token, tt).let { if (it >= 0.7f) max(best, it * 0.75f) else best }
          }
      }
      for (kt in keywordTokens) {
        best =
          if (kt.startsWith(token)) max(best, 0.75f)
          else similarity(token, kt).let { if (it >= 0.7f) max(best, it * 0.7f) else best }
      }
      if (best < 0.6f && subtitleTokens.any { it.startsWith(token) }) best = 0.6f
      total += best
    }
    return (total / queryTokens.size).coerceIn(0f, 1f)
  }

  /** Lower-case, diacritics folded, trimmed. */
  fun normalize(text: String): String = foldDiacritics(text.lowercase()).trim()

  /** 1 - edit distance / longer length. */
  fun similarity(a: String, b: String): Float {
    if (a.isBlank() || b.isBlank()) return 0f
    if (a == b) return 1f
    return 1f - levenshtein(a, b).toFloat() / max(a.length, b.length)
  }

  /** Levenshtein edit distance in O(min(a, b)) memory. */
  fun levenshtein(a: String, b: String): Int {
    if (a.length < b.length) return levenshtein(b, a)
    var previous = IntArray(b.length + 1) { it }
    var current = IntArray(b.length + 1)
    for (i in 1..a.length) {
      current[0] = i
      for (j in 1..b.length) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        current[j] = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
      }
      val swap = previous
      previous = current
      current = swap
    }
    return previous[b.length]
  }
}

/**
 * Removes combining marks (U+0300..U+036F) and maps common precomposed Latin letters to their base
 * letter, without `java.text.Normalizer` (not on every target).
 */
fun foldDiacritics(text: String): String {
  if (text.all { it.code < 0x80 }) return text
  val out = StringBuilder(text.length)
  for (c in text) {
    if (c.code in 0x0300..0x036F) continue
    val index = FOLD_FROM.indexOf(c)
    if (index >= 0) out.append(FOLD_TO[index]) else out.append(c)
  }
  return out.toString()
}

private const val FOLD_FROM =
  "ÀÁÂÃÄÅàáâãäåĀāĂăĄąÇçĆćĈĉĊċČčĎďĐđÈÉÊËèéêëĒēĔĕĖėĘęĚěĜĝĞğĠġĢģĤĥĦħÌÍÎÏìíîïĨĩĪīĬĭĮįİı" +
    "ĴĵĶķĹĺĻļĽľĿŀŁłÑñŃńŅņŇňÒÓÔÕÖØòóôõöøŌōŎŏŐőŔŕŖŗŘřŚśŜŝŞşŠšŢţŤťŦŧÙÚÛÜùúûüŨũŪūŬŭŮůŰűŲų" +
    "ŴŵÝýÿŶŷŸŹźŻżŽž"
private const val FOLD_TO =
  "AAAAAAaaaaaaAaAaAaCcCcCcCcCcDdDdEEEEeeeeEeEeEeEeEeGgGgGgGgHhHhIIIIiiiiIiIiIiIiIi" +
    "JjKkLlLlLlLlLlNnNnNnNnOOOOOOooooooOoOoOoRrRrRrSsSsSsSsTtTtTtUUUUuuuuUuUuUuUuUuUu" +
    "WwYyyYyYZzZzZz"
