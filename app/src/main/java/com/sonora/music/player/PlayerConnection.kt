package com.sonora.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.widget.SonoraWidgetUpdater
import dagger.Lazy
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.util.SonoraLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class PersistedSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
)

@Serializable
private data class PersistedQueue(
    val songs: List<PersistedSong>,
    val currentIndex: Int,
    val positionMs: Long,
    val sourceLabel: String,
)

@Immutable
data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val queueKeys: List<String> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val isPreparingQueue: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSourceLabel: String = "Sonora",
    val skipSilenceEnabled: Boolean = false,
    val autoRadioEnabled: Boolean = true,
    val sleepTimerRemainingMs: Long? = null,
    val sleepAfterCurrentTrack: Boolean = false,
    val playbackError: String? = null,
)

@Singleton
class PlayerConnection @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: MusicRepository,
    private val settingsDataStore: SettingsDataStore,
    private val json: Json,
    private val widgetUpdater: Lazy<SonoraWidgetUpdater>,
    private val audioPrewarmer: Lazy<AudioPrewarmer>,
) {
    private data class ActiveListeningSession(
        val song: Song,
        val startedAt: Long,
        var accumulatedPlayMs: Long = 0L,
        var lastResumeElapsedMs: Long? = null,
        var songDurationMs: Long = 0L,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var autoRadioJob: Job? = null
    private var unshuffledQueue: List<Song>? = null
    @Volatile
    private var analyticsEnabled: Boolean = false
    private var activeSession: ActiveListeningSession? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    init {
        scope.launch {
            settingsDataStore.settingsFlow.collect { settings ->
                analyticsEnabled = settings.analyticsEnabled
            }
        }
        scope.launch {
            _state.collect { state ->
                widgetUpdater.get().scheduleUpdate(state, _positionMs.value)
            }
        }
        scope.launch {
            repository.observeLikedSongs().collect {
                widgetUpdater.get().scheduleUpdate(_state.value, _positionMs.value)
            }
        }
        connect()
    }

    private fun connect() {
        val token = SessionToken(context, ComponentName(context, SonoraPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
                controller = mc
                mc.addListener(playerListener)
                if (mc.mediaItemCount == 0) {
                    restoreLastPlayback(mc)
                }
                syncStateFromPlayer(mc)
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val nowElapsed = SystemClock.elapsedRealtime()
            activeSession?.let { session ->
                if (isPlaying) {
                    if (session.lastResumeElapsedMs == null) session.lastResumeElapsedMs = nowElapsed
                } else {
                    session.lastResumeElapsedMs?.let { start ->
                        session.accumulatedPlayMs += (nowElapsed - start).coerceAtLeast(0L)
                    }
                    session.lastResumeElapsedMs = null
                }
            }
            controller?.let { mc ->
                syncStateFromPlayer(mc)
                if (!isPlaying) persistLastPlayback(mc)
            }
            if (isPlaying) startPositionPolling() else stopPositionPolling()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            flushActiveSession(completedNaturally = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
            if (_state.value.sleepAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                controller?.pause()
                cancelSleepTimer()
            }
            controller?.let { mc ->
                syncStateFromPlayer(mc)
                persistLastPlayback(mc)
                val nextIdx = mc.currentMediaItemIndex + 1
                if (nextIdx in 0 until mc.mediaItemCount) {
                    mc.getMediaItemAt(nextIdx).toSongOrNull()?.let { nextSong ->
                        scope.launch { runCatching { repository.resolveAudioStream(nextSong.videoId) } }
                    }
                }
            }
            mediaItem?.toSongOrNull()?.let { song ->
                val isCurrentlyPlaying = controller?.isPlaying == true
                activeSession = ActiveListeningSession(
                    song = song,
                    startedAt = System.currentTimeMillis(),
                    lastResumeElapsedMs = if (isCurrentlyPlaying) SystemClock.elapsedRealtime() else null,
                    songDurationMs = controller?.duration?.takeIf { it > 0L } ?: song.durationMs,
                )
                scope.launch { runCatching { repository.recordRecentlyPlayed(song) } }
            }
            maybeTriggerAutoRadio()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            controller?.let(::syncStateFromPlayer)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            // Handled directly via toggleShuffle() queue reordering
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && _state.value.sleepAfterCurrentTrack) {
                cancelSleepTimer()
            }
            controller?.let(::syncStateFromPlayer)
        }

        override fun onPlayerError(error: PlaybackException) {
            val msg = error.cause?.localizedMessage ?: error.localizedMessage ?: "Gagal memutar audio"
            SonoraLogger.log("Player", "PlaybackException(${error.errorCodeName}): $msg")
            _state.update { it.copy(playbackError = msg) }
        }
    }

    private fun startPositionPolling() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            var lastPersistAtMs = 0L
            var lastWidgetUpdateAtMs = 0L
            while (isActive) {
                val mc = controller ?: break
                val pos = mc.currentPosition.coerceAtLeast(0L)
                _positionMs.value = pos
                val dur = mc.duration
                if (dur > 0L && _state.value.durationMs != dur) {
                    _state.update { it.copy(durationMs = dur) }
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (mc.isPlaying && now - lastWidgetUpdateAtMs >= 1_000L) {
                    lastWidgetUpdateAtMs = now
                    widgetUpdater.get().scheduleUpdate(_state.value, pos)
                }
                if (mc.isPlaying && now - lastPersistAtMs >= 3_000L) {
                    lastPersistAtMs = now
                    persistLastPlayback(mc)
                }
                delay(80L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun syncStateFromPlayer(mc: MediaController) {
        val pairs = (0 until mc.mediaItemCount).mapNotNull { idx ->
            val item = mc.getMediaItemAt(idx)
            val song = item.toSongOrNull() ?: return@mapNotNull null
            val uid = item.mediaMetadata.extras?.getString(EXTRA_QUEUE_UID)
                ?: "${idx}_${song.videoId}"
            uid to song
        }
        val queueKeys = pairs.map { it.first }
        val queue = pairs.map { it.second }
        val currentIdx = mc.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentSong = queue.getOrNull(currentIdx)
        val duration = mc.duration.takeIf { it > 0L } ?: currentSong?.durationMs ?: 0L
        _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
        _state.update {
            it.copy(
                currentSong = currentSong,
                queue = queue,
                queueKeys = queueKeys,
                currentIndex = currentIdx,
                isPlaying = mc.isPlaying,
                durationMs = duration,
                repeatMode = mc.repeatMode,
            )
        }
        if (mc.isPlaying) startPositionPolling()
    }

    private fun maybeTriggerAutoRadio() {
        val current = _state.value
        if (!current.autoRadioEnabled || current.queue.isEmpty()) return
        if (current.currentIndex < current.queue.lastIndex) return
        val seedSong = current.currentSong ?: return

        autoRadioJob?.cancel()
        autoRadioJob = scope.launch {
            val existingIds = current.queue.map { it.videoId }.toSet()
            val results = repository.search("${seedSong.artist} ${seedSong.title}", SearchFilter.SONGS)
                .getOrDefault(emptyList())
                .filterIsInstance<SearchItem.SongItem>()
                .map { it.song }
                .filter { it.videoId !in existingIds }
                .take(5)
            if (results.isNotEmpty()) {
                controller?.addMediaItems(results.map { it.toMediaItem() })
            }
        }
    }

    fun setPreparingQueue(preparing: Boolean, sourceLabel: String? = null) {
        _state.update {
            it.copy(
                isPreparingQueue = preparing,
                playbackSourceLabel = sourceLabel ?: it.playbackSourceLabel,
            )
        }
    }

    fun prefetchAudio(videoId: String) {
        if (videoId.isBlank()) return
        audioPrewarmer.get().prewarmQueueTracks(listOf(videoId))
    }

    fun prewarmVisibleTracks(videoIds: List<String>) {
        audioPrewarmer.get().prewarmScreenTracks(videoIds)
    }

    fun playSong(song: Song, sourceLabel: String = "Sonora") {
        playQueue(listOf(song), startIndex = 0, sourceLabel = sourceLabel)
    }

    fun playQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        sourceLabel: String = "Sonora",
        isShuffled: Boolean = false,
        originalOrder: List<Song>? = null,
    ) {
        val mc = controller ?: return
        if (songs.isEmpty()) return
        unshuffledQueue = if (isShuffled) (originalOrder ?: songs) else null
        val items = songs.map { it.toMediaItem() }
        _state.update {
            it.copy(
                playbackSourceLabel = sourceLabel,
                shuffleEnabled = isShuffled,
                isPreparingQueue = false,
                playbackError = null,
            )
        }
        val safeIndex = startIndex.coerceIn(items.indices)
        mc.stop()
        mc.setMediaItems(items, safeIndex, 0L)
        mc.prepare()
        mc.play()
        songs.getOrNull(safeIndex)?.let { song ->
            scope.launch { runCatching { repository.recordRecentlyPlayed(song) } }
        }
        // Pre-warm upcoming N+1 and N+2 tracks immediately
        audioPrewarmer.get().prewarmQueueTracks(
            listOfNotNull(
                songs.getOrNull(safeIndex + 1)?.videoId,
                songs.getOrNull(safeIndex + 2)?.videoId,
            ),
        )
    }

    fun playNext(song: Song) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playSong(song)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIndex, song.toMediaItem())
        unshuffledQueue = unshuffledQueue?.toMutableList()?.apply {
            val currentId = mc.currentMediaItem?.mediaId
            val idx = indexOfFirst { it.videoId == currentId }
            if (idx >= 0) add(idx + 1, song) else add(song)
        }
    }

    fun addToQueue(song: Song) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playSong(song)
            return
        }
        mc.addMediaItem(song.toMediaItem())
        unshuffledQueue = unshuffledQueue?.plus(song)
    }

    private fun flushActiveSession(completedNaturally: Boolean) {
        val session = activeSession ?: return
        activeSession = null
        val nowElapsed = SystemClock.elapsedRealtime()
        session.lastResumeElapsedMs?.let { start ->
            session.accumulatedPlayMs += (nowElapsed - start).coerceAtLeast(0L)
        }
        session.lastResumeElapsedMs = null
        if (!analyticsEnabled || session.accumulatedPlayMs < 15_000L) return

        val dur = session.songDurationMs
        val isCompleted = completedNaturally ||
            (dur > 0L && session.accumulatedPlayMs >= (dur * 0.8).toLong())
        scope.launch {
            runCatching {
                repository.recordListeningEvent(
                    song = session.song,
                    playedDurationMs = session.accumulatedPlayMs,
                    songDurationMs = dur,
                    completed = isCompleted,
                    startedAt = session.startedAt,
                )
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun stopAndClear() {
        flushActiveSession(completedNaturally = false)
        val mc = controller ?: return
        cancelSleepTimer()
        mc.stop()
        mc.clearMediaItems()
        clearPersistedPlayback()
        _positionMs.value = 0L
        _state.update {
            it.copy(
                currentSong = null,
                queue = emptyList(),
                currentIndex = -1,
                isPlaying = false,
                durationMs = 0L,
                playbackError = null,
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _positionMs.value = clamped
        persistLastPlayback(mc)
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) mc.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3_000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        val currentIdx = mc.currentMediaItemIndex
        val count = mc.mediaItemCount
        if (count <= 1 || currentIdx !in 0 until count) return

        val enableShuffle = !_state.value.shuffleEnabled
        if (enableShuffle) {
            val currentSongs = _state.value.queue
            unshuffledQueue = currentSongs
            val restItems = (0 until count)
                .filter { it != currentIdx }
                .map { mc.getMediaItemAt(it) }
                .shuffled(kotlin.random.Random(System.nanoTime()))

            if (currentIdx + 1 < count) {
                mc.removeMediaItems(currentIdx + 1, count)
            }
            if (currentIdx > 0) {
                mc.removeMediaItems(0, currentIdx)
            }
            mc.addMediaItems(1, restItems)
        } else {
            val original = unshuffledQueue
            unshuffledQueue = null
            if (original != null && original.size == count) {
                val currentVideoId = mc.currentMediaItem?.mediaId
                val targetIdx = original.indexOfFirst { it.videoId == currentVideoId }.coerceAtLeast(0)
                val beforeItems = original.subList(0, targetIdx).map { it.toMediaItem() }
                val afterItems = original.subList(targetIdx + 1, original.size).map { it.toMediaItem() }

                if (currentIdx + 1 < count) {
                    mc.removeMediaItems(currentIdx + 1, count)
                }
                if (currentIdx > 0) {
                    mc.removeMediaItems(0, currentIdx)
                }
                if (beforeItems.isNotEmpty()) {
                    mc.addMediaItems(0, beforeItems)
                }
                if (afterItems.isNotEmpty()) {
                    mc.addMediaItems(beforeItems.size + 1, afterItems)
                }
            }
        }
        _state.update { it.copy(shuffleEnabled = enableShuffle) }
        syncStateFromPlayer(mc)
        persistLastPlayback(mc)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSkipSilence(enabled: Boolean) {
        val mc = controller ?: return
        val args = Bundle().apply { putBoolean(SonoraPlaybackService.ARG_ENABLED, enabled) }
        mc.sendCustomCommand(SessionCommand(SonoraPlaybackService.CMD_SET_SKIP_SILENCE, Bundle.EMPTY), args)
        _state.update { it.copy(skipSilenceEnabled = enabled) }
    }

    fun setAutoRadio(enabled: Boolean) {
        _state.update { it.copy(autoRadioEnabled = enabled) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        controller?.volume = 1f
        val totalMs = minutes * 60_000L
        val fadeDurationMs = 10_000L
        _state.update { it.copy(sleepTimerRemainingMs = totalMs, sleepAfterCurrentTrack = false) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(500L)
                remaining = (remaining - 500L).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
                if (remaining <= fadeDurationMs) {
                    val fraction = (remaining.toFloat() / fadeDurationMs.toFloat()).coerceIn(0.05f, 1f)
                    controller?.volume = fraction
                }
            }
            if (isActive) {
                controller?.pause()
                controller?.volume = 1f
                _state.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        controller?.volume = 1f
        _state.update { it.copy(sleepTimerRemainingMs = null, sleepAfterCurrentTrack = true) }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        controller?.volume = 1f
        _state.update { it.copy(sleepTimerRemainingMs = null, sleepAfterCurrentTrack = false) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex in 0 until mc.mediaItemCount && toIndex in 0 until mc.mediaItemCount) {
            mc.moveMediaItem(fromIndex, toIndex)
        }
    }

    fun removeQueueItem(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.removeMediaItem(index)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putLong(EXTRA_DURATION_MS, durationMs)
            putString(EXTRA_QUEUE_UID, UUID.randomUUID().toString())
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(thumbnailUrl?.let(Uri::parse))
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(videoId)
            .setUri("sonora://track/$videoId")
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toSongOrNull(): Song? {
        if (mediaId.isBlank()) return null
        val meta = mediaMetadata
        return Song(
            videoId = mediaId,
            title = meta.title?.toString() ?: "Unknown Title",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString(),
            durationMs = meta.extras?.getLong(EXTRA_DURATION_MS) ?: 0L,
            thumbnailUrl = meta.artworkUri?.toString(),
        )
    }

    private fun persistLastPlayback(mc: MediaController) {
        val queue = (0 until mc.mediaItemCount).mapNotNull { idx ->
            mc.getMediaItemAt(idx).toSongOrNull()?.let { s ->
                PersistedSong(
                    videoId = s.videoId,
                    title = s.title,
                    artist = s.artist,
                    album = s.album,
                    durationMs = s.durationMs,
                    thumbnailUrl = s.thumbnailUrl,
                )
            }
        }
        if (queue.isEmpty()) return
        val currentIdx = mc.currentMediaItemIndex.coerceIn(queue.indices)
        val pos = mc.currentPosition.coerceAtLeast(0L)
        val payload = PersistedQueue(
            songs = queue.take(500),
            currentIndex = currentIdx.coerceAtMost(499),
            positionMs = pos,
            sourceLabel = _state.value.playbackSourceLabel,
        )
        runCatching {
            File(context.filesDir, LAST_QUEUE_FILE).writeText(json.encodeToString(payload))
        }
    }

    private fun restoreLastPlayback(mc: MediaController) {
        val file = File(context.filesDir, LAST_QUEUE_FILE)
        if (!file.exists()) return
        val persisted = runCatching {
            json.decodeFromString<PersistedQueue>(file.readText())
        }.getOrNull() ?: return
        if (persisted.songs.isEmpty()) return

        val items = persisted.songs.map { ps ->
            Song(
                videoId = ps.videoId,
                title = ps.title,
                artist = ps.artist,
                album = ps.album,
                durationMs = ps.durationMs,
                thumbnailUrl = ps.thumbnailUrl,
            ).toMediaItem()
        }
        val idx = persisted.currentIndex.coerceIn(items.indices)
        _state.update { it.copy(playbackSourceLabel = persisted.sourceLabel) }
        mc.setMediaItems(items, idx, persisted.positionMs.coerceAtLeast(0L))
        mc.prepare()
    }

    private fun clearPersistedPlayback() {
        runCatching { File(context.filesDir, LAST_QUEUE_FILE).delete() }
    }

    private companion object {
        const val EXTRA_DURATION_MS = "sonora_duration_ms"
        const val EXTRA_QUEUE_UID = "sonora_queue_uid"
        const val LAST_QUEUE_FILE = "last_queue.json"
    }
}
