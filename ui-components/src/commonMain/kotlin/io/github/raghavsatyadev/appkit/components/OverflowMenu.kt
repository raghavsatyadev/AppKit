package io.github.raghavsatyadev.appkit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * One row of an [OverflowMenu]. A non-null [selected] makes it a radio choice and replaces [icon];
 * [startsGroup] draws a divider above it.
 */
@Immutable
class OverflowMenuItem(
  val label: String,
  val icon: Painter? = null,
  val enabled: Boolean = true,
  val selected: Boolean? = null,
  val startsGroup: Boolean = false,
  val onClick: () -> Unit,
)

/**
 * The three-dot button that ends a top bar, with its menu. A phone bar keeps the theme toggle and at
 * most one more action; everything else goes in here so the title is never cut. [badge] marks the
 * button when something inside needs attention, such as an active filter.
 */
@Composable
fun OverflowMenu(
  items: List<OverflowMenuItem>,
  modifier: Modifier = Modifier,
  label: String = "More options",
  badge: Boolean = false,
  colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
  var open by remember { mutableStateOf(false) }
  Box(modifier) {
    IconTooltip(label, position = TooltipAnchorPosition.Below) {
      IconButton(onClick = { open = true }, colors = colors) {
        BadgedBox(badge = { if (badge) Badge() }) { Icon(AppKitIcons.MoreVert, label) }
      }
    }
    DropdownMenu(
      expanded = open,
      onDismissRequest = { open = false },
      shape = MaterialTheme.shapes.large,
    ) {
      items.forEachIndexed { index, item ->
        if (item.startsGroup && index > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
        DropdownMenuItem(
          text = { Text(item.label) },
          modifier =
            if (item.selected != null) {
              Modifier.semantics {
                role = Role.RadioButton
                selected = item.selected
              }
            } else Modifier,
          leadingIcon =
            when {
              item.selected != null -> {
                { RadioButton(selected = item.selected, onClick = null) }
              }
              item.icon != null -> {
                { Icon(item.icon, contentDescription = null) }
              }
              else -> null
            },
          enabled = item.enabled,
          onClick = {
            open = false
            item.onClick()
          },
        )
      }
    }
  }
}

@Composable
private fun OverflowMenuSample() {
  Surface {
    Row(Modifier.padding(16.dp)) {
      OverflowMenu(
        items = listOf(OverflowMenuItem("About", rememberVectorPainter(AppKitIcons.Info)) {}),
        badge = true,
      )
    }
  }
}

@Preview
@Composable
private fun OverflowMenuLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) { OverflowMenuSample() }
}

@Preview
@Composable
private fun OverflowMenuDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) { OverflowMenuSample() }
}
