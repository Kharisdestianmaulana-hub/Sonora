package com.sonora.music.data.local

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.domain.model.Song
import com.sonora.music.util.SonoraLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LocalDeleteResult {
    data object Deleted : LocalDeleteResult
    data class NeedsConfirmation(val intentSender: IntentSender) : LocalDeleteResult
    data class Failed(val message: String) : LocalDeleteResult
}

/**
 * Memindai file audio lokal (MP3, M4A, FLAC, AAC, OGG, WAV) dari MediaStore perangkat
 * dan menyimpannya ke Room dengan `localFilePath` agar bisa diputar langsung oleh ExoPlayer.
 */
@Singleton
class LocalAudioScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: SonoraDao,
) {
    fun requiredPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, requiredPermission()) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun scanLocalAudio(): List<Song> = withContext(Dispatchers.IO) {
        if (!hasAudioPermission()) return@withContext emptyList()

        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.IS_MUSIC,
            pathColumn,
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf("30000")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val excludedPathKeywords = listOf(
            "whatsapp",
            "telegram",
            "recordings",
            "voice recorder",
            "soundrecorder",
            "sound_recorder",
            "/call",
            "call recordings",
            "alarms",
            "notifications",
            "ringtones",
            "downloads/sonora",
            "download/sonora",
        )
        val waAudioRegex = Regex("""^(aud|ptt)-\d{6,}-wa\d+""", RegexOption.IGNORE_CASE)
        val phoneRecordingRegex = Regex("""^\d{8,}[\s_-]\d{4,}""")

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val isMusicCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
                val pathCol = cursor.getColumnIndex(pathColumn)

                val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val isMusic = cursor.getInt(isMusicCol)
                    if (isMusic == 0) continue

                    val mime = cursor.getString(mimeCol)?.lowercase().orEmpty()
                    val isSupportedMime = mime.contains("mpeg") ||
                        mime.contains("mp3") ||
                        mime.contains("mp4") ||
                        mime.contains("m4a") ||
                        mime.contains("aac") ||
                        mime.contains("flac") ||
                        mime.contains("ogg") ||
                        mime.contains("wav") ||
                        mime.startsWith("audio/")

                    if (!isSupportedMime) continue

                    val relPath = if (pathCol >= 0) cursor.getString(pathCol)?.lowercase().orEmpty() else ""
                    if (excludedPathKeywords.any { relPath.contains(it) }) continue

                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: continue
                    val displayName = if (displayNameCol >= 0) {
                        cursor.getString(displayNameCol).orEmpty()
                    } else {
                        ""
                    }
                    if (waAudioRegex.containsMatchIn(title) || waAudioRegex.containsMatchIn(displayName)) continue
                    if (phoneRecordingRegex.containsMatchIn(title) || phoneRecordingRegex.containsMatchIn(displayName)) continue

                    val id = cursor.getLong(idCol)
                    val rawArtist = cursor.getString(artistCol)?.takeIf {
                        it.isNotBlank() && it != "<unknown>"
                    } ?: "Artis Tidak Diketahui"
                    val album = cursor.getString(albumCol)?.takeIf {
                        it.isNotBlank() && it != "<unknown>"
                    }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else {
                        null
                    }

                    songs += Song(
                        videoId = "local_$id",
                        title = title,
                        artist = rawArtist,
                        album = album,
                        durationMs = durationMs,
                        thumbnailUrl = albumArtUri,
                        isLiked = false,
                        isDownloaded = false,
                        localFilePath = contentUri.toString(),
                    )
                }
            }
        }.onFailure { err ->
            SonoraLogger.log("LocalAudioScanner", "Gagal memindai audio lokal: ${err.message}")
        }

        if (songs.isNotEmpty()) {
            runCatching {
                dao.insertSongsIfAbsent(songs.map { it.toEntity() })
            }
        }
        songs
    }

    suspend fun deleteLocalAudio(song: Song): LocalDeleteResult = withContext(Dispatchers.IO) {
        val rawUri = song.localFilePath ?: return@withContext LocalDeleteResult.Failed("Lokasi file tidak ditemukan")
        val uri = Uri.parse(rawUri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                LocalDeleteResult.NeedsConfirmation(pendingIntent.intentSender)
            }.getOrElse { err ->
                LocalDeleteResult.Failed(err.localizedMessage ?: "Gagal menyiapkan penghapusan file")
            }
        }

        try {
            val rows = context.contentResolver.delete(uri, null, null)
            if (rows > 0) {
                dao.deleteSongById(song.videoId)
                LocalDeleteResult.Deleted
            } else {
                LocalDeleteResult.Failed("File tidak ditemukan atau sudah terhapus")
            }
        } catch (securityException: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                securityException is RecoverableSecurityException
            ) {
                LocalDeleteResult.NeedsConfirmation(securityException.userAction.actionIntent.intentSender)
            } else {
                LocalDeleteResult.Failed("Izin hapus file ditolak oleh sistem")
            }
        } catch (err: Throwable) {
            LocalDeleteResult.Failed(err.localizedMessage ?: "Gagal menghapus file audio")
        }
    }

    suspend fun removeDeletedLocalSongFromDb(videoId: String) = withContext(Dispatchers.IO) {
        dao.deleteSongById(videoId)
    }
}
