package com.sonora.music.ui.screens.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.material.icons.rounded.DirectionsCar
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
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
import com.sonora.music.ui.components.M3ExpressiveSlider
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.components.expressivePressScale
import com.sonora.music.ui.components.formatDurationMs
import com.sonora.music.ui.components.rememberPlayerSharedBoundsModifier
import com.sonora.music.ui.components.rememberPlayerSharedElementModifier
import com.sonora.music.ui.theme.ArtworkColorExtractor
import com.sonora.music.ui.theme.LocalSonoraSpacing
import com.sonora.music.util.ArtistNameSplitter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    onCollapse: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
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
    var isDesktopMode by remember { mutableStateOf(false) }
    var isDrivingMode by remember { mutableStateOf(false) }
    val isVideoMode by viewModel.isVideoMode.collectAsStateWithLifecycle()
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioTimerSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showArtistPickerSheet by remember { mutableStateOf(false) }
    var showShareChoiceSheet by remember { mutableStateOf(false) }
    var showTrackShareCardDialog by remember { mutableStateOf(false) }
    var songForOptionsSheet by remember { mutableStateOf<com.sonora.music.domain.model.Song?>(null) }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val showDesktopLayout = isDesktopMode || isLandscape

    var trackChangeDirection by remember { mutableIntStateOf(1) }
    var lastTrackIndex by remember { mutableIntStateOf(playbackState.currentIndex) }
    LaunchedEffect(playbackState.currentIndex) {
        if (playbackState.currentIndex != lastTrackIndex) {
            trackChangeDirection = if (playbackState.currentIndex > lastTrackIndex) 1 else -1
            lastTrackIndex = playbackState.currentIndex
        }
    }

    BackHandler(enabled = isDrivingMode) {
        isDrivingMode = false
    }

    DisposableEffect(isDrivingMode) {
        val activity = context.findActivity()
        if (activity != null && isDrivingMode) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            val act = context.findActivity()
            if (act != null && isDrivingMode) {
                act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    BackHandler(enabled = isDesktopMode) {
        isDesktopMode = false
    }

    DisposableEffect(isDesktopMode) {
        val activity = context.findActivity()
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            if (isDesktopMode) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val act = context.findActivity()
            if (act != null && isDesktopMode) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val song = playbackState.currentSong ?: return
    val miniToFullArtModifier = rememberPlayerSharedElementModifier(
        key = "mini_to_full_art_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val miniToFullTitleModifier = rememberPlayerSharedBoundsModifier(
        key = "mini_to_full_title_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val miniToFullArtistModifier = rememberPlayerSharedBoundsModifier(
        key = "mini_to_full_artist_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val miniToFullPrevModifier = rememberPlayerSharedElementModifier(
        key = "mini_to_full_prev_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val miniToFullPlayModifier = rememberPlayerSharedElementModifier(
        key = "mini_to_full_play_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val miniToFullNextModifier = rememberPlayerSharedElementModifier(
        key = "mini_to_full_next_${song.videoId}",
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
    val videoStreamUrl by viewModel.videoStreamUrl.collectAsStateWithLifecycle()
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
    var isVideoReady by remember(song.videoId, videoStreamUrl) { mutableStateOf(false) }
    DisposableEffect(videoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }
        }
        videoPlayer.addListener(listener)
        onDispose {
            videoPlayer.removeListener(listener)
            videoPlayer.release()
        }
    }
    LaunchedEffect(videoStreamUrl) {
        isVideoReady = false
        val url = videoStreamUrl
        if (!url.isNullOrBlank()) {
            videoPlayer.setMediaItem(MediaItem.fromUri(url))
            videoPlayer.prepare()
            videoPlayer.seekTo(viewModel.positionMs.value)
            videoPlayer.playWhenReady = isVideoMode && playbackState.isPlaying
        } else {
            videoPlayer.stop()
            videoPlayer.clearMediaItems()
        }
    }
    LaunchedEffect(isVideoMode, playbackState.isPlaying) {
        if (isVideoMode && !videoStreamUrl.isNullOrBlank()) {
            val targetPos = viewModel.positionMs.value
            if (kotlin.math.abs(videoPlayer.currentPosition - targetPos) > 600L) {
                videoPlayer.seekTo(targetPos)
            }
        }
        videoPlayer.playWhenReady = isVideoMode && playbackState.isPlaying
    }
    val currentAudioPosForVideo by viewModel.positionMs.collectAsStateWithLifecycle()
    LaunchedEffect(currentAudioPosForVideo) {
        if (!videoStreamUrl.isNullOrBlank()) {
            val driftThreshold = if (isVideoMode) 1_200L else 5_000L
            if (kotlin.math.abs(videoPlayer.currentPosition - currentAudioPosForVideo) > driftThreshold) {
                videoPlayer.seekTo(currentAudioPosForVideo)
            }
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
            if (isVideoMode && !showDesktopLayout) {
                VideoCanvasBackground(
                    song = song,
                    videoStreamUrl = videoStreamUrl,
                    videoPlayer = videoPlayer,
                    isVideoReady = isVideoReady,
                    isPlaying = playbackState.isPlaying,
                    showLyricsScrim = showLyrics,
                    includeGradientScrim = true,
                )
            }

            val baseScheme = MaterialTheme.colorScheme
            val effectiveColorScheme = remember(isVideoMode, showDesktopLayout, baseScheme) {
                if (isVideoMode && !showDesktopLayout) {
                    val isLightTheme = baseScheme.surface.luminance() > 0.5f
                    if (isLightTheme) {
                        baseScheme.copy(
                            onSurface = Color.White,
                            onSurfaceVariant = Color.White.copy(alpha = 0.78f),
                            primary = baseScheme.inversePrimary,
                            onPrimary = Color(0xFF1A1A1A),
                            primaryContainer = baseScheme.inversePrimary.copy(alpha = 0.28f),
                            onPrimaryContainer = Color.White,
                            secondaryContainer = baseScheme.inversePrimary.copy(alpha = 0.22f),
                            onSecondaryContainer = Color.White,
                            surfaceContainerHigh = Color.Black.copy(alpha = 0.45f),
                            surfaceContainerLow = Color.Black.copy(alpha = 0.35f),
                        )
                    } else {
                        baseScheme.copy(
                            onSurface = Color.White,
                            onSurfaceVariant = Color.White.copy(alpha = 0.78f),
                            surfaceContainerHigh = Color.Black.copy(alpha = 0.45f),
                            surfaceContainerLow = Color.Black.copy(alpha = 0.35f),
                        )
                    }
                } else {
                    baseScheme
                }
            }

            MaterialTheme(colorScheme = effectiveColorScheme) {
                CompositionLocalProvider(LocalContentColor provides effectiveColorScheme.onSurface) {
                    if (isDrivingMode) {
                        NowPlayingDrivingLayout(
                            song = song,
                            playbackState = playbackState,
                            isLiked = isLiked,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipPrevious = viewModel::skipPrevious,
                            onSkipNext = viewModel::skipNext,
                            onToggleLike = { viewModel.toggleLike(song, isLiked) },
                            onToggleShuffle = viewModel::toggleShuffle,
                            onExitDriving = { isDrivingMode = false },
                        )
                    } else if (showDesktopLayout) {
                        NowPlayingDesktopLayout(
                            song = song,
                            effectiveArtists = effectiveArtists,
                            playbackState = playbackState,
                            lyricsState = lyricsState,
                            lyricsStyle = settings.lyricsStyle,
                            lyricsOffsetMs = settings.lyricsOffsetMs,
                            isVideoMode = isVideoMode,
                            videoStreamUrl = videoStreamUrl,
                            videoPlayer = videoPlayer,
                            isVideoReady = isVideoReady,
                            sharedArtModifier = miniToFullArtModifier,
                            isDownloaded = isDownloaded,
                            isDownloading = isDownloading,
                            isLiked = isLiked,
                            downloadProgress = downloadProgress[song.videoId],
                            trackChangeDirection = trackChangeDirection,
                            positionMsFlow = viewModel.positionMs,
                            playButtonCorner = playButtonCorner,
                            onExitDesktop = {
                                if (isDesktopMode) {
                                    isDesktopMode = false
                                } else {
                                    onCollapse()
                                }
                            },
                            onSetVideoMode = viewModel::setVideoMode,
                            onOpenAudioTimer = { showAudioTimerSheet = true },
                            onArtistClick = {
                                when {
                                    effectiveArtists.size > 1 -> showArtistPickerSheet = true
                                    else -> {
                                        val single = effectiveArtists.firstOrNull()
                                        if (single != null) {
                                            isDesktopMode = false
                                            onCollapse()
                                            onArtistClick(single.browseId ?: single.name)
                                        }
                                    }
                                }
                            },
                            onToggleDownload = { if (!isDownloading) viewModel.toggleDownload(song, isDownloaded) },
                            onToggleLike = { viewModel.toggleLike(song, isLiked) },
                            onSeekTo = viewModel::seekTo,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onSkipPrevious = {
                                trackChangeDirection = -1
                                viewModel.skipPrevious()
                            },
                            onTogglePlayPause = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.togglePlayPause()
                            },
                            onSkipNext = {
                                trackChangeDirection = 1
                                viewModel.skipNext()
                            },
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onOpenQueue = { showQueueSheet = true },
                        )
                    } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // 2. Hero Artwork (full-bleed top), Video Background Spacer, or Synced Lyrics
                            SharedTransitionLayout(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .then(if (!isVideoMode) miniToFullArtModifier else Modifier),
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
                                                    .statusBarsPadding()
                                                    .padding(
                                                        top = 98.dp,
                                                        start = 20.dp,
                                                        end = 20.dp,
                                                        bottom = spacing.spaceSm,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                SyncedLyricsView(
                                                    lyricsState = lyricsState,
                                                    positionMsFlow = viewModel.positionMs,
                                                    onSeekTo = viewModel::seekTo,
                                                    lyricsStyle = settings.lyricsStyle,
                                                    lyricsOffsetMs = settings.lyricsOffsetMs,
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
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                DesktopModeCornerButton(
                                                    onClick = { isDesktopMode = true },
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(16.dp),
                                                )
                                            }
                                        }

                                        else -> {
                                            val artShape = RoundedCornerShape(
                                                bottomStart = 32.dp,
                                                bottomEnd = 32.dp,
                                            )
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .sharedElement(
                                                            sharedContentState = rememberSharedContentState(
                                                                key = "now_playing_album_art_${song.videoId}",
                                                            ),
                                                            animatedVisibilityScope = this@AnimatedContent,
                                                        ),
                                                    shape = artShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                ) {
                                                    AnimatedContent(
                                                        targetState = song.videoId to song.thumbnailUrl,
                                                        transitionSpec = {
                                                            val dir = trackChangeDirection
                                                            (slideInHorizontally(
                                                                animationSpec = spring(
                                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                                    stiffness = Spring.StiffnessMediumLow,
                                                                ),
                                                            ) { width -> dir * (width / 4) } +
                                                                scaleIn(initialScale = 0.94f, animationSpec = tween(260)) +
                                                                fadeIn(animationSpec = tween(260))) togetherWith
                                                                (slideOutHorizontally(
                                                                    animationSpec = tween(220),
                                                                ) { width -> -dir * (width / 4) } +
                                                                    scaleOut(targetScale = 0.94f, animationSpec = tween(220)) +
                                                                    fadeOut(animationSpec = tween(200)))
                                                        },
                                                        label = "album_art_song_transition",
                                                    ) { (_, thumbUrl) ->
                                                        if (!thumbUrl.isNullOrBlank()) {
                                                            AsyncImage(
                                                                model = thumbUrl,
                                                                contentDescription = song.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                        } else {
                                                            Box(
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.MusicNote,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(64.dp),
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(148.dp)
                                                        .align(Alignment.TopCenter)
                                                        .background(
                                                            Brush.verticalGradient(
                                                                0f to Color.Black.copy(alpha = 0.58f),
                                                                1f to Color.Transparent,
                                                            ),
                                                        ),
                                                )
                                                DesktopModeCornerButton(
                                                    onClick = { isDesktopMode = true },
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = spacing.spaceSm),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))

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
                            modifier = miniToFullTitleModifier,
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
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .then(miniToFullArtistModifier),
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

                // 5. Expressive Inverted-U Control Dock (Connected Shuffle/Skip & Repeat/Skip + Wavy Play/Pause)
                val playButtonWidth by animateDpAsState(
                    targetValue = if (playbackState.isPlaying) 88.dp else 68.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "play_button_width",
                )
                val playSquircleExp by animateFloatAsState(
                    targetValue = if (playbackState.isPlaying) 4.2f else 2.0f,
                    animationSpec = tween(durationMillis = 320),
                    label = "play_squircle_exp",
                )
                val playWaveAmp by animateFloatAsState(
                    targetValue = if (playbackState.isPlaying) 2.4f else 0f,
                    animationSpec = tween(durationMillis = 320),
                    label = "play_wave_amp",
                )
                val playWaveTransition = rememberInfiniteTransition(label = "play_wave_phase")
                val playWavePhase by playWaveTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = (2f * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2_400, easing = androidx.compose.animation.core.LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "play_wave_phase_val",
                )
                val playWavyShape = WavySquircleShape(
                    exponent = playSquircleExp,
                    waveAmplitudeDp = playWaveAmp,
                    waveCount = 12,
                    phaseRad = if (playbackState.isPlaying) playWavePhase else 0f,
                )

                val skipMs = settings.skipIntervalSec * 1_000L
                val replayIcon = if (settings.skipIntervalSec == 5) Icons.Filled.Replay5 else Icons.Filled.Replay10
                val forwardIcon = if (settings.skipIntervalSec == 5) Icons.Filled.Forward5 else Icons.Filled.Forward10
                val dockBgColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                    alpha = if (isVideoMode) 0.72f else 0.92f,
                )
                val dockTopShape = RoundedCornerShape(
                    topStart = 40.dp,
                    topEnd = 40.dp,
                    bottomStart = 12.dp,
                    bottomEnd = 12.dp,
                )
                val connectedBottomShape = RoundedCornerShape(
                    topStart = 8.dp,
                    topEnd = 8.dp,
                    bottomStart = 28.dp,
                    bottomEnd = 28.dp,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Top connected pill: Shuffle — Prev — Wavy Play/Pause — Next — Repeat
                    Surface(
                        shape = dockTopShape,
                        color = dockBgColor,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (playbackState.shuffleEnabled) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = viewModel::toggleShuffle),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = "Acak antrean",
                                        tint = if (playbackState.shuffleEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    trackChangeDirection = -1
                                    viewModel.skipPrevious()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(miniToFullPrevModifier),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = "Lagu sebelumnya",
                                    modifier = Modifier.size(30.dp),
                                )
                            }

                            val playInteraction = remember { MutableInteractionSource() }
                            FilledIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.togglePlayPause()
                                },
                                interactionSource = playInteraction,
                                shape = playWavyShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .height(68.dp)
                                    .width(playButtonWidth)
                                    .then(miniToFullPlayModifier)
                                    .expressivePressScale(playInteraction, pressedScale = 0.92f),
                            ) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Jeda lagu" else "Putar lagu",
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    trackChangeDirection = 1
                                    viewModel.skipNext()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(miniToFullNextModifier),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Lagu berikutnya",
                                    modifier = Modifier.size(30.dp),
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = viewModel::cycleRepeatMode),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val repeatIcon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                                        Icons.Filled.RepeatOne
                                    } else {
                                        Icons.Filled.Repeat
                                    }
                                    Icon(
                                        imageVector = repeatIcon,
                                        contentDescription = "Mode ulang",
                                        tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Bottom legs of inverted-U: Skip Backward under Shuffle & Skip Forward under Repeat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = connectedBottomShape,
                            color = dockBgColor,
                            modifier = Modifier
                                .size(width = 56.dp, height = 52.dp)
                                .clip(connectedBottomShape)
                                .clickable { viewModel.seekBy(-skipMs) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = replayIcon,
                                    contentDescription = "Mundur ${settings.skipIntervalSec} detik",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        Surface(
                            shape = connectedBottomShape,
                            color = dockBgColor,
                            modifier = Modifier
                                .size(width = 56.dp, height = 52.dp)
                                .clip(connectedBottomShape)
                                .clickable { viewModel.seekBy(skipMs) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = forwardIcon,
                                    contentDescription = "Maju ${settings.skipIntervalSec} detik",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                    TextButton(onClick = { showSleepTimerSheet = true }) {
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

                    // 1. Overlaid Top Bar + Cover | Video Pill
                    val overArtwork = !showLyrics
                    val topTint = if (overArtwork) Color.White else MaterialTheme.colorScheme.onSurface
                    val topSubTint = if (overArtwork) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = spacing.spaceXs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(onClick = onCollapse) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Tutup Now Playing",
                                    tint = topTint,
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
                                        color = topSubTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = if (overArtwork) {
                                            Color.Black.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                    ) {
                                        Text(
                                            text = if (isDownloaded) "OFFLINE" else "OPUS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (overArtwork) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { showAudioTimerSheet = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Opsi lagu & audio",
                                    tint = topTint,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (overArtwork) {
                                Color.Black.copy(alpha = 0.38f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.padding(top = 2.dp),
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
                                            if (overArtwork) Color.White else MaterialTheme.colorScheme.primary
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
                                                if (overArtwork) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                topSubTint
                                            },
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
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
        }
    }

        downloadFormatState.song?.let { formatSong ->
            DownloadFormatSheet(
                song = formatSong,
                formats = downloadFormatState.formats,
                isLoading = downloadFormatState.isLoading,
                errorMessage = downloadFormatState.error,
                isDownloaded = formatSong.videoId in downloadedIds,
                downloadedExtension = downloadFormatState.downloadedExtension,
                onSelectFormat = { format -> viewModel.downloadWithFormat(formatSong, format) },
                onRemoveDownload = { viewModel.removeDownload(formatSong) },
                onRetry = { viewModel.openDownloadFormatPicker(formatSong) },
                onDismiss = viewModel::dismissDownloadFormatPicker,
            )
        }

        if (showQueueSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.statusBarsPadding(),
            ) {
                val queueListState = rememberLazyListState()
                LaunchedEffect(showQueueSheet) {
                    if (playbackState.currentIndex in playbackState.queue.indices) {
                        queueListState.scrollToItem(playbackState.currentIndex)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.spaceLg),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = spacing.spaceSm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Antrean Putar",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${playbackState.queue.size} lagu",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (playbackState.shuffleEnabled) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.toggleShuffle() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = "Acak antrean",
                                        tint = if (playbackState.shuffleEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.cycleRepeatMode() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                                            Icons.Filled.RepeatOne
                                        } else {
                                            Icons.Filled.Repeat
                                        },
                                        contentDescription = "Mode ulang",
                                        tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    val rowHeightPx = with(density) { 74.dp.toPx() }
                    var draggingKey by remember { mutableStateOf<String?>(null) }
                    LazyColumn(
                        state = queueListState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(
                            items = playbackState.queue,
                            key = { idx, _ -> playbackState.queueKeys.getOrElse(idx) { idx.toString() } },
                            contentType = { _, _ -> "queue_song" },
                        ) { index, queueSong ->
                            val itemKey = playbackState.queueKeys.getOrElse(index) { index.toString() }
                            val currentIdx by rememberUpdatedState(index)
                            val lastIdx by rememberUpdatedState(playbackState.queue.lastIndex)
                            val isCurrent = index == playbackState.currentIndex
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
                                            .clip(RoundedCornerShape(20.dp))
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
                                    shape = RoundedCornerShape(20.dp),
                                    color = when {
                                        isDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    tonalElevation = if (isCurrent || isDragging) 3.dp else 0.dp,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SongListItem(
                                                song = queueSong,
                                                isCurrentlyPlaying = isCurrent,
                                                highlightContainer = false,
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
            ModalBottomSheet(
                onDismissRequest = { showAudioTimerSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = spacing.spaceLg)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Mini Track Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(48.dp),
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
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Section 1: Opsi Lagu (Grouped M3 Expressive Card)
                    Text(
                        text = "Opsi Lagu",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OptionsSheetRow(
                                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                title = "Tambah ke Playlist & Antrean",
                                onClick = {
                                    showAudioTimerSheet = false
                                    songForOptionsSheet = song
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            OptionsSheetRow(
                                icon = Icons.Filled.Person,
                                title = "Lihat Artis",
                                onClick = {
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
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            OptionsSheetRow(
                                icon = Icons.Filled.Share,
                                title = "Bagikan Lagu",
                                onClick = {
                                    showAudioTimerSheet = false
                                    showShareChoiceSheet = true
                                },
                            )
                        }
                    }

                    // Section 2: Audio Tweaks (Grouped Card)
                    Text(
                        text = "Audio Tweaks",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setSkipSilence(!playbackState.skipSilenceEnabled) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Skip Silence", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Lewati bagian hening pada trek audio",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = playbackState.skipSilenceEnabled,
                                    onCheckedChange = viewModel::setSkipSilence,
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setAutoRadio(!playbackState.autoRadioEnabled) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-Radio", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Tambahkan lagu serupa saat antrean berakhir",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = playbackState.autoRadioEnabled,
                                    onCheckedChange = viewModel::setAutoRadio,
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            OptionsSheetRow(
                                icon = Icons.Filled.GraphicEq,
                                title = "Equalizer, Bass Boost & Kecepatan",
                                onClick = {
                                    showAudioTimerSheet = false
                                    onCollapse()
                                    onOpenEqualizer()
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            OptionsSheetRow(
                                icon = Icons.Rounded.DirectionsCar,
                                title = "Mode Berkendara (Tombol Besar)",
                                onClick = {
                                    showAudioTimerSheet = false
                                    isDrivingMode = true
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showSleepTimerSheet) {
            ModalBottomSheet(onDismissRequest = { showSleepTimerSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Sleep Timer",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            val activeStatus = when {
                                playbackState.sleepAfterCurrentTrack -> "Berhenti setelah lagu ini selesai"
                                playbackState.sleepTimerRemainingMs != null ->
                                    "Berhenti dalam ${formatDurationMs(playbackState.sleepTimerRemainingMs ?: 0L)}"
                                else -> "Pilih durasi sebelum pemutaran berhenti otomatis"
                            }
                            Text(
                                text = activeStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(15, 30, 60).forEach { mins ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        viewModel.startSleepTimer(mins)
                                        showSleepTimerSheet = false
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (playbackState.sleepAfterCurrentTrack) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .weight(1.35f)
                                .clip(CircleShape)
                                .clickable {
                                    viewModel.setSleepAfterCurrentTrack()
                                    showSleepTimerSheet = false
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            ) {
                                Text(
                                    text = "Akhir Lagu",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (playbackState.sleepAfterCurrentTrack) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (playbackState.sleepTimerRemainingMs != null || playbackState.sleepAfterCurrentTrack) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable {
                                    viewModel.cancelSleepTimer()
                                    showSleepTimerSheet = false
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Batalkan Sleep Timer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.spaceSm))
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

        if (showShareChoiceSheet) {
            ModalBottomSheet(onDismissRequest = { showShareChoiceSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Bagikan Lagu",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OptionsSheetRow(
                                icon = Icons.Filled.Image,
                                title = "Bagikan Kartu Lagu (Gambar)",
                                onClick = {
                                    showShareChoiceSheet = false
                                    showTrackShareCardDialog = true
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                            OptionsSheetRow(
                                icon = Icons.Filled.Link,
                                title = if (song.videoId.startsWith("local_")) {
                                    "Bagikan Judul & Artis (Teks)"
                                } else {
                                    "Bagikan Tautan Lagu (Teks)"
                                },
                                onClick = {
                                    showShareChoiceSheet = false
                                    val shareText = if (song.videoId.startsWith("local_")) {
                                        "${song.title} • ${song.artist}"
                                    } else {
                                        "${song.title} • ${song.artist}\nhttps://music.youtube.com/watch?v=${song.videoId}"
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Lagu"))
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                }
            }
        }

        if (showTrackShareCardDialog) {
            TrackShareCardPreviewDialog(
                song = song,
                accentColorInt = MaterialTheme.colorScheme.primary.toArgb(),
                onDismiss = { showTrackShareCardDialog = false },
            )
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
    val parts = ArtistNameSplitter.splitArtists(trimmed)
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
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveProgress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayProgress = if (isDragging) dragFraction else liveProgress
    M3ExpressiveSlider(
        value = displayProgress,
        onValueChange = { fraction ->
            isDragging = true
            dragFraction = fraction
        },
        onValueChangeFinished = {
            if (isDragging) {
                onSeekTo((dragFraction * durationMs).toLong())
                isDragging = false
            }
        },
        activeColor = MaterialTheme.colorScheme.primary,
        inactiveColor = MaterialTheme.colorScheme.secondaryContainer,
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

@Composable
private fun OptionsSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Morphing superellipse shape with animated wavy perimeter for the Play/Pause button. */
private class WavySquircleShape(
    private val exponent: Float,
    private val waveAmplitudeDp: Float,
    private val waveCount: Int,
    private val phaseRad: Float,
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): Outline {
        val ampPx = with(density) { waveAmplitudeDp.dp.toPx() }
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = (size.width / 2f - ampPx).coerceAtLeast(1f)
        val ry = (size.height / 2f - ampPx).coerceAtLeast(1f)
        val expInv = 2f / exponent.coerceAtLeast(1f)
        val steps = 120
        val path = Path()
        for (i in 0 until steps) {
            val theta = (2.0 * PI * i / steps).toFloat()
            val c = cos(theta)
            val s = sin(theta)
            val baseX = sign(c) * abs(c).pow(expInv) * rx
            val baseY = sign(s) * abs(s).pow(expInv) * ry
            val wave = sin(theta * waveCount + phaseRad) * ampPx
            val x = cx + baseX + c * wave
            val y = cy + baseY + s * wave
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Floating corner button to enter Desktop/Landscape player layout. */
@Composable
private fun DesktopModeCornerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.48f),
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Fullscreen,
                contentDescription = "Mode Desktop",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Renders Motion Canvas / muted ExoPlayer video background with optional gradient scrim. */
@Composable
private fun VideoCanvasBackground(
    song: com.sonora.music.domain.model.Song,
    videoStreamUrl: String?,
    videoPlayer: ExoPlayer,
    isVideoReady: Boolean,
    isPlaying: Boolean,
    showLyricsScrim: Boolean,
    includeGradientScrim: Boolean,
    modifier: Modifier = Modifier,
) {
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
    Box(modifier = modifier.fillMaxSize()) {
        if (!song.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (isPlaying) canvasScale else 1.04f
                        scaleY = if (isPlaying) canvasScale else 1.04f
                    },
            )
        }

        val videoAlpha by animateFloatAsState(
            targetValue = if (isVideoReady && !videoStreamUrl.isNullOrBlank()) 1f else 0f,
            animationSpec = tween(durationMillis = 320),
            label = "videoReadyAlpha",
        )
        if (!videoStreamUrl.isNullOrBlank()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        player = videoPlayer
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha },
            )
        }
        if (includeGradientScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (showLyricsScrim) {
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
    }
}

@Composable
private fun NowPlayingDesktopLayout(
    song: com.sonora.music.domain.model.Song,
    effectiveArtists: List<com.sonora.music.domain.model.ArtistRef>,
    playbackState: com.sonora.music.player.PlaybackUiState,
    lyricsState: LyricsUiState,
    lyricsStyle: com.sonora.music.data.local.LyricsStyle,
    lyricsOffsetMs: Long,
    isVideoMode: Boolean,
    videoStreamUrl: String?,
    videoPlayer: ExoPlayer,
    isVideoReady: Boolean,
    sharedArtModifier: Modifier = Modifier,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    isLiked: Boolean,
    downloadProgress: Float?,
    trackChangeDirection: Int,
    positionMsFlow: kotlinx.coroutines.flow.StateFlow<Long>,
    playButtonCorner: androidx.compose.ui.unit.Dp,
    onExitDesktop: () -> Unit,
    onSetVideoMode: (Boolean) -> Unit,
    onOpenAudioTimer: () -> Unit,
    onArtistClick: () -> Unit,
    onToggleDownload: () -> Unit,
    onToggleLike: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left Panel: Full-bleed Album Art / Video Window with top & bottom gradients + metadata
        Surface(
            shape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
            color = if (isVideoMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight()
                .then(if (!isVideoMode) sharedArtModifier else Modifier),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isVideoMode) {
                    VideoCanvasBackground(
                        song = song,
                        videoStreamUrl = videoStreamUrl,
                        videoPlayer = videoPlayer,
                        isVideoReady = isVideoReady,
                        isPlaying = playbackState.isPlaying,
                        showLyricsScrim = false,
                        includeGradientScrim = false,
                    )
                } else {
                    AnimatedContent(
                        targetState = song.videoId to song.thumbnailUrl,
                        transitionSpec = {
                            val dir = trackChangeDirection
                            (slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) { width -> dir * (width / 4) } +
                                scaleIn(initialScale = 0.94f, animationSpec = tween(260)) +
                                fadeIn(animationSpec = tween(260))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(220),
                                ) { width -> -dir * (width / 4) } +
                                    scaleOut(targetScale = 0.94f, animationSpec = tween(220)) +
                                    fadeOut(animationSpec = tween(200)))
                        },
                        label = "desktop_album_art_transition",
                    ) { (_, thumbUrl) ->
                        if (!thumbUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = thumbUrl,
                                contentDescription = song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Gradient scrims over left panel for crisp white typography
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.58f),
                                0.35f to Color.Transparent,
                                0.58f to Color.Black.copy(alpha = 0.35f),
                                1f to Color.Black.copy(alpha = 0.88f),
                            ),
                        ),
                )

                // Top Overlay: Exit Desktop + Cover | Video Pill + Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onExitDesktop) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = "Keluar Mode Desktop",
                            tint = Color.White,
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf("Cover" to false, "Video" to true).forEach { (label, targetVideoMode) ->
                                val selected = isVideoMode == targetVideoMode
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) Color.White else Color.Transparent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onSetVideoMode(targetVideoMode) },
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color(0xFF1A1A1A) else Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = onOpenAudioTimer) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Opsi audio & timer",
                            tint = Color.White,
                        )
                    }
                }

                // Bottom Overlay on Album Art: Title, Artist, Download, Like
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClick = onArtistClick)
                                .padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Lihat artis",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(onClick = onToggleDownload) {
                        when {
                            isDownloading -> {
                                val prog = downloadProgress ?: -1f
                                if (prog >= 0f) {
                                    CircularProgressIndicator(
                                        progress = { prog },
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                    )
                                }
                            }
                            isDownloaded -> Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Tersimpan luring",
                                tint = Color.White,
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Unduh luring",
                                tint = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Hapus dari disukai" else "Sukai lagu",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Right Panel: Synced Lyrics (top) + M3 Slider & Control Dock (bottom)
        Column(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                SyncedLyricsView(
                    lyricsState = lyricsState,
                    positionMsFlow = positionMsFlow,
                    onSeekTo = onSeekTo,
                    lyricsStyle = lyricsStyle,
                    lyricsOffsetMs = lyricsOffsetMs,
                    isPlaying = playbackState.isPlaying,
                )
            }

            NowPlayingProgressSection(
                positionMsFlow = positionMsFlow,
                durationMs = playbackState.durationMs,
                isPlaying = playbackState.isPlaying,
                onSeekTo = onSeekTo,
            )

            val desktopPlayWidth by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 82.dp else 64.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "desktop_play_width",
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                    alpha = if (isVideoMode) 0.72f else 0.92f,
                ),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = onToggleShuffle) {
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
                    IconButton(onClick = onSkipPrevious) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Lagu sebelumnya",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    val playInteraction = remember { MutableInteractionSource() }
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        interactionSource = playInteraction,
                        shape = RoundedCornerShape(playButtonCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .height(58.dp)
                            .width(desktopPlayWidth)
                            .expressivePressScale(playInteraction, pressedScale = 0.92f),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Jeda lagu" else "Putar lagu",
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    IconButton(onClick = onSkipNext) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Lagu berikutnya",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    IconButton(onClick = onCycleRepeat) {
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
                    IconButton(onClick = onOpenQueue) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Antrean putar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackShareCardPreviewDialog(
    song: com.sonora.music.domain.model.Song,
    accentColorInt: Int,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var renderedCard by remember(song.videoId) { mutableStateOf<RenderedTrackShareCard?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(song.videoId) {
        renderedCard = TrackShareCardRenderer.renderCard(context, song, accentColorInt)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kartu Lagu Sonora", fontWeight = FontWeight.Bold) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                contentAlignment = Alignment.Center,
            ) {
                val card = renderedCard
                if (card == null) {
                    CircularProgressIndicator()
                } else {
                    androidx.compose.foundation.Image(
                        bitmap = card.bitmap.asImageBitmap(),
                        contentDescription = song.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp)),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = renderedCard != null,
                onClick = {
                    val card = renderedCard ?: return@Button
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, card.shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu Lagu"))
                },
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    enabled = renderedCard != null && !isSaving,
                    onClick = {
                        val card = renderedCard ?: return@TextButton
                        scope.launch {
                            isSaving = true
                            TrackShareCardRenderer.saveToGallery(context, card.bitmap)
                                .onSuccess {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Kartu lagu disimpan ke Galeri",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .onFailure { err ->
                                    android.widget.Toast.makeText(
                                        context,
                                        err.localizedMessage ?: "Gagal menyimpan",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            isSaving = false
                        }
                    },
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Simpan")
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
