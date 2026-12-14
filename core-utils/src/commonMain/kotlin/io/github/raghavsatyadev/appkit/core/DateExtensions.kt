package io.github.raghavsatyadev.appkit.core

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Epoch-millisecond date helpers in pure Kotlin (no kotlinx-datetime): UTC calendar fields, ISO
 * text and short relative times. Use the platform's formatter for localized, time-zone aware text.
 */
object Dates {
  const val SECOND_MS = 1_000L
  const val MINUTE_MS = 60 * SECOND_MS
  const val HOUR_MS = 60 * MINUTE_MS
  const val DAY_MS = 24 * HOUR_MS

  /** Now, in epoch milliseconds. */
  @OptIn(ExperimentalTime::class)
  fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
}

/** A UTC calendar date. */
data class UtcDate(val year: Int, val month: Int, val day: Int) : Comparable<UtcDate> {
  override fun compareTo(other: UtcDate): Int = compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

  /** `yyyy-MM-dd`. */
  override fun toString(): String = "${pad(year, 4)}-${pad(month, 2)}-${pad(day, 2)}"

  /** Days since 1970-01-01. */
  fun toEpochDay(): Long {
    // Howard Hinnant's days_from_civil.
    val y = if (month <= 2) year - 1L else year.toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097 + doe - 719_468
  }

  companion object {
    /** The date of [epochDay] (days since 1970-01-01). */
    fun ofEpochDay(epochDay: Long): UtcDate {
      // Howard Hinnant's civil_from_days.
      val z = epochDay + 719_468
      val era = (if (z >= 0) z else z - 146_096) / 146_097
      val doe = z - era * 146_097
      val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
      val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
      val mp = (5 * doy + 2) / 153
      val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
      val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
      val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
      return UtcDate(year, month, day)
    }

    /** Parses `yyyy-MM-dd`, or `null`. */
    fun parse(text: String): UtcDate? {
      val parts = text.trim().split('-')
      if (parts.size != 3) return null
      val (y, m, d) = parts.map { it.toIntOrNull() ?: return null }
      if (m !in 1..12 || d !in 1..daysInMonth(y, m)) return null
      return UtcDate(y, m, d)
    }

    fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    fun daysInMonth(year: Int, month: Int): Int =
      when (month) {
        2 -> if (isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
      }
  }
}

/** The UTC date of this epoch-millisecond instant. */
fun Long.toUtcDate(): UtcDate = UtcDate.ofEpochDay(floorDiv(this, Dates.DAY_MS))

/** `yyyy-MM-ddTHH:mm:ssZ` for this epoch-millisecond instant. */
fun Long.toIsoUtc(): String {
  val msOfDay = floorMod(this, Dates.DAY_MS)
  val h = msOfDay / Dates.HOUR_MS
  val m = msOfDay % Dates.HOUR_MS / Dates.MINUTE_MS
  val s = msOfDay % Dates.MINUTE_MS / Dates.SECOND_MS
  return "${toUtcDate()}T${pad(h, 2)}:${pad(m, 2)}:${pad(s, 2)}Z"
}

/** Epoch milliseconds at the start of this UTC date. */
fun UtcDate.startOfDayMillis(): Long = toEpochDay() * Dates.DAY_MS

/** `true` when both instants fall on the same UTC day. */
fun Long.isSameUtcDay(other: Long): Boolean = floorDiv(this, Dates.DAY_MS) == floorDiv(other, Dates.DAY_MS)

/** Short English relative time: "just now", "5 min ago", "3 h ago", "2 d ago", else the date. */
fun Long.relativeTo(nowMillis: Long = Dates.nowMillis()): String {
  val diff = nowMillis - this
  return when {
    diff < 0 -> toUtcDate().toString()
    diff < Dates.MINUTE_MS -> "just now"
    diff < Dates.HOUR_MS -> "${diff / Dates.MINUTE_MS} min ago"
    diff < Dates.DAY_MS -> "${diff / Dates.HOUR_MS} h ago"
    diff < 7 * Dates.DAY_MS -> "${diff / Dates.DAY_MS} d ago"
    else -> toUtcDate().toString()
  }
}

/** `1h 05m`, `4m 09s` or `12s` for a duration in milliseconds. */
fun Long.formatDurationShort(): String {
  val total = (this / Dates.SECOND_MS).coerceAtLeast(0)
  val h = total / 3600
  val m = total % 3600 / 60
  val s = total % 60
  return when {
    h > 0 -> "${h}h ${pad(m, 2)}m"
    m > 0 -> "${m}m ${pad(s, 2)}s"
    else -> "${s}s"
  }
}

private fun floorDiv(a: Long, b: Long): Long = a / b - if (a % b != 0L && (a xor b) < 0) 1 else 0

private fun floorMod(a: Long, b: Long): Long = a - floorDiv(a, b) * b

private fun pad(value: Number, width: Int): String = value.toString().padStart(width, '0')
