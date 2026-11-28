package com.qrgenie.app

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

enum class ThemeMode { SYSTEM, LIGHT, DARK }

object ThemeManager {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_MODE = "theme_mode"

    fun getCurrentMode(): ThemeMode = when (AppCompatDelegate.getDefaultNightMode()) {
        AppCompatDelegate.MODE_NIGHT_YES -> ThemeMode.DARK
        AppCompatDelegate.MODE_NIGHT_NO -> ThemeMode.LIGHT
        else -> ThemeMode.SYSTEM
    }

    /** Saves the user's choice and applies it. */
    fun selectMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_MODE, mode.name).apply()
        applyMode(mode)
    }

    /** AppCompatDelegate forgets the night mode when the process ends, so re-apply it on launch. */
    fun applySavedMode(context: Context) {
        val saved = prefs(context).getString(KEY_MODE, null)
        applyMode(ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM)
    }

    private fun applyMode(mode: ThemeMode) {
        val nightMode = when (mode) {
            ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

class QRGenieApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeManager.applySavedMode(this)
    }
}
