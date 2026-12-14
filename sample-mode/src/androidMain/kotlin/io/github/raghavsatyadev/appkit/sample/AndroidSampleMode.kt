package io.github.raghavsatyadev.appkit.sample

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import java.lang.ref.WeakReference
import kotlin.system.exitProcess

/**
 * Android helpers for sample mode. Apps whose DI graph picks real or sample repositories at start
 * call [restartApp] after [SampleMode.start] / [SampleMode.exit] so the whole graph is rebuilt.
 */
object AndroidSampleMode {
  private const val KILL_DELAY_MS = 150L

  /**
   * Relaunches the app's launcher activity in a fresh task and terminates this process after a
   * brief handoff so ActivityManagerService completes the new task launch without racing.
   *
   * Persist the sample-mode flag synchronously before calling (for example `SharedPreferences.commit()`
   * or `DataStore.edit {}`; do not rely on asynchronous `SharedPreferences.apply()`).
   */
  fun restartApp(context: Context) {
    val launchComponent =
      context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
    val intent = Intent.makeRestartActivityTask(launchComponent)
    context.startActivity(intent)
    (context as? Activity)?.finishAffinity()
    Handler(Looper.getMainLooper()).postDelayed(
      {
        Process.killProcess(Process.myPid())
        exitProcess(0)
      },
      KILL_DELAY_MS,
    )
  }

  /**
   * A [SampleMode] that persists the flag with [save] (using synchronous storage such as
   * `DataStore.edit {}` or `SharedPreferences.commit()`) and restarts the app after each change.
   */
  fun restarting(
    context: Context,
    initiallyActive: Boolean,
    save: suspend (Boolean) -> Unit,
  ): SampleMode {
    val appContext = context.applicationContext
    val activityRef = WeakReference(context as? Activity)
    return object : InMemorySampleMode(
      initiallyActive = initiallyActive,
      onStart = { save(true) },
      onExit = { save(false) },
    ) {
      override suspend fun start() {
        if (active.value) return
        super.start()
        restartApp(activityRef.get() ?: appContext)
      }

      override suspend fun exit() {
        if (!active.value) return
        super.exit()
        restartApp(activityRef.get() ?: appContext)
      }
    }
  }
}
