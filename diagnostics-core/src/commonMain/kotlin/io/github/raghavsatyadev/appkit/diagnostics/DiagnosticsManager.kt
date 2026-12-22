package io.github.raghavsatyadev.appkit.diagnostics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Strictly opt-in, local-only diagnostics & crash manager.
 *
 * Nothing is logged to disk, no crash handler persists files, and no network call is ever made
 * until the user explicitly opts in and approves opening a GitHub issue.
 */
object DiagnosticsManager {
  private const val CRASH_LOOP_WINDOW_MS = 30_000L

  private val _state = MutableStateFlow(DiagnosticsState())
  val state: StateFlow<DiagnosticsState> = _state.asStateFlow()

  private var config: DiagnosticsConfig? = null
  private var platform: DiagnosticsPlatform? = null
  private val ringBuffer = ArrayDeque<LogEntry>()
  private var lastCrashTimestampMs: Long = 0L

  private var consentPromptDeferred = false

  fun initialize(
    config: DiagnosticsConfig,
    platform: DiagnosticsPlatform,
    promptOnFirstRun: Boolean = true,
  ) {
    val resolvedConfig =
      if (config.platformLabel.isBlank()) config.copy(platformLabel = platform.platformLabel) else config
    this.config = resolvedConfig
    this.platform = platform

    val hasAsked = platform.readHasAskedConsent()
    val enabled = hasAsked && platform.readIsEnabled()

    if (enabled) {
      platform.pruneOldFiles(resolvedConfig.maxRetentionDays)
      installHandlerInternal(platform)
    } else {
      platform.uninstallCrashHandler()
    }

    val pendingCrash =
      if (enabled) {
        platform.readPendingCrash() ?: platform.checkExternalCrash(enabled = true)
      } else {
        null
      }

    _state.value =
      DiagnosticsState(
        initialized = true,
        hasAskedConsent = hasAsked,
        isEnabled = enabled,
        showConsentPrompt = promptOnFirstRun && !hasAsked && !consentPromptDeferred,
        pendingCrash = pendingCrash,
        localLogBytes = if (enabled) platform.localLogBytes() else 0L,
        localLogEntryCount = withDiagnosticsLock { ringBuffer.size },
      )
  }

  fun currentConfig(): DiagnosticsConfig? = config

  fun setOptIn(enabled: Boolean) {
    val p = platform ?: return
    val cfg = config ?: return
    p.writeConsent(hasAsked = true, enabled = enabled)
    if (enabled) {
      p.pruneOldFiles(cfg.maxRetentionDays)
      installHandlerInternal(p)
    } else {
      _state.update { it.copy(isEnabled = false) }
      p.uninstallCrashHandler()
      withDiagnosticsLock {
        ringBuffer.clear()
        p.clearAllLocalFiles()
      }
    }
    _state.update {
      it.copy(
        hasAskedConsent = true,
        isEnabled = enabled,
        showConsentPrompt = false,
        pendingCrash = if (enabled) it.pendingCrash else null,
        localLogBytes = if (enabled) p.localLogBytes() else 0L,
        localLogEntryCount = withDiagnosticsLock { ringBuffer.size },
      )
    }
  }

  fun dismissConsentPrompt() {
    setOptIn(false)
  }

  /**
   * Holds the first-run consent prompt back until the next app start, without recording an answer.
   * The onboarding scaffolds call this so the prompt never covers a setup guide.
   */
  fun deferConsentPrompt() {
    consentPromptDeferred = true
    _state.update { it.copy(showConsentPrompt = false) }
  }

  fun showConsentPrompt() {
    _state.update { it.copy(showConsentPrompt = true) }
  }

  fun log(level: LogLevel, tag: String, message: String, throwable: Throwable? = null) {
    val cfg = config ?: return
    val p = platform ?: return
    if (!_state.value.isEnabled) return

    val fullMessage =
      if (throwable != null) {
        "$message\n${throwable.stackTraceToString()}"
      } else {
        message
      }
    val redacted = LogRedactor.redact(fullMessage, cfg.extraRedactionPatterns)
    val entry = LogEntry(timestampMs = p.nowMs(), level = level, tag = tag, message = redacted)

    val entryCount =
      withDiagnosticsLock {
        if (!_state.value.isEnabled) return@withDiagnosticsLock null
        if (ringBuffer.size >= cfg.maxLogEntries) {
          ringBuffer.removeFirst()
        }
        ringBuffer.addLast(entry)
        p.appendLogLine(entry.formatLine(), cfg.maxLogFileBytes)
        ringBuffer.size
      } ?: return

    _state.update {
      it.copy(
        localLogBytes = p.localLogBytes(),
        localLogEntryCount = entryCount,
      )
    }
  }

  fun recordNonFatal(tag: String, message: String, throwable: Throwable? = null) {
    log(LogLevel.ERROR, tag, message, throwable)
  }

  fun openBugReport(
    kind: ReportKind = ReportKind.BUG,
    initialTitle: String = "",
    initialDescription: String = "",
    crashReport: CrashReport? = null,
  ) {
    _state.update {
      it.copy(
        activeBugReport =
          BugReportDraft(
            kind = kind,
            initialTitle = initialTitle,
            initialDescription = initialDescription,
            crashReport = crashReport,
          )
      )
    }
  }

  fun closeBugReport() {
    val closingCrash = _state.value.activeBugReport?.crashReport != null
    if (closingCrash) platform?.clearPendingCrash()
    _state.update { it.copy(activeBugReport = null) }
  }

  fun dismissAndDeletePendingCrash() {
    platform?.clearPendingCrash()
    _state.update { it.copy(pendingCrash = null) }
  }

