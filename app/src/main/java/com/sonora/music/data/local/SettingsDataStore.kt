package com.sonora.music.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    val crossfadeEnabled: Boolean = false,
    val crossfadeDurationSec: Int = 4,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: String = "Flat",
    val equalizerBandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val loudnessGainLevel: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val skipIntervalSec: Int = 10,
    val lyricsOffsetMs: Long = 0L,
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
        val CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        val CROSSFADE_DURATION_SEC = intPreferencesKey("crossfade_duration_sec")
        val EQUALIZER_ENABLED = booleanPreferencesKey("equalizer_enabled")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val EQUALIZER_BAND_LEVELS = stringPreferencesKey("equalizer_band_levels")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val LOUDNESS_GAIN_LEVEL = intPreferencesKey("loudness_gain_level")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val SKIP_INTERVAL_SEC = intPreferencesKey("skip_interval_sec")
        val LYRICS_OFFSET_MS = longPreferencesKey("lyrics_offset_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.sonoraDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        val lyricsName = prefs[Keys.LYRICS_STYLE] ?: LyricsStyle.CLASSIC.name
        val lyricsStyle = runCatching { LyricsStyle.valueOf(lyricsName) }.getOrDefault(LyricsStyle.CLASSIC)
        val rawBands = prefs[Keys.EQUALIZER_BAND_LEVELS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.take(5)
            ?.takeIf { it.size == 5 }
            ?: listOf(0, 0, 0, 0, 0)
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
            crossfadeEnabled = prefs[Keys.CROSSFADE_ENABLED] ?: false,
            crossfadeDurationSec = (prefs[Keys.CROSSFADE_DURATION_SEC] ?: 4).coerceIn(2, 12),
            equalizerEnabled = prefs[Keys.EQUALIZER_ENABLED] ?: false,
            equalizerPreset = prefs[Keys.EQUALIZER_PRESET] ?: "Flat",
            equalizerBandLevels = rawBands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST_STRENGTH] ?: 0).coerceIn(0, 1000),
            loudnessGainLevel = (prefs[Keys.LOUDNESS_GAIN_LEVEL] ?: 0).coerceIn(0, 1000),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            playbackPitch = (prefs[Keys.PLAYBACK_PITCH] ?: 1.0f).coerceIn(0.5f, 1.5f),
            skipIntervalSec = if ((prefs[Keys.SKIP_INTERVAL_SEC] ?: 10) == 5) 5 else 10,
            lyricsOffsetMs = (prefs[Keys.LYRICS_OFFSET_MS] ?: 0L).coerceIn(-3_000L, 3_000L),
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

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.CROSSFADE_ENABLED] = enabled }
    }

    suspend fun setCrossfadeDurationSec(seconds: Int) {
        context.sonoraDataStore.edit { it[Keys.CROSSFADE_DURATION_SEC] = seconds.coerceIn(2, 12) }
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.EQUALIZER_ENABLED] = enabled }
    }

    suspend fun setEqualizerPreset(preset: String, bandLevels: List<Int>) {
        context.sonoraDataStore.edit {
            it[Keys.EQUALIZER_PRESET] = preset
            it[Keys.EQUALIZER_BAND_LEVELS] = bandLevels.take(5).joinToString(",")
        }
    }

    suspend fun setEqualizerBandLevels(bandLevels: List<Int>) {
        context.sonoraDataStore.edit {
            it[Keys.EQUALIZER_PRESET] = "Custom"
            it[Keys.EQUALIZER_BAND_LEVELS] = bandLevels.take(5).joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.sonoraDataStore.edit { it[Keys.BASS_BOOST_STRENGTH] = strength.coerceIn(0, 1000) }
    }

    suspend fun setLoudnessGainLevel(level: Int) {
        context.sonoraDataStore.edit { it[Keys.LOUDNESS_GAIN_LEVEL] = level.coerceIn(0, 1000) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.sonoraDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setPlaybackPitch(pitch: Float) {
        context.sonoraDataStore.edit { it[Keys.PLAYBACK_PITCH] = pitch.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setSkipIntervalSec(seconds: Int) {
        context.sonoraDataStore.edit { it[Keys.SKIP_INTERVAL_SEC] = if (seconds == 5) 5 else 10 }
    }

    suspend fun setLyricsOffsetMs(offsetMs: Long) {
        context.sonoraDataStore.edit { it[Keys.LYRICS_OFFSET_MS] = offsetMs.coerceIn(-3_000L, 3_000L) }
    }

    suspend fun resetAudioEffects() {
        context.sonoraDataStore.edit {
            it[Keys.EQUALIZER_ENABLED] = false
            it[Keys.EQUALIZER_PRESET] = "Flat"
            it[Keys.EQUALIZER_BAND_LEVELS] = "0,0,0,0,0"
            it[Keys.BASS_BOOST_STRENGTH] = 0
            it[Keys.LOUDNESS_GAIN_LEVEL] = 0
            it[Keys.PLAYBACK_SPEED] = 1.0f
            it[Keys.PLAYBACK_PITCH] = 1.0f
        }
    }
}
