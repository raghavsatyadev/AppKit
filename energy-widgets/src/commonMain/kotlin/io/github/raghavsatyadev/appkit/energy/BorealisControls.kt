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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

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
  val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
  val targetFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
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

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(height)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(targetFraction, 0f..1f) }
        .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
        .pointerInput(enabled, valueRange) {
          if (!enabled) return@pointerInput
          detectTapGestures { offset ->
            val f = (offset.x / widthPx).coerceIn(0f, 1f)
            onValueChange(valueRange.start + f * span)
            onValueChangeFinished?.invoke()
          }
        }
        .pointerInput(enabled, valueRange) {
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
            val f = (change.position.x / widthPx).coerceIn(0f, 1f)
            onValueChange(valueRange.start + f * span)
          }
        }
  ) {
    Canvas(Modifier.fillMaxSize()) {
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
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  active: Boolean = true,
  hue: EnergyHue = LocalAppEnergyHue.current,
  size: Dp = 56.dp,
  continuous: Boolean = false,
  content: @Composable () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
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
  val fg by
    animateColorAsState(
      targetValue = if (active) OnEnergy else scheme.onSurface,
      animationSpec = EnergyMotionSpecs.effects(fast = true),
      label = "orb-fg",
    )

  CompositionLocalProvider(LocalContentColor provides fg) {
    Box(
      modifier =
        modifier
          .size(size)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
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
          .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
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
      modifier
        .animateContentSize(EnergyMotionSpecs.spatial())
        .drawBehind {
          if (gain < 0.02f) return@drawBehind
          val pad = 12.dp.toPx()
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
        }
        .let { m -> if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m },
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier.clip(CircleShape)
          .drawBehind { drawRect(lerp(baseColor, hue.core, flood.value)) }
          .border(
            1.dp,
            if (active) hue.high.copy(alpha = 0.55f) else scheme.outlineVariant.copy(alpha = 0.6f),
            CircleShape,
          )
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

/**
 * Floating bioluminescent progress banner for active syncs, scans, backups, and downloads (`vid_00 00:24`).
 */
@Composable
fun EnergyTaskBanner(
  title: String,
  subtitle: String,
  progress: Float?,
  active: Boolean,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  primaryActionLabel: String? = null,
  onPrimaryAction: (() -> Unit)? = null,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val smoothProgress by
    animateFloatAsState(
      targetValue = (progress ?: 0f).coerceIn(0f, 1f),
      animationSpec = EnergyMotionSpecs.spatial(),
      label = "task-prog",
    )

  GlassPanel(
    shape = RoundedCornerShape(24.dp),
    hue = hue,
    glow = { if (active) 0.95f else 0.45f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(hue.core.copy(alpha = if (dark) 0.22f else 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          FourPointSparkIcon(
            size = 18.dp,
            spectral = false,
            tint = if (dark) hue.darkInk else hue.ink,
            spinDegPerSec = if (active) 36f else 0f,
          )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
          )
        }
        if (progress != null) {
          Text(
            text = "${(smoothProgress * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = if (dark) hue.darkInk else hue.ink,
          )
        } else if (active) {
          EnergyOpenRing(size = 24.dp, strokeWidth = 3.dp, hue = hue)
        }
      }

      if (progress != null) {
        EnergyBar(progress = { smoothProgress }, hue = hue, thickness = 7.dp)
      }

      if (primaryActionLabel != null || secondaryActionLabel != null) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (secondaryActionLabel != null && onSecondaryAction != null) {
            EnergySecondaryButton(onClick = onSecondaryAction, hue = hue, modifier = Modifier.weight(1f)) {
              Text(secondaryActionLabel)
            }
          }
          if (primaryActionLabel != null && onPrimaryAction != null) {
            EnergyButton(onClick = onPrimaryAction, hue = hue, modifier = Modifier.weight(1f)) {
              Text(primaryActionLabel)
            }
          }
        }
      }
    }
  }
}

/**
 * Text carrying a live horizontal hue-shifting shimmer wave (`vid_00 00:39`).
 * Reads the clock strictly inside `drawWithContent` via `SrcAtop`, triggering zero text recompositions.
 */
@Composable
fun GradientWaveText(
  text: String,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  active: Boolean = true,
  style: TextStyle = MaterialTheme.typography.titleMedium,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val time = rememberContinuousEnergyTime(active = active, periodSeconds = 0f, maxFps = 60, initial = 0f)
  val baseInk = if (dark) scheme.onSurface else hue.ink
  Text(
    text = text,
    style = style,
    color = baseInk,
    modifier =
      modifier
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
          drawContent()
          if (!active) return@drawWithContent
          val w = size.width.coerceAtLeast(1f)
          val shift = ((time.floatValue * 1.1f) % 1.8f) * w - w * 0.4f
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(baseInk, hue.core, hue.high, hue.mid, baseInk),
                start = Offset(shift - w * 0.55f, 0f),
                end = Offset(shift + w * 0.45f, size.height),
              ),
            blendMode = BlendMode.SrcAtop,
          )
        },
  )
}

