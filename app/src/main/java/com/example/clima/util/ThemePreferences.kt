package com.example.clima.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemePreferences {
    const val AUTO = 0
    const val LIGHT = 1
    const val DARK = 2

    private const val PREFS_NAME = "clima_preferences"
    private const val KEY_THEME_MODE = "theme_mode"

    fun getMode(context: Context): Int = context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getInt(KEY_THEME_MODE, AUTO)

    fun setMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_MODE, mode)
            .apply()
    }

    fun apply(context: Context) {
        val nightMode = when (getMode(context)) {
            LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }
}
