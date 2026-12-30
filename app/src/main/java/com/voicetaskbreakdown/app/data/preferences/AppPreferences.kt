package com.voicetaskbreakdown.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.voicetaskbreakdown.app.domain.breakdown.HybridTaskBreakdownService
import com.voicetaskbreakdown.app.ui.theme.AppearanceSettings
import com.voicetaskbreakdown.app.ui.theme.ColorThemePreset
import com.voicetaskbreakdown.app.ui.theme.FontSizePreset
import com.voicetaskbreakdown.app.ui.theme.SurfaceMode

interface SettingsStore {
    var geminiApiKey: String
    var geminiModel: String
    fun loadAppearance(): AppearanceSettings
    fun saveAppearance(settings: AppearanceSettings)
}

/**
 * Local settings store for optional Gemini API configuration and customizable UI appearance.
 * API keys are entered by the user in Settings and never hardcoded.
 */
class AppPreferences(context: Context) : SettingsStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_GEMINI_API_KEY, value.trim()).apply()
        }

    override var geminiModel: String
        get() = prefs.getString(KEY_GEMINI_MODEL, HybridTaskBreakdownService.DEFAULT_GEMINI_MODEL)
            ?: HybridTaskBreakdownService.DEFAULT_GEMINI_MODEL
        set(value) {
            val clean = value.trim().ifEmpty { HybridTaskBreakdownService.DEFAULT_GEMINI_MODEL }
            prefs.edit().putString(KEY_GEMINI_MODEL, clean).apply()
        }

    override fun loadAppearance(): AppearanceSettings {
        return AppearanceSettings(
            fontSize = FontSizePreset.fromStored(prefs.getString(KEY_FONT_SIZE, null)),
            colorTheme = ColorThemePreset.fromStored(prefs.getString(KEY_COLOR_THEME, null)),
            surfaceMode = SurfaceMode.fromStored(prefs.getString(KEY_SURFACE_MODE, null))
        )
    }

    override fun saveAppearance(settings: AppearanceSettings) {
        prefs.edit()
            .putString(KEY_FONT_SIZE, settings.fontSize.name)
            .putString(KEY_COLOR_THEME, settings.colorTheme.name)
            .putString(KEY_SURFACE_MODE, settings.surfaceMode.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "voice_task_breakdown_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_FONT_SIZE = "ui_font_size"
        private const val KEY_COLOR_THEME = "ui_color_theme"
        private const val KEY_SURFACE_MODE = "ui_surface_mode"
    }
}
