package io.github.raghavsatyadev.appkit.energy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.rememberThemeRevealTrigger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure AI-era glass bottom sheet (replaces stock Material ModalBottomSheet).
 * Obsidian/frost surface, subtle hairline drag pill, zero M3 tonal elevation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergySheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  hue: EnergyHue? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    sheetState = sheetState,
    shape = shape,
    containerColor = scheme.surfaceContainerLow,
    contentColor = scheme.onSurface,
    tonalElevation = 0.dp,
    scrimColor = Color.Black.copy(alpha = if (isDarkEnergy) 0.68f else 0.36f),
    dragHandle = null,
    content = {
      Box(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
      ) {
        Box(
          Modifier.width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(
              if (hue != null) Brush.horizontalGradient(hue.fill())
              else
                Brush.horizontalGradient(
                  listOf(
                    scheme.outlineVariant.copy(alpha = 0.4f),
                    scheme.outlineVariant.copy(alpha = 0.85f),
                    scheme.outlineVariant.copy(alpha = 0.4f),
                  )
                )
            )
        )
      }
      content()
    },
  )
}

/**
 * Pure AI-era glass dialog (replaces stock Material AlertDialog).
 * Floating [GlassPanel] with optional subtle [hue] bottom rim glow and crisp action spacing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyDialog(
  onDismissRequest: () -> Unit,
  confirmButton: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  dismissButton: (@Composable () -> Unit)? = null,
  icon: (@Composable () -> Unit)? = null,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null,
  hue: EnergyHue? = null,
  properties: DialogProperties = DialogProperties(),
) {
  val scheme = MaterialTheme.colorScheme
  BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier, properties = properties) {
    GlassPanel(
      shape = RoundedCornerShape(28.dp),
      color = scheme.surfaceContainerLow,
      hue = hue,
      glow = { if (hue != null) 0.45f else 0f },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (icon != null) {
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { icon() }
        }
        if (title != null) {
          CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            Box(Modifier.fillMaxWidth()) {
              MaterialTheme.typography.headlineSmall.let { style ->
                androidx.compose.material3.ProvideTextStyle(style.copy(fontWeight = FontWeight.SemiBold)) {
                  title()
                }
              }
            }
          }
        }
        if (text != null) {
          Box(Modifier.weight(1f, fill = false)) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
              androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                text()
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          dismissButton?.invoke()
          confirmButton()
        }
      }
    }
  }
}

/**
 * Clean AI-era row inside a [GlassPanel] (replaces Material ListItem).
 * Transparent backing, tight typography, optional leading/trailing slots.
 */
@Composable
fun EnergyRow(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  titleColor: Color = Color.Unspecified,
  subtitleColor: Color = Color.Unspecified,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  role: Role = Role.Button,
) {
  val scheme = MaterialTheme.colorScheme
  val disabledAlpha = if (onClick != null && !enabled) 0.42f else 1f
  val resolvedTitle =
    (if (titleColor == Color.Unspecified) scheme.onSurface else titleColor).let {
      if (disabledAlpha < 1f) it.copy(alpha = it.alpha * disabledAlpha) else it
    }
  val resolvedSubtitle =
    (if (subtitleColor == Color.Unspecified) scheme.onSurfaceVariant else subtitleColor).let {
      if (disabledAlpha < 1f) it.copy(alpha = it.alpha * disabledAlpha) else it
    }
  val rowMod =
    modifier
      .fillMaxWidth()
      .let { m ->
        if (onClick != null) {
          m.minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(enabled = enabled, role = role, onClick = onClick)
        } else {
          m
        }
      }
      .padding(horizontal = 16.dp, vertical = 12.dp)
  Row(
    modifier = rowMod,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    leading?.invoke()
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = resolvedTitle,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = resolvedSubtitle,
        )
      }
    }
    trailing?.invoke()
  }
}

