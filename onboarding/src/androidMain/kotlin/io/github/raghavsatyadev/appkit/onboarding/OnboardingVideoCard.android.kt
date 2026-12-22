package io.github.raghavsatyadev.appkit.onboarding

import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/**
 * Android implementation of [OnboardingVideoCard]: plays local raw/asset/content URIs muted in a
 * seamless loop via [VideoView], showing [OnboardingVideoStoryboardFallback] until the first frame
 * is prepared, when animations are disabled, or whenever playback cannot start.
 */
@Composable
actual fun OnboardingVideoCard(
  source: OnboardingVideoSource,
  modifier: Modifier,
  fallbackGraphic: (@Composable (Modifier) -> Unit)?,
) {
  val animate = animationsEnabled()
  var isVideoReady by remember(source.uri) { mutableStateOf(false) }
  var hasError by remember(source.uri) { mutableStateOf(source.uri.isBlank()) }
  var videoViewRef by remember(source.uri) { mutableStateOf<VideoView?>(null) }
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner, videoViewRef, animate) {
    val view = videoViewRef ?: return@DisposableEffect onDispose {}
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> runCatching { if (view.isPlaying) view.pause() }
        Lifecycle.Event.ON_RESUME ->
          if (animate && !hasError && isVideoReady && !view.isPlaying) {
            runCatching { view.start() }
          }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Box(modifier = modifier) {
    if (animate && !hasError) {
      key(source.uri) {
        AndroidView(
          modifier = Modifier.fillMaxSize(),
          factory = { context ->
            VideoView(context).apply {
              videoViewRef = this
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
              }
              setOnPreparedListener { mediaPlayer ->
                mediaPlayer.isLooping = true
                mediaPlayer.setVolume(0f, 0f)
                isVideoReady = true
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                  start()
                }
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
            if (
              !hasError &&
                !view.isPlaying &&
                isVideoReady &&
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            ) {
              runCatching { view.start() }
            }
          },
          onRelease = { view ->
            if (videoViewRef === view) videoViewRef = null
            runCatching { view.stopPlayback() }
          },
        )
      }
    }

    if (!animate || !isVideoReady || hasError) {
      OnboardingVideoStoryboardFallback(
        source = source,
        modifier = Modifier.fillMaxSize(),
        fallbackGraphic = fallbackGraphic,
      )
    }
  }
}
