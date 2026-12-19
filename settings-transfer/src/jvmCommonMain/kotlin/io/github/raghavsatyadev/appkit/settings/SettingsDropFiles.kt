package io.github.raghavsatyadev.appkit.settings

import java.io.File

/**
 * The shared drop-folder steps: if [dir] holds `settings-import.json`, applies it with [import],
 * writes `settings-import.result.json` and deletes the drop, which can hold every setting.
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
  drop.delete()
  return true
}

/**
 * Writes `settings.current.json` in [dir] only if `settings-export.request` is there, and deletes
 * the request. `null` when nothing was asked for, `false` when writing failed.
 */
internal suspend fun exportIfRequested(dir: File, export: suspend () -> String): Boolean? {
  val request = File(dir, SettingsTransferFiles.EXPORT_REQUEST)
  if (!request.isFile) return null
  request.delete()
  return try {
    File(dir, SettingsTransferFiles.CURRENT).writeText(export())
    true
  } catch (e: kotlinx.coroutines.CancellationException) {
    throw e
  } catch (e: Exception) {
    false
  }
}

/** Deletes the files in [dir] that hold settings in plain text. */
internal fun deleteSettingsCopies(dir: File) {
  File(dir, SettingsTransferFiles.CURRENT).delete()
  File(dir, SettingsTransferFiles.APPLIED).delete()
}
