package io.github.raghavsatyadev.appkit.energy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Compact smoked-glass luminous pill / tag (replaces raw M3 `Surface(color = secondaryContainer)`
 * or `errorContainer` badges).
 */
@Composable
fun EnergyBadge(
  modifier: Modifier = Modifier,
  hue: EnergyHue? = null,
  filled: Boolean = false,
  shape: CornerBasedShape = CircleShape,
  content: @Composable RowScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val activeHue = hue ?: LocalAppEnergyHue.current
  val bg =
    when {
      filled -> Color.Transparent
      hue != null -> activeHue.core.copy(alpha = if (dark) 0.20f else 0.12f)
      else -> scheme.surfaceContainerHigh
    }
  val ink =
    when {
      filled -> OnEnergy
      hue != null -> if (dark) activeHue.darkInk else activeHue.ink
      else -> scheme.onSurfaceVariant
    }
  val border =
    when {
      filled -> Color.Transparent
      hue != null -> (if (dark) activeHue.darkInk else activeHue.ink).copy(alpha = if (dark) 0.42f else 0.35f)
      else -> scheme.outlineVariant.copy(alpha = 0.55f)
    }

  CompositionLocalProvider(
    LocalContentColor provides ink,
    LocalTextStyle provides MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
  ) {
    Row(
      modifier =
        modifier
          .clip(shape)
          .drawBehind {
            if (filled) energyFill(activeHue.fill()) else drawRect(bg)
          }
          .border(1.dp, border, shape)
          .padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      content = content,
    )
  }
}

/**
 * Bold editorial section header with a subtle glowing hue dot, clean title, and optional trailing
 * action. Replaces muted grey single-line headers across AI-Era screens.
 */
@Composable
fun EnergySectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  trailing: (@Composable () -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  Row(
    modifier = modifier.fillMaxWidth().semantics { heading() },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier.size(7.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(hue.fill()))
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
      color = if (dark) hue.darkInk else hue.ink,
      modifier = Modifier.weight(1f),
    )
    trailing?.invoke()
  }
}

/**
 * Smoked-glass AI-Era snackbar host with luminous hue bottom-rim glow and crisp hairline (replaces
 * stock Material `SnackbarHost`).
 */
@Composable
fun EnergySnackbarHost(
  hostState: SnackbarHostState,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val shape = RoundedCornerShape(20.dp)
  SnackbarHost(hostState = hostState, modifier = modifier) { data ->
    val hasAction = data.visuals.actionLabel != null
    Box(
      modifier =
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
          .widthIn(max = 460.dp)
          .then(if (hasAction) Modifier.fillMaxWidth() else Modifier)
          .shadow(
            elevation = if (dark) 16.dp else 10.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (dark) 0.65f else 0.18f),
            spotColor = Color.Black.copy(alpha = if (dark) 0.75f else 0.22f),
          )
    ) {
      GlassPanel(
        shape = shape,
        color = if (dark) scheme.surfaceContainerHighest else scheme.surfaceContainerHigh,
        hue = hue,
        glow = { 0.34f },
        modifier = if (hasAction) Modifier.fillMaxWidth() else Modifier,
      ) {
        Row(
          modifier =
            Modifier.then(if (hasAction) Modifier.fillMaxWidth() else Modifier)
              .padding(
                start = 18.dp,
                end = if (hasAction) 10.dp else 20.dp,
                top = if (hasAction) 10.dp else 14.dp,
                bottom = if (hasAction) 10.dp else 14.dp,
              ),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(8.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(hue.fill()))
          )
          Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
            modifier = if (hasAction) Modifier.weight(1f) else Modifier,
          )
          data.visuals.actionLabel?.let { actionLabel ->
            EnergyGhostButton(onClick = { data.performAction() }, hue = hue) {
              Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

/**
 * Screen-matched luminous loading container with orbiting internal aurora and seamless glowing rim
 * (`TileMode.Repeated` gradient sweep). Runs only while visible and stops under reduced motion.
 */
@Composable
fun EnergyLoadingContainer(
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  secondaryHue: EnergyHue = EnergyHue.Gold,
  cornerRadius: Dp = 24.dp,
  content: @Composable BoxScope.() -> Unit = {},
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val time = rememberContinuousEnergyTime(active = true, periodSeconds = 6f, maxFps = 60, initial = 0f)
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier =
      modifier
        .clip(shape)
        .drawBehind {
          val t = time.floatValue
          val r = CornerRadius(cornerRadius.toPx())
          drawRoundRect(scheme.surfaceContainerLow, cornerRadius = r)
          val cx = size.width * (0.5f + 0.28f * cos(t * 1.05f))
          val cy = size.height * (0.5f + 0.24f * sin(t * 0.85f))
          drawRoundRect(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    hue.high.copy(alpha = if (dark) 0.22f else 0.16f),
                    secondaryHue.mid.copy(alpha = if (dark) 0.10f else 0.08f),
                    Color.Transparent,
                  ),
                center = Offset(cx, cy),
                radius = size.maxDimension * 0.75f,
              ),
            cornerRadius = r,
          )
          val shift = size.width * (t / 6f)
          drawRoundRect(
            brush =
              Brush.linearGradient(
                colors = listOf(hue.core, hue.high, secondaryHue.high, hue.core),
                start = Offset(shift, 0f),
                end = Offset(shift + size.width, size.height),
                tileMode = TileMode.Repeated,
              ),
            cornerRadius = r,
            style = Stroke(width = 1.25.dp.toPx()),
            alpha = if (dark) 0.65f else 0.45f,
          )
        },
    content = content,
  )
}
