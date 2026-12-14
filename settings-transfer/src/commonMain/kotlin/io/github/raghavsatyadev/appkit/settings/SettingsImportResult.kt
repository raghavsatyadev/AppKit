package io.github.raghavsatyadev.appkit.settings

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What an import did: written as `settings-import.result.json`. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SettingsImportResult(
  @EncodeDefault val ok: Boolean,
  @EncodeDefault val applied: List<String> = emptyList(),
  @EncodeDefault val ignored: List<String> = emptyList(),
  @EncodeDefault val errors: List<String> = emptyList(),
  val note: String? = null,
) {
  fun toJson(): String = resultJson.encodeToString(serializer(), this)

  /** Collects keys as they are applied, ignored or rejected. */
  class Builder {
    val applied: MutableList<String> = mutableListOf()
    val ignored: MutableList<String> = mutableListOf()
    val errors: MutableList<String> = mutableListOf()
    var note: String? = null

    fun applied(key: String) = apply { applied += key }

    fun ignored(key: String) = apply { ignored += key }

    fun error(key: String, message: String) = apply { errors += "$key: $message" }

    fun error(message: String) = apply { errors += message }

    fun build(): SettingsImportResult =
      SettingsImportResult(errors.isEmpty(), applied.toList(), ignored.toList(), errors.toList(), note)
  }

  companion object {
    private val resultJson = Json { prettyPrint = true; explicitNulls = false }

    /** A result that applied nothing, with one error. */
    fun failure(message: String): SettingsImportResult =
      SettingsImportResult(ok = false, errors = listOf(message))

    /** [failure] as JSON, safe to build from any exception message. */
    fun failureJson(message: String?): String = failure("Import failed: ${message.orEmpty()}").toJson()
  }
}

/** Builds a [SettingsImportResult]. */
inline fun buildImportResult(block: SettingsImportResult.Builder.() -> Unit): SettingsImportResult =
  SettingsImportResult.Builder().apply(block).build()
