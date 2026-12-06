package com.sonora.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.sonora.music.MainActivity
import com.sonora.music.R
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlaybackUiState
import com.sonora.music.player.SonoraPlaybackService
import com.sonora.music.ui.screens.analytics.WrappedSeasonHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SonoraWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: MusicRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var updateJob: Job? = null
    private var lastArtUrl: String? = null
    private var lastArtBitmap: Bitmap? = null

    fun scheduleUpdate(
        playbackState: PlaybackUiState,
        positionMs: Long = 0L,
    ) {
        updateJob?.cancel()
        updateJob = scope.launch {
            updateAllWidgets(playbackState, positionMs)
        }
    }

    suspend fun updateAllWidgets(
        playbackState: PlaybackUiState,
        positionMs: Long = 0L,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, SonoraCompactWidgetProvider::class.java))
        val expandedIds = manager.getAppWidgetIds(ComponentName(context, SonoraExpandedWidgetProvider::class.java))
        val quickMixIds = manager.getAppWidgetIds(ComponentName(context, SonoraQuickMixWidgetProvider::class.java))
        if (compactIds.isEmpty() && expandedIds.isEmpty() && quickMixIds.isEmpty()) return

        val recentSongs = runCatching { repository.observeRecentlyPlayed(limit = 5).first() }.getOrDefault(emptyList())
        val likedSongs = runCatching { repository.observeLikedSongs().first() }.getOrDefault(emptyList())

        val activeSong: Song? = playbackState.currentSong ?: recentSongs.firstOrNull()
        val isActivelyLoaded = playbackState.currentSong != null
        val isPlaying = playbackState.isPlaying && isActivelyLoaded
        val isLiked = activeSong != null && likedSongs.any { it.videoId == activeSong.videoId }

        val coverBitmap = loadRoundedCover(activeSong?.thumbnailUrl)

        if (compactIds.isNotEmpty()) {
            val rv = buildCompactViews(activeSong, isPlaying, isLiked, coverBitmap)
            compactIds.forEach { manager.updateAppWidget(it, rv) }
        }
        if (expandedIds.isNotEmpty()) {
            val rv = buildExpandedViews(activeSong, isActivelyLoaded, isPlaying, isLiked, playbackState, positionMs, coverBitmap)
            expandedIds.forEach { manager.updateAppWidget(it, rv) }
        }
        if (quickMixIds.isNotEmpty()) {
            val rv = buildQuickMixViews(activeSong, isPlaying, coverBitmap)
            quickMixIds.forEach { manager.updateAppWidget(it, rv) }
        }
    }

    private fun buildCompactViews(
        song: Song?,
        isPlaying: Boolean,
        isLiked: Boolean,
        coverBitmap: Bitmap?,
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_compact_4x1)
        rv.setTextViewText(R.id.widget_title, song?.title ?: "Sonora Music")
        rv.setTextViewText(R.id.widget_artist, song?.artist ?: "Ketuk Play untuk lanjutkan")

        if (coverBitmap != null) {
            rv.setImageViewBitmap(R.id.widget_cover, coverBitmap)
        } else {
            rv.setImageViewResource(R.id.widget_cover, R.drawable.sonora_logo)
        }

        rv.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        rv.setImageViewResource(
            R.id.widget_btn_like,
            if (isLiked) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline,
        )
        rv.setInt(
            R.id.widget_btn_like,
            "setColorFilter",
            ContextCompat.getColor(context, if (isLiked) R.color.widget_heart_active else R.color.widget_text),
        )

        val openAppIntent = openNowPlayingPendingIntent(requestCode = 101)
        rv.setOnClickPendingIntent(R.id.widget_cover, openAppIntent)
        rv.setOnClickPendingIntent(R.id.widget_text_area, openAppIntent)
        rv.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_TOGGLE_PLAY_PAUSE, 201))
        rv.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_NEXT, 202))
        rv.setOnClickPendingIntent(
            R.id.widget_btn_like,
            actionPendingIntent(SonoraWidgetActionReceiver.ACTION_TOGGLE_LIKE, 203, song?.videoId),
        )
        return rv
    }

    private fun buildExpandedViews(
        song: Song?,
        isActivelyLoaded: Boolean,
        isPlaying: Boolean,
        isLiked: Boolean,
        playbackState: PlaybackUiState,
        positionMs: Long,
        coverBitmap: Bitmap?,
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_expanded_4x2)
        val badgeText = when {
            isActivelyLoaded && playbackState.playbackSourceLabel.isNotBlank() ->
                playbackState.playbackSourceLabel.uppercase(Locale.getDefault())
            WrappedSeasonHelper.isWrappedSeason() -> "SONORA WRAPPED ${WrappedSeasonHelper.targetWrappedYear()}"
            else -> "SONORA MUSIC"
        }
        rv.setTextViewText(R.id.widget_source_badge, badgeText)
        rv.setTextViewText(R.id.widget_title, song?.title ?: "Lanjutkan Musikmu")
        rv.setTextViewText(R.id.widget_artist, song?.artist ?: "Putar terakhir atau acak favorit")

        if (coverBitmap != null) {
            rv.setImageViewBitmap(R.id.widget_cover, coverBitmap)
        } else {
            rv.setImageViewResource(R.id.widget_cover, R.drawable.sonora_logo)
        }

        val durationMs = playbackState.durationMs.takeIf { it > 0L } ?: song?.durationMs ?: 0L
        if (isActivelyLoaded && durationMs > 0L) {
            rv.setViewVisibility(R.id.widget_progress_row, View.VISIBLE)
            val progress = ((positionMs.toFloat() / durationMs.toFloat()) * 1000f).toInt().coerceIn(0, 1000)
            rv.setProgressBar(R.id.widget_progress, 1000, progress, false)
            rv.setTextViewText(R.id.widget_time_elapsed, formatDuration(positionMs))
            rv.setTextViewText(R.id.widget_time_duration, formatDuration(durationMs))
        } else {
            rv.setViewVisibility(R.id.widget_progress_row, View.GONE)
        }

        rv.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        rv.setImageViewResource(
            R.id.widget_btn_like,
            if (isLiked) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline,
        )
        rv.setInt(
            R.id.widget_btn_like,
            "setColorFilter",
            ContextCompat.getColor(context, if (isLiked) R.color.widget_heart_active else R.color.widget_text),
        )
        val openAppIntent = openNowPlayingPendingIntent(requestCode = 102)
        rv.setOnClickPendingIntent(R.id.widget_header_area, openAppIntent)
        rv.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_TOGGLE_PLAY_PAUSE, 301))
        rv.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_NEXT, 302))
        rv.setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_PREV, 303))
        rv.setOnClickPendingIntent(
            R.id.widget_btn_like,
            actionPendingIntent(SonoraWidgetActionReceiver.ACTION_TOGGLE_LIKE, 304, song?.videoId),
        )
        rv.setOnClickPendingIntent(R.id.widget_btn_shuffle, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_SHUFFLE_FAVORITES, 305))
        return rv
    }

    private fun buildQuickMixViews(
        song: Song?,
        isPlaying: Boolean,
        coverBitmap: Bitmap?,
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_quick_mix_2x2)
        rv.setTextViewText(R.id.widget_title, song?.title ?: "Quick Mix")
        rv.setTextViewText(R.id.widget_artist, song?.artist ?: "Sonora")

        if (coverBitmap != null) {
            rv.setImageViewBitmap(R.id.widget_cover, coverBitmap)
        } else {
            rv.setImageViewResource(R.id.widget_cover, R.drawable.sonora_logo)
        }

        rv.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )

        val openAppIntent = openNowPlayingPendingIntent(requestCode = 103)
        rv.setOnClickPendingIntent(R.id.widget_cover, openAppIntent)
        rv.setOnClickPendingIntent(R.id.widget_title, openAppIntent)
        rv.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_TOGGLE_PLAY_PAUSE, 401))
        rv.setOnClickPendingIntent(R.id.widget_btn_shuffle, actionPendingIntent(SonoraWidgetActionReceiver.ACTION_SHUFFLE_FAVORITES, 402))
        return rv
    }

    private fun openNowPlayingPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SonoraPlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionPendingIntent(action: String, requestCode: Int, videoId: String? = null): PendingIntent {
        val intent = Intent(context, SonoraWidgetActionReceiver::class.java).apply {
            this.action = action
            if (videoId != null) {
                putExtra(SonoraWidgetActionReceiver.EXTRA_VIDEO_ID, videoId)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private suspend fun loadRoundedCover(url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        if (url == lastArtUrl && lastArtBitmap != null) return lastArtBitmap
        val raw = runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            loader.execute(request).image?.toBitmap()
        }.getOrNull() ?: return null

        val size = 192
        val scaled = Bitmap.createScaledBitmap(raw, size, size, true)
        val rounded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rounded)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 36f, 36f, paint)
        lastArtUrl = url
        lastArtBitmap = rounded
        return rounded
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
