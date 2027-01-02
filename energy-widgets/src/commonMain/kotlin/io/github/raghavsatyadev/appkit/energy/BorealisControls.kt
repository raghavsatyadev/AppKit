package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.sin

/**
 * Thick volumetric split-track energy slider from Borealis Lab (`vid_00 00:11`).
 * Drags follow the finger 1:1; taps glide smoothly. Renders a hue-shifted gradient fill, a crisp
 * split gap, a luminous vertical thumb capsule, and a deep tinted remaining track.
 */
@Composable
fun EnergySlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  hue: EnergyHue = LocalAppEnergyHue.current,
  enabled: Boolean = true,
  height: Dp = 44.dp,
  onValueChangeFinished: (() -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val density = LocalDensity.current
  val edgePadPx = with(density) { 14.dp.toPx() }
  val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
  val clampedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)
  val targetFraction = ((clampedValue - valueRange.start) / span).coerceIn(0f, 1f)
  var dragging by remember { mutableStateOf(false) }
  var widthPx by remember { mutableFloatStateOf(1f) }
  val animatedFraction by
    animateFloatAsState(
      targetValue = targetFraction,
      animationSpec = EnergyMotionSpecs.spatial(fast = true),
      label = "energy-slider",
    )
  val shown = if (dragging) targetFraction else animatedFraction
  val alpha = if (enabled) 1f else 0.42f
  val fillColors = remember(hue) { hue.fill() }
  val trackBg =
    if (dark) lerp(scheme.surfaceContainerHigh, hue.core, 0.14f)
    else lerp(scheme.surfaceContainerHigh, hue.high, 0.16f)

  fun xToFraction(x: Float): Float =
    ((x - edgePadPx) / (widthPx - edgePadPx * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .semantics {
          if (!enabled) disabled()
          progressBarRangeInfo = ProgressBarRangeInfo(clampedValue, valueRange)
          setProgress { target ->
            if (!enabled) {
              false
            } else {
              val next = target.coerceIn(valueRange.start, valueRange.endInclusive)
              onValueChange(next)
              onValueChangeFinished?.invoke()
              true
            }
          }
        }
        .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
        .pointerInput(enabled, valueRange, edgePadPx) {
          if (!enabled) return@pointerInput
          detectTapGestures { offset ->
            val f = xToFraction(offset.x)
            onValueChange(valueRange.start + f * span)
            onValueChangeFinished?.invoke()
          }
        }
        .pointerInput(enabled, valueRange, edgePadPx) {
          if (!enabled) return@pointerInput
          detectHorizontalDragGestures(
            onDragStart = { dragging = true },
            onDragEnd = {
              dragging = false
              onValueChangeFinished?.invoke()
            },
            onDragCancel = { dragging = false },
          ) { change, _ ->
            change.consume()
            val f = xToFraction(change.position.x)
            onValueChange(valueRange.start + f * span)
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.fillMaxWidth().height(height)) {
      val h = size.height
      val w = size.width
      val gap = 10.dp.toPx()
      val thumbW = 4.dp.toPx()
      val edgePad = 14.dp.toPx()
      val thumbX = (shown * (w - edgePad * 2f) + edgePad).coerceIn(edgePad, (w - edgePad).coerceAtLeast(edgePad))
      val outerR = CornerRadius(h * 0.42f, h * 0.42f)
      val innerR = CornerRadius(6.dp.toPx(), 6.dp.toPx())

      val leftW = (thumbX - gap * 0.5f).coerceAtLeast(8.dp.toPx())
      drawRoundRect(
        brush = Brush.horizontalGradient(fillColors, startX = 0f, endX = leftW),
        topLeft = Offset.Zero,
        size = Size(leftW, h),
        cornerRadius = outerR,
        alpha = alpha,
      )

      val rightX = (thumbX + gap * 0.5f).coerceAtMost(w - 8.dp.toPx())
      val rightW = (w - rightX).coerceAtLeast(0f)
      if (rightW > 4f) {
        drawRoundRect(
          color = trackBg,
          topLeft = Offset(rightX, 0f),
          size = Size(rightW, h),
          cornerRadius = innerR,
          alpha = alpha,
        )
      }

      drawRoundRect(
        brush = Brush.verticalGradient(listOf(if (dark) Color.White else hue.ink, hue.high)),
        topLeft = Offset(thumbX - thumbW / 2f, 4.dp.toPx()),
        size = Size(thumbW, h - 8.dp.toPx()),
        cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
        alpha = alpha,
      )
    }
  }
}

/**
 * Living volumetric orb FAB / mode toggle from Borealis Lab (`vid_00 00:11`).
 * Inactive = calm deep glass orb; active = ignites with an incandescent bottom-right moon glow and
 * morphs smoothly from circle to soft squircle.
 */
@Composable
fun EnergyVolumetricOrb(
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  active: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  size: Dp = 56.dp,
  continuous: Boolean = false,
  enabled: Boolean = true,
  contentDescription: String? = null,
  content: @Composable () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val interactive = onClick != null
  val interaction = remember { MutableInteractionSource() }
  val rawPressed by interaction.collectIsPressedAsState()
  val pressed = interactive && enabled && rawPressed
  val lit by animateFloatAsState(if (active) 1f else 0f, EnergyMotionSpecs.effects(), label = "orb-lit")
  val scale by
    animateFloatAsState(
      targetValue = if (pressed) 0.90f else if (active) 1.02f else 0.97f,
      animationSpec = EnergyMotionSpecs.spatial(fast = true),
      label = "orb-scale",
    )
  val corner by
    animateDpAsState(
      targetValue = if (active) size * 0.36f else size * 0.5f,
      animationSpec = EnergyMotionSpecs.spatial(fast = true),
      label = "orb-corner",
    )
  val time =
    if (continuous && active) rememberContinuousEnergyTime(active = true, periodSeconds = 0f, maxFps = 60)
    else rememberEnergyTime(active, hue)
  val containerAlpha = if (!interactive || enabled) 1f else 0.42f
  val fg by
    animateColorAsState(
      targetValue =
        when {
          interactive && !enabled -> scheme.onSurface.copy(alpha = 0.38f)
          active -> OnEnergy
          else -> scheme.onSurface
        },
      animationSpec = EnergyMotionSpecs.effects(fast = true),
      label = "orb-fg",
    )

  CompositionLocalProvider(LocalContentColor provides fg) {
    Box(
      modifier =
        modifier
          .let { m -> if (interactive) m.minimumInteractiveComponentSize() else m }
          .size(size)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = containerAlpha
          }
          .clip(RoundedCornerShape(corner))
          .drawBehind {
            val inactiveBase =
              if (dark) lerp(scheme.surfaceContainerHigh, hue.core, 0.16f)
              else lerp(scheme.surfaceContainerLow, hue.high, 0.18f)
            drawRect(lerp(inactiveBase, hue.core, lit))
            if (lit > 0.02f) {
              val drift = sin(time.floatValue * 1.4f) * this.size.width * 0.08f
              drawRect(
                Brush.radialGradient(
                  colors =
                    listOf(
                      Color(0xFFE6FAFF).copy(alpha = 0.85f * lit),
                      hue.high.copy(alpha = 0.80f * lit),
                      hue.mid.copy(alpha = 0.40f * lit),
                      Color.Transparent,
                    ),
                  center = Offset(this.size.width * 0.72f + drift, this.size.height * 0.76f),
                  radius = this.size.maxDimension * 0.96f,
                )
              )
            }
          }
          .border(
            1.dp,
            if (active) Color.White.copy(alpha = if (dark) 0.30f else 0.45f)
            else scheme.outlineVariant.copy(alpha = 0.65f),
            RoundedCornerShape(corner),
          )
          .let { m ->
            if (onClick != null) {
              m.clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
              )
            } else {
              m
            }
          }
          .let { m ->
            if (!contentDescription.isNullOrBlank()) {
              m.semantics { this.contentDescription = contentDescription }
            } else {
              m
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

/**
 * Width-morphing orbiting laser-comet status pill from Borealis Lab (`vid_02`).
 * When [active] is true, a single-hue laser comet orbits the capsule perimeter and the text carries
 * a live horizontal hue-shifting shimmer wave; when idle, it settles cleanly to 0 GPU frames.
 */
@Composable
fun EnergyCometPill(
  text: String,
  active: Boolean,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  badges: List<String> = emptyList(),
  onClick: (() -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val shader = rememberEnergyShader(ORBIT_COMET_SHADER)
  val time = rememberContinuousEnergyTime(active = active, periodSeconds = 0f, maxFps = 60, initial = 0f)
  val gain by animateFloatAsState(if (active) 1f else 0f, EnergyMotionSpecs.effects(), label = "comet-gain")
  val flood = remember { Animatable(0f) }
  val motion = animationsEnabled()
  LaunchedEffect(active, text, hue) {
    if (active && motion) {
      flood.snapTo(0.45f)
      flood.animateTo(0f, EnergyMotion.defaultEffectsSpec())
    }
  }

  val baseColor =
    if (active) scheme.surfaceContainerLow
    else lerp(scheme.surfaceContainerLow, hue.core, if (dark) 0.14f else 0.08f)

  Box(
    modifier =
      modifier.drawBehind {
        if (gain < 0.02f) return@drawBehind
        val pad = 14.dp.toPx()
        if (shader == null) {
          drawRoundRect(
            Brush.horizontalGradient(hue.fill()),
            cornerRadius = CornerRadius(size.height / 2f),
            style = Stroke(2.dp.toPx()),
            alpha = gain,
          )
          return@drawBehind
        }
        val area = Size(size.width + pad * 2f, size.height + pad * 2f)
        shader.set("uRes", area.width, area.height)
        shader.set("uPad", pad)
        shader.set("uDp", density)
        shader.set("uTime", time.floatValue)
        shader.set("uGain", gain)
        shader.set("uDark", if (dark) 1f else 0f)
        shader.set(hue)
        translate(-pad, -pad) { drawRect(shader.brush, size = area) }
      },
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier.let { m -> if (onClick != null) m.minimumInteractiveComponentSize() else m }
          .clip(CircleShape)
          .animateContentSize(EnergyMotionSpecs.spatial())
          .drawBehind { drawRect(lerp(baseColor, hue.core, flood.value)) }
          .border(
            1.dp,
            if (active) hue.high.copy(alpha = 0.55f) else scheme.outlineVariant.copy(alpha = 0.6f),
            CircleShape,
          )
          .let { m -> if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m }
          .padding(horizontal = 16.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (active) {
        FourPointSparkIcon(size = 15.dp, spectral = false, tint = if (dark) hue.darkInk else hue.ink, spinDegPerSec = 42f)
        GradientWaveText(
          text = text,
          hue = hue,
          active = true,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
      } else {
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = if (dark) hue.darkInk else hue.ink,
        )
      }
      if (badges.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy((-5).dp)) {
          badges.forEachIndexed { idx, badge ->
            val bHue = listOf(EnergyHue.Cobalt, EnergyHue.Coral, EnergyHue.Gold, EnergyHue.Emerald)[idx % 4]
            Box(
              modifier =
                Modifier.size(20.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(bHue.fill()))
                  .border(1.5.dp, scheme.background, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = OnEnergy,
              )
            }
          }
        }
      }
    }
  }
}
