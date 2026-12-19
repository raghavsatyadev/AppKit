package io.github.raghavsatyadev.appkit.settings

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The header every settings document carries: `$schema`, `schemaVersion` and `app`. Export wraps
 * the app's settings with it; import checks `app` and skips the header keys.
 */
data class SettingsTransferEnvelope(
  val appId: String,
  val schemaUrl: String,
  val schemaVersion: Int = 1,
) {
  /** [body]'s keys after the header, in order. */
  fun wrap(body: Map<String, JsonElement>): JsonObject = buildJsonObject {
    put(SCHEMA_KEY, schemaUrl)
    put(VERSION_KEY, schemaVersion)
    put(APP_KEY, appId)
    body.forEach { (k, v) -> if (k !in HEADER_KEYS) put(k, v) }
  }

  /** An error when [patch] names another app; a missing `app` is taken as this one. */
  fun checkApp(patch: JsonObject): String? {
    val app = (patch[APP_KEY] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    return if (app == appId) null else "This file is for \"$app\", not \"$appId\""
  }

  /** [patch] without the header keys. */
  fun body(patch: JsonObject): JsonObject = JsonObject(patch - HEADER_KEYS)

  companion object {
    const val SCHEMA_KEY = "\$schema"
    const val VERSION_KEY = "schemaVersion"
    const val APP_KEY = "app"
    val HEADER_KEYS: Set<String> = setOf(SCHEMA_KEY, VERSION_KEY, APP_KEY)
  }
}

/** The file names agents use, identical in every app. */
object SettingsTransferFiles {
  const val IMPORT = "settings-import.json"

  /** An empty file that asks the app to write [CURRENT] once. */
  const val EXPORT_REQUEST = "settings-export.request"

  /** Left by versions up to 0.2.14; removed when found, since it can hold every setting. */
  const val APPLIED = "settings-import.applied.json"
  const val RESULT = "settings-import.result.json"
  const val CURRENT = "settings.current.json"
}
