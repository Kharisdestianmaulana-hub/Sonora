package com.sonora.music.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.data.local.entity.PlaylistEntity
import com.sonora.music.data.local.entity.PlaylistSongCrossRef
import com.sonora.music.data.local.entity.PlaylistWithSongs
import com.sonora.music.data.local.entity.SearchHistoryEntity
import com.sonora.music.data.local.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SonoraDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(song: SongEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSongsIfAbsent(songs: List<SongEntity>)

    @Query("SELECT * FROM songs WHERE videoId = :videoId LIMIT 1")
    suspend fun getSongById(videoId: String): SongEntity?

    @Query("SELECT * FROM songs WHERE isLiked = 1 ORDER BY title ASC")
    fun observeLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDownloaded = 1 ORDER BY title ASC")
    fun observeDownloadedSongs(): Flow<List<SongEntity>>

    @Query("UPDATE songs SET isLiked = :liked WHERE videoId = :videoId")
    suspend fun updateLikeStatus(videoId: String, liked: Boolean)

    @Query("UPDATE songs SET isDownloaded = :downloaded, localFilePath = :localPath WHERE videoId = :videoId")
    suspend fun updateDownloadStatus(videoId: String, downloaded: Boolean, localPath: String?)

    @Query("DELETE FROM songs WHERE videoId = :videoId")
    suspend fun deleteSongById(videoId: String)

    @Query("UPDATE songs SET lastPlayedAt = :playedAt WHERE videoId = :videoId")
    suspend fun updateLastPlayedAt(videoId: String, playedAt: Long)

    @Query("SELECT * FROM songs WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 30): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongRefs(refs: List<PlaylistSongCrossRef>)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun getMaxPlaylistPosition(playlistId: String): Int

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND videoId = :videoId")
    suspend fun removeSongFromPlaylist(playlistId: String, videoId: String)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongRefs(playlistId: String)

    @Transaction
    suspend fun replacePlaylistSongs(playlistId: String, songs: List<SongEntity>) {
        insertSongsIfAbsent(songs)
        clearPlaylistSongRefs(playlistId)
        val refs = songs.mapIndexed { idx, song ->
            PlaylistSongCrossRef(playlistId = playlistId, videoId = song.videoId, position = idx)
        }
        insertPlaylistSongRefs(refs)
    }

    @Query("DELETE FROM playlists WHERE playlistId = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistsWithSongs(): Flow<List<PlaylistWithSongs>>

    @Transaction
    @Query("SELECT * FROM playlists WHERE playlistId = :playlistId LIMIT 1")
    suspend fun getPlaylistWithSongs(playlistId: String): PlaylistWithSongs?

    @Query(
        """
        SELECT songs.* FROM songs
        INNER JOIN playlist_song_cross_ref ON songs.videoId = playlist_song_cross_ref.videoId
        WHERE playlist_song_cross_ref.playlistId = :playlistId
        ORDER BY playlist_song_cross_ref.position ASC
        """
    )
    suspend fun getPlaylistSongsOrdered(playlistId: String): List<SongEntity>

    @Query("SELECT query FROM search_history ORDER BY timestamp DESC LIMIT 20")
    fun observeSearchHistory(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchHistory(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Insert
    suspend fun insertListeningEvent(event: ListeningEventEntity)

    @Insert
    suspend fun insertListeningEvents(events: List<ListeningEventEntity>)

    @Query("SELECT * FROM listening_events ORDER BY startedAt DESC")
    fun observeListeningEvents(): Flow<List<ListeningEventEntity>>

    @Query("DELETE FROM listening_events")
    suspend fun clearListeningEvents()

    @Query("SELECT * FROM songs")
    suspend fun getAllSongsSnapshot(): List<SongEntity>

    @Transaction
    @Query("SELECT * FROM playlists")
    suspend fun getAllPlaylistsWithSongsSnapshot(): List<PlaylistWithSongs>

    @Query("SELECT * FROM search_history")
    suspend fun getAllSearchHistorySnapshot(): List<SearchHistoryEntity>

    @Query("SELECT * FROM listening_events")
    suspend fun getAllListeningEventsSnapshot(): List<ListeningEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistoryEntries(entries: List<SearchHistoryEntity>)
}
