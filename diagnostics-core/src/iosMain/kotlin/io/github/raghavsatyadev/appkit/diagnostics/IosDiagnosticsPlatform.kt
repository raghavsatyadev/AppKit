@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, ExperimentalNativeApi::class)

package io.github.raghavsatyadev.appkit.diagnostics

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ReportUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIPasteboard
import platform.posix.memcpy

class IosDiagnosticsPlatform(
  private val customUrlOpener: ((String) -> Boolean)? = null,
) : DiagnosticsPlatform {
  private val defaults = NSUserDefaults.standardUserDefaults
  private val fileManager = NSFileManager.defaultManager
  private val dirPath: String = resolveDiagnosticsDir()
  private val logFilePath: String = "$dirPath/app.log"
  private val inMemoryFallback = mutableListOf<String>()

  private var previousHook: ReportUnhandledExceptionHook? = null
  private var installedHook: ReportUnhandledExceptionHook? = null

  override val platformLabel: String
    get() {
      val device = UIDevice.currentDevice
      return "${device.systemName} ${device.systemVersion} (${device.model})"
    }

  override fun nowMs(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

  override fun formatTimestamp(epochMs: Long): String {
    val formatter =
      NSDateFormatter().apply {
        dateFormat = "yyyy-MM-dd HH:mm:ss z"
        locale = NSLocale("en_US_POSIX")
      }
    return formatter.stringFromDate(NSDate(timeIntervalSinceReferenceDate = (epochMs / 1000.0) - 978307200.0))
  }

  override fun readHasAskedConsent(): Boolean = defaults.boolForKey(KEY_HAS_ASKED)

  override fun readIsEnabled(): Boolean = defaults.boolForKey(KEY_ENABLED)

  override fun writeConsent(hasAsked: Boolean, enabled: Boolean) {
    defaults.setBool(hasAsked, KEY_HAS_ASKED)
    defaults.setBool(enabled, KEY_ENABLED)
  }

  override fun installCrashHandler(onCrash: (summary: String, stackTrace: String) -> Unit) {
    withDiagnosticsLock {
      if (installedHook != null) return@withDiagnosticsLock
      var prev: ReportUnhandledExceptionHook? = null
      val hook: ReportUnhandledExceptionHook = { throwable ->
        try {
          val summary =
            throwable.message?.takeIf { it.isNotBlank() }
              ?: throwable::class.simpleName
              ?: "Unhandled exception"
          onCrash(summary, throwable.stackTraceToString())
        } catch (_: Throwable) {}
        prev?.invoke(throwable)
      }
      prev = setUnhandledExceptionHook(hook)
      previousHook = prev
      installedHook = hook
    }
  }

  override fun uninstallCrashHandler() {
    withDiagnosticsLock {
      val active = installedHook ?: return@withDiagnosticsLock
      val current = setUnhandledExceptionHook(previousHook)
      if (current != null && current !== active) {
        setUnhandledExceptionHook(current)
      }
      installedHook = null
      previousHook = null
    }
  }

  override fun appendLogLine(line: String, maxBytes: Long) {
    withDiagnosticsLock {
      inMemoryFallback.add(line)
      if (inMemoryFallback.size > 200) inMemoryFallback.removeAt(0)
      try {
        ensureDir()
        val existing = readLogText().orEmpty()
        val combined = if (existing.isEmpty()) "$line\n" else "$existing$line\n"
        val bytes = combined.encodeToByteArray()
        val toWrite =
          if (bytes.size.toLong() > maxBytes) {
            (combined.lineSequence().filter { it.isNotEmpty() }.toList().takeLast(120).joinToString("\n") + "\n")
              .encodeToByteArray()
          } else {
            bytes
          }
        toWrite.toNSData().writeToFile(logFilePath, atomically = true)
      } catch (_: Throwable) {}
    }
  }

  override fun readRecentLogLines(maxLines: Int): List<String> =
    withDiagnosticsLock {
      val diskLines =
        readLogText()
          ?.lineSequence()
          ?.filter { it.isNotEmpty() }
          ?.toList()
          ?.takeLast(maxLines)
          .orEmpty()
      if (diskLines.isNotEmpty()) diskLines else inMemoryFallback.takeLast(maxLines)
    }

  override fun localLogBytes(): Long =
    withDiagnosticsLock {
      val attrs = fileManager.attributesOfItemAtPath(logFilePath, error = null)
      val fileBytes = (attrs?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
      if (fileBytes > 0L) fileBytes else inMemoryFallback.sumOf { it.length.toLong() + 1L }
    }

  override fun saveCrashReport(report: CrashReport) {
    defaults.setObject(report.summary, KEY_CRASH_SUMMARY)
    defaults.setObject(report.stackTrace, KEY_CRASH_TRACE)
    defaults.setObject(report.formattedTime, KEY_CRASH_TIME)
    defaults.setDouble(report.timestampMs.toDouble(), KEY_CRASH_TS)
    defaults.synchronize()
  }

  override fun readPendingCrash(): CrashReport? {
    val summary = defaults.stringForKey(KEY_CRASH_SUMMARY) ?: return null
    val trace = defaults.stringForKey(KEY_CRASH_TRACE) ?: ""
    val time = defaults.stringForKey(KEY_CRASH_TIME) ?: ""
    val ts = defaults.doubleForKey(KEY_CRASH_TS).toLong()
    return CrashReport(timestampMs = ts, formattedTime = time, summary = summary, stackTrace = trace)
  }

  override fun clearPendingCrash() {
    defaults.removeObjectForKey(KEY_CRASH_SUMMARY)
    defaults.removeObjectForKey(KEY_CRASH_TRACE)
    defaults.removeObjectForKey(KEY_CRASH_TIME)
    defaults.removeObjectForKey(KEY_CRASH_TS)
  }

  override fun clearAllLocalFiles() {
    withDiagnosticsLock {
      inMemoryFallback.clear()
      clearPendingCrash()
      try {
        if (fileManager.fileExistsAtPath(dirPath)) {
          fileManager.removeItemAtPath(dirPath, error = null)
        }
      } catch (_: Throwable) {}
    }
  }

  override fun pruneOldFiles(maxRetentionDays: Int) {
    withDiagnosticsLock {
      try {
        if (!fileManager.fileExistsAtPath(dirPath)) return@withDiagnosticsLock
        val cutoffMs = nowMs() - maxRetentionDays * 24L * 60L * 60L * 1000L
        val entries = fileManager.contentsOfDirectoryAtPath(dirPath, error = null) ?: return@withDiagnosticsLock
        for (entry in entries) {
          val name = entry as? String ?: continue
          val path = "$dirPath/$name"
          val attrs = fileManager.attributesOfItemAtPath(path, error = null) ?: continue
          val modDate = attrs[NSFileModificationDate] as? NSDate ?: continue
          val modMs = (modDate.timeIntervalSince1970 * 1000.0).toLong()
          if (modMs in 1 until cutoffMs) {
            fileManager.removeItemAtPath(path, error = null)
          }
        }
      } catch (_: Throwable) {}
    }
  }

  override fun openUrl(url: String): Boolean {
    customUrlOpener?.let { return it(url) }
    val nsUrl = NSURL.URLWithString(url) ?: return false
    val app = UIApplication.sharedApplication
    if (!app.canOpenURL(nsUrl)) return false
    app.openURL(nsUrl, emptyMap<Any?, Any>(), null)
    return true
  }

  override fun copyToClipboard(label: String, text: String): Boolean {
    UIPasteboard.generalPasteboard.string = text
    return true
  }

  override fun exportReportFile(fileName: String, content: String): String? =
    withDiagnosticsLock {
      try {
        ensureDir()
        val outPath = "$dirPath/$fileName"
        val ok = content.encodeToByteArray().toNSData().writeToFile(outPath, atomically = true)
        if (ok) outPath else null
      } catch (_: Throwable) {
        null
      }
    }

  private fun ensureDir() {
    if (!fileManager.fileExistsAtPath(dirPath)) {
      fileManager.createDirectoryAtPath(
        path = dirPath,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
      )
    }
  }

  private fun readLogText(): String? {
    if (!fileManager.fileExistsAtPath(logFilePath)) return null
    val data = NSData.dataWithContentsOfFile(logFilePath) ?: return null
    return data.toByteArray().decodeToString()
  }

  companion object {
    private const val KEY_HAS_ASKED = "local_diagnostics_has_asked"
    private const val KEY_ENABLED = "local_diagnostics_enabled"
    private const val KEY_CRASH_SUMMARY = "local_diagnostics_crash_summary"
    private const val KEY_CRASH_TRACE = "local_diagnostics_crash_trace"
    private const val KEY_CRASH_TIME = "local_diagnostics_crash_time"
    private const val KEY_CRASH_TS = "local_diagnostics_crash_ts"

    private fun resolveDiagnosticsDir(): String {
      val base =
        (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
            .firstOrNull() as? String)
          ?.takeIf { it.isNotBlank() }
          ?: NSTemporaryDirectory().trimEnd('/')
      return "$base/diagnostics"
    }
  }
}

private fun ByteArray.toNSData(): NSData =
  if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

private fun NSData.toByteArray(): ByteArray {
  val size = length.toInt()
  if (size == 0) return ByteArray(0)
  return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), bytes, length) } }
}
