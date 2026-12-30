package io.github.raghavsatyadev.appkit.tinyasr

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.github.raghavsatyadev.appkit.tinyasr.internal.MIC_CHUNK_SAMPLES
import io.github.raghavsatyadev.appkit.tinyasr.internal.PcmSource
import io.github.raghavsatyadev.appkit.tinyasr.internal.ThreadedMicCapturer

/** [MicAudioCapturer] over [AudioRecord]. The app must hold `RECORD_AUDIO`. */
class AndroidMicAudioCapturer : MicAudioCapturer by ThreadedMicCapturer(::AudioRecordSource)

actual fun createMicAudioCapturer(): MicAudioCapturer = AndroidMicAudioCapturer()

@SuppressLint("MissingPermission") // Reported as an uninitialized recorder below.
private class AudioRecordSource : PcmSource {
  private val record: AudioRecord

  init {
    val channel = AudioFormat.CHANNEL_IN_MONO
    val encoding = AudioFormat.ENCODING_PCM_16BIT
    val minBytes = AudioRecord.getMinBufferSize(TINY_ASR_SAMPLE_RATE, channel, encoding)
    // One second, so a slow recognition step doesn't lose audio.
    val bytes = maxOf(minBytes, TINY_ASR_SAMPLE_RATE * Short.SIZE_BYTES)
    record =
      AudioRecord(
        MediaRecorder.AudioSource.VOICE_RECOGNITION,
        TINY_ASR_SAMPLE_RATE,
        channel,
        encoding,
        bytes,
      )
    if (record.state == AudioRecord.STATE_INITIALIZED) record.startRecording()
    if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
      record.release()
      error("The microphone is in use, missing or not permitted (RECORD_AUDIO)")
    }
  }

  override fun read(samples: ShortArray) = record.read(samples, 0, MIC_CHUNK_SAMPLES)

  override fun stop() = record.stop()

  override fun release() = record.release()
}
