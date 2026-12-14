package io.github.raghavsatyadev.appkit.theme

import androidx.compose.runtime.Composable

/**
 * Keeps the system bar icons readable on the app's chosen theme rather than the device's. Call it
 * once near the root, inside the theme. Android draws edge to edge through the hosting
 * `ComponentActivity`; desktop and iOS draw their own chrome, so it does nothing there.
 */
@Composable expect fun SystemBarsFollow(darkTheme: Boolean)
