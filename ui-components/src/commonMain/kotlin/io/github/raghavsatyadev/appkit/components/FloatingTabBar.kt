@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.theme.ui.ThemeIcons
import io.github.raghavsatyadev.appkit.theme.ui.UiContrast
import io.github.raghavsatyadev.appkit.theme.ui.mutedOn

/** One tab of a [FloatingTabBar]: its spoken and shown [label] and its outline/filled icons. */
data class FloatingTab(
  val label: String,
  val icon: ImageVector,
  val selectedIcon: ImageVector = icon,
)

/**
 * M3 Expressive floating tab bar for phone widths (< 600.dp), paired with a navigation rail on
 * wider windows. A vibrant [HorizontalFloatingToolbar] pill: the active tab grows into a labelled
 * pill, the rest stay icon-only, all springing with the expressive motion.
 *
 * The bar floats over the page with no backdrop; pad lists by [TabBarInset] (or read
 * [LocalTabBarInset]) so the last item clears it. Pass a [scrollBehavior] to hide it on scroll; the
 * insets sit on the toolbar, not the outer box, so the hidden bar does not peek above the
 * navigation bar.
 */
@Composable
fun FloatingTabBar(
  tabs: List<FloatingTab>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
  Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    HorizontalFloatingToolbar(
      expanded = true,
      colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
      scrollBehavior = scrollBehavior,
      expandedShadowElevation = 6.dp,
      modifier =
        Modifier.navigationBarsPadding().padding(bottom = TabBarBottomGap).selectableGroup(),
    ) {
      tabs.forEachIndexed { index, tab ->
        FloatingTabItem(tab, index == selectedIndex, onClick = { onSelect(index) })
      }
    }
  }
}

private val TabBarBottomGap = 12.dp

/** Space the floating bar covers above the navigation bar: its height, gap and breathing room. */
val TabBarInset: Dp = FloatingToolbarDefaults.ContainerSize + TabBarBottomGap + 8.dp

/** Extra bottom list padding for screens under the floating bar; 0 where no bar is shown. */
@Suppress("CompositionLocalAllowlist")
val LocalTabBarInset = staticCompositionLocalOf { 0.dp }

@Composable
private fun FloatingTabItem(tab: FloatingTab, selected: Boolean, onClick: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  val motionOn = animationsEnabled()
  val fastEffects = if (motionOn) AppMotion.effects<Color>(fast = true) else snap()
  val container by
    animateColorAsState(
      if (selected) colors.primary else Color.Transparent,
      fastEffects,
      label = "tab-bg",
    )
  val content by
    animateColorAsState(
      if (selected) colors.onPrimary
      else colors.onPrimaryContainer.mutedOn(colors.primaryContainer, 0.78f, UiContrast),
      fastEffects,
      label = "tab-fg",
    )
  val iconScale by
    animateFloatAsState(
      if (selected) 1.08f else 1f,
      if (motionOn) AppMotion.spatial(fast = true) else snap(),
      label = "tab-icon-scale",
    )
  CompositionLocalProvider(LocalContentColor provides content) {
    Row(
      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(CircleShape)
        .background(container)
        .selectable(
          selected = selected,
          onClick = onClick,
          role = Role.Tab,
          indication = ripple(),
          interactionSource = null,
        )
        .then(if (!selected) Modifier.semantics { contentDescription = tab.label } else Modifier)
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        if (selected) tab.selectedIcon else tab.icon,
        contentDescription = null,
        modifier =
          Modifier.graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
          },
      )
      AnimatedVisibility(
        visible = selected,
        enter =
          if (motionOn) expandHorizontally(AppMotion.spatial<IntSize>()) + fadeIn(AppMotion.effects<Float>())
          else fadeIn(snap()),
        exit =
          if (motionOn) shrinkHorizontally(AppMotion.spatial<IntSize>()) + fadeOut(AppMotion.effects<Float>(fast = true))
          else fadeOut(snap()),
      ) {
        Text(
          tab.label,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 8.dp, end = 4.dp),
        )
      }
    }
  }
}

private val PreviewTabs =
  listOf(
    FloatingTab("Home", AppKitIcons.Info),
    FloatingTab("Day", ThemeIcons.Sun),
    FloatingTab("Night", ThemeIcons.Moon),
  )

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun FloatingTabBarLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    FloatingTabBar(PreviewTabs, selectedIndex = 0, onSelect = {})
  }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun FloatingTabBarDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    FloatingTabBar(PreviewTabs, selectedIndex = 2, onSelect = {})
  }
}
