package io.github.raghavsatyadev.appkit.desktop.tray

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import kotlin.math.roundToInt

private val FlyoutWidth = 220.dp
private val FlyoutShadowMargin = 8.dp
private val FlyoutOuterShape = RoundedCornerShape(8.dp)
private val FlyoutItemShape = RoundedCornerShape(4.dp)
private const val FLYOUT_WIDTH_DP = 236
private const val ITEM_HEIGHT_DP = 36
private const val DIVIDER_HEIGHT_DP = 5
private const val CHROME_HEIGHT_DP = 24

/**
 * Windows 11 Fluent-styled Compose [DialogWindow] context menu for a notification-area icon,
 * opened at the physical cursor position in [request] (see [TrayIcon.menuRequests]). Replaces the
 * stark square Win32 `TrackPopupMenu` popup. Each item dismisses the flyout before its action runs.
 *
 * [theme] wraps the content; pass the app's theme (for example `ExpressiveAppTheme`) so the
 * flyout matches the main window.
 */
@Composable
fun TrayFlyoutWindow(
  request: TrayMenuRequest,
  items: List<TrayMenuItem>,
  onDismiss: () -> Unit,
  title: String = "Menu",
  theme: @Composable (@Composable () -> Unit) -> Unit = { content -> MaterialTheme { content() } },
) {
  val winHeightDp = flyoutHeightDp(items)
  val logicalOrigin =
    remember(request, winHeightDp) {
      resolveFlyoutLogicalOrigin(request.cursorXPx, request.cursorYPx, FLYOUT_WIDTH_DP, winHeightDp)
    }
  val dialogState =
    rememberDialogState(
      position = WindowPosition(logicalOrigin.x.dp, logicalOrigin.y.dp),
      size = DpSize(FLYOUT_WIDTH_DP.dp, winHeightDp.dp),
    )

  DialogWindow(
    onCloseRequest = onDismiss,
    state = dialogState,
    visible = true,
    title = title,
    undecorated = true,
    transparent = true,
    resizable = false,
    focusable = true,
    alwaysOnTop = true,
    onPreviewKeyEvent = { event ->
      if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
        onDismiss()
        true
      } else {
        false
      }
    },
  ) {
    DisposableEffect(window) {
      val listener =
        object : WindowFocusListener {
          override fun windowGainedFocus(e: WindowEvent?) = Unit

          override fun windowLostFocus(e: WindowEvent?) = onDismiss()
        }
      window.addWindowFocusListener(listener)
      onDispose { window.removeWindowFocusListener(listener) }
    }
    LaunchedEffect(request, winHeightDp, logicalOrigin) {
      dialogState.size = DpSize(FLYOUT_WIDTH_DP.dp, winHeightDp.dp)
      window.setLocation(logicalOrigin.x, logicalOrigin.y)
      window.toFront()
      window.requestFocus()
    }

    theme {
      Box(Modifier.padding(FlyoutShadowMargin)) {
        TrayFlyoutContent(items = items, onItemClick = { item ->
          onDismiss()
          item.action()
        })
      }
    }
  }
}

private fun flyoutHeightDp(items: List<TrayMenuItem>): Int =
  CHROME_HEIGHT_DP +
    items.size * ITEM_HEIGHT_DP +
    items.drop(1).count { it.dividerBefore } * DIVIDER_HEIGHT_DP

/** Stateless Windows 11 Fluent / M3E tray menu surface. */
@Composable
fun TrayFlyoutContent(
  items: List<TrayMenuItem>,
  onItemClick: (TrayMenuItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.width(FlyoutWidth),
    shape = FlyoutOuterShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    shadowElevation = 6.dp,
    tonalElevation = 0.dp,
  ) {
    Column(Modifier.padding(4.dp)) {
      items.forEachIndexed { index, item ->
        if (index > 0 && item.dividerBefore) {
          Box(
            Modifier.fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 2.dp)
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          )
        }
        FlyoutItem(label = item.label, icon = item.icon, onClick = { onItemClick(item) })
      }
    }
  }
}

/** Stock 24dp stroke icons for the usual "Open" and "Quit" tray items. */
object TrayFlyoutIcons {
  val OpenWindow: ImageVector
    get() = OpenWindowVector

  val Quit: ImageVector
    get() = PowerQuitVector
}

