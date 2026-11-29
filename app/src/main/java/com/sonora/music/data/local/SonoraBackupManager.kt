package com.sonora.music.data.local

import android.content.Context
import android.net.Uri
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.data.local.entity.PlaylistEntity
import com.sonora.music.data.local.entity.SearchHistoryEntity
import com.sonora.music.data.local.entity.SongEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SonoraBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: BackupSettings = BackupSettings(),
    val songs: List<BackupSong> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val searchHistory: List<BackupSearchHistory> = emptyList(),
    val listeningEvents: List<BackupListeningEvent> = emptyList(),
)

@Serializable
data class BackupSettings(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val amoledBlack: Boolean = false,
    val systemDynamicColor: Boolean = false,
    val artworkDynamicColor: Boolean = true,
    val seedColorArgb: Long = 0xFF5C7699L,
    val maxCacheSizeMb: Int = 500,
    val lyricsStyle: String = LyricsStyle.CLASSIC.name,
    val analyticsEnabled: Boolean = false,
)

@Serializable
data class BackupSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
    val isLiked: Boolean = false,
    val lastPlayedAt: Long? = null,
)

@Serializable
data class BackupPlaylist(
    val playlistId: String,
    val name: String,
    val source: String,
    val externalId: String? = null,
    val coverUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val songVideoIds: List<String> = emptyList(),
)

@Serializable
data class BackupSearchHistory(
    val query: String,
    val timestamp: Long,
)

@Serializable
data class BackupListeningEvent(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String? = null,
    val playedDurationMs: Long,
    val songDurationMs: Long,
    val completed: Boolean,
    val startedAt: Long,
)

data class BackupSummary(
    val playlistCount: Int,
    val likedSongCount: Int,
    val listeningEventCount: Int,
)

/**
 * Exports and restores local Sonora data (playlists, liked songs, listening analytics,
 * search history, and appearance settings) without storing any login cookies/credentials.
 */
