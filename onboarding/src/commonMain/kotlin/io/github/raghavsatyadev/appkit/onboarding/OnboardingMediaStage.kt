package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/**
 * Framed media stage for onboarding steps: renders animated Canvas/vector graphics, interactive
 * mini-previews, or looping video clips with graceful storyboard fallback.
 */
@Composable
fun OnboardingMediaStage(
  media: OnboardingMedia,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  val shape = RoundedCornerShape(if (compact) 20.dp else 28.dp)
  Surface(
    modifier = modifier.clip(shape),
    shape = shape,
    color = colors.surfaceContainerLow,
    tonalElevation = 2.dp,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  colors.primaryContainer.copy(alpha = 0.34f),
                  colors.surfaceContainerLow,
                  colors.tertiaryContainer.copy(alpha = 0.28f),
                )
            )
          ),
      contentAlignment = Alignment.Center,
    ) {
      when (media) {
        is OnboardingMedia.Graphic -> {
          media.content(Modifier.fillMaxSize().padding(if (compact) 12.dp else 20.dp))
        }
        is OnboardingMedia.Interactive -> {
          media.content(Modifier.fillMaxSize().padding(if (compact) 10.dp else 16.dp))
        }
        is OnboardingMedia.Video -> {
          Box(Modifier.fillMaxSize()) {
            OnboardingVideoCard(
              source = media.source,
              modifier = Modifier.fillMaxSize(),
              fallbackGraphic = media.fallbackGraphic,
            )
            val caption = media.caption
            if (!caption.isNullOrBlank() && !compact) {
              Surface(
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                color = colors.surface.copy(alpha = 0.86f),
              ) {
                Text(
                  text = caption,
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.onSurface,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Platform video preview card:
 * - Android: plays [source] looping & muted inside an `AndroidView` (`VideoView`) with poster fallback.
 * - JVM Desktop / iOS: renders [OnboardingVideoStoryboardFallback] cleanly with no native codec crash.
 */
@Composable
expect fun OnboardingVideoCard(
  source: OnboardingVideoSource,
  modifier: Modifier = Modifier,
  fallbackGraphic: (@Composable (Modifier) -> Unit)? = null,
)

/** Shared animated storyboard card used as poster fallback and on desktop/iOS targets. */
@Composable
fun OnboardingVideoStoryboardFallback(
  source: OnboardingVideoSource,
  modifier: Modifier = Modifier,
  fallbackGraphic: (@Composable (Modifier) -> Unit)? = null,
) {
  val colors = MaterialTheme.colorScheme
  val progress =
    if (animationsEnabled()) {
      val transition = rememberInfiniteTransition(label = "storyboard")
      val value by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(durationMillis = 6000, easing = LinearEasing)),
          label = "storyboard_progress",
        )
      value
    } else {
      0.45f
    }

  Box(modifier = modifier.fillMaxSize()) {
    if (fallbackGraphic != null) {
      fallbackGraphic(Modifier.fillMaxSize().padding(20.dp))
    } else {
      MediaPlaybackGraphic(Modifier.fillMaxSize().padding(24.dp))
    }

    // Top-right duration badge
    if (!source.durationLabel.isNullOrBlank()) {
      Surface(
        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        shape = RoundedCornerShape(999.dp),
        color = colors.surface.copy(alpha = 0.85f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = OnboardingIcons.Play,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = source.durationLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
          )
        }
      }
    }

    // Bottom title + animated preview timeline
    Column(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(listOf(Color.Transparent, colors.surface.copy(alpha = 0.88f)))
          )
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (source.title.isNotBlank()) {
        Text(
          text = source.title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = colors.onSurface,
        )
      }
      if (source.subtitle.isNotBlank()) {
        Text(
          text = source.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
        )
      }
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp)),
        color = colors.primary,
        trackColor = colors.surfaceContainerHighest,
      )
    }
  }
}

@Preview(name = "Media stage graphic light", showBackground = true)
@Composable
private fun OnboardingMediaStageLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) {
    OnboardingMediaStage(
      media = OnboardingMedia.Graphic { PulsingRadarGraphic(it, centerIcon = OnboardingIcons.Sparkle) },
      modifier = Modifier.padding(16.dp).size(width = 320.dp, height = 200.dp),
    )
  }
}

@Preview(name = "Media stage video dark", showBackground = true)
@Composable
private fun OnboardingMediaStageDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) {
    OnboardingMediaStage(
      media =
        OnboardingMedia.Video(
          source =
            OnboardingVideoSource(
              uri = "",
              title = "Live preview clip",
              subtitle = "Plays automatically on Android, animates smoothly on desktop.",
              durationLabel = "0:08",
            )
        ),
      modifier = Modifier.padding(16.dp).size(width = 320.dp, height = 200.dp),
    )
  }
}
