package io.github.raghavsatyadev.appkit.tinyasr

/**
 * Records the default microphone as [TINY_ASR_SAMPLE_RATE] mono floats.
 *
 * On Android the app must declare and hold `RECORD_AUDIO`; this library does not declare it, so apps
 * that only transcribe files don't ask for the microphone.
 */
interface MicAudioCapturer {
  /** False once stopped, or when the microphone went away. */
  val isCapturing: Boolean

  /**
   * Starts recording; does nothing if already recording. [onChunk] gets about 100 ms of audio at a
   * time (a new array each time, and its sample count) on a background thread.
   *
   * @throws IllegalStateException if the microphone is unavailable or not permitted
   */
  fun start(onChunk: (FloatArray, Int) -> Unit)

  /**
   * Stops recording and waits for a running [start] callback, so none comes after this returns. Keep
   * it off the main thread when the callback does recognition.
   */
  fun stop()
}

/** The platform's microphone. Throws [UnsupportedOperationException] on iOS. */
expect fun createMicAudioCapturer(): MicAudioCapturer
