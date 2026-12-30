package io.github.raghavsatyadev.appkit.tinyasr

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val UNSUPPORTED = "TinyASR is not available on iOS yet"

internal actual val platformIsSupported: Boolean = false

internal actual val platformDefaultThreads: Int = 1

actual fun createMicAudioCapturer(): MicAudioCapturer =
  throw UnsupportedOperationException(UNSUPPORTED)

/** Stands in for the real store: nothing is ever installed and loading throws. */
class IosTinyAsrModelStore : TinyAsrModelStore {
  override fun isInstalled(pack: TinyAsrLanguagePack) = false

  override fun installedPacks() = emptyList<TinyAsrLanguagePack>()

  override val isLanguageDetectorInstalled = false

  override fun downloadPack(pack: TinyAsrLanguagePack): Flow<ModelDownloadState> =
    flowOf(ModelDownloadState.Error(UNSUPPORTED))

  override fun downloadLanguageDetector(): Flow<ModelDownloadState> =
    flowOf(ModelDownloadState.Error(UNSUPPORTED))

  override suspend fun deletePack(pack: TinyAsrLanguagePack) = Unit

  override suspend fun deleteLanguageDetector() = Unit

  override suspend fun loadModel(
    pack: TinyAsrLanguagePack,
    threads: Int,
    paragraphs: Boolean,
  ): TinyAsrModel = throw UnsupportedOperationException(UNSUPPORTED)

  override suspend fun loadLanguageDetector(threads: Int): TinyLidModel =
    throw UnsupportedOperationException(UNSUPPORTED)
}
