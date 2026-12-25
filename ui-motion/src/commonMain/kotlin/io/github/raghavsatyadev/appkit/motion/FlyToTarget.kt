package io.github.raghavsatyadev.appkit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withTimeoutOrNull

/** The [FlyToTargetState] of the nearest [FlyToTargetHost], or null outside one. */
@Suppress("CompositionLocalAllowlist")
val LocalFlyToTargetState = staticCompositionLocalOf<FlyToTargetState?> { null }

private const val MIN_FLIGHT_MILLIS = 180
private const val MAX_FLIGHT_MILLIS = 600
private const val DEFAULT_FLIGHT_MILLIS = 520
private const val DEFAULT_ARC_FRACTION = 0.24f
private const val HAPTIC_GAP_MILLIS = 60L

/**
 * Flies small tokens from a [flySource] to a [flyTarget] along an upward arc, so a value visibly
 * travels to where it is counted. Apply the change to your data in `onLand`: it runs exactly once
 * per flight, at once when nothing can fly (no [FlyToTargetHost], reduced motion, a preview, or a
 * source or target that is not on screen).
 *
 * Call it from the main thread. The `token` composables are drawn above the host's content and must
 * not take input: build them from `Box`, `background` and `Text`, not from a Material `Surface` or
 * `Card`, which block taps beneath them.
 */
@Stable
class FlyToTargetState {
  internal val sources = BoundsRegistry()
  internal val targets = BoundsRegistry()
  internal val flights = mutableStateListOf<Flight>()
  internal var motionEnabled = false
  private val landings = mutableStateMapOf<Any, Int>()
  private var lastId = 0L
  private var lastHaptic: TimeMark? = null

  /** Bounds of the [flySource] registered for [key], in root coordinates, or null if not shown. */
  fun sourceBounds(key: Any): Rect? = sources[key]

  /** Bounds of the [flyTarget] registered for [key], in root coordinates, or null if not shown. */
  fun targetBounds(key: Any): Rect? = targets[key]

  /** How many flights have landed on [key]. */
  fun landingCount(key: Any): Int = landings[key] ?: 0

  /** Flies [token] from the source registered as [sourceKey] to [targetKey]. Returns its id. */
  fun launch(
    sourceKey: Any,
    targetKey: Any,
    arcHeightFraction: Float = DEFAULT_ARC_FRACTION,
    maxDurationMillis: Int = DEFAULT_FLIGHT_MILLIS,
    onLand: () -> Unit = {},
    token: @Composable () -> Unit,
  ): Long =
    enqueue(
      sourceBounds(sourceKey)?.center,
      targetKey,
      arcHeightFraction,
      maxDurationMillis,
      onLand,
      token,
    )

  /**
   * [launch] from a point in root coordinates, for a source that is gone by the time the flight
   * starts, such as a button that dismisses its sheet: read [sourceBounds] first.
   */
  fun launchFrom(
    sourceInRoot: Offset,
    targetKey: Any,
    arcHeightFraction: Float = DEFAULT_ARC_FRACTION,
    maxDurationMillis: Int = DEFAULT_FLIGHT_MILLIS,
    onLand: () -> Unit = {},
    token: @Composable () -> Unit,
  ): Long =
    enqueue(sourceInRoot, targetKey, arcHeightFraction, maxDurationMillis, onLand, token)

  /** Removes every token. With [deliverCallbacks] each pending `onLand` still runs, once. */
  fun cancelAll(deliverCallbacks: Boolean = true) {
    val pending = flights.toList()
    flights.clear()
    pending.forEach { flight ->
      if (!flight.done) {
        flight.done = true
        if (deliverCallbacks) flight.onLand()
      }
    }
  }

  private fun enqueue(
    start: Offset?,
    targetKey: Any,
    arcHeightFraction: Float,
    maxDurationMillis: Int,
    onLand: () -> Unit,
    token: @Composable () -> Unit,
  ): Long {
    val id = ++lastId
    val destination = targetBounds(targetKey)?.center
    if (!motionEnabled || start == null || !start.isSpecified || destination == null) {
      onLand()
      return id
    }
    flights.add(
      Flight(
        id = id,
        start = start,
        destination = destination,
        targetKey = targetKey,
        arcHeightFraction = arcHeightFraction,
        durationMillis = maxDurationMillis.coerceIn(MIN_FLIGHT_MILLIS, MAX_FLIGHT_MILLIS),
        onLand = onLand,
        token = token,
      )
    )
    return id
  }

