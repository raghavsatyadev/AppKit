package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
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
