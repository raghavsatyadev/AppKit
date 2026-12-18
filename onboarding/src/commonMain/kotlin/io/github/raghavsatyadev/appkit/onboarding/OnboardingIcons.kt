package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Self-contained 24dp rounded-stroke icons used by `:onboarding` so the module requires no external
 * icon packs or drawable resources.
 */
object OnboardingIcons {
  val Check: ImageVector by lazy {
    stroked("OnboardingCheck") {
      moveTo(5f, 12.5f)
      lineTo(9.5f, 17f)
      lineTo(19f, 7.5f)
    }
  }

  val ArrowBack: ImageVector by lazy {
    stroked("OnboardingArrowBack") {
      moveTo(19f, 12f)
      horizontalLineTo(5f)
      moveTo(11f, 6f)
      lineTo(5f, 12f)
      lineTo(11f, 18f)
    }
  }

  val ArrowForward: ImageVector by lazy {
    stroked("OnboardingArrowForward") {
      moveTo(5f, 12f)
      horizontalLineTo(19f)
      moveTo(13f, 6f)
      lineTo(19f, 12f)
      lineTo(13f, 18f)
    }
  }

  val Sparkle: ImageVector by lazy {
    stroked("OnboardingSparkle") {
      moveTo(12f, 3f)
      lineTo(14.2f, 9.8f)
      lineTo(21f, 12f)
      lineTo(14.2f, 14.2f)
      lineTo(12f, 21f)
      lineTo(9.8f, 14.2f)
      lineTo(3f, 12f)
      lineTo(9.8f, 9.8f)
      close()
    }
  }

  val Play: ImageVector by lazy {
    stroked("OnboardingPlay") {
      moveTo(8f, 6f)
      lineTo(18f, 12f)
      lineTo(8f, 18f)
      close()
    }
  }

  val Warning: ImageVector by lazy {
    stroked("OnboardingWarning") {
      moveTo(12f, 4f)
      lineTo(21f, 19.5f)
      horizontalLineTo(3f)
      close()
      moveTo(12f, 10f)
      verticalLineTo(13.8f)
      moveTo(12f, 16.6f)
      verticalLineTo(16.7f)
    }
  }

  val Shield: ImageVector by lazy {
    stroked("OnboardingShield") {
      moveTo(12f, 3f)
      lineTo(19f, 6f)
      verticalLineTo(11.5f)
      curveTo(19f, 16.2f, 16f, 19.8f, 12f, 21f)
      curveTo(8f, 19.8f, 5f, 16.2f, 5f, 11.5f)
      verticalLineTo(6f)
      close()
    }
  }

  private fun stroked(name: String, block: PathBuilder.() -> Unit): ImageVector =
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
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
      )
      .build()
}