/** Optical blur-to-sharp entrance reveal (`vid_00 00:36`), gated cleanly by reduced motion. */
@Composable
fun OpticalFocusReveal(
  visible: Boolean,
  modifier: Modifier = Modifier,
  delayMillis: Int = 0,
  content: @Composable () -> Unit,
) {
  val motion = animationsEnabled()
  var started by remember(visible, motion) { mutableStateOf(!motion && visible) }
  LaunchedEffect(visible, delayMillis, motion) {
    if (!motion) {
      started = visible
      return@LaunchedEffect
    }
    if (visible) {
      if (delayMillis > 0) delay(delayMillis.toLong())
      started = true
    } else {
      started = false
    }
  }
  val blurDp by animateDpAsState(if (started || !motion) 0.dp else 10.dp, EnergyMotionSpecs.effects(), label = "opt-blur")
  val alpha by animateFloatAsState(if (started) 1f else 0f, EnergyMotionSpecs.effects(), label = "opt-alpha")
  val scale by animateFloatAsState(if (started) 1f else 0.95f, EnergyMotionSpecs.spatial(), label = "opt-scale")
  val offsetY by animateFloatAsState(if (started) 0f else 14f, EnergyMotionSpecs.spatial(), label = "opt-y")

  Box(
    modifier =
      modifier
        .graphicsLayer {
          this.alpha = alpha
          scaleX = scale
          scaleY = scale
          translationY = offsetY
        }
        .then(if (blurDp > 0.25.dp) Modifier.blur(blurDp) else Modifier)
  ) {
    content()
  }
}

/** Hue-shifted live voice / audio waveform equalizer (`vid_00 00:29`). Stops cleanly when inactive. */
@Composable
fun EnergyVoiceEqualizer(
  active: Boolean,
  modifier: Modifier = Modifier,
  bars: Int = 19,
  amplitude: Float = 1f,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val time = rememberContinuousEnergyTime(active = active, periodSeconds = 0f, maxFps = 60, initial = 0f)
  val amp by
    animateFloatAsState(
      targetValue = if (active) amplitude.coerceIn(0.15f, 1.3f) else 0.08f,
      animationSpec = EnergyMotionSpecs.spatial(),
      label = "eq-amp",
    )
  Canvas(modifier = modifier.fillMaxWidth().height(40.dp)) {
    val t = time.floatValue * 2.5f
    val barW = 3.5.dp.toPx()
    val step = size.width / bars.coerceAtLeast(1)
    val midY = size.height / 2f
    val maxHalfH = size.height * 0.44f
    for (i in 0 until bars) {
      val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
      val envelope = sin(frac * PI.toFloat()).coerceAtLeast(0.18f)
      val wave = 0.5f + 0.32f * sin(t * 2.4f + i * 0.72f) + 0.18f * sin(t * 4.1f - i * 1.15f)
      val halfH = (2.dp.toPx() + maxHalfH * envelope * wave * amp).coerceAtLeast(2.dp.toPx())
      val x = i * step + step * 0.5f
      val barColor =
        if (frac < 0.5f) lerp(hue.core, hue.mid, frac * 2f)
        else lerp(hue.mid, hue.high, (frac - 0.5f) * 2f)
      drawRoundRect(
        color = barColor,
        topLeft = Offset(x - barW / 2f, midY - halfH),
        size = Size(barW, halfH * 2f),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
      )
    }
  }
}

/** Rotating segmented open-arc energy ring with trailing luminous dot (`vid_00 00:11`). */
@Composable
fun EnergyOpenRing(
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  strokeWidth: Dp = 4.5.dp,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val time = rememberContinuousEnergyTime(active = true, periodSeconds = 0f, maxFps = 60, initial = 0f)
  Canvas(
    modifier =
      modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
  ) {
    val sw = strokeWidth.toPx()
    val inset = sw / 2f + 1.5.dp.toPx()
    val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
    val startDeg = (time.floatValue * 145f) % 360f
    drawArc(
      brush = Brush.sweepGradient(listOf(hue.core, hue.high, hue.core)),
      startAngle = startDeg,
      sweepAngle = 250f,
      useCenter = false,
      topLeft = Offset(inset, inset),
      size = arcSize,
      style = Stroke(width = sw, cap = StrokeCap.Round),
    )
    val dotRad = ((startDeg + 296f) % 360f) * PI.toFloat() / 180f
    val r = arcSize.width / 2f
    val cx = this.size.width / 2f
    val cy = this.size.height / 2f
    drawCircle(
      color = hue.high,
      radius = sw * 0.52f,
      center = Offset(cx + r * cos(dotRad), cy + r * sin(dotRad)),
    )
  }
}
