package com.sonora.music.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.data.local.entity.PlaylistEntity
import com.sonora.music.data.local.entity.PlaylistSongCrossRef
import com.sonora.music.data.local.entity.SearchHistoryEntity
import com.sonora.music.data.local.entity.SongEntity

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        SearchHistoryEntity::class,
        ListeningEventEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun sonoraDao(): SonoraDao
}
