package io.github.raghavsatyadev.appkit.updater.android

import android.content.Context
import android.content.Intent
import android.util.Log
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/**
 * Installs [file], an APK of this app already on the device (for example one a companion app
 * pushed and verified while offline), as an update through a PackageInstaller session. No GitHub
 * client or network is needed.
 *
 * With [silent], Android 12+ installs without the "Install?" confirmation when it allows: the app
 * declares `REQUEST_INSTALL_PACKAGES` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, installed itself
 * last, and targets a recent SDK. Otherwise Android asks, and [startConfirm] opens that screen (by
 * default as a new task, which Android may block from the background); when it returns `false`,
 * the install fails rather than waiting. Callers that can't see the screen should add a
 * timeout. Update ownership (Android 14+, `ENFORCE_UPDATE_OWNERSHIP`) is requested when the app
 * holds that permission, but Android only grants it on a first install, so it has no effect on
 * these self-updates.
 *
 * @return `null` once installed, otherwise Android's reason.
 */
suspend fun installLocalApk(
  context: Context,
  file: File,
  silent: Boolean = true,
  startConfirm: (Intent) -> Boolean = { intent -> startNewTask(context, intent) },
): String? {
  if (!file.isFile) return "The APK is missing"
  return try {
    PackageInstallerSession.install(context.applicationContext, file, silent, startConfirm)
  } catch (e: CancellationException) {
    throw e
  } catch (t: Throwable) {
    Log.w(TAG, "installLocalApk", t)
    t.message ?: "Android did not install the update"
  }
}

private fun startNewTask(context: Context, intent: Intent): Boolean =
  runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    .onFailure { Log.w(TAG, "start ${intent.action}", it) }
    .isSuccess

private const val TAG = "AppKitLocalApk"
