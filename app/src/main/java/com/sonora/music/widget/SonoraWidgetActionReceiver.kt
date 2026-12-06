package com.sonora.music.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@AndroidEntryPoint
class SonoraWidgetActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var playerConnection: PlayerConnection

    @Inject
    lateinit var repository: MusicRepository

    @Inject
    lateinit var widgetUpdater: SonoraWidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val action = intent.action ?: run {
            pendingResult.finish()
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            try {
                when (action) {
                    ACTION_TOGGLE_PLAY_PAUSE -> {
                        if (playerConnection.state.value.currentSong != null) {
                            playerConnection.togglePlayPause()
                        } else {
                            val recent = repository.observeRecentlyPlayed(limit = 10).first()
                            if (recent.isNotEmpty()) {
                                playerConnection.playQueue(
                                    songs = recent,
                                    startIndex = 0,
                                    sourceLabel = "Lanjutkan Musik",
                                )
                            }
                        }
                    }

                    ACTION_NEXT -> playerConnection.skipNext()

                    ACTION_PREV -> playerConnection.skipPrevious()

                    ACTION_TOGGLE_LIKE -> {
                        val targetId = intent.getStringExtra(EXTRA_VIDEO_ID)
                            ?: playerConnection.state.value.currentSong?.videoId
                        if (!targetId.isNullOrBlank()) {
                            val liked = repository.observeLikedSongs().first()
                            val currentlyLiked = liked.any { it.videoId == targetId }
                            repository.toggleLike(targetId, !currentlyLiked)
                        }
                    }

                    ACTION_SHUFFLE_FAVORITES -> {
                        val liked = repository.observeLikedSongs().first()
                        val pool = liked.ifEmpty { repository.observeRecentlyPlayed(limit = 20).first() }
                        if (pool.isNotEmpty()) {
                            playerConnection.playQueue(
                                songs = pool.shuffled(Random(System.nanoTime())),
                                startIndex = 0,
                                sourceLabel = "Acak Favorit",
                                isShuffled = true,
                                originalOrder = pool,
                            )
                        }
                    }
                }
                widgetUpdater.updateAllWidgets(
                    playbackState = playerConnection.state.value,
                    positionMs = playerConnection.positionMs.value,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.sonora.music.widget.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.sonora.music.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.sonora.music.widget.ACTION_PREV"
        const val ACTION_TOGGLE_LIKE = "com.sonora.music.widget.ACTION_TOGGLE_LIKE"
        const val ACTION_SHUFFLE_FAVORITES = "com.sonora.music.widget.ACTION_SHUFFLE_FAVORITES"
        const val EXTRA_VIDEO_ID = "extra_video_id"
    }
}