  fun promotePendingCrashToBugReport() {
    val crash = _state.value.pendingCrash ?: return
    _state.update {
      it.copy(
        pendingCrash = null,
        activeBugReport =
          BugReportDraft(
            kind = ReportKind.CRASH,
            initialTitle = "[Crash] ${crash.summary.take(80)}",
            initialDescription = "",
            crashReport = crash,
          ),
      )
    }
  }

  fun recentRedactedLogs(maxLines: Int = 120): List<String> {
    val cfg = config ?: return emptyList()
    val p = platform ?: return emptyList()
    if (!_state.value.isEnabled) return emptyList()
    val fromDisk = p.readRecentLogLines(maxLines)
    val source =
      if (fromDisk.isNotEmpty()) fromDisk
      else withDiagnosticsLock { ringBuffer.takeLast(maxLines).map { it.formatLine() } }
    return source.map { LogRedactor.redact(it, cfg.extraRedactionPatterns) }
  }

  fun buildIssuePayload(
    kind: ReportKind,
    title: String,
    userDescription: String,
    crashReport: CrashReport?,
    includeDeviceInfo: Boolean,
    includeCrashTrace: Boolean,
    includeLogs: Boolean,
  ): GitHubIssuePayload? {
    val logs = if (includeLogs && _state.value.isEnabled) recentRedactedLogs() else emptyList()
    return buildIssuePayloadWithLogs(
      kind = kind,
      title = title,
      userDescription = userDescription,
      crashReport = crashReport,
      includeDeviceInfo = includeDeviceInfo,
      includeCrashTrace = includeCrashTrace,
      includeLogs = includeLogs,
      recentLogs = logs,
    )
  }

  fun buildIssuePayloadWithLogs(
    kind: ReportKind,
    title: String,
    userDescription: String,
    crashReport: CrashReport?,
    includeDeviceInfo: Boolean,
    includeCrashTrace: Boolean,
    includeLogs: Boolean,
    recentLogs: List<String>,
  ): GitHubIssuePayload? {
    val cfg = config ?: return null
    val enabled = _state.value.isEnabled
    return GitHubIssueBuilder.build(
      config = cfg,
      kind = kind,
      title = title,
      userDescription = userDescription,
      crashReport = crashReport,
      recentLogs = if (includeLogs && enabled) recentLogs else emptyList(),
      includeDeviceInfo = includeDeviceInfo,
      includeCrashTrace = includeCrashTrace,
      includeLogs = includeLogs && enabled,
    )
  }

  fun submitToGitHub(payload: GitHubIssuePayload): Boolean {
    val p = platform ?: return false
    if (payload.wasTruncated) {
      p.copyToClipboard("${config?.appName ?: "App"} Diagnostic Report", payload.fullMarkdown)
    }
    val sentCrash = _state.value.activeBugReport?.crashReport != null
    val opened = p.openUrl(payload.url)
    if (opened) {
      if (sentCrash) p.clearPendingCrash()
      _state.update {
        it.copy(
          activeBugReport = null,
          pendingCrash = if (sentCrash) null else it.pendingCrash,
          lastStatusMessage =
            if (payload.wasTruncated) "Opened GitHub. Full redacted logs copied to clipboard."
            else "Opened GitHub issue in browser.",
        )
      }
    } else {
      _state.update {
        it.copy(lastStatusMessage = "Could not open browser. Copy the report instead.")
      }
    }
    return opened
  }

  fun copyReportToClipboard(payload: GitHubIssuePayload): Boolean {
    val p = platform ?: return false
    val ok = p.copyToClipboard("${config?.appName ?: "App"} Diagnostic Report", payload.fullMarkdown)
    if (ok) {
      _state.update { it.copy(lastStatusMessage = "Redacted report copied to clipboard.") }
    }
    return ok
  }

  fun exportReportLocally(payload: GitHubIssuePayload): String? {
    val p = platform ?: return null
    val appSlug = (config?.appName ?: "app").lowercase().replace(Regex("[^a-z0-9]+"), "-")
    val path = p.exportReportFile("$appSlug-diagnostics-${p.nowMs()}.txt", payload.fullMarkdown)
    if (path != null) {
      _state.update { it.copy(lastStatusMessage = "Saved locally: $path") }
    }
    return path
  }

  fun clearAllLocalData() {
    val p = platform ?: return
    withDiagnosticsLock {
      ringBuffer.clear()
      p.clearAllLocalFiles()
    }
    _state.update {
      it.copy(
        pendingCrash = null,
        localLogBytes = 0L,
        localLogEntryCount = 0,
        lastStatusMessage = "Local logs cleared.",
      )
    }
  }

  fun clearStatusMessage() {
    _state.update { it.copy(lastStatusMessage = null) }
  }

  private fun installHandlerInternal(p: DiagnosticsPlatform) {
    p.installCrashHandler { summary, stackTrace ->
      if (!_state.value.isEnabled) return@installCrashHandler
      val now = p.nowMs()
      val isLoop =
        withDiagnosticsLock {
          val loop = lastCrashTimestampMs > 0L && (now - lastCrashTimestampMs) < CRASH_LOOP_WINDOW_MS
          lastCrashTimestampMs = now
          loop
        }
      val cfg = config
      val redactedSummary = LogRedactor.redact(summary, cfg?.extraRedactionPatterns ?: emptyList())
      val redactedTrace = LogRedactor.redact(stackTrace, cfg?.extraRedactionPatterns ?: emptyList())
      p.saveCrashReport(
        CrashReport(
          timestampMs = now,
          formattedTime = p.formatTimestamp(now),
          summary = redactedSummary,
          stackTrace = redactedTrace,
          isNativeOrAnr = false,
          isCrashLoop = isLoop,
        )
      )
    }
  }
}
