package com.dealblink.business.ui.theme

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}

object ThemePreferences {
    private const val PREF_NAME = "business_app_settings"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DARK_MODE_LEGACY = "dark_mode_enabled"

    fun getThemeMode(context: Context): ThemeMode {
        val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val stored = preferences.getString(KEY_THEME_MODE, null)
        if (stored != null) {
            return runCatching { ThemeMode.valueOf(stored) }.getOrDefault(ThemeMode.SYSTEM)
        }
        return if (preferences.contains(KEY_DARK_MODE_LEGACY)) {
            if (preferences.getBoolean(KEY_DARK_MODE_LEGACY, false)) ThemeMode.DARK else ThemeMode.LIGHT
        } else {
            ThemeMode.SYSTEM
        }
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        preferences.edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putBoolean(KEY_DARK_MODE_LEGACY, mode == ThemeMode.DARK)
            .apply()
    }

    fun isDarkModeEnabled(context: Context): Boolean = getThemeMode(context) == ThemeMode.DARK

    fun setDarkModeEnabled(context: Context, enabled: Boolean) {
        setThemeMode(context, if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
    }
}
