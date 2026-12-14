package io.github.raghavsatyadev.appkit.theme

/**
 * The app's theme choice. Only two values: every AppKit app picks Dark or Light explicitly and
 * never follows the system, so the toggle always shows the theme the user will get.
 */
enum class AppThemeMode {
  LIGHT,
  DARK;

  /** True for [DARK]. */
  val isDark: Boolean
    get() = this == DARK

  /** The other mode: what a theme toggle switches to. */
  fun toggled(): AppThemeMode = if (this == DARK) LIGHT else DARK

  /** The value to persist; read it back with [fromStorage]. */
  fun toStorage(): String = name

  companion object {
    /** The mode for a dark flag. */
    fun of(dark: Boolean): AppThemeMode = if (dark) DARK else LIGHT

    /**
     * Reads a stored value without ever throwing. Exact names in any case (`"dark"`, `"LIGHT"`)
     * map to their mode; legacy follow-system values (`"SYSTEM"`, `"follow_system"`, `"auto"`),
     * `null`, blanks and unknown strings all fall back to [default].
     */
    fun fromStorage(raw: String?, default: AppThemeMode = DARK): AppThemeMode {
      val value = raw?.trim()?.lowercase() ?: return default
      return when (value) {
        "dark",
        "night" -> DARK
        "light",
        "day" -> LIGHT
        else -> default
      }
    }
  }
}
