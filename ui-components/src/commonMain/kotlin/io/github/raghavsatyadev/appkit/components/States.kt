@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.motion.rememberDelayedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.window.DialogProperties

/**
 * A wait. Shows the expressive [LoadingIndicator] only after [AppMotion.LOADING_DELAY_MILLIS]
 * (400 ms), so a fast load does not flash it. Previews show it at once.
 */
@Composable
fun LoadingState(
  modifier: Modifier = Modifier,
  description: String = "Loading",
  delayMillis: Long = AppMotion.LOADING_DELAY_MILLIS,
) {
  val inspection = LocalInspectionMode.current
  val delayed = rememberDelayedVisibility(active = true, delayMillis = delayMillis)
  Box(
    modifier.fillMaxSize().semantics { stateDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    if (inspection || delayed) LoadingIndicator(Modifier.size(64.dp))
  }
}

/**
 * A decorative Material shape that turns once a minute behind a hero moment, such as an empty
 * list. Still when animations are off. It carries no meaning of its own.
 */
@Composable
fun DriftingShape(
  color: Color,
  modifier: Modifier = Modifier,
  shape: RoundedPolygon = MaterialShapes.Cookie9Sided,
  size: Dp = 200.dp,
  tiltDegrees: Float = 12f,
) {
  // The phase is read in the layer, not in composition, so the turn redraws without recomposing.
  val phase =
    if (animationsEnabled()) {
      rememberInfiniteTransition(label = "drift")
        .animateFloat(0f, 360f, AppMotion.driftSpec(), label = "drift phase")
    } else null
  val clip = shape.toShape()
  Box(
    modifier
      .size(size)
      .graphicsLayer { rotationZ = tiltDegrees + (phase?.value ?: 0f) }
      .clip(clip)
      .background(color)
  )
}

/**
 * Nothing to show: one drifting Material shape with [icon] on it, a title and a hint. Fades and
 * scales in, so it does not pop.
 */
@Composable
fun EmptyState(
  icon: ImageVector,
  title: String,
  hint: String,
  modifier: Modifier = Modifier,
  action: (@Composable () -> Unit)? = null,
) {
  val motion = MaterialTheme.motionScheme
  val animate = animationsEnabled() && !LocalInspectionMode.current
  val shown = remember { MutableTransitionState(!animate).apply { targetState = true } }
  AnimatedVisibility(
    visibleState = shown,
    enter = fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), 0.92f),
    modifier = modifier.fillMaxSize(),
  ) {
    CenteredScrollableColumn(contentPadding = 32.dp) {
      Box(contentAlignment = Alignment.Center) {
        DriftingShape(color = MaterialTheme.colorScheme.primaryContainer, size = 160.dp)
        Icon(
          icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(56.dp),
        )
      }
      Text(
        title,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 480.dp),
      )
      Text(
        hint,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 480.dp),
      )
      action?.invoke()
    }
  }
}

/** A failed load: what went wrong and a retry button. */
@Composable
fun ErrorState(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
  retryLabel: String = "Retry",
) {
  CenteredScrollableColumn(modifier = modifier, contentPadding = 32.dp) {
    Icon(
      AppKitIcons.ErrorOutline,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.error,
      modifier = Modifier.size(48.dp),
    )
    Text(
      message,
      style = MaterialTheme.typography.bodyLarge,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 480.dp),
    )
    Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(retryLabel) }
  }
}

@Composable
internal fun CenteredScrollableColumn(
  modifier: Modifier = Modifier,
  contentPadding: Dp = 32.dp,
  verticalSpacing: Dp = 16.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  BoxWithConstraints(modifier.fillMaxSize()) {
    val columnModifier =
      if (constraints.hasBoundedHeight) {
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
      } else {
        Modifier.fillMaxSize()
      }
    Column(
      columnModifier.padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(verticalSpacing, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
      content = content,
    )
  }
}

/**
 * Asks before a destructive action. The confirm button uses the error colour; the dialog never
 * acts on a single tap.
 */
@Composable
fun ConfirmDialog(
  icon: ImageVector?,
  title: String,
  text: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  cancelLabel: String = "Cancel",
) {
  AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    icon = icon?.let { { Icon(it, contentDescription = null) } },
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(cancelLabel) }
    },
  )
}

/**
 * Old data shown while new data loads or after a failed refresh: drawn at 0.6 alpha and 0.15
 * saturation. [reason] is read to screen readers.
 */
fun Modifier.stale(isStale: Boolean, reason: String): Modifier =
  if (!isStale) this
  else
    this.semantics { stateDescription = reason }
      .drawWithContent {
        val paint =
          Paint().apply {
            alpha = 0.6f
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })
          }
        drawIntoCanvas { canvas ->
          canvas.saveLayer(Rect(Offset.Zero, size), paint)
          drawContent()
          canvas.restore()
        }
      }

@Preview(name = "Loading", showBackground = true)
@Composable
private fun LoadingStatePreview() {
  PreviewHost(darkTheme = false) { LoadingState() }
}

@Preview(name = "Empty light", showBackground = true)
@Composable
private fun EmptyStateLightPreview() {
  PreviewHost(darkTheme = false) {
    EmptyState(AppKitIcons.Info, "Nothing here yet", "Items you add show up here.")
  }
}

@Preview(name = "Empty dark", showBackground = true)
@Composable
private fun EmptyStateDarkPreview() {
  PreviewHost(darkTheme = true) {
    EmptyState(AppKitIcons.Info, "Nothing here yet", "Items you add show up here.")
  }
}

@Preview(name = "Error", showBackground = true)
@Composable
private fun ErrorStatePreview() {
  PreviewHost(darkTheme = true) { ErrorState("Could not reach the server.", onRetry = {}) }
}

@Preview(name = "Confirm", showBackground = true)
@Composable
private fun ConfirmDialogPreview() {
  PreviewHost(darkTheme = false) {
    ConfirmDialog(
      icon = AppKitIcons.ErrorOutline,
      title = "Delete backup?",
      text = "This removes the backup from this computer.",
      confirmLabel = "Delete",
      onConfirm = {},
      onDismiss = {},
    )
  }
}
