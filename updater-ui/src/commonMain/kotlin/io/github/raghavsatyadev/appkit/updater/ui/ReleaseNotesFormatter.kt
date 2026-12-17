package io.github.raghavsatyadev.appkit.updater.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

private val headingRegex = Regex("""^#{1,6}\s+(.*)$""")
private val bulletRegex = Regex("""^(\s*)[-*+]\s+(.*)$""")
private val redundantTitleRegex = Regex("""^what'?s\s+(new|changed)\s*:?$""", RegexOption.IGNORE_CASE)
private val fullChangelogRegex =
  Regex("""^\*{0,2}Full\s+Changelog\*{0,2}\s*:\s*(https://\S+)\s*$""", RegexOption.IGNORE_CASE)
private val compareUrlRegex = Regex("""/compare/([^/\s]+)\.\.\.([^/\s]+)$""")
private val prTrailRegex = Regex("""\s+by\s+@\S+\s+in\s+(https://github\.com/\S+/pull/(\d+))$""")
private val inlineTokenRegex =
  Regex("""\[([^\]]+)\]\((https://[^)\s]+)\)|\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|\*([^*\n]+)\*|(https://[^\s)>,]+)""")

/**
 * Formats GitHub release Markdown into an [AnnotatedString] with headings, bullets, inline styles,
 * and clickable links.
 */
internal fun formatReleaseNotes(rawNotes: String, linkColor: Color): AnnotatedString {
  val linkStyles =
    TextLinkStyles(
      style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    )
  val lines = rawNotes.replace("\r\n", "\n").trim().lines()
  return buildAnnotatedString {
    var wroteAny = false
    var pendingBlank = false

    for (rawLine in lines) {
      val trimmed = rawLine.trim()
      if (trimmed.isEmpty()) {
        if (wroteAny) pendingBlank = true
        continue
      }

      val headingMatch = headingRegex.matchEntire(trimmed)
      if (headingMatch != null) {
        val headingText = headingMatch.groupValues[1].trim()
        if (!wroteAny && redundantTitleRegex.matches(headingText)) {
          continue
        }
        appendSeparator(wroteAny, pendingBlank)
        wroteAny = true
        pendingBlank = false
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
          appendInlineMarkdown(headingText, linkStyles)
        }
        continue
      }

      val changelogMatch = fullChangelogRegex.matchEntire(trimmed)
      if (changelogMatch != null) {
        val url = changelogMatch.groupValues[1]
        val label = fullChangelogLabel(url)
        appendSeparator(wroteAny, pendingBlank)
        wroteAny = true
        pendingBlank = false
        withLink(LinkAnnotation.Url(url, linkStyles)) { append(label) }
        continue
      }

      appendSeparator(wroteAny, pendingBlank)
      wroteAny = true
      pendingBlank = false

      val bulletMatch = bulletRegex.matchEntire(rawLine)
      if (bulletMatch != null) {
        val indent = if (bulletMatch.groupValues[1].length >= 2) "  " else ""
        append("${indent}• ")
        appendBulletBody(bulletMatch.groupValues[2].trim(), linkStyles)
      } else {
        appendInlineMarkdown(trimmed, linkStyles)
      }
    }
  }
}

private fun AnnotatedString.Builder.appendSeparator(wroteAny: Boolean, pendingBlank: Boolean) {
  if (!wroteAny) return
  append(if (pendingBlank) "\n\n" else "\n")
}

private fun AnnotatedString.Builder.appendBulletBody(text: String, linkStyles: TextLinkStyles) {
  val prMatch = prTrailRegex.find(text)
  if (prMatch != null) {
    val body = text.substring(0, prMatch.range.first).trimEnd()
    val url = prMatch.groupValues[1]
    val number = prMatch.groupValues[2]
    appendInlineMarkdown(body, linkStyles)
    append(" ")
    withLink(LinkAnnotation.Url(url, linkStyles)) { append("(#$number)") }
  } else {
    appendInlineMarkdown(text, linkStyles)
  }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(text: String, linkStyles: TextLinkStyles) {
  var cursor = 0
  for (match in inlineTokenRegex.findAll(text)) {
    if (match.range.first > cursor) {
      append(text.substring(cursor, match.range.first))
    }
    when {
      match.groups[1] != null && match.groups[2] != null -> {
        val label = match.groupValues[1]
        val url = match.groupValues[2]
        withLink(LinkAnnotation.Url(url, linkStyles)) { append(label) }
      }
      match.groups[3] != null -> {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(match.groupValues[3]) }
      }
      match.groups[4] != null -> {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(match.groupValues[4]) }
      }
      match.groups[5] != null -> {
        withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(match.groupValues[5]) }
      }
      match.groups[6] != null -> {
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groupValues[6]) }
      }
      match.groups[7] != null -> {
        val url = match.groupValues[7].trimEnd('.', ',', ';', ':')
        val trailing = match.groupValues[7].substring(url.length)
        withLink(LinkAnnotation.Url(url, linkStyles)) { append(shortUrlLabel(url)) }
        if (trailing.isNotEmpty()) append(trailing)
      }
    }
    cursor = match.range.last + 1
  }
  if (cursor < text.length) {
    append(text.substring(cursor))
  }
}

private fun fullChangelogLabel(url: String): String {
  val compare = compareUrlRegex.find(url)
  return if (compare != null) {
    "View full changelog (${compare.groupValues[1]} → ${compare.groupValues[2]})"
  } else {
    "View full changelog"
  }
}

private fun shortUrlLabel(url: String): String {
  val compare = compareUrlRegex.find(url)
  if (compare != null) return "${compare.groupValues[1]} → ${compare.groupValues[2]}"
  return url.removePrefix("https://").removePrefix("www.")
}
