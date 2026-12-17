package com.example.sikumbangmadu_kader.data

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.util.Locale

object AppPreferences {
    private const val PREFS_NAME = "sikumbang_kader_prefs"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_THEME = "theme_mode"

    // "id" = Bahasa Indonesia, "en" = English
    var languageCode by mutableStateOf("id")
        private set

    // "system" = Ikuti Sistem, "light" = Mode Terang, "dark" = Mode Gelap
    var themeMode by mutableStateOf("system")
        private set

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        languageCode = prefs.getString(KEY_LANGUAGE, "id") ?: "id"
        themeMode = prefs.getString(KEY_THEME, "system") ?: "system"
        applyLocale(context, languageCode)
        initialized = true
    }

    fun setLanguage(context: Context, code: String) {
        languageCode = code
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, code)
            .apply()
        applyLocale(context, code)
    }

    fun setThemeMode(context: Context, mode: String) {
        themeMode = mode
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, mode)
            .apply()
    }

    private fun applyLocale(context: Context, code: String) {
        try {
            val locale = Locale(code)
            Locale.setDefault(locale)
            val config = context.resources.configuration
            config.setLocale(locale)
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        } catch (_: Exception) {}
    }

    val isEnglish: Boolean
        get() = languageCode == "en"

    fun tr(idText: String, enText: String): String =
        if (languageCode == "en") enText else idText

    @Composable
    fun isDarkTheme(): Boolean {
        return when (themeMode) {
            "dark" -> true
            "light" -> false
            else -> isSystemInDarkTheme()
        }
    }

    fun themeLabel(): String {
        return when (themeMode) {
            "dark" -> tr("Mode Gelap", "Dark Mode")
            "light" -> tr("Mode Terang", "Light Mode")
            else -> tr("Ikuti Sistem", "Follow System")
        }
    }

    // Warna Dinamis Gelap / Terang
    @Composable
    fun greenScreenBg(): Color = if (isDarkTheme()) Color(0xFF0B1512) else Color(0xFF206745)

    @Composable
    fun lightScreenBg(): Color = if (isDarkTheme()) Color(0xFF0F172A) else Color(0xFFF4FAF6)

    @Composable
    fun cardBg(): Color = if (isDarkTheme()) Color(0xFF1E293B) else Color.White

    @Composable
    fun cardBorder(): Color = if (isDarkTheme()) Color(0xFF334155) else Color(0xFFE2E8F0)

    @Composable
    fun textPrimary(): Color = if (isDarkTheme()) Color(0xFFF1F5F9) else Color(0xFF1E293B)

    @Composable
    fun textSecondary(): Color = if (isDarkTheme()) Color(0xFF94A3B8) else Color(0xFF64748B)

    @Composable
    fun dividerColor(): Color = if (isDarkTheme()) Color(0xFF334155) else Color(0xFFF1F5F9)

    @Composable
    fun accentGreen(): Color = if (isDarkTheme()) Color(0xFF34D399) else Color(0xFF0D6840)
}
