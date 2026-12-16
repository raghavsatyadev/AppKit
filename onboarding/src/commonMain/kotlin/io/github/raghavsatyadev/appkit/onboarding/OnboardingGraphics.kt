package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun rememberLoopPhase(durationMillis: Int, label: String): Float {
  if (!animationsEnabled()) return 0.35f
  val transition = rememberInfiniteTransition(label = label)
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing)),
      label = "${label}_phase",
    )
  return phase
}

@Composable
internal fun rememberBreathPhase(durationMillis: Int, label: String): Float {
  if (!animationsEnabled()) return 0.5f
  val transition = rememberInfiniteTransition(label = label)
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(tween(durationMillis, easing = LinearEasing), RepeatMode.Reverse),
      label = "${label}_breath",
    )
  return phase
}

/** Expanding sonar rings, rotating sweep arc, and orbiting discovery blips. */
@Composable
fun PulsingRadarGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
  centerIcon: ImageVector? = null,
) {
  val phase = rememberLoopPhase(durationMillis = 3600, label = "radar")
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val maxR = min(size.width, size.height) * 0.44f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Three staggered expanding rings
      for (i in 0 until 3) {
        val ringPhase = (phase + i / 3f) % 1f
        val radius = maxR * (0.22f + 0.78f * ringPhase)
        val alpha = (1f - ringPhase) * 0.42f
        drawCircle(
          color = accentColor.copy(alpha = alpha),
          radius = radius,
          center = center,
          style = Stroke(width = 2.5.dp.toPx()),
        )
      }

      // Rotating sweep wedge
      drawArc(
        brush =
          Brush.sweepGradient(
            0f to Color.Transparent,
            0.78f to Color.Transparent,
            1f to accentColor.copy(alpha = 0.28f),
            center = center,
          ),
        startAngle = phase * 360f,
        sweepAngle = 80f,
        useCenter = true,
        topLeft = Offset(center.x - maxR, center.y - maxR),
        size = Size(maxR * 2f, maxR * 2f),
      )

      // Orbiting nodes
      val angles = floatArrayOf(0.4f, 2.3f, 4.4f)
      angles.forEachIndexed { idx, baseAngle ->
        val angle = baseAngle + phase * (2f * PI.toFloat()) * if (idx % 2 == 0) 1f else -0.5f
        val dist = maxR * (0.52f + idx * 0.16f)
        val pos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
        drawCircle(
          color = (if (idx == 1) secondaryColor else accentColor).copy(alpha = 0.85f),
          radius = (4.5f + idx).dp.toPx(),
          center = pos,
        )
      }

      // Center hub
      drawCircle(color = accentColor.copy(alpha = 0.18f), radius = maxR * 0.26f, center = center)
      drawCircle(color = accentColor, radius = maxR * 0.15f, center = center)
    }

    if (centerIcon != null) {
      Icon(
        imageVector = centerIcon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

/** Two paired devices linked by an animated glowing signal bridge and traveling packets. */
@Composable
fun DeviceLinkGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.secondary,
) {
  val phase = rememberLoopPhase(durationMillis = 2800, label = "deviceLink")
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cy = h * 0.52f
    val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left phone frame
    val phoneW = w * 0.20f
    val phoneH = h * 0.44f
    val phoneLeft = w * 0.14f
    val phoneTop = cy - phoneH / 2f
    drawRoundRect(
      color = accentColor.copy(alpha = 0.14f),
      topLeft = Offset(phoneLeft, phoneTop),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(14.dp.toPx()),
    )
    drawRoundRect(
      color = accentColor,
      topLeft = Offset(phoneLeft, phoneTop),
      size = Size(phoneW, phoneH),
      cornerRadius = CornerRadius(14.dp.toPx()),
      style = stroke,
    )

    // Right desktop / companion screen
    val deskW = w * 0.28f
    val deskH = h * 0.34f
    val deskLeft = w * 0.58f
    val deskTop = cy - deskH / 2f
    drawRoundRect(
      color = secondaryColor.copy(alpha = 0.16f),
      topLeft = Offset(deskLeft, deskTop),
      size = Size(deskW, deskH),
      cornerRadius = CornerRadius(12.dp.toPx()),
    )
    drawRoundRect(
      color = secondaryColor,
      topLeft = Offset(deskLeft, deskTop),
      size = Size(deskW, deskH),
      cornerRadius = CornerRadius(12.dp.toPx()),
      style = stroke,
    )
    // Desktop stand
    drawLine(
      color = secondaryColor,
      start = Offset(deskLeft + deskW * 0.35f, deskTop + deskH + 8.dp.toPx()),
      end = Offset(deskLeft + deskW * 0.65f, deskTop + deskH + 8.dp.toPx()),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )

    // Curved bridge arc
    val startX = phoneLeft + phoneW + 8.dp.toPx()
    val endX = deskLeft - 8.dp.toPx()
    val midX = (startX + endX) / 2f
    val arcLift = h * 0.18f
    val path =
      Path().apply {
        moveTo(startX, cy)
        quadraticTo(midX, cy - arcLift, endX, cy)
      }
    drawPath(path = path, color = accentColor.copy(alpha = 0.35f), style = stroke)

    // Traveling data packets along quadratic curve
    for (i in 0 until 3) {
      val t = (phase + i / 3f) % 1f
      val inv = 1f - t
      val px = inv * inv * startX + 2 * inv * t * midX + t * t * endX
      val py = inv * inv * cy + 2 * inv * t * (cy - arcLift) + t * t * cy
      drawCircle(
        color = if (i % 2 == 0) accentColor else secondaryColor,
        radius = (4.5f + sin(t * PI).toFloat() * 2.5f).dp.toPx(),
        center = Offset(px, py),
      )
    }
  }
}

