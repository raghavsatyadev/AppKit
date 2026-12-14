package io.github.raghavsatyadev.appkit.benchmark

import android.util.Log
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/**
 * Shared setup for Macrobenchmark and Baseline Profile tests. The target package comes from the
 * `targetAppId` instrumentation argument (`-Pandroid.testInstrumentationRunnerArguments.targetAppId=`)
 * so one test module can measure the debug or release application id.
 */
object BenchmarkEnvironment {
  const val TARGET_APP_ID_ARG = "targetAppId"
  const val BENCHMARK_EXTRA = "is_benchmark"
  const val FOREGROUND_TIMEOUT_MS = 15_000L
  const val UI_TIMEOUT_MS = 5_000L
  const val SETTLE_MS = 600L
  const val POLL_MS = 250L
  internal const val TAG = "AppKitBenchmark"

  /** The `targetAppId` instrumentation argument, or [default]. */
  fun targetPackage(default: String): String =
    InstrumentationRegistry.getArguments().getString(TARGET_APP_ID_ARG) ?: default
}

/** Runs [command] through UiAutomator; failures are logged and returned as text, never thrown. */
fun MacrobenchmarkScope.shell(command: String): String =
  try {
    device.executeShellCommand(command).orEmpty()
  } catch (exception: Exception) {
    Log.w(BenchmarkEnvironment.TAG, "Ignoring shell failure for: $command", exception)
    exception.message.orEmpty()
  }

/**
 * Grants [permissions] to [packageName] with `pm grant` and throws if any is still denied, so a
 * benchmark never measures a permission screen.
 */
fun MacrobenchmarkScope.grantPermissions(packageName: String, permissions: List<String>) {
  val denied =
    permissions.mapNotNull { permission ->
      val output = shell("pm grant $packageName $permission")
      if (isPermissionGranted(packageName, permission)) null
      else "$permission (grant=${output.compact()})"
    }
  check(denied.isEmpty()) {
    "Required runtime permissions were not granted for $packageName: ${denied.joinToString()}"
  }
}

/** Starts the scope's launcher activity and waits until it is in the foreground. */
fun MacrobenchmarkScope.startAndWait(timeoutMs: Long = BenchmarkEnvironment.FOREGROUND_TIMEOUT_MS) {
  startActivityAndWait()
  waitForAppForeground("startAndWait", packageName, timeoutMs)
}

/** Polls until [packageName] owns a visible window, then fails with focus details. */
fun MacrobenchmarkScope.waitForAppForeground(
  context: String,
  packageName: String = this.packageName,
  timeoutMs: Long = BenchmarkEnvironment.FOREGROUND_TIMEOUT_MS,
) {
  val deadline = System.currentTimeMillis() + timeoutMs
  while (System.currentTimeMillis() < deadline) {
    device.waitForIdle(BenchmarkEnvironment.POLL_MS)
    if (device.hasObject(By.pkg(packageName))) return
    Thread.sleep(BenchmarkEnvironment.POLL_MS)
  }
  assertAppForeground(context, packageName)
}

/** Throws with the current focus if [packageName] is not visible. */
fun MacrobenchmarkScope.assertAppForeground(
  context: String,
  packageName: String = this.packageName,
) {
  if (device.hasObject(By.pkg(packageName))) return
  val focus =
    shell("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp|mFocusedWindow' | head -n 5").compact()
  throw IllegalStateException(
    "$context attempted while $packageName was not visible: " +
      "currentPackage=${device.currentPackageName}, focus=$focus"
  )
}

/** Waits for any UI of [packageName] to render. */
fun MacrobenchmarkScope.waitForPackageVisible(
  packageName: String = this.packageName,
  timeoutMs: Long = BenchmarkEnvironment.FOREGROUND_TIMEOUT_MS,
) {
  check(device.wait(Until.hasObject(By.pkg(packageName)), timeoutMs)) {
    "Timed out waiting for $packageName to render a UI hierarchy"
  }
}

/** True when a view with [text] (exact, or containing it when [substring]) appears in time. */
fun MacrobenchmarkScope.findText(
  text: String,
  substring: Boolean = false,
  timeoutMs: Long = BenchmarkEnvironment.UI_TIMEOUT_MS,
): Boolean {
  val selector = if (substring) By.textContains(text) else By.text(text)
  return device.wait(Until.hasObject(selector), timeoutMs)
}

/** Clicks the view with [text] if it appears; returns whether it was clicked. */
fun MacrobenchmarkScope.clickText(
  text: String,
  timeoutMs: Long = BenchmarkEnvironment.UI_TIMEOUT_MS,
): Boolean {
  val target = device.wait(Until.findObject(By.text(text)), timeoutMs) ?: return false
  target.click()
  device.waitForIdle(BenchmarkEnvironment.SETTLE_MS)
  return true
}

/**
 * Dismisses dialogs (onboarding, what's new, system permission prompts) by clicking the first
 * visible [buttons] label, repeating up to [maxDialogs] times. Returns how many were dismissed.
 */
fun MacrobenchmarkScope.dismissDialogs(
  buttons: List<String> = DEFAULT_DISMISS_LABELS,
  maxDialogs: Int = 3,
): Int {
  var dismissed = 0
  repeat(maxDialogs) {
    val button = buttons.firstNotNullOfOrNull { device.findObject(By.text(it)) } ?: return dismissed
    button.click()
    device.waitForIdle(BenchmarkEnvironment.SETTLE_MS)
    dismissed++
  }
  return dismissed
}

/** Lets animations and lazy loading settle before the next measured step. */
fun MacrobenchmarkScope.settle(ms: Long = BenchmarkEnvironment.SETTLE_MS) {
  device.waitForIdle(ms)
  Thread.sleep(ms)
}

/** Labels [dismissDialogs] clicks by default. */
val DEFAULT_DISMISS_LABELS: List<String> =
  listOf("Allow", "While using the app", "Only this time", "OK", "Got it", "Skip", "Not now", "Close")

private fun MacrobenchmarkScope.isPermissionGranted(packageName: String, permission: String): Boolean =
  shell("dumpsys package $packageName")
    .lineSequence()
    .map { it.trim() }
    .firstOrNull { it.startsWith("$permission:") }
    ?.contains("granted=true") == true

private fun String.compact(): String =
  lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ").take(240)
