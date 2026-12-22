package io.github.raghavsatyadev.appkit.diagnostics

/**
 * Scrubs common PII, local user paths, LAN IPs, emails, and auth tokens from logs and stack traces
 * before anything is previewed, copied, exported, or prefilled into a GitHub issue URL.
 */
object LogRedactor {
  private val windowsUserPath =
    Regex("""(?i)[A-Z]:(?:\\{1,2}|/)Users(?:\\{1,2}|/)[^\\/\r\n"'<>|:*?,]+(?=[\\/])|[A-Z]:(?:\\{1,2}|/)Users(?:\\{1,2}|/)[^\\/\s"'<>|:*?,]+""")
  private val unixHomePath = Regex("""/(?:Users|home)/[^/\s"'<>|]+""")
  // Bounded, so a long unbroken string can't make the scan quadratic.
  private val emailRegex = Regex("""[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,255}\.[A-Za-z]{2,}""")
  private val ipv4Regex =
    Regex("""\b(?:25[0-5]|2[0-4]\d|1?\d?\d)(?:\.(?:25[0-5]|2[0-4]\d|1?\d?\d)){3}\b""")
  private val ipv6Regex =
    Regex("""(?i)(?<![0-9a-z:.])(?:(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}|(?=[0-9a-f:]*[0-9a-f])(?=[0-9a-f:]*::)(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4}){0,6})?::(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4}){0,6})?)(?:%[0-9a-z._-]+)?(?![0-9a-z:])""")
  private val bearerRegex = Regex("""(?i)\b(Bearer|Basic)\s+[A-Za-z0-9\-._~+/]+=*""")

  /**
   * A value in JSON-escaped, double or single quotes. An unclosed or very heavily escaped one runs to
   * the line end, so a cut-off or long secret never leaks its tail.
   */
  private const val QUOTED =
    """\\"[^"\\\r\n]*(?:(?:\\{3}"|\\[^"\r\n])[^"\\\r\n]*){0,128}(?:\\?"|[^\r\n]*)|""" +
      """\\'[^'\\\r\n]*(?:(?:\\{3}'|\\[^'\r\n])[^'\\\r\n]*){0,128}(?:\\?'|[^\r\n]*)|""" +
      """"[^"\\\r\n]*(?:\\.[^"\\\r\n]*){0,128}(?:"|[^\r\n]*)|""" +
      """'[^'\\\r\n]*(?:\\.[^'\\\r\n]*){0,128}(?:'|[^\r\n]*)"""

  /** The rest of the line is secret: these headers hold several values. */
  private val headerRegex =
    Regex("""(?i)((?:\\?["'])?)\b((?:set-)?cookie|(?:proxy-)?authorization)\b\1\s*[:=]\s*(?:$QUOTED|[^\r\n]+)""")
  private val secretParamRegex =
    Regex(
      """(?i)((?:\\?["'])?)\b([A-Za-z0-9_-]{0,128}(?:token|api[_-]?key|(?:access|private|signing|encryption)[_-]?key|secret|password|passwd|pwd|auth|authorization|session[_-]?id))\b\1\s*[:=]\s*(?:$QUOTED|[^\s&;,"']+)"""
    )
  private val ghTokenRegex = Regex("""\b(?:ghp|gho|ghu|ghs|ghr|github_pat)_[A-Za-z0-9_]{16,}\b""")

  fun redact(input: String, extraPatterns: List<Regex> = emptyList()): String {
    if (input.isEmpty()) return input
    var out = input
    out = windowsUserPath.replace(out, """~""")
    out = unixHomePath.replace(out, """~""")
    out = bearerRegex.replace(out) { "${it.groupValues[1]} <REDACTED>" }
    out = ghTokenRegex.replace(out, "<REDACTED_TOKEN>")
    out = headerRegex.replace(out) { "${it.groupValues[1]}${it.groupValues[2]}${it.groupValues[1]}=<REDACTED>" }
    out = secretParamRegex.replace(out) { "${it.groupValues[1]}${it.groupValues[2]}${it.groupValues[1]}=<REDACTED>" }
    out = emailRegex.replace(out, "<REDACTED_EMAIL>")
    out = ipv4Regex.replace(out, "<REDACTED_IP>")
    out = ipv6Regex.replace(out, "<REDACTED_IP>")
    for (pattern in extraPatterns) {
      out = pattern.replace(out, "<REDACTED>")
    }
    return out
  }
}
