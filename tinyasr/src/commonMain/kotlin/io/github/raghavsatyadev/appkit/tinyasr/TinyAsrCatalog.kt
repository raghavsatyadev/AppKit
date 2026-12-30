package io.github.raghavsatyadev.appkit.tinyasr

/** A language a model recognizes: its [code] as the model names it, and its English [name]. */
data class TinyAsrLanguage(val code: String, val name: String)

/** A gzipped model file on Hugging Face. [downloadBytes] is approximate, for display. */
data class TinyAsrModelFile(val fileName: String, val downloadBytes: Long) {
  val url: String
    get() = TinyAsrCatalog.BASE_URL + fileName

  /** Name on disk once extracted. */
  val installedName: String
    get() = fileName.removeSuffix(".gz")
}

/** One speech model and the languages it recognizes. */
data class TinyAsrLanguagePack(
  val id: String,
  val file: TinyAsrModelFile,
  val languages: List<TinyAsrLanguage>,
) {
  val url: String
    get() = file.url
}

/** The TinyASR models offered for download, from `TelegramMessenger/TinyASR` (Apache-2.0). */
object TinyAsrCatalog {
  const val BASE_URL = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/"

  /** Finds speech in audio. Needed by every speech model, recommended for language detection. */
  val voiceActivity = TinyAsrModelFile("silero_vad.onnx.gz", 1_936_861)

  /** Picks the spoken language; see [TinyLidModel]. */
  val languageDetector = TinyAsrModelFile("tinylid.bin.gz", 3_877_996)

  /** Splits text into lines and paragraphs. */
  val paragraphs = TinyAsrModelFile("tinypar.tpar.gz", 714_826)

  /** For a language in several packs, the first one listed is preferred. */
  val packs: List<TinyAsrLanguagePack> =
    listOf(
      pack(
        "en-es-it-pt",
        32_201_841,
        "en" to "English",
        "es" to "Spanish",
        "it" to "Italian",
        "pt" to "Portuguese",
      ),
      pack("hi-mr-ur", 31_845_582, "hi" to "Hindi", "mr" to "Marathi", "ur" to "Urdu"),
      pack(
        "gu-bn-pa-si-or-as",
        38_290_793,
        "gu" to "Gujarati",
        "bn" to "Bengali",
        "pa" to "Punjabi",
        "si" to "Sinhala",
        "or" to "Odia",
        "as" to "Assamese",
      ),
      pack(
        "ta-te-kn-ml",
        38_749_394,
        "ta" to "Tamil",
        "te" to "Telugu",
        "kn" to "Kannada",
        "ml" to "Malayalam",
      ),
      pack("fr-de", 32_274_593, "fr" to "French", "de" to "German"),
      pack("en-ru-uk", 33_400_935, "en" to "English", "ru" to "Russian", "uk" to "Ukrainian"),
      pack("ar", 31_288_180, "ar" to "Arabic"),
      pack("ja", 38_764_152, "ja" to "Japanese"),
      pack("ko", 37_771_646, "ko" to "Korean"),
      pack("zh", 37_248_428, "zh" to "Chinese"),
    )

  /** Every language of [packs], once each. */
  val allLanguages: List<TinyAsrLanguage> = packs.flatMap { it.languages }.distinctBy { it.code }

  /** The preferred pack for [langCode]: any case, with or without a region (`hi`, `en-US`, `pt_BR`). */
  fun findPackForLanguage(langCode: String): TinyAsrLanguagePack? {
    val code = langCode.trim().lowercase().substringBefore('-').substringBefore('_')
    return packs.firstOrNull { pack -> pack.languages.any { it.code == code } }
  }

  private fun pack(id: String, bytes: Long, vararg languages: Pair<String, String>) =
    TinyAsrLanguagePack(
      id = id,
      file = TinyAsrModelFile("$id.tzf.gz", bytes),
      languages = languages.map { (code, name) -> TinyAsrLanguage(code, name) },
    )
}
