package com.example.data

import android.content.Context
import com.example.domain.AngleUnit

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "calculator_preferences",
        Context.MODE_PRIVATE,
    )

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getAngleUnit(): AngleUnit {
        val raw = prefs.getString(KEY_ANGLE_UNIT, AngleUnit.DEG.name)
        return AngleUnit.entries.firstOrNull { it.name == raw } ?: AngleUnit.DEG
    }

    fun setAngleUnit(unit: AngleUnit) {
        prefs.edit().putString(KEY_ANGLE_UNIT, unit.name).apply()
    }

    fun isScientificMode(): Boolean = prefs.getBoolean(KEY_SCIENTIFIC_MODE, false)

    fun setScientificMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCIENTIFIC_MODE, enabled).apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ANGLE_UNIT = "angle_unit"
        private const val KEY_SCIENTIFIC_MODE = "scientific_mode"
    }
}
