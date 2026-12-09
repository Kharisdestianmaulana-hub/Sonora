package com.sonora.music.data.local

import android.content.Context
import com.sonora.music.domain.model.StreamInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class PersistedStreamEntry(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val expiresAtMs: Long,
)

/**
 * Lightweight disk cache for resolved YouTube audio stream URLs so app restarts
 * reuse still-valid signed URLs (~4-5h TTL) without re-resolving over network.
 */
@Singleton
class StreamUrlDiskCache @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json,
) {
    private val file = File(context.cacheDir, "stream_url_cache.json")
    private val map = ConcurrentHashMap<String, PersistedStreamEntry>()
    private val lock = Any()

    init {
        loadFromDisk()
    }

    fun get(videoId: String, nowMs: Long = System.currentTimeMillis()): StreamInfo? {
        val entry = map[videoId] ?: return null
        if (entry.expiresAtMs <= nowMs) {
            map.remove(videoId)
            return null
        }
        return StreamInfo(
            videoId = entry.videoId,
            url = entry.url,
            mimeType = entry.mimeType,
            bitrate = entry.bitrate,
        )
    }

    fun put(info: StreamInfo, expiresAtMs: Long) {
        map[info.videoId] = PersistedStreamEntry(
            videoId = info.videoId,
            url = info.url,
            mimeType = info.mimeType,
            bitrate = info.bitrate,
            expiresAtMs = expiresAtMs,
        )
        persistToDisk()
    }

    private fun loadFromDisk() {
        runCatching {
            if (!file.exists()) return
            val now = System.currentTimeMillis()
            val entries = json.decodeFromString<List<PersistedStreamEntry>>(file.readText())
            entries.filter { it.expiresAtMs > now }.forEach { map[it.videoId] = it }
        }
    }

    private fun persistToDisk() {
        synchronized(lock) {
            runCatching {
                val now = System.currentTimeMillis()
                val valid = map.values
                    .filter { it.expiresAtMs > now }
                    .sortedByDescending { it.expiresAtMs }
                    .take(300)
                file.writeText(json.encodeToString(valid))
            }
        }
    }
}
