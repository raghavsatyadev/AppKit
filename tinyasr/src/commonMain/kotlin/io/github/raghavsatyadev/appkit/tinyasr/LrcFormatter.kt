package io.github.raghavsatyadev.appkit.tinyasr

import kotlin.math.roundToLong

/** Turns recognized words into synced lyrics or readable text. */
object LrcFormatter {
  /**
   * One `[mm:ss.xx]` line per phrase. A line ends at a line break word, before a silence longer than
   * [maxGapSec], or when the next word would pass [maxCharsPerLine].
   */
  fun formatWordsToLrc(
    words: List<TimedWord>,
    maxCharsPerLine: Int = 52,
    maxGapSec: Double = 1.2,
  ): String {
    val lines = mutableListOf<String>()
    val line = StringBuilder()
    var lineStart = 0.0
    var previousEnd = 0.0

    fun endLine() {
      if (line.isNotEmpty()) lines += timestamp(lineStart) + line
      line.clear()
    }

    for (word in words) {
      if (word.isBreak) {
        endLine()
        continue
      }
      val text = word.text.trim()
      if (text.isEmpty()) continue
      val space = if (word.join) 0 else 1
      if (
        line.isNotEmpty() &&
          (word.start - previousEnd > maxGapSec ||
            line.length + space + text.length > maxCharsPerLine)
      ) {
        endLine()
      }
      if (line.isEmpty()) lineStart = word.start else if (!word.join) line.append(' ')
      line.append(text)
      previousEnd = word.end
    }
    endLine()
    return lines.joinToString("\n")
  }

  /** Running text, with the line and paragraph breaks of the paragraph model when it was loaded. */
  fun formatWordsToPlainText(words: List<TimedWord>): String {
    val out = StringBuilder()
    for (word in words) {
      if (word.isBreak) {
        out.append(word.text.filter { it == '\n' })
        continue
      }
      val text = word.text.trim()
      if (text.isEmpty()) continue
      if (out.isNotEmpty() && out.last() != '\n' && !word.join) out.append(' ')
      out.append(text)
    }
    return out.trim().toString()
  }

  private val TimedWord.isBreak: Boolean
    get() = '\n' in text && text.isBlank()

  private fun timestamp(seconds: Double): String {
    val hundredths = if (seconds > 0) (seconds * 100).roundToLong() else 0L
    fun pad(value: Long) = value.toString().padStart(2, '0')
    return "[${pad(hundredths / 6000)}:${pad(hundredths / 100 % 60)}.${pad(hundredths % 100)}]"
  }
}
