package io.github.raghavsatyadev.appkit.settings

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lets an AI agent read and set every setting of a desktop app through files in its config folder:
 * - `settings-import.json`, written by the agent, is applied at start and within [pollMs] while
 *   the app runs, then deleted.
 * - `settings-import.result.json` says what was applied, ignored or rejected.
 * - `settings-export.request`, an empty file made by the agent, makes the app write every setting to
 *   `settings.current.json`. That copy is plain text, so it is deleted after about [keepExportMs].
 */
class AgentSettingsFolder(
  val dir: File,
  private val exportJson: suspend () -> String,
  private val importJson: suspend (String) -> String,
  private val pollMs: Long = 3_000L,
  private val keepExportMs: Long = 60_000L,
) {
  private val mutex = Mutex()

  /** Applies a waiting import and answers a waiting export; call before the UI reads settings. */
  suspend fun applyPending() {
    mutex.withLock {
      handleSettingsDrop(dir, importJson)
      if (exportIfRequested(dir, exportJson) != null) return@withLock
      val current = File(dir, SettingsTransferFiles.CURRENT)
      val expired = current.exists() && System.currentTimeMillis() - current.lastModified() > keepExportMs
      if (expired) {
        deleteSettingsCopies(dir)
      } else {
        val applied = File(dir, SettingsTransferFiles.APPLIED)
        if (applied.exists()) applied.delete()
      }
    }
  }

  /** Polls [dir] for drops until [scope] ends. */
  fun start(scope: CoroutineScope): Job =
    scope.launch(Dispatchers.IO) {
      while (isActive) {
        applyPending()
        delay(pollMs)
      }
    }

  companion object {
    /**
     * The per-user config folder for [appFolder]: `%APPDATA%\<appFolder>` on Windows,
     * `~/Library/Application Support/<appFolder>` on macOS, `$XDG_CONFIG_HOME/<appFolder>` (or
     * `~/.config/<appFolder>`) elsewhere.
     */
    fun configDir(appFolder: String): File {
      val os = System.getProperty("os.name").orEmpty().lowercase()
      val home = System.getProperty("user.home").orEmpty()
      val base =
        when {
          os.contains("win") -> System.getenv("APPDATA")?.let(::File) ?: File(home, "AppData/Roaming")
          os.contains("mac") -> File(home, "Library/Application Support")
          else -> System.getenv("XDG_CONFIG_HOME")?.let(::File) ?: File(home, ".config")
        }
      return File(base, appFolder)
    }
  }
}
