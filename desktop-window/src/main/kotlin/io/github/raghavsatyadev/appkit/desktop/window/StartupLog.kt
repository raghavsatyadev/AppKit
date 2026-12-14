package io.github.raghavsatyadev.appkit.desktop.window

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import java.lang.management.ManagementFactory
import java.util.concurrent.atomic.AtomicBoolean

/** Logs how long the JVM took from its start to the first frame of the app's content, once. */
object StartupLog {
  private val log = DesktopLog("appkit.startup")
  private val logged = AtomicBoolean(false)

  /** Milliseconds from JVM start to the first content frame, once [firstContentDrawn] ran. */
  @Volatile
  var elapsedMs: Long? = null
    private set

  /** Call from the first composed content; later calls do nothing. */
  fun firstContentDrawn() {
    if (!logged.compareAndSet(false, true)) return
    val started =
      runCatching { ManagementFactory.getRuntimeMXBean().startTime }.getOrNull() ?: return
    val ms = System.currentTimeMillis() - started
    elapsedMs = ms
    log.info("Startup: first content drawn $ms ms after JVM start")
  }
}

/** Put this next to the app's root content: logs once the first frame has been drawn. */
@Composable
fun LogStartupTime() {
  LaunchedEffect(Unit) {
    withFrameNanos {}
    StartupLog.firstContentDrawn()
  }
}
