package io.github.raghavsatyadev.appkit.desktop.window

import com.sun.jna.Platform
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg

/**
 * Start at sign-in through the per-user `HKCU\...\Run` key (Windows only). MSIX packages can't use
 * it: call [removeOldEntry] there so older installs stop launching at sign-in.
 *
 * @param valueName the Run value, usually the app name ("PhoneBackup").
 */
class StartAtSignIn(private val valueName: String) {
  private val log = DesktopLog(StartAtSignIn::class.java)

  val isSupported: Boolean
    get() = Platform.isWindows()

  fun isEnabled(): Boolean =
    isSupported &&
      runCatching { Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, valueName) }
        .getOrDefault(false)

  /** Starts [command] (quoted exe path plus arguments) at sign-in; `false` when it failed. */
  fun enable(command: String): Boolean {
    if (!isSupported) return false
    return runCatching {
        Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, valueName, command)
      }
      .onFailure { log.warn("Could not enable start at sign-in", it) }
      .isSuccess
  }

  /** Removes the Run value, if any. */
  fun removeOldEntry() {
    if (!isSupported) return
    runCatching {
        if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, valueName)) {
          Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, valueName)
        }
      }
      .onFailure { log.warn("Could not remove the start at sign-in entry", it) }
  }

  fun disable() = removeOldEntry()

  /** The command that starts this JVM app again: the jpackage launcher when there is one. */
  fun currentLauncherCommand(): String? =
    ProcessHandle.current().info().command().orElse(null)?.let { "\"$it\"" }

  private companion object {
    const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
  }
}
