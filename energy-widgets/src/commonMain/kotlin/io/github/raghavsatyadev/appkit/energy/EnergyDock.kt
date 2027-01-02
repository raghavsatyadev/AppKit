package io.github.raghavsatyadev.appkit.energy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class EnergyDockItem(
  val label: String,
  val hue: EnergyHue = EnergyHue.Emerald,
  val icon: @Composable (selected: Boolean) -> Unit,
)

/**
 * Floating smoked-glass Spectral Dock (replaces Material NavigationBar / HorizontalFloatingToolbar).
 * Features a stretch-and-settle gliding energy pill under the active tab, a luminous gradient
 * hairline, and an optional circular glowing primary action orb beside the dock.
 */
@Composable
fun EnergyFloatingDock(
  items: List<EnergyDockItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  showLabels: Boolean = false,
  trailingOrb: (@Composable () -> Unit)? = null,
) {
  if (items.isEmpty()) return
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

  var from by remember { mutableIntStateOf(safeIndex) }
  var movingRight by remember { mutableStateOf(true) }
  if (from != safeIndex) {
    movingRight = safeIndex > from
    from = safeIndex
  }
  val slot = safeIndex.toFloat()
  val lead = EnergyMotionSpecs.spatial<Float>(fast = true)
  val trail = EnergyMotionSpecs.spatial<Float>()
  val leftEdge = animateFloatAsState(slot, if (movingRight) trail else lead, label = "dockLeft")
  val rightEdge = animateFloatAsState(slot + 1f, if (movingRight) lead else trail, label = "dockRight")

  val activeHue = items[safeIndex].hue
  val core by animateColorAsState(activeHue.core, EnergyMotionSpecs.effects(), label = "dockCore")
  val mid by animateColorAsState(activeHue.mid, EnergyMotionSpecs.effects(), label = "dockMid")
  val high by animateColorAsState(activeHue.high, EnergyMotionSpecs.effects(), label = "dockHigh")

  val dockBg = if (dark) Color(0xF20B0E16) else Color(0xFAFFFFFF)
  val hairline = scheme.outlineVariant.copy(alpha = 0.55f)
  val outerShape = if (showLabels) RoundedCornerShape(28.dp) else CircleShape
  val itemShape = if (showLabels) RoundedCornerShape(22.dp) else CircleShape
  val idealSlotWidth =
    if (showLabels) {
      when {
        items.size <= 3 -> 86.dp
        items.size == 4 -> 76.dp
        else -> 64.dp
      }
    } else {
      58.dp
    }

  BoxWithConstraints(
    modifier = modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    val slotWidth =
      if (constraints.hasBoundedWidth) {
        val reserved = 14.dp + if (trailingOrb != null) 66.dp else 0.dp
        val maxPerItem = ((maxWidth - reserved) / items.size).coerceAtLeast(44.dp)
        minOf(idealSlotWidth, maxPerItem)
      } else {
        idealSlotWidth
      }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier =
          Modifier.clip(outerShape)
            .background(dockBg)
            .border(
              width = 1.dp,
              brush = Brush.horizontalGradient(listOf(hairline, high.copy(alpha = 0.6f), hairline)),
              shape = outerShape,
            )
            .padding(6.dp)
            .selectableGroup()
            .drawBehind {
              val count = items.size.toFloat()
              val step = size.width / count
              val rtl = layoutDirection == LayoutDirection.Rtl
              val rawL = (leftEdge.value * step).coerceIn(0f, size.width - 1f)
              val rawR = (rightEdge.value * step).coerceIn(rawL + 1f, size.width)
              val pillLeft = if (rtl) size.width - rawR else rawL
              val pillW = (rawR - rawL).coerceAtLeast(1f)
              val pillRadius = if (showLabels) 22.dp.toPx().coerceAtMost(size.height / 2f) else size.height / 2f
              drawRoundRect(
                brush =
                  Brush.linearGradient(
                    colors = listOf(core, mid, high),
                    start = Offset(pillLeft, 0f),
                    end = Offset(pillLeft + pillW, size.height),
                  ),
                topLeft = Offset(pillLeft, 0f),
                size = Size(pillW, size.height),
                cornerRadius = CornerRadius(pillRadius),
              )
            },
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEachIndexed { index, item ->
          val selected = index == safeIndex
          val interaction = remember { MutableInteractionSource() }
          val pressed by interaction.collectIsPressedAsState()
          val scale by animateFloatAsState(if (pressed) 0.93f else 1f, EnergyMotionSpecs.spatial(fast = true), label = "dockScale-$index")
          val fg by animateColorAsState(if (selected) OnEnergy else scheme.onSurfaceVariant, EnergyMotionSpecs.effects(fast = true), label = "dockFg-$index")
          CompositionLocalProvider(LocalContentColor provides fg) {
            Box(
              modifier =
                Modifier.width(slotWidth)
                  .defaultMinSize(minHeight = if (showLabels) 54.dp else 48.dp)
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                  }
                  .clip(itemShape)
                  .selectable(
                    selected = selected,
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelect(index) },
                  )
                  .semantics {
                    if (!showLabels) contentDescription = item.label
                  }
                  .padding(horizontal = 6.dp, vertical = if (showLabels) 7.dp else 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (showLabels) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  item.icon(selected)
                  Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              } else {
                item.icon(selected)
              }
            }
          }
        }
      }

      trailingOrb?.invoke()
    }
  }
}

/**
 * Smoked-glass vertical navigation rail for tablet & desktop widths (replaces WideNavigationRail).
 */
@Composable
fun EnergyNavRail(
  items: List<EnergyDockItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  expanded: Boolean,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
  val railBg = if (dark) Color(0xFF07090F) else Color(0xFFFAFAFC)
  val dividerColor = scheme.outlineVariant.copy(alpha = 0.35f)

  Column(
    modifier =
      modifier
        .fillMaxHeight()
        .background(railBg)
        .drawBehind {
          val stroke = 1.dp.toPx()
          val x = if (layoutDirection == LayoutDirection.Rtl) stroke / 2f else size.width - stroke / 2f
          drawLine(dividerColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
        }
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
        .width(if (expanded) 220.dp else 80.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 14.dp)
        .selectableGroup(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items.forEachIndexed { index, item ->
      val selected = index == safeIndex
      val fill = remember(item.hue) { item.hue.fill() }
      val fg by animateColorAsState(if (selected) OnEnergy else scheme.onSurfaceVariant, EnergyMotionSpecs.effects(fast = true), label = "railFg-$index")
      val level by animateFloatAsState(if (selected) 1f else 0f, EnergyMotionSpecs.effects(fast = true), label = "railLvl-$index")
      CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
          modifier =
            Modifier.clip(CircleShape)
              .drawBehind {
                if (level > 0.005f) energyFill(fill, 0f, level)
              }
              .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
              .semantics {
                if (!expanded) contentDescription = item.label
              }
              .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
              .padding(horizontal = if (expanded) 16.dp else 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        ) {
          item.icon(selected)
          if (expanded) {
            Text(
              text = item.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
