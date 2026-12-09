package com.sonora.music.player

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.sonora.music.MainActivity
import com.sonora.music.R
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.UserSettings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.pow

/**
 * Foreground MediaSessionService managing background audio playback via ExoPlayer.
 */
@AndroidEntryPoint
class SonoraPlaybackService : MediaSessionService() {

    @Inject
    lateinit var dataSourceFactory: DataSource.Factory

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    @Inject
    lateinit var audioEffectsManager: SonoraAudioEffectsManager

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activePlayer: ExoPlayer? = null
    private var standbyPlayer: ExoPlayer? = null
    private var latestSettings: UserSettings = UserSettings()
    private var crossfadeJob: Job? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                50_000, // maxBufferMs
                500,    // bufferForPlaybackMs (fast 0.5s startup)
                1_000,  // bufferForPlaybackAfterRebufferMs
            )
            .build()

        fun buildExoPlayer(handleAudioFocus: Boolean): ExoPlayer =
            ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .setAudioAttributes(audioAttributes, handleAudioFocus)
                .setHandleAudioBecomingNoisy(true)
                .build()

        val player = buildExoPlayer(handleAudioFocus = true)
        val secondary = buildExoPlayer(handleAudioFocus = false)
        activePlayer = player
        standbyPlayer = secondary

        val sessionListener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                activePlayer?.let { audioEffectsManager.apply(it, latestSettings) }
            }
        }
        player.addListener(sessionListener)
        secondary.addListener(sessionListener)

        serviceScope.launch(Dispatchers.Main) {
            settingsDataStore.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                activePlayer?.let { audioEffectsManager.apply(it, settings) }
            }
        }

        serviceScope.launch(Dispatchers.Main) {
            var prePreparedKey: String? = null
            val crossfadeMs = 6_000L
            while (isActive) {
                delay(200L)
                val current = activePlayer ?: continue
                val next = standbyPlayer ?: continue
                if (!latestSettings.crossfadeEnabled || !current.isPlaying) {
                    if (!latestSettings.crossfadeEnabled && prePreparedKey != null) {
                        prePreparedKey = null
                        next.pause()
                        next.clearMediaItems()
                    }
                    continue
                }
                val durationMs = current.duration
                if (durationMs <= 0L || durationMs == C.TIME_UNSET) continue
                val remainingMs = durationMs - current.currentPosition

                if (current.hasNextMediaItem() &&
                    remainingMs <= crossfadeMs + 14_000L &&
                    crossfadeJob?.isActive != true
                ) {
                    val nextIdx = current.nextMediaItemIndex
                    val items = (0 until current.mediaItemCount).map { current.getMediaItemAt(it) }
                    if (nextIdx !in items.indices) continue
                    val targetKey = "${current.currentMediaItemIndex}_${nextIdx}_${items[nextIdx].mediaId}"

                    if (prePreparedKey != targetKey) {
                        prePreparedKey = targetKey
                        next.volume = 0f
                        next.playWhenReady = false
                        next.repeatMode = current.repeatMode
                        next.skipSilenceEnabled = current.skipSilenceEnabled
                        next.setMediaItems(items, nextIdx, 0L)
                        next.prepare()
                        audioEffectsManager.applyPlaybackParametersOnly(next, latestSettings)
                    }

                    // Finish crossfade 600ms before track ends so current never auto-advances to 0:00 mid-fade
                    if (remainingMs in 900L..crossfadeMs && next.playbackState == Player.STATE_READY) {
                        val fadeStartIndex = current.currentMediaItemIndex
                        crossfadeJob = launch {
                            try {
                                val liveRemaining = (durationMs - current.currentPosition).coerceAtLeast(900L)
                                val fadeWindowMs = (liveRemaining - 600L).coerceIn(700L, crossfadeMs)
                                val fadeStartMs = System.currentTimeMillis()
                                next.volume = 0f
                                next.play()

                                while (isActive) {
                                    if (!current.isPlaying ||
                                        current.currentMediaItemIndex != fadeStartIndex ||
                                        (durationMs - current.currentPosition) > crossfadeMs + 2_000L
                                    ) {
                                        next.pause()
                                        next.clearMediaItems()
                                        current.volume = 1f
                                        prePreparedKey = null
                                        return@launch
                                    }
                                    val elapsed = System.currentTimeMillis() - fadeStartMs
                                    val t = (elapsed.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                                    current.volume = (1f - t).pow(2f).coerceIn(0f, 1f)
                                    next.volume = t.pow(1.5f).coerceIn(0f, 1f)
                                    if (t >= 1f) break
                                    delay(25L)
                                }

                                next.volume = 1f
                                next.setAudioAttributes(audioAttributes, true)
                                current.setAudioAttributes(audioAttributes, false)
                                mediaSession?.player = next
                                current.pause()
                                current.clearMediaItems()
                                current.volume = 1f
                                activePlayer = next
                                standbyPlayer = current
                                prePreparedKey = null
                                audioEffectsManager.apply(next, latestSettings)
                            } catch (_: Throwable) {
                                current.volume = 1f
                                next.pause()
                                next.clearMediaItems()
                                prePreparedKey = null
                            }
                        }
                    }
                }
            }
        }

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                    .buildUpon()
                    .add(SessionCommand(CMD_SET_SKIP_SILENCE, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == CMD_SET_SKIP_SILENCE) {
                    val enabled = args.getBoolean(ARG_ENABLED, false)
                    (session.player as? ExoPlayer)?.skipSilenceEnabled = enabled
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        val imageLoader = ImageLoader(this)
        val coilBitmapLoader = object : BitmapLoader {
            override fun supportsMimeType(mimeType: String): Boolean = true

            override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
                val decoded = BitmapFactory.decodeByteArray(data, 0, data.size)
                return if (decoded != null) {
                    Futures.immediateFuture(decoded)
                } else {
                    Futures.immediateFailedFuture(IllegalArgumentException("Failed to decode bitmap"))
                }
            }

            override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
                val future = SettableFuture.create<Bitmap>()
                serviceScope.launch {
                    try {
                        val request = ImageRequest.Builder(this@SonoraPlaybackService)
                            .data(uri)
                            .allowHardware(false)
                            .build()
                        val bitmap = imageLoader.execute(request).image?.toBitmap()
                        if (bitmap != null) {
                            future.set(bitmap)
                        } else {
                            future.setException(IllegalStateException("Empty artwork bitmap for $uri"))
                        }
                    } catch (t: Throwable) {
                        future.setException(t)
                    }
                }
                return future
            }
        }

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(callback)
            .setBitmapLoader(coilBitmapLoader)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider(this).apply {
            setSmallIcon(R.drawable.ic_stat_sonora)
        }
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        crossfadeJob?.cancel()
        audioEffectsManager.releaseEffects()
        serviceScope.cancel()
        mediaSession?.run {
            activePlayer?.release()
            standbyPlayer?.release()
            release()
            mediaSession = null
        }
        activePlayer = null
        standbyPlayer = null
        super.onDestroy()
    }

    companion object {
        const val CMD_SET_SKIP_SILENCE = "com.sonora.music.CMD_SET_SKIP_SILENCE"
        const val ARG_ENABLED = "enabled"
        const val EXTRA_OPEN_NOW_PLAYING = "com.sonora.music.EXTRA_OPEN_NOW_PLAYING"
    }
}
