package com.yiyu.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val DEFAULT_THEME_MODE = "system"
private val VALID_THEME_MODES = setOf("system", "light", "dark")

fun normalizeThemeMode(raw: String?): String =
    if (raw in VALID_THEME_MODES) raw!! else DEFAULT_THEME_MODE

data class AppSettings(
    val themeMode: String = DEFAULT_THEME_MODE,
    val accentIndex: Int = 0,
    val glassLevel: Int = 2,
    val motionReduced: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val festivalCards: Boolean = true,
    val matchTeamFilter: Set<String> = emptySet(),
    val autoCheckUpdate: Boolean = true,
    val ignoredUpdateVersionName: String = "",
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("hujrs_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read(): AppSettings = AppSettings(
        themeMode = normalizeThemeMode(prefs.getString("themeMode", DEFAULT_THEME_MODE)),
        accentIndex = prefs.getInt("accentIndex", 0).coerceIn(0, 4),
        glassLevel = prefs.getInt("glassLevel", 2).coerceIn(0, 4),
        motionReduced = prefs.getBoolean("motionReduced", false),
        disclaimerAccepted = prefs.getBoolean("disclaimerAccepted", false),
        festivalCards = prefs.getBoolean("festivalCards", true),
        matchTeamFilter = prefs.getStringSet("matchTeamFilter", emptySet())?.toSet() ?: emptySet(),
        autoCheckUpdate = prefs.getBoolean("autoCheckUpdate", true),
        ignoredUpdateVersionName = prefs.getString("ignoredUpdateVersionName", "") ?: "",
    )

    private fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("themeMode", next.themeMode)
            .putInt("accentIndex", next.accentIndex)
            .putInt("glassLevel", next.glassLevel)
            .putBoolean("motionReduced", next.motionReduced)
            .putBoolean("disclaimerAccepted", next.disclaimerAccepted)
            .putBoolean("festivalCards", next.festivalCards)
            .putStringSet("matchTeamFilter", next.matchTeamFilter.toSet())
            .putBoolean("autoCheckUpdate", next.autoCheckUpdate)
            .putString("ignoredUpdateVersionName", next.ignoredUpdateVersionName)
            .apply()
    }

    fun setThemeMode(mode: String) {
        if (mode in VALID_THEME_MODES) update { it.copy(themeMode = mode) }
    }
    fun setAccentIndex(index: Int) = update { it.copy(accentIndex = index.coerceIn(0, 4)) }
    fun setGlassLevel(level: Int) = update { it.copy(glassLevel = level.coerceIn(0, 4)) }
    fun setMotionReduced(reduced: Boolean) = update { it.copy(motionReduced = reduced) }
    fun setFestivalCards(enabled: Boolean) = update { it.copy(festivalCards = enabled) }
    fun setMatchTeamFilter(keys: Set<String>) = update { it.copy(matchTeamFilter = keys.toSet()) }
    fun acceptDisclaimer() = update { it.copy(disclaimerAccepted = true) }
    fun setAutoCheckUpdate(enabled: Boolean) = update { it.copy(autoCheckUpdate = enabled) }
    fun ignoreUpdateVersionName(versionName: String) = update { it.copy(ignoredUpdateVersionName = versionName) }
}
