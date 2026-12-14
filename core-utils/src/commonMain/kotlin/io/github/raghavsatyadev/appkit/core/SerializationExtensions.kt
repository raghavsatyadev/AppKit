package io.github.raghavsatyadev.appkit.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** Lenient JSON for app storage: unknown keys ignored, defaults kept, nulls for bad enums. */
val AppJson: Json = Json {
  ignoreUnknownKeys = true
  explicitNulls = false
  coerceInputValues = true
  isLenient = true
}

/** [AppJson] that also writes default values and pretty-prints; for files users may read. */
val AppJsonPretty: Json = Json(AppJson) {
  encodeDefaults = true
  prettyPrint = true
}

/** Decodes [text], or `null` when it is not valid JSON for [T]. */
inline fun <reified T> Json.decodeOrNull(text: String?): T? =
  text?.let { runCatching { decodeFromString<T>(it) }.getOrNull() }

/** Decodes [text] with [serializer], or `null` when it is not valid JSON for it. */
fun <T> Json.decodeOrNull(serializer: KSerializer<T>, text: String?): T? =
  if (text == null) null
  else
    try {
      decodeFromString(serializer, text)
    } catch (_: SerializationException) {
      null
    } catch (_: IllegalArgumentException) {
      null
    }

/** Decodes [text], or [fallback] when it is missing or broken. */
inline fun <reified T> Json.decodeOrDefault(text: String?, fallback: T): T = decodeOrNull<T>(text) ?: fallback

/** Parses [text] as a JSON object, or `null`. */
fun Json.parseObjectOrNull(text: String?): JsonObject? =
  text?.let { runCatching { parseToJsonElement(it).jsonObject }.getOrNull() }

/** Encodes [value] to a tree, for merging or patching. */
inline fun <reified T> Json.toElement(value: T): JsonElement = encodeToJsonElement(value)
