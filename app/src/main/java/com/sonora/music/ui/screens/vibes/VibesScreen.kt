package com.sonora.music.ui.screens.vibes

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.sonora.music.R
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.SongOptionsHost

@OptIn(UnstableApi::class)
@Composable
fun VibesScreen(
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlayFullSong: () -> Unit,
    viewModel: VibesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var optionsSong by remember { mutableStateOf<Song?>(null) }
    var activeMedia by remember { mutableStateOf<ResolvedVibesMedia?>(null) }
    var activeMediaVideoId by remember { mutableStateOf<String?>(null) }
    var isVideoReady by remember { mutableStateOf(false) }
    var isUserPaused by remember { mutableStateOf(false) }

    val audioPlayer = remember(context) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(viewModel.dataSourceFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 1f
            }
    }

    val videoPlayer = remember(context) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(viewModel.dataSourceFactory))
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f // Always mute MV video audio so only the recommended track audio plays
            }
    }

    DisposableEffect(audioPlayer, videoPlayer) {
        viewModel.pauseMainPlayerIfPlaying()
        var soughtAudioHook = false
        var soughtVideoHook = false
        val audioListener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && !soughtAudioHook) {
                    soughtAudioHook = true
                    val dur = audioPlayer.duration
                    val targetMs = if (dur > 25_000L && dur != C.TIME_UNSET && audioPlayer.isCurrentMediaItemSeekable) {
                        (dur * 0.35f).toLong().coerceIn(15_000L, dur - 15_000L)
                    } else {
                        0L
                    }
                    if (targetMs > 0L) {
                        audioPlayer.seekTo(targetMs)
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                soughtAudioHook = false
            }
        }
        val videoListener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    if (!soughtVideoHook) {
                        soughtVideoHook = true
                        val dur = videoPlayer.duration
                        val targetMs = if (dur > 25_000L && dur != C.TIME_UNSET && videoPlayer.isCurrentMediaItemSeekable) {
                            (dur * 0.35f).toLong().coerceIn(15_000L, dur - 15_000L)
                        } else {
                            0L
                        }
                        if (targetMs > 0L) {
                            videoPlayer.seekTo(targetMs)
                        }
                    }
                    isVideoReady = true
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                activeMedia = activeMedia?.copy(videoUrl = null)
                videoPlayer.stop()
                isVideoReady = false
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                soughtVideoHook = false
            }
        }
        audioPlayer.addListener(audioListener)
        videoPlayer.addListener(videoListener)
        onDispose {
            audioPlayer.removeListener(audioListener)
            videoPlayer.removeListener(videoListener)
            audioPlayer.release()
            videoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            uiState.isLoading && uiState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = Color.White)
                        Text(
                            text = "Menyiapkan Sonora Vibes...",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            uiState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = uiState.errorMessage ?: "Belum ada rekomendasi video",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Button(onClick = viewModel::loadFeed) {
                            Text("Muat Ulang")
                        }
                    }
                }
            }

            else -> {
                val savedPage by viewModel.currentPage.collectAsStateWithLifecycle()
                val pagerState = rememberPagerState(
                    initialPage = savedPage.coerceIn(0, (uiState.items.size - 1).coerceAtLeast(0)),
                    pageCount = { uiState.items.size },
                )

                LaunchedEffect(pagerState.settledPage, uiState.items) {
                    viewModel.setCurrentPage(pagerState.settledPage)
                    viewModel.loadMoreIfNeeded(pagerState.settledPage)
                    val item = uiState.items.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
                    isUserPaused = false
                    isVideoReady = false
                    activeMedia = null
                    activeMediaVideoId = item.song.videoId

                    // Preload & cache next and previous videos in background
                    viewModel.preloadNeighbors(uiState.items, pagerState.settledPage)

                    val resolved = viewModel.resolveMedia(item.song)
                    if (pagerState.settledPage == uiState.items.indexOf(item) && resolved != null) {
                        activeMedia = resolved
                        audioPlayer.setMediaItem(MediaItem.fromUri(resolved.audioUrl))
                        audioPlayer.prepare()
                        audioPlayer.playWhenReady = true

                        if (!resolved.videoUrl.isNullOrBlank()) {
                            videoPlayer.setMediaItem(MediaItem.fromUri(resolved.videoUrl))
                            videoPlayer.volume = 0f
                            videoPlayer.prepare()
                            videoPlayer.playWhenReady = true
                        } else {
                            videoPlayer.stop()
                        }
                    } else {
                        audioPlayer.stop()
                        videoPlayer.stop()
                    }
                }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = uiState.items[page]
                    val isCurrent = page == pagerState.settledPage
                    val isLiked = item.song.videoId in likedIds
                    val hasVideoTrack = !activeMedia?.videoUrl.isNullOrBlank()
                    val showVideo = isCurrent && activeMediaVideoId == item.song.videoId &&
                        hasVideoTrack && isVideoReady

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isCurrent, item.song.videoId) {
                                detectTapGestures(
                                    onTap = {
                                        if (isCurrent) {
                                            val nextPaused = !isUserPaused
                                            isUserPaused = nextPaused
                                            audioPlayer.playWhenReady = !nextPaused
                                            videoPlayer.playWhenReady = !nextPaused
                                        }
                                    },
                                    onDoubleTap = {
                                        if (!isLiked) {
                                            viewModel.toggleLike(item.song)
                                        }
                                    },
                                )
                            },
                    ) {
                        // Blurred cover background fallback / loading state
                        if (!item.song.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.song.thumbnailUrl,
                                contentDescription = item.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(26.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.48f)),
                        )

                        val videoAlpha by animateFloatAsState(
                            targetValue = if (showVideo) 1f else 0f,
                            animationSpec = tween(durationMillis = 300),
                            label = "vibesVideoAlpha",
                        )

                        if (!showVideo && !item.song.thumbnailUrl.isNullOrBlank()) {
                            // Centered sharp album art while MV loads or audio-only fallback
                            AsyncImage(
                                model = item.song.thumbnailUrl,
                                contentDescription = item.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(230.dp)
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(28.dp)),
                            )
                        }

                        if (isCurrent && activeMediaVideoId == item.song.videoId && hasVideoTrack) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )
                                        player = videoPlayer
                                    }
                                },
                                update = { view ->
                                    if (view.player !== videoPlayer) view.player = videoPlayer
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = videoAlpha },
                            )
                        }

                        // Bottom gradient scrim for readability above docked navbar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                                    ),
                                ),
                        )

                        // Pause indicator
                        AnimatedVisibility(
                            visible = isCurrent && isUserPaused,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.56f),
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = "Dijeda",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                        }

                        // Bottom overlay: Left Song Info + Right Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(start = 18.dp, end = 14.dp, bottom = 92.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    color = scheme.primaryContainer.copy(alpha = 0.9f),
                                    shape = CircleShape,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = scheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = item.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    AsyncImage(
                                        model = item.song.thumbnailUrl,
                                        contentDescription = item.song.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.14f)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.song.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.song.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.82f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { onOpenArtist(item.song.artist) },
                                        )
                                    }
                                }
                            }

                            // Right floating actions
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { viewModel.toggleLike(item.song) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.42f)),
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Sukai",
                                            tint = if (isLiked) Color(0xFFFF6B8B) else Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isLiked) "Disukai" else "Suka",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { optionsSong = item.song },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.42f)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                            contentDescription = "Simpan ke Playlist",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Simpan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = {
                                            audioPlayer.pause()
                                            videoPlayer.pause()
                                            viewModel.playFullSong(item.song)
                                            onPlayFullSong()
                                        },
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(scheme.primary),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Putar penuh",
                                            tint = scheme.onPrimary,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Putar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Header Overlay: Back Button + "Sonora Vibes" + Refresh
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                    ),
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.sonora_logo),
                        contentDescription = "Sonora",
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sonora Vibes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
                IconButton(onClick = viewModel::loadFeed) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang Vibes",
                        tint = Color.White,
                    )
                }
            }
        }
    }

    SongOptionsHost(
        song = optionsSong,
        onDismiss = { optionsSong = null },
        onOpenArtist = onOpenArtist,
    )
}
