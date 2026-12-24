package io.github.raghavsatyadev.appkit.updater.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import io.github.raghavsatyadev.appkit.updater.AppUpdate
import io.github.raghavsatyadev.appkit.updater.AppUpdateState
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.appkit.updater.SemVer
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS = "appkit_self_update"
private const val LAST_CHECK = "last_check_ms"
internal const val UPDATES_DIR = "appkit-updates"
private const val APK_MIME = "application/vnd.android.package-archive"
private const val TAG = "AppKitUpdater"

/**
 * [AppUpdates] from GitHub Releases for sideloaded builds (DevDebug / GitRelease only): compares
 * the latest release's tag with [currentVersion], downloads its APK to the cache and installs it
 * through a PackageInstaller session, falling back to the system installer via
 * [AppKitUpdateFileProvider].
 *
 * @param currentActivity the activity in front, used to start the permission and install screens.
 * @param checkIntervalMs the minimum gap between automatic checks (default a day).
 * @param usePackageInstaller `false` always opens the system installer with ACTION_VIEW.
 */
class AndroidGitHubUpdater(
  context: Context,
  private val client: GitHubReleasesClient,
  override val currentVersion: String,
  private val currentActivity: () -> Activity? = { null },
  private val apkPrefix: String = "update",
  private val checkIntervalMs: Long = 24 * 60 * 60 * 1000L,
  private val usePackageInstaller: Boolean = true,
) : AppUpdates {
  private val context = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
  private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
  override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

  private var offer: AppUpdate? = null
  private var job: Job? = null
  private var installJob: Job? = null
  private var checkedThisSession = false

  /** The user asked for the running check, so "up to date" and failures show too. */
  @Volatile private var showResult = false

  /** The app may install packages; always `true` below Android 8. */
  fun canRequestPackageInstalls(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
      context.packageManager.canRequestPackageInstalls()

  override fun check(manual: Boolean) {
    if (installJob?.isActive == true) return
    val busy = job?.isActive == true
    if (manual) {
      showResult = true
      _state.value = AppUpdateState.Checking
    }
    if (busy) return
    if (!manual) {
      if (checkedThisSession) return
      checkedThisSession = true
      val last = prefs.getLong(LAST_CHECK, 0L)
      if (System.currentTimeMillis() - last < checkIntervalMs) return
    }
    job =
      scope.launch {
        val result = runCatching { client.latestRelease() }.onFailure(::logUnlessCancel)
        (result.exceptionOrNull() as? CancellationException)?.let { throw it }
        coroutineContext.ensureActive()
        if (result.isSuccess) prefs.edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply()
        val latest = result.getOrNull()
        val isNewer = latest != null && SemVer.isNewerVersion(latest.tag, currentVersion)
        val newer = latest?.takeIf { isNewer && it.hasAsset }
        offer = newer
        val wasManual = showResult
        showResult = false
        _state.value =
          when {
            newer != null -> AppUpdateState.Available(newer.version, newer.releaseNotes, newer)
            !wasManual -> AppUpdateState.Idle
            result.isFailure -> AppUpdateState.Failed(result.exceptionOrNull()?.message)
            isNewer -> AppUpdateState.Failed("The release has no installable file")
            else -> AppUpdateState.UpToDate(currentVersion)
          }
      }
  }

  override fun install() {
    val update = offer ?: return
    if (job?.isActive == true) return
    installJob =
      scope.launch {
        val apk = apkFile(update)
        val expectedSha = update.sha256?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val cachedValid =
          apk.exists() &&
            (update.sizeBytes <= 0L || apk.length() == update.sizeBytes) &&
            (expectedSha == null || runCatching { fileSha256(apk) }.getOrNull() == expectedSha)
        // Dismissed while hashing: keep the file and leave the state alone.
        coroutineContext.ensureActive()
        if (!cachedValid) {
          if (apk.exists()) apk.delete()
          _state.value = AppUpdateState.Downloading(update.version, null)
          clearOlderDownloads(apk)
          val downloaded =
            runCatching {
                client.download(update, apk.absolutePath) { progress ->
                  _state.update {
                    if (it is AppUpdateState.Downloading) AppUpdateState.Downloading(update.version, progress)
                    else it
                  }
                }
              }
              .onFailure(::logUnlessCancel)
          // A socket error after a dismiss must not reopen the dialog.
          coroutineContext.ensureActive()
          if (downloaded.isFailure) {
            val error = downloaded.exceptionOrNull()
            if (error is CancellationException) throw error
            _state.value = AppUpdateState.Failed(error?.message)
            return@launch
          }
        }
        if (!canRequestPackageInstalls()) {
          withContext(Dispatchers.Main) { askInstallPermission(update.version) }
          return@launch
        }
        installApk(apk)
      }
    job = installJob
  }

  override fun dismiss() {
    showResult = false
    installJob?.cancel()
    installJob = null
    job?.cancel()
    job = null
    _state.value = AppUpdateState.Idle
  }

  private suspend fun installApk(apk: File) {
    if (usePackageInstaller) {
      val reason =
        try {
          Result.success(
            PackageInstallerSession.install(context, apk) { confirm ->
              start(confirm)
            }
          )
        } catch (e: CancellationException) {
          throw e
        } catch (t: Throwable) {
          logUnlessCancel(t)
          Result.failure(t)
        }
      val why = reason.getOrNull()
      // A declined install is an answer, not a failure: never ask again through the other installer.
      if (reason.isSuccess && (why == null || why == PackageInstallerSession.DECLINED)) {
        _state.value = AppUpdateState.Idle
        return
      }
      Log.w(TAG, "PackageInstaller failed ($why); opening the system installer")
    }
    withContext(Dispatchers.Main) {
      val opened =
        runCatching {
            val uri = AppKitUpdateFileProvider.uriFor(context, apk)
            start(
              Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
          }
          .onFailure { Log.w(TAG, "file provider uri failed", it) }
          .getOrDefault(false)
      _state.value = if (opened) AppUpdateState.Idle else AppUpdateState.Failed()
    }
  }

  private fun askInstallPermission(version: String) {
    val settings = Uri.parse("package:${context.packageName}")
    val opened = start(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, settings))
    _state.value =
      if (opened) AppUpdateState.NeedsPermission(version) else AppUpdateState.Failed()
  }

  /** Starts [intent] from the activity in front, or as a new task; `false` if nothing opened. */
  private fun start(intent: Intent): Boolean {
    val activity = currentActivity()
    return runCatching {
        if (activity != null) activity.startActivity(intent)
        else context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
      .onFailure { Log.w(TAG, "start ${intent.action}", it) }
      .isSuccess
  }

  private fun clearOlderDownloads(keep: File) {
    val dir = keep.parentFile ?: return
    dir.listFiles()?.forEach { file ->
      if (file.name != keep.name && file.name != "${keep.name}.part") file.delete()
    }
  }

  private fun logUnlessCancel(error: Throwable) {
    if (error !is CancellationException) Log.w(TAG, "update", error)
  }

  /** Keyed by the asset too: a `.part` of one ABI's APK must never be resumed with another's. */
  private fun apkFile(update: AppUpdate): File {
    val asset = update.assetName.orEmpty().removeSuffix(".apk").replace(Regex("[^A-Za-z0-9._-]"), "_")
    return File(File(context.cacheDir, UPDATES_DIR), "$apkPrefix-v${update.version}-$asset.apk")
  }

  private suspend fun fileSha256(file: File): String =
    withContext(Dispatchers.IO) {
      val digest = MessageDigest.getInstance("SHA-256")
      val buffer = ByteArray(64 * 1024)
      FileInputStream(file).use { input ->
        while (true) {
          coroutineContext.ensureActive()
          val read = input.read(buffer)
          if (read < 0) break
          digest.update(buffer, 0, read)
        }
      }
      digest.digest().joinToString("") { "%02x".format(it) }
    }
}
