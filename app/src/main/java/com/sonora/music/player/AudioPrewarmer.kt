package com.sonora.music.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.SimpleCache
import com.sonora.music.data.local.NetworkMonitor
import com.sonora.music.data.local.PlaybackNetworkMode
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.util.SonoraLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized network-aware prewarmer across all screens (Home, Search, Library, Playlist, Artist)
 * and upcoming queue items. Pre-buffers the first 256 KB into SimpleCache when on Wi-Fi / Always Instant,
 * and falls back to lightweight URL-only prefetch on Data Saver.
 */
@OptIn(UnstableApi::class)
@Singleton
class AudioPrewarmer @Inject constructor(
    private val cache: SimpleCache,
    private val dataSourceFactory: DataSource.Factory,
    private val innerTubeClient: InnerTubeClient,
    private val dao: SonoraDao,
    private val networkMonitor: NetworkMonitor,
    private val settingsDataStore: SettingsDataStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val semaphore = Semaphore(1)

    @Volatile
    private var currentMode: PlaybackNetworkMode = PlaybackNetworkMode.AUTO_WIFI

    private var screenPrewarmJob: Job? = null

    init {
        scope.launch {
            settingsDataStore.settingsFlow.collectLatest { settings ->
                currentMode = settings.playbackNetworkMode
            }
        }
    }

    /**
     * Cancels the previous screen's pending prewarm and focuses on the top 3 visible tracks
     * of the currently active screen.
     */
    fun prewarmScreenTracks(videoIds: List<String>) {
        val targets = videoIds
            .filter { !it.startsWith("local_") }
            .distinct()
            .take(2)
        screenPrewarmJob?.cancel()
        if (targets.isEmpty()) return

        val mode = currentMode
        if (!networkMonitor.shouldPrebufferChunks(mode)) return

        screenPrewarmJob = scope.launch {
            delay(400L)
            targets.forEach { videoId ->
                prebufferTrackHead(videoId, mode)
            }
        }
    }

    /**
     * Prewarms upcoming tracks in the active playback queue (N+1, N+2).
     */
    fun prewarmQueueTracks(videoIds: List<String>) {
        val targets = videoIds.distinct().take(2)
        if (targets.isEmpty()) return

        val mode = currentMode
        val prebufferChunks = networkMonitor.shouldPrebufferChunks(mode)
        val dataSaver = networkMonitor.shouldUseDataSaverBitrate(mode)

        scope.launch {
            val effectiveTargets = if (prebufferChunks) targets else targets.take(1)
            effectiveTargets.forEach { videoId ->
                launch {
                    if (prebufferChunks) {
                        prebufferTrackHead(videoId, mode)
                    } else {
                        semaphore.withPermit {
                            runCatching { innerTubeClient.resolveAudioStream(videoId, preferDataSaver = dataSaver) }
                        }
                    }
                }
            }
        }
    }

    private suspend fun prebufferTrackHead(videoId: String, mode: PlaybackNetworkMode) {
        semaphore.withPermit {
            runCatching {
                // Skip if already downloaded locally or first chunk already in SimpleCache
                val localPath = dao.getSongById(videoId)?.localFilePath
                if (!localPath.isNullOrBlank()) return@runCatching
                if (cache.getCachedBytes(videoId, 0L, 64L * 1024L) >= 64L * 1024L) return@runCatching

                val dataSaver = networkMonitor.shouldUseDataSaverBitrate(mode)
                innerTubeClient.resolveAudioStream(videoId, preferDataSaver = dataSaver)

                val cacheDataSource = (dataSourceFactory.createDataSource() as? CacheDataSource)
                    ?: CacheDataSource(cache, dataSourceFactory.createDataSource())

                val spec = DataSpec.Builder()
                    .setUri(Uri.parse("sonora://play/$videoId"))
                    .setKey(videoId)
                    .setPosition(0L)
                    .setLength(PREBUFFER_BYTES)
                    .build()

                CacheWriter(cacheDataSource, spec, null, null).cache()
                SonoraLogger.log("AudioPrewarmer", "Pre-buffered 256 KB for $videoId")
            }
        }
    }

    private companion object {
        const val PREBUFFER_BYTES = 256L * 1024L // 256 KB head chunk
    }
}
