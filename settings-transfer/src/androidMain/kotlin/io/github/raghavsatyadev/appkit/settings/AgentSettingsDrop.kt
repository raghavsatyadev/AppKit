package io.github.raghavsatyadev.appkit.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lets an AI agent read and set every setting over adb, with no extra permission or exported
 * component: only the app itself and adb can write to its external files folder.
 * - `settings-import.json`, pushed in by the agent, is applied whenever an activity resumes, then
 *   deleted.
 * - `settings-import.result.json` says what was applied, ignored or rejected.
 * - `settings-export.request`, an empty file made by the agent, makes the next resume write every
 *   setting to `settings.current.json`. That copy is plain text, so it is deleted when the app leaves
 *   the screen, or at the next start if the app was killed first.
 *
 * Register with [register] from `Application.onCreate`.
 */
class AgentSettingsDrop(
  private val context: Context,
  private val scope: CoroutineScope,
  private val exportJson: suspend () -> String,
  /** Applies a settings document and returns the result document. */
  private val importJson: suspend (String) -> String,
) : Application.ActivityLifecycleCallbacks {

  private val mutex = Mutex()
  private var leftoversDeleted = false
  private var startedActivities = 0

  /** Starts watching; call once from `Application.onCreate`. */
  fun register(application: Application) {
    application.registerActivityLifecycleCallbacks(this)
  }

  override fun onActivityResumed(activity: Activity) {
    scope.launch(Dispatchers.IO) {
      mutex.withLock {
        val dir = context.getExternalFilesDir(null) ?: return@withLock
        if (handleSettingsDrop(dir, importJson)) Log.i(TAG, "Applied settings import")
        if (!leftoversDeleted) {
          deleteSettingsCopies(dir)
          leftoversDeleted = true
        }
        if (exportIfRequested(dir, exportJson) == false) {
          Log.w(TAG, "Could not write ${SettingsTransferFiles.CURRENT}")
        }
      }
    }
  }

  override fun onActivityStopped(activity: Activity) {
    startedActivities--
    if (startedActivities > 0 || activity.isChangingConfigurations) return
    scope.launch(Dispatchers.IO) {
      mutex.withLock {
        val dir = context.getExternalFilesDir(null) ?: return@withLock
        deleteSettingsCopies(dir)
      }
    }
  }

  override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

  override fun onActivityStarted(activity: Activity) {
    startedActivities++
  }

  override fun onActivityPaused(activity: Activity) {}

  override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

  override fun onActivityDestroyed(activity: Activity) {}

  private companion object {
    const val TAG = "AgentSettings"
  }
}
