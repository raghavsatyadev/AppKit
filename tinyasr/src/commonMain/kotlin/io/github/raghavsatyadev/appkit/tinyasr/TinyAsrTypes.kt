package io.github.raghavsatyadev.appkit.tinyasr

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A recognized word with its times in seconds.
 *
 * [join] means it is written without a space before it (Chinese characters, Khmer syllables). When
 * the paragraph model is loaded, line and paragraph breaks arrive as words whose [text] is `"\n"` or
 * `"\n\n"`. [LrcFormatter] handles both.
 */
@Serializable
data class TimedWord(
  val text: String,
  val start: Double,
  val end: Double,
  val join: Boolean = false,
)

/** What a [TinyAsrSession] heard. */
@Serializable
sealed interface TinyAsrEvent {
  /** Final [words], to append to the ones committed before. */
  @Serializable
  @SerialName("commit")
  data class Commit(val words: List<TimedWord>) : TinyAsrEvent

  /**
   * Words that may still change, replacing the previous [Partial]: [open] is the more settled part,
   * [tail] follows it.
   */
  @Serializable
  @SerialName("partial")
  data class Partial(
    val open: List<TimedWord> = emptyList(),
    val tail: List<TimedWord> = emptyList(),
  ) : TinyAsrEvent

  /**
   * Replaces **all** words committed in this session with [words], now split into paragraphs. Sent
   * by [TinyAsrSession.finish] when the paragraph model is loaded and the text is long enough.
   */
  @Serializable
  @SerialName("replace")
  data class Replace(val words: List<TimedWord>) : TinyAsrEvent

  /** A pause [at] seconds; the sentence is over when [probability] is above 0.5. */
  @Serializable
  @SerialName("eou")
  data class EndOfUtterance(
    val at: Double,
    @SerialName("p") val probability: Double,
  ) : TinyAsrEvent
}

/** Progress of a [TinyAsrModelStore] download. */
sealed interface ModelDownloadState {
  data object Idle : ModelDownloadState

  /** [bytesRead] of [totalBytes] over all files of this download; [fileName] is the current one. */
  data class Downloading(
    val bytesRead: Long,
    val totalBytes: Long,
    val fileName: String,
  ) : ModelDownloadState

  data class Extracting(val fileName: String) : ModelDownloadState

  data object Ready : ModelDownloadState

  data class Error(val message: String) : ModelDownloadState
}

/** The language [TinyLidModel] heard. [probability] is relative to the candidates it was given. */
@Serializable
data class DetectedLanguage(val code: String, val probability: Float)