@Composable
private fun FlyoutItem(label: String, icon: ImageVector?, onClick: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val hovered by interactionSource.collectIsHoveredAsState()
  val focused by interactionSource.collectIsFocusedAsState()
  val highlighted = hovered || focused
  val bg by
    animateColorAsState(
      targetValue = if (highlighted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "trayItemHover",
    )
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(36.dp)
        .clip(FlyoutItemShape)
        .background(bg, FlyoutItemShape)
        .then(
          if (focused) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, FlyoutItemShape)
          else Modifier
        )
        .hoverable(interactionSource)
        .focusable(interactionSource = interactionSource)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          role = Role.Button,
          onClick = onClick,
        )
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      Spacer(Modifier.size(16.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Converts a physical cursor position (`xPx`, `yPx`, as Win32 reports it) to a logical AWT window
 * origin for a `winWidthDp` x `winHeightDp` flyout: picks the monitor under the cursor, divides by
 * its own scale (mixed-DPI setups), centres the flyout above the cursor and clamps it inside that
 * monitor's work area.
 */
fun resolveFlyoutLogicalOrigin(
  xPx: Int,
  yPx: Int,
  winWidthDp: Int,
  winHeightDp: Int,
): Point {
  val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
  // MouseInfo returns the pointer in AWT's logical virtual coordinate space, avoiding double-scaling
  // on mixed-DPI multi-monitor Windows setups where gc.bounds is already logically scaled.
  val pointer = runCatching { MouseInfo.getPointerInfo()?.location }.getOrNull()
  val gc =
    if (pointer != null) {
      ge.screenDevices.map { it.defaultConfiguration }.firstOrNull { it.bounds.contains(pointer) }
    } else {
      null
    }
      ?: ge.screenDevices
        .map { it.defaultConfiguration }
        .firstOrNull { cfg ->
          val sx = cfg.defaultTransform.scaleX.takeIf { it > 0.0 } ?: 1.0
          val sy = cfg.defaultTransform.scaleY.takeIf { it > 0.0 } ?: 1.0
          val b = cfg.bounds
          xPx >= (b.x * sx).toInt() &&
            xPx < ((b.x + b.width) * sx).toInt() &&
            yPx >= (b.y * sy).toInt() &&
            yPx < ((b.y + b.height) * sy).toInt()
        }
      ?: ge.defaultScreenDevice.defaultConfiguration

  val scaleX = gc.defaultTransform.scaleX.takeIf { it > 0.0 } ?: 1.0
  val scaleY = gc.defaultTransform.scaleY.takeIf { it > 0.0 } ?: 1.0
  val logicalX = pointer?.x ?: (xPx / scaleX).roundToInt()
  val logicalY = pointer?.y ?: (yPx / scaleY).roundToInt()

  val maxBounds =
    if (gc == ge.defaultScreenDevice.defaultConfiguration) {
      ge.maximumWindowBounds
    } else {
      val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
      val b = gc.bounds
      Rectangle(
        b.x + insets.left,
        b.y + insets.top,
        b.width - insets.left - insets.right,
        b.height - insets.top - insets.bottom,
      )
    }

  val minX = maxBounds.x + 4
  val maxX = (maxBounds.x + maxBounds.width - winWidthDp - 4).coerceAtLeast(minX)
  val minY = maxBounds.y + 4
  val maxY = (maxBounds.y + maxBounds.height - winHeightDp - 4).coerceAtLeast(minY)

  val targetX = (logicalX - winWidthDp / 2).coerceIn(minX, maxX)
  val targetY = (logicalY - winHeightDp - 4).coerceIn(minY, maxY)
  return Point(targetX, targetY)
}

private val OpenWindowVector: ImageVector by lazy {
  ImageVector.Builder(
    name = "OpenWindow",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  )
    .apply {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(14f, 4f)
        lineTo(20f, 4f)
        lineTo(20f, 10f)
        moveTo(20f, 4f)
        lineTo(11f, 13f)
        moveTo(10f, 6f)
        lineTo(6f, 6f)
        quadTo(4f, 6f, 4f, 8f)
        lineTo(4f, 18f)
        quadTo(4f, 20f, 6f, 20f)
        lineTo(16f, 20f)
        quadTo(18f, 20f, 18f, 18f)
        lineTo(18f, 14f)
      }
    }
    .build()
}

private val PowerQuitVector: ImageVector by lazy {
  ImageVector.Builder(
    name = "PowerQuit",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  )
    .apply {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 3f)
        lineTo(12f, 11f)
        moveTo(17.66f, 6.34f)
        arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 6.34f, y1 = 6.34f)
      }
    }
    .build()
}