@Singleton
class SonoraBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: SonoraDao,
    private val settingsDataStore: SettingsDataStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = settingsDataStore.settingsFlow.first()
            val songs = dao.getAllSongsSnapshot()
            val playlistsWithSongs = dao.getAllPlaylistsWithSongsSnapshot()
            val searchHistory = dao.getAllSearchHistorySnapshot()
            val listeningEvents = dao.getAllListeningEventsSnapshot()

            val payload = SonoraBackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                settings = BackupSettings(
                    themeMode = currentSettings.themeMode.name,
                    amoledBlack = currentSettings.amoledBlack,
                    systemDynamicColor = currentSettings.systemDynamicColor,
                    artworkDynamicColor = currentSettings.artworkDynamicColor,
                    seedColorArgb = currentSettings.seedColorArgb,
                    maxCacheSizeMb = currentSettings.maxCacheSizeMb,
                    lyricsStyle = currentSettings.lyricsStyle.name,
                    analyticsEnabled = currentSettings.analyticsEnabled,
                ),
                songs = songs.map { song ->
                    BackupSong(
                        videoId = song.videoId,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        durationMs = song.durationMs,
                        thumbnailUrl = song.thumbnailUrl,
                        isLiked = song.isLiked,
                        lastPlayedAt = song.lastPlayedAt,
                    )
                },
                playlists = playlistsWithSongs.map { item ->
                    BackupPlaylist(
                        playlistId = item.playlist.playlistId,
                        name = item.playlist.name,
                        source = item.playlist.source,
                        externalId = item.playlist.externalId,
                        coverUrl = item.playlist.coverUrl,
                        createdAt = item.playlist.createdAt,
                        songVideoIds = item.songs.map { it.videoId },
                    )
                },
                searchHistory = searchHistory.map {
                    BackupSearchHistory(query = it.query, timestamp = it.timestamp)
                },
                listeningEvents = listeningEvents.map {
                    BackupListeningEvent(
                        videoId = it.videoId,
                        title = it.title,
                        artist = it.artist,
                        thumbnailUrl = it.thumbnailUrl,
                        playedDurationMs = it.playedDurationMs,
                        songDurationMs = it.songDurationMs,
                        completed = it.completed,
                        startedAt = it.startedAt,
                    )
                },
            )

            val encoded = json.encodeToString(SonoraBackupPayload.serializer(), payload)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(encoded.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Gagal membuka lokasi penyimpanan backup")

            BackupSummary(
                playlistCount = payload.playlists.size,
                likedSongCount = payload.songs.count { it.isLiked },
                listeningEventCount = payload.listeningEvents.size,
            )
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            } ?: error("Gagal membaca file backup")

            val payload = json.decodeFromString(SonoraBackupPayload.serializer(), raw)

            val restoredTheme = runCatching { ThemeMode.valueOf(payload.settings.themeMode) }
                .getOrDefault(ThemeMode.SYSTEM)
            val restoredLyrics = runCatching { LyricsStyle.valueOf(payload.settings.lyricsStyle) }
                .getOrDefault(LyricsStyle.CLASSIC)

            settingsDataStore.setThemeMode(restoredTheme)
            settingsDataStore.setAmoledBlack(payload.settings.amoledBlack)
            settingsDataStore.setSystemDynamicColor(payload.settings.systemDynamicColor)
            settingsDataStore.setArtworkDynamicColor(payload.settings.artworkDynamicColor)
            settingsDataStore.setSeedColor(payload.settings.seedColorArgb)
            settingsDataStore.setMaxCacheSizeMb(payload.settings.maxCacheSizeMb)
            settingsDataStore.setLyricsStyle(restoredLyrics)
            settingsDataStore.setAnalyticsEnabled(payload.settings.analyticsEnabled)

            val songEntities = payload.songs.map { song ->
                SongEntity(
                    videoId = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationMs = song.durationMs,
                    thumbnailUrl = song.thumbnailUrl,
                    isLiked = song.isLiked,
                    isDownloaded = false,
                    localFilePath = null,
                    lastPlayedAt = song.lastPlayedAt,
                )
            }
            if (songEntities.isNotEmpty()) {
                dao.insertSongsIfAbsent(songEntities)
                songEntities.filter { it.isLiked }.forEach { liked ->
                    dao.updateLikeStatus(liked.videoId, true)
                }
            }

            val songById = songEntities.associateBy { it.videoId }
            payload.playlists.forEach { playlist ->
                dao.upsertPlaylist(
                    PlaylistEntity(
                        playlistId = playlist.playlistId,
                        name = playlist.name,
                        source = playlist.source,
                        externalId = playlist.externalId,
                        coverUrl = playlist.coverUrl,
                        createdAt = playlist.createdAt,
                    ),
                )
                val playlistSongs = playlist.songVideoIds.mapNotNull { songById[it] }
                if (playlistSongs.isNotEmpty()) {
                    dao.replacePlaylistSongs(playlist.playlistId, playlistSongs)
                }
            }

            if (payload.searchHistory.isNotEmpty()) {
                dao.insertSearchHistoryEntries(
                    payload.searchHistory.map {
                        SearchHistoryEntity(query = it.query, timestamp = it.timestamp)
                    },
                )
            }

            val existingKeys = dao.getAllListeningEventsSnapshot()
                .mapTo(HashSet()) { it.videoId to it.startedAt }
            val newEvents = payload.listeningEvents
                .filter { (it.videoId to it.startedAt) !in existingKeys }
                .map {
                    ListeningEventEntity(
                        videoId = it.videoId,
                        title = it.title,
                        artist = it.artist,
                        thumbnailUrl = it.thumbnailUrl,
                        playedDurationMs = it.playedDurationMs,
                        songDurationMs = it.songDurationMs,
                        completed = it.completed,
                        startedAt = it.startedAt,
                    )
                }
            if (newEvents.isNotEmpty()) {
                dao.insertListeningEvents(newEvents)
            }

            BackupSummary(
                playlistCount = payload.playlists.size,
                likedSongCount = payload.songs.count { it.isLiked },
                listeningEventCount = payload.listeningEvents.size,
            )
        }
    }
}
