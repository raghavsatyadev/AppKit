package io.github.raghavsatyadev.appkit.nav

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.write
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Non-Android (`jvmMain` / `iosMain`) `NavType<T>` (`org.jetbrains.androidx.navigation:2.10.0`)
 * for `@Serializable` route fields using pure RFC-3986 UTF-8 percent-encoding.
 */
inline fun <reified T> serializableNavType(
  isNullableAllowed: Boolean = null is T,
  json: Json = DefaultNavJson,
): NavType<T> =
  object : NavType<T>(isNullableAllowed = isNullableAllowed) {
    override fun put(bundle: SavedState, key: String, value: T) {
      bundle.write {
        if (value == null) {
          putNull(key)
        } else {
          putString(key, json.encodeToString(value))
        }
      }
    }

    @Suppress("UNCHECKED_CAST")
    override fun get(bundle: SavedState, key: String): T? {
      val raw = bundle.read { getStringOrNull(key) } ?: return null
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
 * Multi-back-stack top-level tab switch matching Android's `NavHostController.selectTopLevelTab`.
 */
fun NavHostController.selectTopLevelTab(route: Any) {
  navigate(route) {
    val startRoute = graph.findStartDestination().route
    if (startRoute != null) {
      popUpTo(startRoute) { saveState = true }
    } else {
      popUpTo(graph.findStartDestination().id) { saveState = true }
    }
    launchSingleTop = true
    restoreState = true
  }
}
