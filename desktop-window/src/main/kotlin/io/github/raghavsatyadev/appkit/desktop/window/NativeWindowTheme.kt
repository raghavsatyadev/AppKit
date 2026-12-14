package io.github.raghavsatyadev.appkit.desktop.window

import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinNT
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Window
import javax.swing.RootPaneContainer

/**
 * Makes the native parts of a window follow the app's light or dark theme: the border and system
 * menu on Windows 10/11 (`DWMWA_USE_IMMERSIVE_DARK_MODE`), the title bar appearance on macOS.
 */
object NativeWindowTheme {
  private val log = DesktopLog(NativeWindowTheme::class.java)

  fun apply(window: Window, dark: Boolean) {
    when {
      Platform.isWindows() -> applyWindows(window, dark)
      Platform.isMac() ->
        (window as? RootPaneContainer)
          ?.rootPane
          ?.putClientProperty(
            "apple.awt.windowAppearance",
            if (dark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua",
          )
    }
  }

  private fun applyWindows(window: Window, dark: Boolean) {
    runCatching {
        val pointer = Native.getWindowPointer(window) ?: return
        val hwnd = WinDef.HWND(pointer)
        val value = IntByReference(if (dark) 1 else 0)
        val result = Dwm.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, value, 4)
        if (result.toInt() != 0) {
          // Windows 10 before 20H1 used attribute 19.
          Dwm.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_OLD, value, 4)
        }
      }
      .onFailure { log.warn("Could not set the window's dark mode", it) }
  }

  @Suppress("FunctionName")
  private interface Dwm : StdCallLibrary {
    fun DwmSetWindowAttribute(
      window: WinDef.HWND,
      attribute: Int,
      value: IntByReference,
      size: Int,
    ): WinNT.HRESULT

    companion object {
      val INSTANCE: Dwm = Native.load("dwmapi", Dwm::class.java, W32APIOptions.DEFAULT_OPTIONS)
    }
  }

  private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
  private const val DWMWA_USE_IMMERSIVE_DARK_MODE_OLD = 19
}
