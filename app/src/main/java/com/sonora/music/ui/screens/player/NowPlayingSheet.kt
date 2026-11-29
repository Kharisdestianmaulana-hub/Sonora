package com.sonora.music.ui.screens.player

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.sonora.music.ui.components.DownloadFormatSheet
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.components.SquigglyProgressBar
import com.sonora.music.ui.components.formatDurationMs
import com.sonora.music.ui.theme.ArtworkColorExtractor
import com.sonora.music.ui.theme.LocalSonoraSpacing
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    onCollapse: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    viewModel: NowPlayingViewModel = hiltViewModel(),
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedVideoIds.collectAsStateWithLifecycle()
    val downloadingIds by viewModel.downloadingIds.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val downloadFormatState by viewModel.downloadFormatState.collectAsStateWithLifecycle()
    val resolvedArtists by viewModel.resolvedArtists.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.downloadErrors.collect { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val spacing = LocalSonoraSpacing.current
    val haptic = LocalHapticFeedback.current

    var showLyrics by remember { mutableStateOf(false) }
    val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioTimerSheet by remember { mutableStateOf(false) }
    var showArtistPickerSheet by remember { mutableStateOf(false) }
    var songForOptionsSheet by remember { mutableStateOf<com.sonora.music.domain.model.Song?>(null) }

    val song = playbackState.currentSong ?: return
    val videoStreamUrl by viewModel.videoStreamUrl.collectAsStateWithLifecycle()
    LaunchedEffect(isVideoMode, song.videoId) {
        if (isVideoMode) {
            viewModel.loadVideoForSong(song)
        }
    }
    val effectiveArtists = remember(song.artist, resolvedArtists) {
        buildEffectiveArtists(song.artist, resolvedArtists)
    }
    val isLiked = song.videoId in likedIds
    val isDownloaded = song.videoId in downloadedIds
    val isDownloading = song.videoId in downloadingIds

    // Lightweight Artwork Dynamic Tint (no nested MaterialKolor ColorScheme recalculation!)
    var extractedColor by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(song.thumbnailUrl, settings.artworkDynamicColor) {
        if (settings.artworkDynamicColor) {
            kotlinx.coroutines.delay(350L)
            extractedColor = ArtworkColorExtractor.extractSeedColor(context, song.thumbnailUrl)
        } else {
            extractedColor = null
        }
    }
    val baseSurface = MaterialTheme.colorScheme.surface
    val targetSurfaceTint = extractedColor?.let { lerp(baseSurface, it, 0.14f) } ?: baseSurface
    val animatedSurfaceColor by animateColorAsState(
        targetValue = targetSurfaceTint,
        animationSpec = tween(durationMillis = 450),
        label = "surfaceTint",
    )

    // Swipe-down to collapse gesture
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipeDownOffset",
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "artworkScale",
    )
    val playButtonCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 20.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.7f),
        label = "playButtonCorner",
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.roundToInt().coerceAtLeast(0)) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                    },
                    onDragEnd = {
                        if (dragOffsetY > dismissThresholdPx) {
                            dragOffsetY = 0f
                            onCollapse()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f },
                )
            },
        color = animatedSurfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isVideoMode) {
                val infiniteTransition = rememberInfiniteTransition(label = "canvasMotion")
                val canvasScale by infiniteTransition.animateFloat(
                    initialValue = 1.04f,
                    targetValue = 1.15f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12_000),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "canvasScale",
                )
                if (!song.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = if (playbackState.isPlaying) canvasScale else 1.04f
                                scaleY = if (playbackState.isPlaying) canvasScale else 1.04f
                            },
                    )
                }

                val videoPlayer = remember(context) {
                    val loadControl = DefaultLoadControl.Builder()
                        .setBufferDurationsMs(1_500, 5_000, 500, 1_000)
                        .build()
                    ExoPlayer.Builder(context)
                        .setLoadControl(loadControl)
                        .build()
                        .apply {
                            volume = 0f
                            repeatMode = Player.REPEAT_MODE_ONE
                        }
                }
                DisposableEffect(videoPlayer) {
                    onDispose { videoPlayer.release() }
                }
                LaunchedEffect(videoStreamUrl) {
                    val url = videoStreamUrl
                    if (!url.isNullOrBlank()) {
                        videoPlayer.setMediaItem(MediaItem.fromUri(url))
                        videoPlayer.prepare()
                        videoPlayer.seekTo(viewModel.positionMs.value)
                        videoPlayer.playWhenReady = playbackState.isPlaying
                    } else {
                        videoPlayer.stop()
                        videoPlayer.clearMediaItems()
                    }
                }
                LaunchedEffect(playbackState.isPlaying) {
                    videoPlayer.playWhenReady = playbackState.isPlaying
                }
                val currentAudioPos by viewModel.positionMs.collectAsStateWithLifecycle()
                LaunchedEffect(currentAudioPos) {
                    if (!videoStreamUrl.isNullOrBlank() &&
                        kotlin.math.abs(videoPlayer.currentPosition - currentAudioPos) > 1_200L
                    ) {
                        videoPlayer.seekTo(currentAudioPos)
                    }
                }
                if (!videoStreamUrl.isNullOrBlank()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                player = videoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (showLyrics) {
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.84f),
                                    0.5f to Color.Black.copy(alpha = 0.78f),
                                    1f to Color.Black.copy(alpha = 0.92f),
                                )
                            } else {
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.62f),
                                    0.35f to Color.Black.copy(alpha = 0.28f),
                                    0.72f to Color.Black.copy(alpha = 0.72f),
                                    1f to Color.Black.copy(alpha = 0.90f),
                                )
                            },
                        ),
                )
            }

            val baseScheme = MaterialTheme.colorScheme
            val effectiveColorScheme = remember(isVideoMode, baseScheme) {
                if (isVideoMode) {
                    baseScheme.copy(
                        onSurface = Color.White,
                        onSurfaceVariant = Color.White.copy(alpha = 0.78f),
                        primary = Color.White,
                        onPrimary = Color(0xFF1A1A1A),
                        primaryContainer = Color.White.copy(alpha = 0.22f),
                        onPrimaryContainer = Color.White,
                        secondaryContainer = Color.White.copy(alpha = 0.18f),
                        onSecondaryContainer = Color.White,
                        surfaceContainerHigh = Color.Black.copy(alpha = 0.45f),
                        surfaceContainerLow = Color.Black.copy(alpha = 0.35f),
                    )
                } else {
                    baseScheme
                }
            }

            MaterialTheme(colorScheme = effectiveColorScheme) {
                CompositionLocalProvider(LocalContentColor provides effectiveColorScheme.onSurface) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = spacing.spaceSm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                // 1. Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onCollapse) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Tutup Now Playing",
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Playing from ${playbackState.playbackSourceLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = if (isDownloaded) "OFFLINE" else "OPUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showAudioTimerSheet = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Opsi audio & timer",
                        )
                    }
                }

                // Cover | Video Segmented Pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("Cover" to false, "Video" to true).forEach { (label, targetVideoMode) ->
                            val selected = isVideoMode == targetVideoMode
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { viewModel.setVideoMode(targetVideoMode) },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // 2. Hero Artwork, Video Background Spacer, or Synced Lyrics with Shared Element transition
                SharedTransitionLayout(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    AnimatedContent(
                        targetState = showLyrics to isVideoMode,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(260)) togetherWith
                                fadeOut(animationSpec = tween(200))
                        },
                        label = "now_playing_center_transition",
                        modifier = Modifier.fillMaxSize(),
                    ) { (lyricsOpen, videoOpen) ->
                        when {
                            lyricsOpen -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = spacing.spaceMd),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SyncedLyricsView(
                                        lyricsState = lyricsState,
                                        positionMsFlow = viewModel.positionMs,
                                        onSeekTo = viewModel::seekTo,
                                        lyricsStyle = settings.lyricsStyle,
                                        isPlaying = playbackState.isPlaying,
                                        songTitle = song.title,
                                        songArtist = song.artist,
                                        songThumbnailUrl = song.thumbnailUrl,
                                        artworkModifier = Modifier.sharedElement(
                                            sharedContentState = rememberSharedContentState(
                                                key = "now_playing_album_art_${song.videoId}",
                                            ),
                                            animatedVisibilityScope = this@AnimatedContent,
                                        ),
                                    )
                                }
                            }

                            videoOpen -> {
                                Spacer(modifier = Modifier.fillMaxSize())
                            }

                            else -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .scale(artworkScale)
                                            .sharedElement(
                                                sharedContentState = rememberSharedContentState(
                                                    key = "now_playing_album_art_${song.videoId}",
                                                ),
                                                animatedVisibilityScope = this@AnimatedContent,
                                            ),
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ) {
                                        if (!song.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = song.thumbnailUrl,
                                                contentDescription = song.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.MusicNote,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(64.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 3. Track Metadata + Download + Like
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    when {
                                        effectiveArtists.size > 1 -> showArtistPickerSheet = true
                                        effectiveArtists.size == 1 -> {
                                            val artist = effectiveArtists.first()
                                            onCollapse()
                                            onArtistClick(artist.browseId ?: artist.name)
                                        }
                                        else -> {
                                            onCollapse()
                                            onArtistClick(song.artist)
                                        }
                                    }
                                }
                                .padding(top = 4.dp, bottom = 6.dp, end = 8.dp),
                        ) {
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Lihat detail artis",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!isDownloading) viewModel.toggleDownload(song, isDownloaded) },
                    ) {
                        when {
                            isDownloading -> {
                                val progress = downloadProgress[song.videoId] ?: -1f
                                if (progress >= 0f) {
                                    CircularProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                }
                            }
                            isDownloaded -> Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Tersimpan luring",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Unduh luring",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.toggleLike(song, isLiked) }) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Hapus dari disukai" else "Sukai lagu",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.spaceMd))

                // 4. Progress Area (isolated so 250ms ticks don't recompose the whole screen)
                NowPlayingProgressSection(
                    positionMsFlow = viewModel.positionMs,
                    durationMs = playbackState.durationMs,
                    isPlaying = playbackState.isPlaying,
                    onSeekTo = viewModel::seekTo,
                )

                Spacer(modifier = Modifier.height(spacing.spaceMd))

                // 5. Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = viewModel::toggleShuffle) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Acak antrean",
                            tint = if (playbackState.shuffleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    IconButton(
                        onClick = viewModel::skipPrevious,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Lagu sebelumnya",
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.togglePlayPause()
                        },
                        shape = RoundedCornerShape(playButtonCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.size(72.dp),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Jeda lagu" else "Putar lagu",
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    IconButton(
                        onClick = viewModel::skipNext,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Lagu berikutnya",
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    IconButton(onClick = viewModel::cycleRepeatMode) {
                        val repeatIcon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Mode ulang",
                            tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (showLyrics) spacing.spaceMd else 48.dp))

                // 6. Bottom Utility Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TextButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            imageVector = if (showLyrics) Icons.Filled.Lyrics else Icons.Outlined.Lyrics,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Lyrics",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }

                    TextButton(onClick = { showQueueSheet = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queue (${playbackState.queue.size})",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }

                    val timerLabel = when {
                        playbackState.sleepAfterCurrentTrack -> "End Track"
                        playbackState.sleepTimerRemainingMs != null ->
                            formatDurationMs(playbackState.sleepTimerRemainingMs ?: 0L)
                        else -> "Timer"
                    }
                    TextButton(onClick = { showAudioTimerSheet = true }) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = timerLabel,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
            }
            }
        }
    }

        downloadFormatState.song?.let { formatSong ->
            DownloadFormatSheet(
                song = formatSong,
                formats = downloadFormatState.formats,
                isLoading = downloadFormatState.isLoading,
                errorMessage = downloadFormatState.error,
                onSelectFormat = { format -> viewModel.downloadWithFormat(formatSong, format) },
                onDismiss = viewModel::dismissDownloadFormatPicker,
            )
        }

        if (showQueueSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                modifier = Modifier.statusBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.spaceLg),
                ) {
                    Text(
                        text = "Antrean Putar",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                    )
                    val rowHeightPx = with(density) { 66.dp.toPx() }
                    var draggingKey by remember { mutableStateOf<String?>(null) }
                    LazyColumn {
                        itemsIndexed(
                            items = playbackState.queue,
                            key = { idx, _ -> playbackState.queueKeys.getOrElse(idx) { idx.toString() } },
                            contentType = { _, _ -> "queue_song" },
                        ) { index, queueSong ->
                            val itemKey = playbackState.queueKeys.getOrElse(index) { index.toString() }
                            val currentIdx by rememberUpdatedState(index)
                            val lastIdx by rememberUpdatedState(playbackState.queue.lastIndex)
                            val isDragging = draggingKey == itemKey
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.03f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "queueDragScale",
                            )

                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.StartToEnd ||
                                        value == SwipeToDismissBoxValue.EndToStart
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.removeQueueItem(currentIdx)
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            var dragDeltaY by remember { mutableFloatStateOf(0f) }

                            SwipeToDismissBox(
                                state = dismissState,
                                modifier = Modifier
                                    .animateItem()
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .graphicsLayer {
                                        scaleX = dragScale
                                        scaleY = dragScale
                                        shadowElevation = if (isDragging) 16f else 0f
                                    },
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.errorContainer)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Hapus dari antrean",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                },
                            ) {
                                Surface(
                                    color = if (isDragging) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SongListItem(
                                                song = queueSong,
                                                isCurrentlyPlaying = index == playbackState.currentIndex,
                                                onClick = { viewModel.jumpToQueueIndex(currentIdx) },
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .pointerInput(itemKey) {
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            draggingKey = itemKey
                                                            dragDeltaY = 0f
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragDeltaY += dragAmount.y
                                                            val step = (dragDeltaY / rowHeightPx).toInt()
                                                            if (step != 0) {
                                                                val from = currentIdx
                                                                val target = (from + step).coerceIn(0, lastIdx)
                                                                if (target != from) {
                                                                    viewModel.moveQueueItem(from, target)
                                                                    dragDeltaY -= step * rowHeightPx
                                                                    haptic.performHapticFeedback(
                                                                        HapticFeedbackType.TextHandleMove,
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            draggingKey = null
                                                            dragDeltaY = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggingKey = null
                                                            dragDeltaY = 0f
                                                        },
                                                    )
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Apps,
                                                contentDescription = "Geser urutan lagu",
                                                tint = if (isDragging) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAudioTimerSheet) {
            ModalBottomSheet(onDismissRequest = { showAudioTimerSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                ) {
                    Text("Opsi Lagu", style = MaterialTheme.typography.titleMedium)
                    ListItem(
                        headlineContent = { Text("Tambah ke Playlist & Antrean") },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null)
                        },
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                showAudioTimerSheet = false
                                songForOptionsSheet = song
                            },
                    )
                    ListItem(
                        headlineContent = { Text("Lihat Artis") },
                        leadingContent = {
                            Icon(Icons.Filled.Person, contentDescription = null)
                        },
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                showAudioTimerSheet = false
                                when {
                                    effectiveArtists.size > 1 -> showArtistPickerSheet = true
                                    effectiveArtists.size == 1 -> {
                                        val artist = effectiveArtists.first()
                                        onCollapse()
                                        onArtistClick(artist.browseId ?: artist.name)
                                    }
                                    else -> {
                                        onCollapse()
                                        onArtistClick(song.artist)
                                    }
                                }
                            },
                    )
                    ListItem(
                        headlineContent = { Text("Bagikan Lagu") },
                        leadingContent = {
                            Icon(Icons.Filled.Share, contentDescription = null)
                        },
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                showAudioTimerSheet = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${song.title} • ${song.artist}\nhttps://music.youtube.com/watch?v=${song.videoId}",
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Lagu"))
                            },
                    )

                    Spacer(modifier = Modifier.height(spacing.spaceSm))
                    Text("Audio Tweaks", style = MaterialTheme.typography.titleMedium)
                    ListItem(
                        headlineContent = { Text("Skip Silence") },
                        supportingContent = { Text("Lewati bagian hening pada trek audio") },
                        trailingContent = {
                            Switch(
                                checked = playbackState.skipSilenceEnabled,
                                onCheckedChange = viewModel::setSkipSilence,
                            )
                        },
                    )
                    ListItem(
                        headlineContent = { Text("Auto-Radio") },
                        supportingContent = { Text("Tambahkan lagu serupa saat antrean berakhir") },
                        trailingContent = {
                            Switch(
                                checked = playbackState.autoRadioEnabled,
                                onCheckedChange = viewModel::setAutoRadio,
                            )
                        },
                    )

                    Spacer(modifier = Modifier.height(spacing.spaceSm))
                    Text("Sleep Timer", style = MaterialTheme.typography.titleMedium)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    viewModel.startSleepTimer(mins)
                                    showAudioTimerSheet = false
                                },
                                label = { Text("${mins}m") },
                            )
                        }
                        FilterChip(
                            selected = playbackState.sleepAfterCurrentTrack,
                            onClick = {
                                viewModel.setSleepAfterCurrentTrack()
                                showAudioTimerSheet = false
                            },
                            label = { Text("Akhir Lagu") },
                        )
                    }
                    if (playbackState.sleepTimerRemainingMs != null || playbackState.sleepAfterCurrentTrack) {
                        TextButton(
                            onClick = {
                                viewModel.cancelSleepTimer()
                                showAudioTimerSheet = false
                            },
                        ) {
                            Text("Batalkan Sleep Timer")
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                }
            }
        }

        if (showArtistPickerSheet && effectiveArtists.isNotEmpty()) {
            ModalBottomSheet(onDismissRequest = { showArtistPickerSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm)
                        .navigationBarsPadding(),
                ) {
                    Text(
                        text = "Pilih Artis",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = spacing.spaceSm),
                    )
                    effectiveArtists.forEach { artist ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    showArtistPickerSheet = false
                                    onCollapse()
                                    onArtistClick(artist.browseId ?: artist.name)
                                },
                        )
                    }
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                }
            }
        }

        SongOptionsHost(
            song = songForOptionsSheet,
            onDismiss = { songForOptionsSheet = null },
            onOpenArtist = { artist ->
                onCollapse()
                onArtistClick(artist)
            },
        )
}

