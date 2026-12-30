package io.github.raghavsatyadev.appkit.tinyasr

import io.github.raghavsatyadev.appkit.tinyasr.internal.MIC_CHUNK_SAMPLES
import io.github.raghavsatyadev.appkit.tinyasr.internal.PcmSource
import io.github.raghavsatyadev.appkit.tinyasr.internal.ThreadedMicCapturer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine

/** [MicAudioCapturer] over the system's default recording device. */
class JvmMicAudioCapturer : MicAudioCapturer by ThreadedMicCapturer(::DataLineSource)

actual fun createMicAudioCapturer(): MicAudioCapturer = JvmMicAudioCapturer()

private class DataLineSource : PcmSource {
  private val bytes = ByteArray(MIC_CHUNK_SAMPLES * Short.SIZE_BYTES)
  private val line: TargetDataLine = openLine()

  private fun openLine(): TargetDataLine {
    val format = AudioFormat(TINY_ASR_SAMPLE_RATE.toFloat(), 16, 1, true, false)
    try {
      val line = AudioSystem.getTargetDataLine(format)
      // One second, so a slow recognition step doesn't lose audio.
      line.open(format, TINY_ASR_SAMPLE_RATE * Short.SIZE_BYTES)
      line.start()
      return line
    } catch (e: LineUnavailableException) {
      throw IllegalStateException("The microphone is in use", e)
    } catch (e: IllegalArgumentException) {
      throw IllegalStateException("No microphone found", e)
    } catch (e: SecurityException) {
      throw IllegalStateException("The microphone is not permitted", e)
    }
  }

  override fun read(samples: ShortArray): Int {
    val count = line.read(bytes, 0, bytes.size) / Short.SIZE_BYTES
    ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples, 0, count)
    return count
  }

  override fun stop() = line.stop()

  override fun release() = line.close()
}
