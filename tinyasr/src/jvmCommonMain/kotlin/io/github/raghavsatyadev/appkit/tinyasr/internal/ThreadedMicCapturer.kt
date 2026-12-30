package io.github.raghavsatyadev.appkit.tinyasr.internal

import io.github.raghavsatyadev.appkit.tinyasr.MicAudioCapturer
import io.github.raghavsatyadev.appkit.tinyasr.TINY_ASR_SAMPLE_RATE
import kotlin.concurrent.thread

/** 100 ms of audio. */
internal const val MIC_CHUNK_SAMPLES = TINY_ASR_SAMPLE_RATE / 10

/** An open, recording microphone. */
internal interface PcmSource {
  /** Waits for samples; returns how many were read, 0 or less when recording ended. */
  fun read(samples: ShortArray): Int

  /** Ends recording, which also ends a waiting [read] on another thread. */
  fun stop()

  fun release()
}

/** Reads a [PcmSource] on its own thread and hands out floats. */
internal class ThreadedMicCapturer(private val openSource: () -> PcmSource) : MicAudioCapturer {
  private class Capture(val source: PcmSource) {
    @Volatile var stopped = false
    lateinit var worker: Thread
  }

  private var current: Capture? = null

  override val isCapturing: Boolean
    @Synchronized get() = current?.worker?.isAlive == true

  @Synchronized
  override fun start(onChunk: (FloatArray, Int) -> Unit) {
    if (current?.worker?.isAlive == true) return
    val capture = Capture(openSource())
    capture.worker =
      thread(start = false, isDaemon = true, name = "tinyasr-mic") { capture.run(onChunk) }
    current = capture
    capture.worker.start()
  }

  override fun stop() {
    val capture = synchronized(this) { current.also { current = null } } ?: return
    capture.stopped = true
    // The worker has released the source once it is no longer alive.
    if (capture.worker.isAlive) runCatching { capture.source.stop() }
    if (Thread.currentThread() !== capture.worker) capture.worker.join()
  }

  private fun Capture.run(onChunk: (FloatArray, Int) -> Unit) {
    try {
      val samples = ShortArray(MIC_CHUNK_SAMPLES)
      while (!stopped) {
        val count = source.read(samples)
        if (count <= 0) break
        onChunk(FloatArray(count) { samples[it] / 32768f }, count)
      }
    } finally {
      source.release()
    }
  }
}
