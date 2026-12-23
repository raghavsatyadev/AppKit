package io.github.raghavsatyadev.appkit.updater.android

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Installs an APK through a [PackageInstaller] session (no FileProvider, no ACTION_VIEW). */
internal object PackageInstallerSession {
  /** [install]'s reason when the user closed Android's own install question. */
  const val DECLINED = "The install was cancelled"

  /**
   * `null` once [apk] is installed; otherwise Android's reason. With [silent], Android 12+ skips
   * the "Install?" confirmation when it allows; when one is needed it is started by [startConfirm],
   * usually from the activity in front, which returns `false` when nothing could open it (the
   * install then fails instead of waiting).
   */
  suspend fun install(
    context: Context,
    apk: File,
    silent: Boolean = true,
    startConfirm: (Intent) -> Boolean,
  ): String? {
    val installer = context.packageManager.packageInstaller
    val params =
      PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
        setAppPackageName(context.packageName)
        if (silent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        // Keeps this app the update owner (Android 14+); needs the permission, and only takes
        // effect on a first install, so a self-update leaves ownership as it was.
        if (
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            context.checkSelfPermission(Manifest.permission.ENFORCE_UPDATE_OWNERSHIP) ==
              PackageManager.PERMISSION_GRANTED
        ) {
          setRequestUpdateOwnership(true)
        }
      }
    val id = installer.createSession(params)
    try {
      withContext(Dispatchers.IO) {
        installer.openSession(id).use { session ->
          session.openWrite("base.apk", 0, apk.length()).use { out ->
            apk.inputStream().use { it.copyTo(out) }
            session.fsync(out)
          }
        }
      }
    } catch (error: Exception) {
      runCatching { installer.abandonSession(id) }
      throw error
    }
    return suspendCancellableCoroutine { cont ->
      val action = "${context.packageName}.APPKIT_UPDATE_INSTALL.$id"
      val receiver =
        object : BroadcastReceiver() {
          private var asked = false

          override fun onReceive(c: Context, intent: Intent) {
            val status =
              intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
              @Suppress("DEPRECATION")
              val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
              if (confirm != null && runCatching { startConfirm(confirm) }.getOrDefault(false)) {
                asked = true
                return
              }
              runCatching { context.unregisterReceiver(this) }
              runCatching { installer.abandonSession(id) }
              if (cont.isActive) cont.resume("Android needs the user to confirm the install")
              return
            }
            runCatching { context.unregisterReceiver(this) }
            val why =
              when {
                status == PackageInstaller.STATUS_SUCCESS -> null
                asked && status == PackageInstaller.STATUS_FAILURE_ABORTED -> DECLINED
                else ->
                  intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?: "Android did not install the update"
              }
            if (cont.isActive) cont.resume(why)
          }
        }
      var registered = false
      try {
        ContextCompat.registerReceiver(
          context,
          receiver,
          IntentFilter(action),
          ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        registered = true
        cont.invokeOnCancellation {
          runCatching { context.unregisterReceiver(receiver) }
          runCatching { installer.abandonSession(id) }
        }
        // Mutable so PackageInstaller can add its status extras; explicit so only this app gets it.
        val flags =
          PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        val reply =
          PendingIntent.getBroadcast(context, id, Intent(action).setPackage(context.packageName), flags)
        installer.openSession(id).use { it.commit(reply.intentSender) }
      } catch (t: Throwable) {
        if (registered) runCatching { context.unregisterReceiver(receiver) }
        runCatching { installer.abandonSession(id) }
        throw t
      }
    }
  }
}
