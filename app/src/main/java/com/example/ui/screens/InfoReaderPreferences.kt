package com.example.ui.screens

import android.content.Context
import androidx.core.content.edit

object InfoReaderPreferences {
    private const val PREFS_NAME = "buletin_info_reader_prefs"
    private const val KEY_BOLD_TEXT_ENABLED = "info_detail_bold_enabled"
    private const val KEY_FONT_SCALE = "info_detail_font_scale"

    const val MIN_FONT_SCALE = 0.85f
    const val MAX_FONT_SCALE = 1.6f
    const val DEFAULT_FONT_SCALE = 1.0f

    fun isBoldTextEnabled(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BOLD_TEXT_ENABLED, false)
    }

    fun setBoldTextEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_BOLD_TEXT_ENABLED, enabled) }
    }

    fun getFontScale(context: Context): Float {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_FONT_SCALE, DEFAULT_FONT_SCALE)
            .coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    }

    fun setFontScale(context: Context, scale: Float) {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putFloat(KEY_FONT_SCALE, scale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE))
        }
    }
}
