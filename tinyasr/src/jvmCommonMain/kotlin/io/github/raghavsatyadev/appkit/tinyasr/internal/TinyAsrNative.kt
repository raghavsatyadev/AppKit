package io.github.raghavsatyadev.appkit.tinyasr.internal

/** Loads `tinyasr_jni`; throws [UnsatisfiedLinkError] if this device has no build of it. */
internal expect fun loadTinyAsrLibrary()

/**
 * JNI bridge in `native/src/lib.rs`. The functions are public because Kotlin renames `internal`
 * members, which would break the JNI lookup. Failures throw [IllegalStateException]. Handles must
 * not be used after they are freed; see `NativeEngine.kt`.
 */
internal object TinyAsrNative {
  init {
    loadTinyAsrLibrary()
  }

  external fun nativeVersion(): Int

  external fun nativeLoadModel(
    asrPath: String,
    vadPath: String,
    paraPath: String?,
    threads: Int,
  ): Long

  external fun nativeFreeModel(handle: Long)

  external fun nativeModelLanguages(handle: Long): Array<String>

  external fun nativeSessionNew(modelHandle: Long, lang: String, beam: Int, lowCpu: Boolean): Long

  external fun nativeSessionPush(sessionHandle: Long, pcm: FloatArray, count: Int): String?

  external fun nativeSessionFinish(sessionHandle: Long): String?

  external fun nativeSessionFree(sessionHandle: Long)

  external fun nativeFileNew(modelHandle: Long, lang: String, beam: Int): Long

  external fun nativeFilePush(fileHandle: Long, pcm: FloatArray, count: Int)

  external fun nativeFileFinish(fileHandle: Long)

  external fun nativeFileNext(fileHandle: Long): String?

  external fun nativeFileProgress(fileHandle: Long): Float

  external fun nativeFilePosition(fileHandle: Long): Float

  external fun nativeFileFree(fileHandle: Long)

  external fun nativeLidLoad(lidPath: String, vadPath: String?, threads: Int): Long

  /** `"lang|probability"`, or null without speech. */
  external fun nativeLidDetect(
    lidHandle: Long,
    pcm: FloatArray,
    count: Int,
    candidates: String?,
  ): String?

  external fun nativeLidFree(lidHandle: Long)
}
