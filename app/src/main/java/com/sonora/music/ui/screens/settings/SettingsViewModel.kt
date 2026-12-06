package com.sonora.music.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.LyricsStyle
import com.sonora.music.data.local.SecureSessionStore
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.SonoraBackupManager
import com.sonora.music.data.local.ThemeMode
import com.sonora.music.data.local.UserSettings
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.util.SonoraLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val sessionStore: SecureSessionStore,
    private val repository: MusicRepository,
    private val backupManager: SonoraBackupManager,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _hasSpotifySession = MutableStateFlow(sessionStore.getSpotifyCookie() != null)
    val hasSpotifySession: StateFlow<Boolean> = _hasSpotifySession.asStateFlow()

    private val _hasGoogleSession = MutableStateFlow(sessionStore.getGoogleCookie() != null)
    val hasGoogleSession: StateFlow<Boolean> = _hasGoogleSession.asStateFlow()

    private val _googleAccountName = MutableStateFlow(sessionStore.getGoogleAccountName())
    val googleAccountName: StateFlow<String?> = _googleAccountName.asStateFlow()

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    private val _backupRestored = MutableStateFlow(false)
    val backupRestored: StateFlow<Boolean> = _backupRestored.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAmoledBlack(enabled) }
    }

    fun setSystemDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setSystemDynamicColor(enabled) }
    }

    fun setArtworkDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setArtworkDynamicColor(enabled) }
    }

    fun setSeedColor(argb: Long) {
        viewModelScope.launch { settingsDataStore.setSeedColor(argb) }
    }

    fun setMaxCacheSizeMb(sizeMb: Int) {
        viewModelScope.launch { settingsDataStore.setMaxCacheSizeMb(sizeMb) }
    }

    fun setLyricsStyle(style: LyricsStyle) {
        viewModelScope.launch { settingsDataStore.setLyricsStyle(style) }
    }

    fun setAnalyticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAnalyticsEnabled(enabled) }
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setCrossfadeEnabled(enabled) }
    }

    fun setCrossfadeDurationSec(seconds: Int) {
        viewModelScope.launch { settingsDataStore.setCrossfadeDurationSec(seconds) }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setEqualizerEnabled(enabled) }
    }

    fun setEqualizerPreset(preset: String, bandsMb: List<Int>) {
        viewModelScope.launch { settingsDataStore.setEqualizerPreset(preset, bandsMb) }
    }

    fun setEqualizerBandLevel(index: Int, valueMb: Int) {
        val current = settings.value.equalizerBandLevels.toMutableList()
        if (index in current.indices) {
            current[index] = valueMb
            viewModelScope.launch { settingsDataStore.setEqualizerBandLevels(current) }
        }
    }

    fun setBassBoostStrength(strength: Int) {
        viewModelScope.launch { settingsDataStore.setBassBoostStrength(strength) }
    }

    fun setLoudnessGainLevel(level: Int) {
        viewModelScope.launch { settingsDataStore.setLoudnessGainLevel(level) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settingsDataStore.setPlaybackSpeed(speed) }
    }

    fun setPlaybackPitch(pitch: Float) {
        viewModelScope.launch { settingsDataStore.setPlaybackPitch(pitch) }
    }

    fun setSkipIntervalSec(seconds: Int) {
        viewModelScope.launch { settingsDataStore.setSkipIntervalSec(seconds) }
    }

    fun setLyricsOffsetMs(offsetMs: Long) {
        viewModelScope.launch { settingsDataStore.setLyricsOffsetMs(offsetMs) }
    }

    fun resetAudioEffects() {
        viewModelScope.launch { settingsDataStore.resetAudioEffects() }
    }

    fun clearAnalyticsData() {
        viewModelScope.launch { repository.clearListeningEvents() }
    }

    fun saveSpotifyCookie(spDc: String) {
        sessionStore.saveSpotifyCookie(spDc)
        _hasSpotifySession.value = sessionStore.getSpotifyCookie() != null
    }

    fun saveGoogleCookie(cookie: String) {
        sessionStore.saveGoogleCookie(cookie)
        _hasGoogleSession.value = sessionStore.getGoogleCookie() != null
        if (_hasGoogleSession.value) {
            viewModelScope.launch {
                repository.syncYouTubeMusicLibrary()
                _googleAccountName.value = sessionStore.getGoogleAccountName()
            }
        }
    }

    fun clearAllSessions() {
        sessionStore.clearAllSessions()
        _hasSpotifySession.value = false
        _hasGoogleSession.value = false
        _googleAccountName.value = null
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess { summary ->
                    _backupStatus.value =
                        "Backup tersimpan (${summary.playlistCount} playlist, ${summary.likedSongCount} lagu disukai)."
                }
                .onFailure { error ->
                    _backupStatus.value = "Gagal menyimpan backup: ${error.localizedMessage ?: "error"}"
                }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.restoreFromUri(uri)
                .onSuccess { summary ->
                    _backupRestored.value = true
                    _backupStatus.value =
                        "Backup dipulihkan (${summary.playlistCount} playlist, ${summary.likedSongCount} lagu disukai, ${summary.listeningEventCount} riwayat)."
                }
                .onFailure { error ->
                    _backupStatus.value = "Gagal memulihkan backup: ${error.localizedMessage ?: "file tidak valid"}"
                }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
    }

    fun getRedactedDiagnosticLogs(): String = SonoraLogger.exportLogs().ifBlank { "Belum ada log diagnostik." }
}