/** Layered geometric shield with breathing aura and verified check emblem. */
@Composable
fun ShieldPulseGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val breath = rememberBreathPhase(durationMillis = 2200, label = "shield")
  Canvas(modifier = modifier) {
    val minDim = min(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val pulseR = minDim * (0.34f + 0.06f * breath)

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
          center = Offset(cx, cy),
          radius = pulseR * 1.35f,
        ),
      radius = pulseR * 1.35f,
      center = Offset(cx, cy),
    )

    val sw = minDim * 0.44f
    val sh = minDim * 0.52f
    val shield =
      Path().apply {
        moveTo(cx, cy - sh * 0.50f)
        lineTo(cx + sw * 0.50f, cy - sh * 0.30f)
        lineTo(cx + sw * 0.50f, cy + sh * 0.04f)
        cubicTo(
          cx + sw * 0.50f,
          cy + sh * 0.30f,
          cx + sw * 0.22f,
          cy + sh * 0.44f,
          cx,
          cy + sh * 0.52f,
        )
        cubicTo(
          cx - sw * 0.22f,
          cy + sh * 0.44f,
          cx - sw * 0.50f,
          cy + sh * 0.30f,
          cx - sw * 0.50f,
          cy + sh * 0.04f,
        )
        lineTo(cx - sw * 0.50f, cy - sh * 0.30f)
        close()
      }

    drawPath(path = shield, color = accentColor.copy(alpha = 0.18f))
    drawPath(
      path = shield,
      color = accentColor,
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Checkmark inside shield
    val check =
      Path().apply {
        moveTo(cx - sw * 0.20f, cy + sh * 0.02f)
        lineTo(cx - sw * 0.03f, cy + sh * 0.16f)
        lineTo(cx + sw * 0.22f, cy - sh * 0.12f)
      }
    drawPath(
      path = check,
      color = secondaryColor,
      style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

/** Layered fluid sine waves with drifting luminous particles. */
@Composable
fun WaveMotionGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val phase = rememberLoopPhase(durationMillis = 3200, label = "waves")
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val twoPi = 2f * PI.toFloat()

    for (layer in 0 until 3) {
      val path = Path()
      val baseY = h * (0.44f + layer * 0.11f)
      val amp = h * (0.12f - layer * 0.02f)
      val freq = 1.6f + layer * 0.45f
      val shift = phase * twoPi * (if (layer % 2 == 0) 1f else -1f) + layer * 1.1f
      val steps = 40
      for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = t * w
        val y = baseY + sin(t * freq * twoPi + shift) * amp
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
      }
      val color = if (layer == 1) secondaryColor else accentColor
      drawPath(
        path = path,
        color = color.copy(alpha = 0.72f - layer * 0.18f),
        style = Stroke(width = (3.5f - layer * 0.6f).dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
private fun OnboardingGraphicsGallery() {
  Column(
    Modifier.padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      PulsingRadarGraphic(Modifier.size(96.dp), centerIcon = OnboardingIcons.Sparkle)
      DeviceLinkGraphic(Modifier.size(96.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ShieldPulseGraphic(Modifier.size(96.dp))
      WaveMotionGraphic(Modifier.size(96.dp))
    }
  }
}

@Preview(name = "Onboarding graphics light", showBackground = true)
@Composable
private fun OnboardingGraphicsLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) { OnboardingGraphicsGallery() }
}

@Preview(name = "Onboarding graphics dark", showBackground = true)
@Composable
private fun OnboardingGraphicsDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) { OnboardingGraphicsGallery() }
}
