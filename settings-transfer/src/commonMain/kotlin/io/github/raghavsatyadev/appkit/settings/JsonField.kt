package io.github.raghavsatyadev.appkit.settings

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * One importable setting: how to read it from JSON, check it, and save it. A value that does not
 * parse or fails [validate] is reported and skipped; the other fields still apply.
 */
class JsonField<T>(
  val key: String,
  private val parse: (JsonElement) -> T?,
  private val validate: (T) -> String? = { null },
  private val save: (T) -> Unit,
  private val expected: String,
) {
  /** Applies [value] and records the outcome under [path] in [result]. */
  fun apply(value: JsonElement, path: String, result: SettingsImportResult.Builder) {
    val parsed =
      runCatching { parse(value) }.getOrNull()
        ?: run {
          result.error(path, "must be $expected")
          return
        }
    val problem = validate(parsed)
    if (problem != null) {
      result.error(path, problem)
      return
    }
    runCatching { save(parsed) }
      .onSuccess { result.applied(path) }
      .onFailure { result.error(path, it.message ?: "could not be saved") }
  }
}

/**
 * A set of [JsonField]s applied from a patch object: keys not declared are reported as ignored.
 *
 * ```
 * val fields = jsonFields {
 *   int("port", 0..65535) { store.port = it }
 *   string("theme", oneOf = listOf("light", "dark")) { store.theme = it }
 * }
 * fields.applyPatch(envelope.body(patch), result)
 * ```
 */
class JsonFieldSet internal constructor() {
  private val fields = linkedMapOf<String, JsonField<*>>()

  fun <T> field(field: JsonField<T>) {
    fields[field.key] = field
  }

  fun string(key: String, oneOf: Collection<String>? = null, save: (String) -> Unit) =
    field(
      JsonField(
        key,
        parse = { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content },
        validate = { v -> if (oneOf != null && v !in oneOf) "must be one of $oneOf" else null },
        save = save,
        expected = "a string",
      )
    )

  /** A string that may be `null` in JSON (saved as `null`). */
  fun nullableString(key: String, save: (String?) -> Unit) =
    field(
      JsonField<Optional<String>>(
        key,
        parse = {
          when {
            it is JsonNull -> Optional(null)
            it is JsonPrimitive && it.isString -> Optional(it.content)
            else -> null
          }
        },
        save = { save(it.value) },
        expected = "a string or null",
      )
    )

  fun boolean(key: String, save: (Boolean) -> Unit) =
    field(JsonField(key, { (it as? JsonPrimitive)?.booleanOrNull }, save = save, expected = "true or false"))

  fun int(key: String, range: IntRange? = null, save: (Int) -> Unit) =
    field(
      JsonField(
        key,
        parse = { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.intOrNull },
        validate = { v -> if (range != null && v !in range) "must be in $range" else null },
        save = save,
        expected = "a whole number",
      )
    )

  fun long(key: String, range: LongRange? = null, save: (Long) -> Unit) =
    field(
      JsonField(
        key,
        parse = { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.longOrNull },
        validate = { v -> if (range != null && v !in range) "must be in $range" else null },
        save = save,
        expected = "a whole number",
      )
    )

  fun double(key: String, range: ClosedFloatingPointRange<Double>? = null, save: (Double) -> Unit) =
    field(
      JsonField(
        key,
        parse = { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.doubleOrNull },
        validate = { v -> if (range != null && v !in range) "must be in $range" else null },
        save = save,
        expected = "a number",
      )
    )

  /** Any JSON shape, parsed by [parse] (return `null` or throw for a bad value). */
  fun <T : Any> custom(
    key: String,
    expected: String,
    parse: (JsonElement) -> T?,
    validate: (T) -> String? = { null },
    save: (T) -> Unit,
  ) = field(JsonField(key, parse, validate, save, expected))

  /** Applies every key of [patch]; [prefix] ("settings.") is prepended to reported keys. */
  fun applyPatch(patch: JsonObject, result: SettingsImportResult.Builder, prefix: String = "") {
    for ((key, value) in patch) {
      if (key in SettingsTransferEnvelope.HEADER_KEYS) continue
      val field = fields[key]
      if (field == null) result.ignored("$prefix$key") else field.apply(value, "$prefix$key", result)
    }
  }

  /** Holds a nullable value so `null` can mean "did not parse". */
  private class Optional<T>(val value: T?)
}

/** Declares a [JsonFieldSet]. */
fun jsonFields(block: JsonFieldSet.() -> Unit): JsonFieldSet = JsonFieldSet().apply(block)
