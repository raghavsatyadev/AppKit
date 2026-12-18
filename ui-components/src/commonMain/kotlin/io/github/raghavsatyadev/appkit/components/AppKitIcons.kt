package io.github.raghavsatyadev.appkit.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The few outline icons the shared components draw, as code so the library ships no drawable
 * resources. 24dp, rounded 2dp strokes, matching Material Symbols Rounded at weight 400.
 */
object AppKitIcons {
  /** Three dots in a column: more actions. */
  val MoreVert: ImageVector by lazy {
    stroked("MoreVert", width = 3.5f) {
      moveTo(12f, 5.5f)
      verticalLineTo(5.6f)
      moveTo(12f, 12f)
      verticalLineTo(12.1f)
      moveTo(12f, 18.5f)
      verticalLineTo(18.6f)
    }
  }

  /** An arrow leaving a box: opens a page outside the app. */
  val OpenInNew: ImageVector by lazy {
    stroked("OpenInNew") {
      moveTo(19f, 14f)
      verticalLineTo(19f)
      arcToRelative(1f, 1f, 0f, false, true, -1f, 1f)
      horizontalLineTo(5f)
      arcToRelative(1f, 1f, 0f, false, true, -1f, -1f)
      verticalLineTo(6f)
      arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
      horizontalLineTo(10f)
      moveTo(14f, 4f)
      horizontalLineTo(20f)
      verticalLineTo(10f)
      moveTo(20f, 4f)
      lineTo(11f, 13f)
    }
  }

  /** A circle with an exclamation mark: something failed. */
  val ErrorOutline: ImageVector by lazy {
    stroked("ErrorOutline") {
      moveTo(12f, 3f)
      arcToRelative(9f, 9f, 0f, true, true, 0f, 18f)
      arcToRelative(9f, 9f, 0f, true, true, 0f, -18f)
      moveTo(12f, 7.5f)
      verticalLineTo(12.5f)
      moveTo(12f, 16.5f)
      verticalLineTo(16.6f)
    }
  }

  /** A circle with an "i": about, details. */
  val Info: ImageVector by lazy {
    stroked("Info") {
      moveTo(12f, 3f)
      arcToRelative(9f, 9f, 0f, true, true, 0f, 18f)
      arcToRelative(9f, 9f, 0f, true, true, 0f, -18f)
      moveTo(12f, 11f)
      verticalLineTo(16.5f)
      moveTo(12f, 7.5f)
      verticalLineTo(7.6f)
    }
  }

  /** Two chevrons, up and down: a handle that drags along one axis. */
  val UnfoldMore: ImageVector by lazy {
    stroked("UnfoldMore") {
      moveTo(7f, 9.5f)
      lineTo(12f, 4.5f)
      lineTo(17f, 9.5f)
      moveTo(7f, 14.5f)
      lineTo(12f, 19.5f)
      lineTo(17f, 14.5f)
    }
  }

  /** A chevron pointing to the end: next. */
  val ChevronRight: ImageVector by lazy {
    stroked("ChevronRight") {
      moveTo(9.5f, 6f)
      lineTo(15.5f, 12f)
      lineTo(9.5f, 18f)
    }
  }

  private fun stroked(
    name: String,
    width: Float = 2f,
    block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
  ): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
      )
      .path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
      )
      .build()
}