  /** Ends [flight] normally. False if it had already ended. */
  internal fun land(flight: Flight): Boolean {
    if (flight.done) return false
    flight.done = true
    flights.remove(flight)
    landings[flight.targetKey] = landingCount(flight.targetKey) + 1
    flight.onLand()
    return true
  }

  /** True when the last landing haptic is old enough for another. */
  internal fun claimHaptic(): Boolean {
    val last = lastHaptic
    if (last != null && last.elapsedNow().inWholeMilliseconds < HAPTIC_GAP_MILLIS) return false
    lastHaptic = TimeSource.Monotonic.markNow()
    return true
  }
}

@Composable
fun rememberFlyToTargetState(): FlyToTargetState = remember { FlyToTargetState() }

/** Marks where flights keyed [key] start. Does nothing without a [state]. */
@Composable
fun Modifier.flySource(
  key: Any,
  state: FlyToTargetState? = LocalFlyToTargetState.current,
): Modifier = if (state == null) this else trackBounds(state.sources, key)

/**
 * Marks where flights keyed [key] end, and gives it a small pulse of [pulseScale] on each landing.
 * Does nothing without a [state].
 */
@Composable
fun Modifier.flyTarget(
  key: Any,
  state: FlyToTargetState? = LocalFlyToTargetState.current,
  pulseScale: Float = 0.06f,
): Modifier {
  if (state == null) return this
  val enabled = animationsEnabled()
  val pulse = remember { Animatable(1f, visibilityThreshold = 0.001f) }
  LaunchedEffect(state, key, enabled, pulseScale) {
    pulse.snapTo(1f)
    if (!enabled) return@LaunchedEffect
    var seen = state.landingCount(key)
    snapshotFlow { state.landingCount(key) }
      .collectLatest { count ->
        if (count > seen) {
          seen = count
          pulse.animateTo(1f + pulseScale, AppMotion.spatial(fast = true))
          pulse.animateTo(1f, AppMotion.spatial(fast = true))
        }
      }
  }
  return trackBounds(state.targets, key).graphicsLayer {
    scaleX = pulse.value
    scaleY = pulse.value
  }
}

/**
 * Draws the tokens of [state] over [content] and provides it as [LocalFlyToTargetState]. The tokens
 * take no input and are hidden from accessibility. With [hapticsEnabled] a landing gives a light
 * tick.
 */
@Composable
fun FlyToTargetHost(
  modifier: Modifier = Modifier,
  state: FlyToTargetState = rememberFlyToTargetState(),
  hapticsEnabled: Boolean = true,
  content: @Composable () -> Unit,
) {
  val enabled = animationsEnabled() && !LocalInspectionMode.current
  var origin by remember { mutableStateOf(Offset.Zero) }
  // Declared before the content so a flight launched by one of its effects finds the host ready.
  DisposableEffect(state, enabled) {
    state.motionEnabled = enabled
    onDispose {
      state.motionEnabled = false
      state.cancelAll(deliverCallbacks = true)
    }
  }
  Box(
    modifier = modifier.onGloballyPositioned { origin = it.positionInRoot() },
    propagateMinConstraints = true,
  ) {
    CompositionLocalProvider(LocalFlyToTargetState provides state, content = content)
    FlightOverlay(state, { origin }, hapticsEnabled)
  }
}

@Composable
private fun BoxScope.FlightOverlay(
  state: FlyToTargetState,
  origin: () -> Offset,
  hapticsEnabled: Boolean,
) {
  if (state.flights.isEmpty()) return
  // TopLeft, not TopStart: the translation below is measured from the left in every direction.
  Box(Modifier.matchParentSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
    state.flights.forEach { flight ->
      key(flight.id) { FlightToken(flight, state, origin, hapticsEnabled) }
    }
  }
}

