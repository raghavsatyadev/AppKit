package io.github.raghavsatyadev.appkit.tinyasr

import kotlinx.coroutines.flow.Flow

/** Sample rate of all audio passed to this module: mono floats in `-1..1`. */
const val TINY_ASR_SAMPLE_RATE = 16_000

/**
 * Whether speech recognition runs here: Android (arm64-v8a, armeabi-v7a, x86_64) and Windows x64.
 * Elsewhere, loading a model throws [UnsupportedOperationException].
 */
object TinyAsrPlatform {
  val isSupported: Boolean
    get() = platformIsSupported

  /** A sensible `threads` value for this device. More is often slower on phones. */
  val defaultThreads: Int
    get() = platformDefaultThreads
}

internal expect val platformIsSupported: Boolean

internal expect val platformDefaultThreads: Int

/**
 * A loaded speech model, from [TinyAsrModelStore.loadModel]. It can serve several sessions at once.
 * [close] also closes the sessions and transcribers opened from it.
 */
interface TinyAsrModel : AutoCloseable {
  /** Codes this model recognizes. */
  val languages: List<String>

  /**
   * Starts live recognition in exactly one language, [lang]. [beam] is the search width of the
   * full-context passes (0 = default of 4, 1 = fastest); [lowCpu] saves work on slow devices.
   *
   * @throws IllegalStateException if the model lacks [lang] or is closed
   */
  fun openSession(lang: String, beam: Int = 0, lowCpu: Boolean = false): TinyAsrSession

  /**
   * Starts transcribing a recording in exactly one language, [lang].
   *
   * @throws IllegalStateException if the model lacks [lang] or is closed
   */
  fun openFileTranscriber(lang: String, beam: Int = 0): TinyAsrFileTranscriber
}

/**
 * Live recognition. Calls do the work on the calling thread, so keep them off the main thread; they
 * may come from any thread, one runs at a time, and after [close] they do nothing.
 */
interface TinyAsrSession : AutoCloseable {
  /** Feeds the first [count] samples of [pcm] and returns what became known. */
  fun push(pcm: FloatArray, count: Int = pcm.size): List<TinyAsrEvent>

  /** Ends the audio and returns the last events, everything final. */
  fun finish(): List<TinyAsrEvent>
}

/**
 * Transcribes a recording fed in chunks, in bounded memory: [push] some audio, call [nextWords]
 * until it returns null, repeat; at the end call [finish] and then [drainAllWords]. Threading is as
 * for [TinyAsrSession], except that [progress] and [positionSec] never wait.
 */
interface TinyAsrFileTranscriber : AutoCloseable {
  /** Adds the first [count] samples of [pcm]. */
  fun push(pcm: FloatArray, count: Int = pcm.size)

  /** Marks the end of the audio. */
  fun finish()

  /** Decodes the next piece; null when more audio is needed or everything is done. */
  fun nextWords(): List<TimedWord>?

  /** Every piece that can be decoded now. */
  fun drainAllWords(): List<TimedWord>

  /** Decoded share of the audio pushed so far, `0..1`; 1 once everything is done. */
  val progress: Float

  /** Decoded position in seconds. */
  val positionSec: Float
}

/** Spoken language detection, to choose the one language a session needs. */
interface TinyLidModel : AutoCloseable {
  /**
   * The likeliest of [candidates] (null = every known language) in the first 30 s of speech, or null
   * if there is no speech. Uses the first [count] samples of [pcm]; a few seconds are enough.
   */
  fun detect(
    pcm: FloatArray,
    count: Int = pcm.size,
    candidates: List<String>? = null,
  ): DetectedLanguage?
}

/** Downloads, deletes and loads models. Create one per directory and share it. */
interface TinyAsrModelStore {
  /** True when [pack] and the files it needs are on disk. */
  fun isInstalled(pack: TinyAsrLanguagePack): Boolean

  fun installedPacks(): List<TinyAsrLanguagePack>

  val isLanguageDetectorInstalled: Boolean

  /**
   * Downloads what [pack] still needs (speech model, voice activity and paragraph models) when
   * collected. Ends with [ModelDownloadState.Ready] or [ModelDownloadState.Error]; cancelling the
   * collector stops the download. Downloads of one store run one after another.
   */
  fun downloadPack(pack: TinyAsrLanguagePack): Flow<ModelDownloadState>

  /** Like [downloadPack], for [loadLanguageDetector]. */
  fun downloadLanguageDetector(): Flow<ModelDownloadState>

  /** Deletes [pack], and the shared models once nothing installed needs them. */
  suspend fun deletePack(pack: TinyAsrLanguagePack)

  /** Deletes the language detector, and the shared models once nothing installed needs them. */
  suspend fun deleteLanguageDetector()

  /**
   * Loads [pack]. With [paragraphs], longer texts get line breaks; a session then sends them in a
   * final [TinyAsrEvent.Replace].
   *
   * @throws IllegalStateException if it is not installed or cannot be read
   */
  suspend fun loadModel(
    pack: TinyAsrLanguagePack,
    threads: Int = TinyAsrPlatform.defaultThreads,
    paragraphs: Boolean = true,
  ): TinyAsrModel

  /** @throws IllegalStateException if it is not installed or cannot be read */
  suspend fun loadLanguageDetector(threads: Int = TinyAsrPlatform.defaultThreads): TinyLidModel
}
