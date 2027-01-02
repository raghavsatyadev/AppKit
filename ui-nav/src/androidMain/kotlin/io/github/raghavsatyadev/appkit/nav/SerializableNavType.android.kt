package io.github.raghavsatyadev.appkit.nav

import android.os.Bundle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Pure Android `androidx.navigation.NavType<T>` (`2.10.2`) for `@Serializable` route fields
 * (data classes, nullable enums, optional previews) using RFC-3986 UTF-8 percent-encoding.
 */
inline fun <reified T> serializableNavType(
  isNullableAllowed: Boolean = null is T,
  json: Json = DefaultNavJson,
): NavType<T> =
  object : NavType<T>(isNullableAllowed = isNullableAllowed) {
    override fun put(bundle: Bundle, key: String, value: T) {
      if (value == null) {
        bundle.putString(key, null)
      } else {
        bundle.putString(key, json.encodeToString(value))
      }
    }

    @Suppress("UNCHECKED_CAST")
    override fun get(bundle: Bundle, key: String): T? {
      val raw = bundle.getString(key) ?: return null
      if (isNullableAllowed && raw == NULL_NAV_SENTINEL) return null
      return json.decodeFromString<T>(raw)
    }

    @Suppress("UNCHECKED_CAST")
    override fun parseValue(value: String): T {
      val decoded = decodeNavComponent(value)
      if (isNullableAllowed && (decoded == NULL_NAV_SENTINEL || decoded == "null")) {
        return null as T
      }
      return json.decodeFromString<T>(decoded)
    }

    override fun serializeAsValue(value: T): String =
      if (value == null) NULL_NAV_SENTINEL else encodeNavComponent(json.encodeToString(value))
  }

/**
 * Standard Jetpack Navigation multi-back-stack top-level tab switch: saves & restores per-tab back
 * stacks and pops cleanly back to `graph.findStartDestination()` under predictive back.
 */
fun NavHostController.selectTopLevelTab(route: Any) {
  navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
  }
}
