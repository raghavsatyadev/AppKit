package io.github.raghavsatyadev.appkit.energy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

private const val AWAKE_SECONDS = 2.2f

/**
 * Seconds for energy shaders. Runs when something happens (a [wake] value changes), then eases to a
 * stop after ~2.2 s so an idle page draws 0 frames. Speed is integrated, never multiplied, so
 * re-waking mid-decay never jumps the phase.
 */
@Composable
fun rememberEnergyTime(vararg wake: Any?): FloatState {
  val time = remember { mutableFloatStateOf(4f) }
  val speed = remember { mutableFloatStateOf(0f) }
  val motion = animationsEnabled()
  LaunchedEffect(motion, *wake) {
    if (!motion) return@LaunchedEffect
    var last = withFrameNanos { it }
    var age = 0f
    while (true) {
      val now = withFrameNanos { it }
      val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
      last = now
      age += dt
      val goal = if (age < AWAKE_SECONDS) 1f else 0f
      speed.floatValue += (goal - speed.floatValue) * (dt * 2.4f).coerceAtMost(1f)
      if (goal == 0f && speed.floatValue < 0.012f) break
      time.floatValue += dt * speed.floatValue
    }
    speed.floatValue = 0f
  }
  return time
}

/**
 * Continuous energy clock for loaders or live borders. Stops when [active] is false or reduced
 * motion is enabled, caps ticks at [maxFps] (e.g. 60 Hz on 120 Hz screens), and wraps at
 * [periodSeconds] so phase loops cleanly.
 */
@Composable
fun rememberContinuousEnergyTime(
  active: Boolean = true,
  periodSeconds: Float = 10f,
  maxFps: Int = 60,
  initial: Float = 4f,
): FloatState {
  val time = remember { mutableFloatStateOf(initial) }
  val motion = animationsEnabled()
  val minStep = if (maxFps > 0) 0.9f / maxFps else 0f
  LaunchedEffect(motion, active, periodSeconds, maxFps) {
    if (!motion || !active) return@LaunchedEffect
    var last = withFrameNanos { it }
    while (true) {
      val now = withFrameNanos { it }
      val dt = (now - last) / 1e9f
      if (dt < minStep) continue
      last = now
      val next = time.floatValue + dt.coerceAtMost(0.05f)
      time.floatValue = if (periodSeconds > 0f) next % periodSeconds else next
    }
  }
  return time
}
