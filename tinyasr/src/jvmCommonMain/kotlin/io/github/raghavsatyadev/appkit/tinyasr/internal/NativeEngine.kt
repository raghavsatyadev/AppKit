package io.github.raghavsatyadev.appkit.tinyasr.internal

import io.github.raghavsatyadev.appkit.tinyasr.DetectedLanguage
import io.github.raghavsatyadev.appkit.tinyasr.TimedWord
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrEvent
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrFileTranscriber
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModel
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrPlatform
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrSession
import io.github.raghavsatyadev.appkit.tinyasr.TinyLidModel
import java.io.File
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

/** Runs a load, turning a missing native library into the documented exceptions. */
private fun <T> withNativeLibrary(load: () -> T): T {
  if (!TinyAsrPlatform.isSupported) {
    throw UnsupportedOperationException("TinyASR does not run on this device")
  }
  return try {
    load()
  } catch (e: LinkageError) {
    throw IllegalStateException("Could not load the TinyASR library", e)
  }
}

/**
 * A native object: one call at a time, freed once, and never used after that. The lock also makes
 * [close] wait for a running call, so a microphone thread can't use freed memory.
 */
internal abstract class NativeObject(private var handle: Long) : AutoCloseable {
  protected abstract fun free(handle: Long)

  protected open fun onClosed() = Unit

  /** [block] with the handle, or null once closed. */
  @Synchronized protected fun <T> use(block: (Long) -> T): T? = if (handle == 0L) null else block(handle)

  @Synchronized
  private fun release(): Boolean {
    if (handle == 0L) return false
    free(handle)
    handle = 0L
    return true
  }

  // onClosed runs outside this object's lock: it takes the model's.
  override fun close() {
    if (release()) onClosed()
  }
}

/** The native sessions point into the model's memory, so [close] frees them before the model. */
internal class NativeTinyAsrModel private constructor(private val handle: Long) : TinyAsrModel {
  private val lock = Any()
  private val children = mutableSetOf<AutoCloseable>()
  private var closed = false

  override val languages: List<String> = TinyAsrNative.nativeModelLanguages(handle).toList()

  override fun openSession(lang: String, beam: Int, lowCpu: Boolean): TinyAsrSession = open {
    NativeSession(TinyAsrNative.nativeSessionNew(handle, lang, beam, lowCpu), ::forget)
  }

  override fun openFileTranscriber(lang: String, beam: Int): TinyAsrFileTranscriber = open {
    NativeFileTranscriber(TinyAsrNative.nativeFileNew(handle, lang, beam), ::forget)
  }

  private fun <T : AutoCloseable> open(create: () -> T): T =
    synchronized(lock) {
      check(!closed) { "The model is closed" }
      create().also { children += it }
    }

  private fun forget(child: AutoCloseable) {
    synchronized(lock) { children -= child }
  }

  override fun close() {
    val open =
      synchronized(lock) {
        if (closed) return
        closed = true
        children.toList()
      }
    // Not under the lock: a child being closed elsewhere holds its own lock and then needs ours.
    open.forEach { it.close() }
    TinyAsrNative.nativeFreeModel(handle)
  }

  companion object {
    fun load(asr: File, vad: File, paragraphs: File?, threads: Int): TinyAsrModel =
      withNativeLibrary {
        NativeTinyAsrModel(
          TinyAsrNative.nativeLoadModel(asr.path, vad.path, paragraphs?.path, threads)
        )
      }
  }
}

private class NativeSession(handle: Long, private val forget: (AutoCloseable) -> Unit) :
  NativeObject(handle), TinyAsrSession {
  override fun push(pcm: FloatArray, count: Int) =
    events(use { TinyAsrNative.nativeSessionPush(it, pcm, count) })

  override fun finish() = events(use { TinyAsrNative.nativeSessionFinish(it) })

  private fun events(text: String?): List<TinyAsrEvent> =
    if (text == null) emptyList() else json.decodeFromString(text)

  override fun free(handle: Long) = TinyAsrNative.nativeSessionFree(handle)

  override fun onClosed() = forget(this)
}

private class NativeFileTranscriber(handle: Long, private val forget: (AutoCloseable) -> Unit) :
  NativeObject(handle), TinyAsrFileTranscriber {
  // Copies, so a progress bar never waits for a running decode.
  @Volatile
  override var progress = 0f
    private set

  @Volatile
  override var positionSec = 0f
    private set

  private var finished = false

  override fun push(pcm: FloatArray, count: Int) {
    use {
      TinyAsrNative.nativeFilePush(it, pcm, count)
      updateProgress(it)
    }
  }

  override fun finish() {
    use {
      TinyAsrNative.nativeFileFinish(it)
      finished = true
      updateProgress(it)
    }
  }

  override fun nextWords(): List<TimedWord>? {
    val text = use { handle ->
      TinyAsrNative.nativeFileNext(handle).also {
        updateProgress(handle)
        // The native value stays below 1 when the recording ends in silence.
        if (it == null && finished) progress = 1f
      }
    }
    return text?.let { json.decodeFromString(it) }
  }

  override fun drainAllWords(): List<TimedWord> = generateSequence { nextWords() }.flatten().toList()

  private fun updateProgress(handle: Long) {
    progress = TinyAsrNative.nativeFileProgress(handle).coerceIn(0f, 1f)
    positionSec = TinyAsrNative.nativeFilePosition(handle).coerceAtLeast(0f)
  }

  override fun free(handle: Long) = TinyAsrNative.nativeFileFree(handle)

  override fun onClosed() = forget(this)
}

internal class NativeTinyLidModel private constructor(handle: Long) :
  NativeObject(handle), TinyLidModel {
  override fun detect(pcm: FloatArray, count: Int, candidates: List<String>?): DetectedLanguage? {
    val list = candidates?.joinToString(",")
    val result = use { TinyAsrNative.nativeLidDetect(it, pcm, count, list) } ?: return null
    return DetectedLanguage(
      code = result.substringBeforeLast('|'),
      probability = result.substringAfterLast('|').toFloatOrNull() ?: 0f,
    )
  }

  override fun free(handle: Long) = TinyAsrNative.nativeLidFree(handle)

  companion object {
    fun load(model: File, vad: File, threads: Int): TinyLidModel = withNativeLibrary {
      NativeTinyLidModel(TinyAsrNative.nativeLidLoad(model.path, vad.path, threads))
    }
  }
}