private fun buildEffectiveArtists(
    songArtist: String,
    resolved: List<com.sonora.music.domain.model.ArtistRef>,
): List<com.sonora.music.domain.model.ArtistRef> {
    if (resolved.size > 1) return resolved
    val trimmed = songArtist.trim()
    val singleResolved = resolved.firstOrNull()
    if (singleResolved != null && singleResolved.name.equals(trimmed, ignoreCase = true)) {
        return resolved
    }
    val parts = trimmed
        .split(Regex("\\s*(?:,|&|\\bfeat\\.|\\bft\\.|\\bfeaturing\\b|\\bwith\\b|\\s+x\\s+)\\s*", RegexOption.IGNORE_CASE))
        .map { it.trim() }
        .filter { it.isNotBlank() && it != "..." }
        .distinct()
    if (parts.size > 1) {
        return parts.map { part ->
            val matched = resolved.firstOrNull { it.name.equals(part, ignoreCase = true) }
            com.sonora.music.domain.model.ArtistRef(name = part, browseId = matched?.browseId)
        }
    }
    return resolved.ifEmpty { listOf(com.sonora.music.domain.model.ArtistRef(name = trimmed, browseId = null)) }
}

@Composable
private fun NowPlayingProgressSection(
    positionMsFlow: kotlinx.coroutines.flow.StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    SquigglyProgressBar(
        progress = progress,
        isPlaying = isPlaying,
        onSeek = { fraction ->
            onSeekTo((fraction * durationMs).toLong())
        },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatDurationMs(positionMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatDurationMs(durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
