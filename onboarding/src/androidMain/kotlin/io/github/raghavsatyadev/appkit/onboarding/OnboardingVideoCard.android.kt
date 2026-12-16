package io.github.raghavsatyadev.appkit.onboarding

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Android implementation of [OnboardingVideoCard]: plays local raw/asset/content URIs muted in a
 * seamless loop via [VideoView], showing [OnboardingVideoStoryboardFallback] until the first frame
 * is prepared or whenever playback cannot start.
 */
@Composable
actual fun OnboardingVideoCard(
  source: OnboardingVideoSource,
  modifier: Modifier,
  fallbackGraphic: (@Composable (Modifier) -> Unit)?,
) {
  var isVideoReady by remember(source.uri) { mutableStateOf(false) }
  var hasError by remember(source.uri) { mutableStateOf(source.uri.isBlank()) }

  Box(modifier = modifier) {
    if (!hasError) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
          VideoView(context).apply {
            setOnPreparedListener { mediaPlayer ->
              mediaPlayer.isLooping = true
              mediaPlayer.setVolume(0f, 0f)
              isVideoReady = true
              start()
            }
            setOnErrorListener { _, _, _ ->
              hasError = true
              isVideoReady = false
              true
            }
            runCatching { setVideoURI(Uri.parse(source.uri)) }
              .onFailure {
                hasError = true
                isVideoReady = false
              }
          }
        },
        update = { view ->
          if (!hasError && !view.isPlaying && isVideoReady) {
            runCatching { view.start() }
          }
        },
        onRelease = { view ->
          runCatching { view.stopPlayback() }
        },
      )
    }

    if (!isVideoReady || hasError) {
      OnboardingVideoStoryboardFallback(
        source = source,
        modifier = Modifier.fillMaxSize(),
        fallbackGraphic = fallbackGraphic,
      )
    }
  }
}
