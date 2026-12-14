package io.github.raghavsatyadev.appkit.settings

import java.io.File

/**
 * The shared drop-folder steps: if [dir] holds `settings-import.json`, applies it with [import],
 * writes `settings-import.result.json` and renames the drop to `settings-import.applied.json`.
 * Returns `true` when a drop was handled.
 */
internal suspend fun handleSettingsDrop(dir: File, import: suspend (String) -> String): Boolean {
  val drop = File(dir, SettingsTransferFiles.IMPORT)
  if (!drop.isFile) return false
  val result =
    try {
      import(drop.readText())
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      SettingsImportResult.failureJson(e.message)
    }
  File(dir, SettingsTransferFiles.RESULT).writeText(result)
  val done = File(dir, SettingsTransferFiles.APPLIED)
  done.delete()
  if (!drop.renameTo(done)) drop.delete()
  return true
}

/** Writes `settings.current.json` in [dir]; `false` when it failed. */
internal suspend fun writeCurrentSettings(dir: File, export: suspend () -> String): Boolean =
  try {
    dir.mkdirs()
    File(dir, SettingsTransferFiles.CURRENT).writeText(export())
    true
  } catch (e: kotlinx.coroutines.CancellationException) {
    throw e
  } catch (e: Exception) {
    false
  }
