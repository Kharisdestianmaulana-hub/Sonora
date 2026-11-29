package com.sonora.music.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class LyricsStyle {
    CLASSIC,
    APPLE_MUSIC,
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val systemDynamicColor: Boolean = false,
    val artworkDynamicColor: Boolean = true,
    val seedColorArgb: Long = 0xFF5C7699L,
    val maxCacheSizeMb: Int = 500,
    val hasCompletedOnboarding: Boolean = false,
    val lyricsStyle: LyricsStyle = LyricsStyle.CLASSIC,
    val analyticsEnabled: Boolean = false,
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val SYSTEM_DYNAMIC_COLOR = booleanPreferencesKey("system_dynamic_color")
        val ARTWORK_DYNAMIC_COLOR = booleanPreferencesKey("artwork_dynamic_color")
        val SEED_COLOR_ARGB = longPreferencesKey("seed_color_argb")
        val MAX_CACHE_SIZE_MB = intPreferencesKey("max_cache_size_mb")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LYRICS_STYLE = stringPreferencesKey("lyrics_style")
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.sonoraDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        val lyricsName = prefs[Keys.LYRICS_STYLE] ?: LyricsStyle.CLASSIC.name
        val lyricsStyle = runCatching { LyricsStyle.valueOf(lyricsName) }.getOrDefault(LyricsStyle.CLASSIC)
        UserSettings(
            themeMode = themeMode,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            systemDynamicColor = prefs[Keys.SYSTEM_DYNAMIC_COLOR] ?: false,
            artworkDynamicColor = prefs[Keys.ARTWORK_DYNAMIC_COLOR] ?: true,
            seedColorArgb = prefs[Keys.SEED_COLOR_ARGB] ?: 0xFF5C7699L,
            maxCacheSizeMb = prefs[Keys.MAX_CACHE_SIZE_MB] ?: 500,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            lyricsStyle = lyricsStyle,
            analyticsEnabled = prefs[Keys.ANALYTICS_ENABLED] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sonoraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setSystemDynamicColor(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.SYSTEM_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setArtworkDynamicColor(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.ARTWORK_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setSeedColor(argb: Long) {
        context.sonoraDataStore.edit { it[Keys.SEED_COLOR_ARGB] = argb }
    }

    suspend fun setMaxCacheSizeMb(sizeMb: Int) {
        context.sonoraDataStore.edit { it[Keys.MAX_CACHE_SIZE_MB] = sizeMb.coerceIn(100, 4096) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sonoraDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLyricsStyle(style: LyricsStyle) {
        context.sonoraDataStore.edit { it[Keys.LYRICS_STYLE] = style.name }
    }

    suspend fun setAnalyticsEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.ANALYTICS_ENABLED] = enabled }
    }
}
