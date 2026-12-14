package io.github.raghavsatyadev.appkit.settings

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Applies the [name] section of [patch] over the same section of [current], one field at a time
 * through [serializer], so one bad value doesn't block the rest. Keys in [deepKeys] whose values
 * are objects merge field by field. [save] gets the merged value only when something changed.
 */
fun <T> applySection(
  name: String,
  patch: JsonObject,
  current: JsonObject,
  serializer: KSerializer<T>,
  result: SettingsImportResult.Builder,
  json: Json = Json { ignoreUnknownKeys = true },
  deepKeys: Set<String> = emptySet(),
  save: (T) -> Unit,
) {
  val part = patch[name] ?: return
  if (part !is JsonObject) {
    result.error(name, "must be an object")
    return
  }
  val base = current[name]?.jsonObject ?: JsonObject(emptyMap())
  var acc = base

  fun tryField(key: String, value: JsonElement, at: String) {
    val next = JsonObject(acc + (key to value))
    runCatching { json.decodeFromJsonElement(serializer, next) }
      .onSuccess {
        acc = next
        result.applied(at)
      }
      .onFailure { result.error(at, it.message?.lineSequence()?.firstOrNull() ?: "invalid value") }
  }

  for ((key, value) in part) {
    val at = "$name.$key"
    val old = base[key]
    when {
      key !in base -> result.ignored(at)
      key in deepKeys && old is JsonObject && value is JsonObject ->
        for ((sub, v) in value) {
          val inner = acc.getValue(key).jsonObject
          if (sub !in inner) result.ignored("$at.$sub")
          else tryField(key, JsonObject(inner + (sub to v)), "$at.$sub")
        }
      else -> tryField(key, value, at)
    }
  }
  if (acc != base) save(json.decodeFromJsonElement(serializer, acc))
}