/**
 * AI-era glowing orb theme toggle (dark/light only, with circular ThemeRevealHost transition).
 * Replaces Material ExpressiveThemeToggleButton in AI-era apps.
 */
@Composable
fun EnergyThemeToggleButton(
  mode: AppThemeMode,
  onModeChange: (AppThemeMode) -> Unit,
  toLightLabel: String,
  toDarkLabel: String,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
) {
  val isDark = mode == AppThemeMode.DARK
  val revealTrigger = rememberThemeRevealTrigger()
  val label = if (isDark) toLightLabel else toDarkLabel
  val scheme = MaterialTheme.colorScheme
  val appHue = LocalAppEnergyHue.current
  val iconTint = if (isDark) EnergyHue.Gold.core else appHue.ink
  val ambientWash = (if (isDark) EnergyHue.Gold.core else appHue.mid).copy(alpha = if (isDark) 0.14f else 0.10f)

  Box(
    modifier =
      revealTrigger.modifier
        .then(modifier)
        .minimumInteractiveComponentSize()
        .size(size)
        .clip(CircleShape)
        .background(scheme.surfaceContainerLow)
        .background(
          Brush.radialGradient(
            listOf(ambientWash, Color.Transparent),
          )
        )
        .border(
          width = 1.dp,
          brush =
            Brush.verticalGradient(
              listOf(
                if (isDark) Color.White.copy(alpha = 0.22f) else scheme.outlineVariant.copy(alpha = 0.72f),
                if (isDark) scheme.outlineVariant.copy(alpha = 0.35f) else appHue.core.copy(alpha = 0.22f),
              )
            ),
          shape = CircleShape,
        )
        .clickable(role = Role.Button) {
          val next = if (isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
          revealTrigger.run(next) { onModeChange(next) }
        }
        .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(18.dp)) {
      val s = this.size
      val c = Offset(s.width / 2f, s.height / 2f)
      if (isDark) {
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(iconTint, radius = s.minDimension * 0.22f, center = c, style = stroke)
        for (i in 0 until 8) {
          val a = (i * PI / 4.0).toFloat()
          val r1 = s.minDimension * 0.36f
          val r2 = s.minDimension * 0.48f
          drawLine(
            iconTint,
            Offset(c.x + r1 * cos(a), c.y + r1 * sin(a)),
            Offset(c.x + r2 * cos(a), c.y + r2 * sin(a)),
            strokeWidth = 1.55.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      } else {
        val outerR = s.minDimension * 0.38f
        val cutR = s.minDimension * 0.32f
        val cutCenter = Offset(c.x + s.minDimension * 0.19f, c.y - s.minDimension * 0.13f)
        val outer = Path().apply { addOval(Rect(center = c, radius = outerR)) }
        val cut = Path().apply { addOval(Rect(center = cutCenter, radius = cutR)) }
        val crescent = Path.combine(PathOperation.Difference, outer, cut)
        drawPath(crescent, color = iconTint)
      }
    }
  }
}

/**
 * AI-era dark/light settings row with [EnergySwitch] and circular ThemeRevealHost transition.
 * Replaces Material ExpressiveThemeSwitchRow in AI-era apps.
 */
@Composable
fun EnergyThemeSwitchRow(
  mode: AppThemeMode,
  onModeChange: (AppThemeMode) -> Unit,
  title: String,
  lightLabel: String,
  darkLabel: String,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
) {
  val isDark = mode == AppThemeMode.DARK
  val revealTrigger = rememberThemeRevealTrigger()
  val toggle = {
    val next = if (isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
    revealTrigger.run(next) { onModeChange(next) }
  }
  EnergyRow(
    title = title,
    subtitle = if (isDark) darkLabel else lightLabel,
    trailing = {
      Box(revealTrigger.modifier) {
        EnergySwitch(checked = isDark, onCheckedChange = null, hue = hue)
      }
    },
    modifier = modifier.toggleable(value = isDark, role = Role.Switch, onValueChange = { toggle() }),
  )
}
