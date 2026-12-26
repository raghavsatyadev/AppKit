package io.github.raghavsatyadev.appkit.desktop.window

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import com.sun.jna.Platform
import io.github.raghavsatyadev.appkit.motion.LocalReduceMotion
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

/** The macOS title bar's height: the system buttons sit centred in it. */
private val MacTitleBarHeight = 28.dp

/** Room the system's close, minimise and zoom buttons take at the left. */
private val MacButtonsWidth = 78.dp

/**
 * The window's chrome around [content]: on Windows, the app's own themed [TitleBar] with dragging,
 * snapping, Windows 11 snap layouts and resizing left to Windows via [WindowsCaption]; on macOS,
 * the themed bar behind the system's close, minimise and zoom buttons; elsewhere, the system bar.
 * Place inside the app's Material theme and `ThemeRevealHost` so the title bar shares theme colours
 * and reveals smoothly with the rest of the window.
 *
 * @param icon the logo left of [title]; `null` shows the title alone.
 * @param dark the app's theme: the native window border (Windows) and title bar (macOS) follow it.
 * @param motion minimise and maximise through [WindowMotion] (system animations) when given.
 * @param titleBarActions extra buttons placed just left of the window buttons, e.g. a theme toggle.
 */
@Composable
fun FrameWindowScope.AppWindowFrame(
    title: String,
    icon: Painter? = null,
    dark: Boolean = false,
    motion: WindowMotion? = null,
    titleBarActions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    DisposableEffect(window, dark) {
        NativeWindowTheme.apply(window, dark)
        onDispose {}
    }
    var caption by remember(window) { mutableStateOf<WindowsCaption?>(null) }
    var osReduceMotion by remember(window) { mutableStateOf(isDesktopReduceMotionEnabled()) }
    DisposableEffect(window) {
        caption = WindowsCaption.install(window)
        // A window that starts hidden gets its native handle only when first shown.
        val listener = object : WindowAdapter() {
            override fun windowOpened(e: WindowEvent) {
                if (caption == null) caption = WindowsCaption.install(window)
                osReduceMotion = isDesktopReduceMotionEnabled()
            }

            override fun windowActivated(e: WindowEvent) {
                osReduceMotion = isDesktopReduceMotionEnabled()
            }
        }
        window.addWindowListener(listener)
        onDispose { window.removeWindowListener(listener) }
    }
    val reduceMotion = LocalReduceMotion.current || osReduceMotion
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        if (Platform.isMac()) {
            MacFrame(title, icon, titleBarActions, content)
            return@CompositionLocalProvider
        }
        val hook = caption
        if (hook == null) {
            if (!Platform.isWindows()) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        content = titleBarActions,
                    )
                    Box(Modifier.fillMaxWidth().weight(1f)) { content() }
                }
            } else {
                content()
            }
            return@CompositionLocalProvider
        }
        val density = LocalDensity.current
        // The actions sit just left of the window buttons, so they join the clickable (non-caption) span.
        var actionsWidthPx by remember(window) { mutableStateOf(0) }
        SideEffect {
            with(density) {
                val buttonW = CaptionButtonWidth.roundToPx()
                hook.captionHeightPx = TitleBarHeight.roundToPx()
                hook.buttonsWidthPx = buttonW * CAPTION_BUTTON_COUNT + actionsWidthPx
                hook.maxButtonFromRightPx = buttonW until (buttonW * 2)
            }
            hook.onToggleMaximize = { motion?.toggleMaximize() ?: hook.toggleMaximize() }
        }
        var maximized by remember(window) { mutableStateOf(window.placement == WindowPlacement.Maximized) }
        DisposableEffect(window) {
            val listener = object : WindowAdapter() {
                override fun windowStateChanged(e: WindowEvent) {
                    maximized = window.placement == WindowPlacement.Maximized
                }
            }
            window.addWindowStateListener(listener)
            onDispose { window.removeWindowStateListener(listener) }
        }
        val maxButton by hook.maxButton.collectAsState()
        Column(Modifier.fillMaxSize()) {
            TitleBar(
                title = title,
                icon = icon,
                maximized = maximized,
                onMinimize = { motion?.minimize() ?: hook.minimize() },
                onToggleMaximize = { motion?.toggleMaximize() ?: hook.toggleMaximize() },
                // The same event the system close button sends, so `onCloseRequest` decides what happens.
                onClose = { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) },
                maxHovered = maxButton.hovered,
                maxPressed = maxButton.pressed,
                actions = {
                    Row(
                        Modifier.fillMaxHeight().onSizeChanged { actionsWidthPx = it.width },
                        verticalAlignment = Alignment.CenterVertically,
                        content = titleBarActions,
                    )
                },
            )
            Box(Modifier.fillMaxWidth().weight(1f)) { content() }
        }
    }
}

/**
 * The content fills the whole window and the system title bar turns transparent, so the app's own
 * bar shows behind the system buttons. The bar drags the window.
 */
@Composable
private fun FrameWindowScope.MacFrame(
    title: String,
    icon: Painter?,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    DisposableEffect(window) {
        window.rootPane.apply {
            putClientProperty("apple.awt.fullWindowContent", true)
            putClientProperty("apple.awt.transparentTitleBar", true)
            putClientProperty("apple.awt.windowTitleVisible", false)
        }
        onDispose {}
    }
    val density = LocalDensity.current
    var actionsWidthPx by remember(window) { mutableStateOf(0) }
    val endReserve = maxOf(MacButtonsWidth, with(density) { actionsWidthPx.toDp() } + 16.dp)
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth()) {
        WindowDraggableArea {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    Modifier.fillMaxWidth()
                        .height(MacTitleBarHeight)
                        .padding(start = MacButtonsWidth, end = endReserve),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
            // Outside the draggable area so the actions get their own clicks.
            Row(
                Modifier.align(Alignment.CenterEnd)
                    .height(MacTitleBarHeight)
                    .padding(end = 8.dp)
                    .onSizeChanged { actionsWidthPx = it.width },
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}
