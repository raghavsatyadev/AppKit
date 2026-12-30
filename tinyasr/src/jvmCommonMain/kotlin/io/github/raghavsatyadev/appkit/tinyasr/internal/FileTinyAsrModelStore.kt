package io.github.raghavsatyadev.appkit.tinyasr.internal

import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrCatalog
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModel
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelFile
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyLidModel
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Extracted models in [directory]. A file under its final name is always complete. */
internal class FileTinyAsrModelStore(private val directory: File) : TinyAsrModelStore {
  /** Held by downloads and deletions: packs share the voice activity and paragraph files. */
  private val changes = Mutex()

  override fun isInstalled(pack: TinyAsrLanguagePack) =
    filesOf(pack).all { it.isOnDisk() }

  override fun installedPacks() = TinyAsrCatalog.packs.filter(::isInstalled)

  override val isLanguageDetectorInstalled: Boolean
    get() = detectorFiles.all { it.isOnDisk() }

  override fun downloadPack(pack: TinyAsrLanguagePack) = download(filesOf(pack))

  override fun downloadLanguageDetector() = download(detectorFiles)

  private fun download(files: List<TinyAsrModelFile>): Flow<ModelDownloadState> =
    flow {
        changes.withLock {
          val missing = files.filterNot { it.isOnDisk() }
          var total = missing.sumOf { it.downloadBytes }
          var done = 0L
          if (missing.isNotEmpty() && !directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Could not create $directory")
          }
          for (file in missing) {
            val archive = File(directory, "${file.fileName}.part")
            try {
              emit(ModelDownloadState.Downloading(done, total, file.fileName))
              val size =
                downloadTo(file.url, archive) { read, length ->
                  val fileTotal = length ?: maxOf(file.downloadBytes, read)
                  emit(
                    ModelDownloadState.Downloading(
                      bytesRead = done + read,
                      totalBytes = total - file.downloadBytes + fileTotal,
                      fileName = file.fileName,
                    )
                  )
                }
              total += size - file.downloadBytes
              done += size
              emit(ModelDownloadState.Extracting(file.fileName))
              gunzip(archive, file.onDisk())
            } finally {
              archive.delete()
            }
          }
        }
        emit(ModelDownloadState.Ready)
      }
      .catch { emit(ModelDownloadState.Error(it.message ?: it.toString())) }
      .flowOn(Dispatchers.IO)

  override suspend fun deletePack(pack: TinyAsrLanguagePack) = delete(pack.file)

  override suspend fun deleteLanguageDetector() = delete(TinyAsrCatalog.languageDetector)

  private suspend fun delete(file: TinyAsrModelFile) {
    withContext(Dispatchers.IO) {
      changes.withLock {
        file.onDisk().delete()
        val packsLeft = TinyAsrCatalog.packs.any { it.file.isOnDisk() }
        if (!packsLeft) TinyAsrCatalog.paragraphs.onDisk().delete()
        if (!packsLeft && !TinyAsrCatalog.languageDetector.isOnDisk()) {
          TinyAsrCatalog.voiceActivity.onDisk().delete()
        }
      }
    }
  }

  override suspend fun loadModel(
    pack: TinyAsrLanguagePack,
    threads: Int,
    paragraphs: Boolean,
  ): TinyAsrModel =
    withContext(Dispatchers.IO) {
      check(isInstalled(pack)) { "The ${pack.id} model is not installed" }
      NativeTinyAsrModel.load(
        asr = pack.file.onDisk(),
        vad = TinyAsrCatalog.voiceActivity.onDisk(),
        paragraphs = if (paragraphs) TinyAsrCatalog.paragraphs.onDisk() else null,
        threads = threads,
      )
    }

  override suspend fun loadLanguageDetector(threads: Int): TinyLidModel =
    withContext(Dispatchers.IO) {
      check(isLanguageDetectorInstalled) { "The language detector is not installed" }
      NativeTinyLidModel.load(
        model = TinyAsrCatalog.languageDetector.onDisk(),
        vad = TinyAsrCatalog.voiceActivity.onDisk(),
        threads = threads,
      )
    }

  private fun filesOf(pack: TinyAsrLanguagePack) =
    listOf(pack.file, TinyAsrCatalog.voiceActivity, TinyAsrCatalog.paragraphs)

  private val detectorFiles =
    listOf(TinyAsrCatalog.languageDetector, TinyAsrCatalog.voiceActivity)

  private fun TinyAsrModelFile.onDisk() = File(directory, installedName)

  private fun TinyAsrModelFile.isOnDisk() = onDisk().length() > 0
}
