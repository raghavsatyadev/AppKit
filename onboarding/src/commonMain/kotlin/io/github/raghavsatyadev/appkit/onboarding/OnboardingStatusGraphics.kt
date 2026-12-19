package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Floating checklist cards with animated completion progress bars and spark dots. */
@Composable
fun ChecklistSparkGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val breath = rememberBreathPhase(durationMillis = 2400, label = "checklist")
  Canvas(modifier = modifier) {
    val cardW = size.width * 0.66f
    val cardH = size.height * 0.66f
    val left = (size.width - cardW) / 2f
    val top = (size.height - cardH) / 2f

    drawRoundRect(
      color = accentColor.copy(alpha = 0.12f),
      topLeft = Offset(left, top),
      size = Size(cardW, cardH),
      cornerRadius = CornerRadius(18.dp.toPx()),
    )
    drawRoundRect(
      color = accentColor.copy(alpha = 0.45f),
      topLeft = Offset(left, top),
      size = Size(cardW, cardH),
      cornerRadius = CornerRadius(18.dp.toPx()),
      style = Stroke(width = 2.dp.toPx()),
    )

    val rows = 3
    for (i in 0 until rows) {
      val rowY = top + cardH * (0.24f + i * 0.26f)
      val dotX = left + cardW * 0.16f
      val done = i < 2 || breath > 0.55f
      drawCircle(
        color = if (done) accentColor else secondaryColor.copy(alpha = 0.5f),
        radius = 7.dp.toPx(),
        center = Offset(dotX, rowY),
      )
      val barStart = dotX + 18.dp.toPx()
      val barMaxW = cardW * 0.58f
      val barW = if (i == 2) barMaxW * (0.45f + 0.55f * breath) else barMaxW * (0.95f - i * 0.15f)
      drawLine(
        color = (if (done) accentColor else secondaryColor).copy(alpha = 0.7f),
        start = Offset(barStart, rowY),
        end = Offset(barStart + barW, rowY),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}

/** Stylized player viewport with animated audio/video rhythm bars and glowing play crest. */
@Composable
fun MediaPlaybackGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.secondary,
  playIconColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
  val phase = rememberLoopPhase(durationMillis = 2200, label = "media")
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    val barCount = 9
    val spacing = w * 0.085f
    val startX = cx - (barCount - 1) * spacing / 2f
    for (i in 0 until barCount) {
      val wave = 0.35f + 0.65f * ((sin(phase * 2f * PI.toFloat() + i * 0.75f) + 1f) * 0.5f)
      val barH = h * 0.48f * wave
      drawLine(
        color = (if (i % 2 == 0) accentColor else secondaryColor).copy(alpha = 0.32f),
        start = Offset(startX + i * spacing, cy - barH / 2f),
        end = Offset(startX + i * spacing, cy + barH / 2f),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    val r = min(w, h) * 0.22f
    drawCircle(color = accentColor.copy(alpha = 0.22f), radius = r * 1.28f, center = Offset(cx, cy))
    drawCircle(color = accentColor, radius = r, center = Offset(cx, cy))

    val tri =
      Path().apply {
        moveTo(cx - r * 0.28f, cy - r * 0.38f)
        lineTo(cx + r * 0.44f, cy)
        lineTo(cx - r * 0.28f, cy + r * 0.38f)
        close()
      }
    drawPath(path = tri, color = playIconColor.copy(alpha = 0.94f))
  }
}

/** Radiant focus rings converging onto a crisp 4-point expressive spark. */
@Composable
fun SparkFocusGraphic(
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val breath = rememberBreathPhase(durationMillis = 2600, label = "spark")
  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(size.width, size.height) * 0.42f

    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              accentColor.copy(alpha = 0.30f),
              secondaryColor.copy(alpha = 0.12f),
              Color.Transparent,
            ),
          center = Offset(cx, cy),
          radius = maxR * (0.95f + 0.12f * breath),
        ),
      radius = maxR * (0.95f + 0.12f * breath),
      center = Offset(cx, cy),
    )

    drawCircle(
      color = accentColor.copy(alpha = 0.32f),
      radius = maxR * 0.72f,
      center = Offset(cx, cy),
      style = Stroke(width = 2.dp.toPx()),
    )

    val outer = maxR * (0.42f + 0.08f * breath)
    val inner = outer * 0.32f
    val star =
      Path().apply {
        moveTo(cx, cy - outer)
        quadraticTo(cx + inner * 0.5f, cy - inner * 0.5f, cx + outer, cy)
        quadraticTo(cx + inner * 0.5f, cy + inner * 0.5f, cx, cy + outer)
        quadraticTo(cx - inner * 0.5f, cy + inner * 0.5f, cx - outer, cy)
        quadraticTo(cx - inner * 0.5f, cy - inner * 0.5f, cx, cy - outer)
        close()
      }
    drawPath(path = star, color = accentColor)
  }
}

@Preview(name = "Status graphics dark", showBackground = true)
@Composable
private fun OnboardingStatusGraphicsDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ChecklistSparkGraphic(Modifier.size(96.dp))
      MediaPlaybackGraphic(Modifier.size(96.dp))
      SparkFocusGraphic(Modifier.size(96.dp))
    }
  }
}
