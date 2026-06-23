package com.comp1786.mhike.utils

import android.content.Context
import android.content.SharedPreferences

object ThemePreferences {
    private const val PREFS_NAME = "theme_preferences"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_VERSION = "theme_version"
    
    enum class ThemeMode {
        SYSTEM,    // Follow system setting
        LIGHT,     // Always light mode
        DARK       // Always dark mode
    }
    
    private fun getSharedPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    fun getThemeMode(context: Context): ThemeMode {
        val prefs = getSharedPreferences(context)
        val modeString = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return try {
            ThemeMode.valueOf(modeString ?: ThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            ThemeMode.SYSTEM
        }
    }
    
    fun getThemeVersion(context: Context): Int {
        val prefs = getSharedPreferences(context)
        return prefs.getInt(KEY_THEME_VERSION, 0)
    }
    
    fun setThemeMode(context: Context, mode: ThemeMode) {
        val prefs = getSharedPreferences(context)
        val currentVersion = prefs.getInt(KEY_THEME_VERSION, 0)
        prefs.edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putInt(KEY_THEME_VERSION, currentVersion + 1)
            .apply()
    }
    
    fun shouldUseDarkTheme(context: Context, isSystemInDarkTheme: Boolean): Boolean {
        return when (getThemeMode(context)) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> isSystemInDarkTheme
        }
    }
}

