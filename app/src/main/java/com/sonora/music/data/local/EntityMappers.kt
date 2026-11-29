package com.sonora.music.data.local

import com.sonora.music.data.local.entity.PlaylistWithSongs
import com.sonora.music.data.local.entity.SongEntity
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.PlaylistSource
import com.sonora.music.domain.model.Song

fun SongEntity.toDomain(): Song = Song(
    videoId = videoId,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    thumbnailUrl = thumbnailUrl,
    isLiked = isLiked,
    isDownloaded = isDownloaded,
    localFilePath = localFilePath,
)

fun Song.toEntity(): SongEntity = SongEntity(
    videoId = videoId,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    thumbnailUrl = thumbnailUrl,
    isLiked = isLiked,
    isDownloaded = isDownloaded,
    localFilePath = localFilePath,
)

fun PlaylistWithSongs.toDomain(): Playlist = Playlist(
    playlistId = playlist.playlistId,
    name = playlist.name,
    source = runCatching { PlaylistSource.valueOf(playlist.source) }.getOrDefault(PlaylistSource.LOCAL),
    externalId = playlist.externalId,
    coverUrl = playlist.coverUrl,
    createdAt = playlist.createdAt,
    songs = songs.map { it.toDomain() },
)
