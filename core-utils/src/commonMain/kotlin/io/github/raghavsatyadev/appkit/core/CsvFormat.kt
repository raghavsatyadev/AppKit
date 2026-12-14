package io.github.raghavsatyadev.appkit.core

/**
 * RFC 4180 CSV: fields holding a comma, quote or line break are quoted, quotes doubled, CRLF rows.
 * [parse] reads it back (and accepts LF rows and a trailing newline).
 */
object CsvFormat {
  /** Header row plus [rows]. */
  fun format(headers: List<String>, rows: List<List<String>>): String = buildString {
    appendRow(headers)
    rows.forEach { appendRow(it) }
  }

  /** [rows] only. */
  fun format(rows: List<List<String>>): String = buildString { rows.forEach { appendRow(it) } }

  /** One quoted-if-needed field. A leading `=+-@` is kept as is; guard spreadsheet formulas yourself. */
  fun field(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\""
    else value

  /** One row, without the line break. */
  fun row(cells: List<String>): String = cells.joinToString(",") { field(it) }

  /** Parses CSV text into rows of fields. */
  fun parse(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    fun endField() {
      row += field.toString()
      field.clear()
    }
    fun endRow() {
      endField()
      rows += row
      row = mutableListOf()
    }
    while (i < text.length) {
      val c = text[i]
      if (quoted) {
        when {
          c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
            field.append('"')
            i++
          }
          c == '"' -> quoted = false
          else -> field.append(c)
        }
      } else {
        when (c) {
          '"' -> quoted = true
          ',' -> endField()
          '\r' -> {
            endRow()
            if (i + 1 < text.length && text[i + 1] == '\n') i++
          }
          '\n' -> endRow()
          else -> field.append(c)
        }
      }
      i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
    return rows
  }

  private fun StringBuilder.appendRow(cells: List<String>) {
    cells.joinTo(this, ",") { field(it) }
    append("\r\n")
  }
}