@Composable
private fun FlightToken(
  flight: Flight,
  state: FlyToTargetState,
  origin: () -> Offset,
  hapticsEnabled: Boolean,
) {
  val haptics by rememberUpdatedState(LocalHapticFeedback.current)
  val hapticsOn by rememberUpdatedState(hapticsEnabled)
  LaunchedEffect(flight) {
    // The spring runs on the scaled clock, so the timeout budget grows with the system's
    // animator duration scale (never below 1x) instead of snapping the token mid-flight.
    val scale = (coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f).coerceAtLeast(1f)
    val budgetMs = (flight.durationMillis * scale).toLong().coerceAtLeast(1L)
    withTimeoutOrNull(budgetMs) {
      flight.progress.animateTo(
        1f,
        spring(dampingRatio = 0.84f, stiffness = 320f, visibilityThreshold = 0.008f),
      )
    }
    flight.progress.snapTo(1f)
    if (state.land(flight) && hapticsOn && state.claimHaptic()) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }
  Box(
    Modifier.graphicsLayer {
        val u = flight.progress.value.coerceIn(0f, 1f)
        val from = flight.start - origin()
        val to =
          (state.targetBounds(flight.targetKey)?.center ?: flight.destination) - origin()
        val lift =
          ((to - from).getDistance() * flight.arcHeightFraction).coerceIn(
            36.dp.toPx(),
            96.dp.toPx(),
          )
        val control =
          Offset(
            x = (from.x + to.x) / 2f,
            y = minOf(from.y, to.y) * 0.35f + (from.y + to.y) / 2f * 0.65f - lift,
          )
        val rest = 1f - u
        val point = from * (rest * rest) + control * (2f * rest * u) + to * (u * u)
        translationX = point.x - size.width / 2f
        translationY = point.y - size.height / 2f
        val scale = flightScale(u)
        scaleX = scale
        scaleY = scale
        alpha = if (u <= 0.86f) 1f else ((1f - u) / 0.14f).coerceIn(0f, 1f)
      }
      .clearAndSetSemantics {}
  ) {
    flight.token()
  }
}

/** A quick pop, a level cruise, then a taper into the target. */
private fun flightScale(u: Float): Float =
  when {
    u < 0.15f -> 0.78f + (1.05f - 0.78f) * (u / 0.15f)
    u < 0.3f -> 1.05f - 0.05f * ((u - 0.15f) / 0.15f)
    u < 0.78f -> 1f
    else -> 1f - 0.28f * ((u - 0.78f) / 0.22f)
  }

internal class Flight(
  val id: Long,
  val start: Offset,
  val destination: Offset,
  val targetKey: Any,
  val arcHeightFraction: Float,
  val durationMillis: Int,
  val onLand: () -> Unit,
  val token: @Composable () -> Unit,
) {
  val progress = Animatable(0f)
  var done = false
}

/**
 * Bounds by key. Each node registers under its own owner object, so when an entering and a leaving
 * node share a key, disposing one never removes the other. The newest visible node wins.
 */
internal class BoundsRegistry {
  private val entries = mutableStateMapOf<Any, List<Pair<Any, Rect>>>()

  operator fun get(key: Any): Rect? = entries[key]?.lastOrNull { !it.second.isEmpty }?.second

  fun put(key: Any, owner: Any, bounds: Rect) {
    val current = entries[key].orEmpty()
    val index = current.indexOfFirst { it.first === owner }
    when {
      index < 0 -> entries[key] = current + (owner to bounds)
      current[index].second != bounds ->
        entries[key] = current.toMutableList().also { it[index] = owner to bounds }
    }
  }

  fun remove(key: Any, owner: Any) {
    val remaining = entries[key]?.filterNot { it.first === owner } ?: return
    if (remaining.isEmpty()) entries.remove(key) else entries[key] = remaining
  }
}

private class CoordinatesHolder {
  var value: LayoutCoordinates? = null
}

@Composable
private fun Modifier.trackBounds(registry: BoundsRegistry, key: Any): Modifier {
  val owner = remember { Any() }
  val holder = remember { CoordinatesHolder() }
  DisposableEffect(registry, key) {
    // A key that changes in place may not be followed by a new position callback.
    holder.value?.takeIf { it.isAttached }?.let { registry.put(key, owner, it.boundsInRoot()) }
    onDispose { registry.remove(key, owner) }
  }
  return onGloballyPositioned {
    holder.value = it
    registry.put(key, owner, it.boundsInRoot())
  }
}
