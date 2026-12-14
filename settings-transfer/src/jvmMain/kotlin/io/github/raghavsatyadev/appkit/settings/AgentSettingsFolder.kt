package io.github.raghavsatyadev.appkit.settings

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lets an AI agent read and set every setting of a desktop app through files in its config folder:
 * - `settings-import.json`, written by the agent, is applied at start and within [pollMs] while
 *   the app runs, then renamed to `settings-import.applied.json`.
 * - `settings-import.result.json` says what was applied, ignored or rejected.
 * - `settings.current.json` holds every setting, rewritten at start and after each import.
 */
class AgentSettingsFolder(
  val dir: File,
  private val exportJson: suspend () -> String,
  private val importJson: suspend (String) -> String,
  private val pollMs: Long = 3_000L,
) {
  /** Applies a waiting import and writes the current settings; call before the UI reads them. */
  suspend fun applyPending() {
    handleSettingsDrop(dir, importJson)
    writeCurrentSettings(dir, exportJson)
  }

  /** Polls [dir] for drops until [scope] ends. */
  fun start(scope: CoroutineScope): Job =
    scope.launch(Dispatchers.IO) {
      writeCurrentSettings(dir, exportJson)
      while (isActive) {
        if (handleSettingsDrop(dir, importJson)) writeCurrentSettings(dir, exportJson)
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
