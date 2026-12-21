package com.example.ui.theme

import android.content.Context
import com.example.data.model.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val THEME_PREFS_NAME = "allenamente_global_theme_prefs"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_APP_THEME = "app_theme"
private const val KEY_GENERATIONAL_PRESET = "generational_preset"
private const val KEY_DYNAMIC_COLOR = "use_dynamic_color"

enum class ThemeMode(val labelIt: String) {
    SYSTEM("Sistema"),
    LIGHT("Chiaro"),
    DARK("Scuro");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class GenerationalPreset(
    val labelIt: String,
    val subtitleIt: String,
    val fontScale: Float,
    val highContrastBorders: Boolean,
    val preferZenDefault: Boolean
) {
    STANDARD(
        labelIt = "Standard",
        subtitleIt = "Equilibrio tra ritmo e chiarezza",
        fontScale = 1.0f,
        highContrastBorders = false,
        preferZenDefault = false
    ),
    STUDENT(
        labelIt = "Studente",
        subtitleIt = "Sessioni lampo pre-studio e memoria attiva",
        fontScale = 1.0f,
        highContrastBorders = false,
        preferZenDefault = false
    ),
    PROFESSIONAL(
        labelIt = "Lavoratore",
        subtitleIt = "Focus in pausa e decompressione serale",
        fontScale = 1.0f,
        highContrastBorders = false,
        preferZenDefault = false
    ),
    SENIOR(
        labelIt = "Over 65 • Mente Agile",
        subtitleIt = "Testo +16%, contrasto nitido e Flusso Zen",
        fontScale = 1.16f,
        highContrastBorders = true,
        preferZenDefault = true
    );

    companion object {
        fun fromRaw(raw: String?): GenerationalPreset =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

data class GlobalThemeState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appTheme: AppTheme = AppTheme.ZEN_PEBBLE,
    val preset: GenerationalPreset = GenerationalPreset.STANDARD,
    val useDynamicColor: Boolean = false
) {
    fun resolveDark(systemInDarkTheme: Boolean): Boolean = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemInDarkTheme
    }
}

/**
 * Global, persisted theme and appearance manager shared across all screens (including pre-auth
 * screens and legal center). Drives Material 3 Light/Dark color schemes, visual style palettes,
 * optional Material You wallpaper colors (Android 12+), and generational accessibility scaling.
 */
class GlobalThemeManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(THEME_PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        GlobalThemeState(
            themeMode = ThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, null)),
            appTheme = AppTheme.fromRaw(prefs.getString(KEY_APP_THEME, null)),
            preset = GenerationalPreset.fromRaw(prefs.getString(KEY_GENERATIONAL_PRESET, null)),
            useDynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        )
    )
    val state: StateFlow<GlobalThemeState> = _state.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _state.update { it.copy(themeMode = mode) }
    }

    fun toggleLightDark(isCurrentlyDark: Boolean) {
        val next = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setAppTheme(theme: AppTheme, autoSwitchDarkIfObsidian: Boolean = true) {
        val editor = prefs.edit()
            .putString(KEY_APP_THEME, theme.name)
            .putBoolean(KEY_DYNAMIC_COLOR, false)
        val nextMode = if (autoSwitchDarkIfObsidian && theme == AppTheme.OBSIDIAN_DARK) {
            editor.putString(KEY_THEME_MODE, ThemeMode.DARK.name)
            ThemeMode.DARK
        } else {
            _state.value.themeMode
        }
        editor.apply()
        _state.update { it.copy(appTheme = theme, themeMode = nextMode, useDynamicColor = false) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _state.update { it.copy(useDynamicColor = enabled) }
    }

    fun syncProfileTheme(theme: AppTheme) {
        if (_state.value.appTheme != theme) {
            prefs.edit().putString(KEY_APP_THEME, theme.name).apply()
            _state.update { it.copy(appTheme = theme) }
        }
    }

    fun setPreset(preset: GenerationalPreset) {
        prefs.edit().putString(KEY_GENERATIONAL_PRESET, preset.name).apply()
        _state.update { it.copy(preset = preset) }
    }

    companion object {
        @Volatile
        private var instance: GlobalThemeManager? = null

        fun getInstance(context: Context): GlobalThemeManager =
            instance ?: synchronized(this) {
                instance ?: GlobalThemeManager(context.applicationContext).also { instance = it }
            }
    }
}
