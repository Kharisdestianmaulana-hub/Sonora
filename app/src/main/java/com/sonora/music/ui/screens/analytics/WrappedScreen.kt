package com.sonora.music.ui.screens.analytics

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.Download
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.sonora.music.R
import com.sonora.music.ui.components.expressiveConnectedShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.ExpressiveFlowerShape
import com.sonora.music.ui.components.expressiveSegmentedShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val WRAPPED_SLIDE_COUNT = 8

@Composable
fun WrappedScreen(
    initialSlide: Int = 0,
    onClose: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val wrapped = uiState.wrappedSummary
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }

    val scheme = MaterialTheme.colorScheme

    if (wrapped == null || !wrapped.isUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surface)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = scheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.08f),
                        color = scheme.primary,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Sonora Wrapped belum terbuka",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSecondaryContainer,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (wrapped != null) {
                            "Putar ${wrapped.remainingPlays} lagu & ${wrapped.remainingMinutes} menit lagi untuk membuka kilas balikmu."
                        } else {
                            "Wrapped muncul setiap 1 Desember – 15 Januari."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSecondaryContainer.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = onClose) {
                        Text("Tutup")
                    }
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialSlide.coerceIn(0, WRAPPED_SLIDE_COUNT - 1),
        pageCount = { WRAPPED_SLIDE_COUNT },
    )
    var isAutoPlaying by remember { mutableStateOf(true) }
    var slideProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pagerState.settledPage) {
        slideProgress = if (pagerState.settledPage == WRAPPED_SLIDE_COUNT - 1) 1f else 0f
    }

    LaunchedEffect(pagerState.settledPage, isAutoPlaying, isSharing, isSavingImage) {
        val current = pagerState.settledPage
        if (current >= WRAPPED_SLIDE_COUNT - 1) {
            slideProgress = 1f
            return@LaunchedEffect
        }
        if (!isAutoPlaying || isSharing || isSavingImage) return@LaunchedEffect
        val totalMs = 6_000L
        val stepMs = 50L
        while (slideProgress < 1f) {
            delay(stepMs)
            slideProgress = (slideProgress + stepMs.toFloat() / totalMs.toFloat()).coerceAtMost(1f)
        }
        if (current < WRAPPED_SLIDE_COUNT - 1) {
            pagerState.animateScrollToPage(current + 1)
        }
    }

    LaunchedEffect(wrapped.year, wrapped.isUnlocked) {
        if (wrapped.isUnlocked) {
            viewModel.autoPlayWrappedTopSong(wrapped)
        }
    }

    val (slideBg, slideOnBg, accentShapeColor) = when (pagerState.currentPage) {
        0 -> Triple(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
        1 -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, scheme.tertiary)
        2 -> Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.primary)
        3 -> Triple(scheme.primary, scheme.onPrimary, scheme.tertiaryContainer)
        4 -> Triple(scheme.surfaceContainerHigh, scheme.onSurface, scheme.secondaryContainer)
        5 -> Triple(scheme.tertiary, scheme.onTertiary, scheme.primaryContainer)
        6 -> Triple(scheme.surfaceContainer, scheme.onSurface, scheme.primaryContainer)
        else -> Triple(scheme.inverseSurface, scheme.inverseOnSurface, scheme.primaryContainer)
    }

    val animatedBg by animateColorAsState(slideBg, animationSpec = tween(420), label = "wrappedBg")
    val animatedOnBg by animateColorAsState(slideOnBg, animationSpec = tween(420), label = "wrappedOnBg")
    val animatedAccent by animateColorAsState(accentShapeColor, animationSpec = tween(420), label = "wrappedAccent")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Eccentric Material You decorative background shapes
        WrappedExpressiveBackdrop(
            page = pagerState.currentPage,
            accentColor = animatedAccent,
            onBgColor = animatedOnBg,
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page) {
                        detectTapGestures { offset ->
                            val width = size.width.toFloat()
                            if (offset.x < width * 0.22f) {
                                if (page > 0) {
                                    scope.launch { pagerState.animateScrollToPage(page - 1) }
                                }
                            } else if (offset.x > width * 0.78f) {
                                if (page < WRAPPED_SLIDE_COUNT - 1) {
                                    scope.launch { pagerState.animateScrollToPage(page + 1) }
                                }
                            }
                        }
                    }
                    .padding(top = 78.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
            ) {
                when (page) {
                    0 -> WrappedIntroSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 0,
                    )
                    1 -> WrappedPersonaSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 1,
                    )
                    2 -> WrappedGenresSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 2,
                    )
                    3 -> WrappedTopArtistSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 3,
                    )
                    4 -> WrappedTopFiveArtistsSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 4,
                    )
                    5 -> WrappedTopSongSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 5,
                        onPlaySong = { song ->
                            viewModel.playSong(song, wrapped.topSongs.map { it.song })
                        },
                    )
                    6 -> WrappedTopFiveSongsSlide(
                        wrapped = wrapped,
                        onBg = animatedOnBg,
                        isActive = pagerState.currentPage == 6,
                        playlistSaved = uiState.wrappedPlaylistSaved,
                        onSavePlaylist = { viewModel.saveWrappedPlaylist() },
                        onPlaySong = { song ->
                            viewModel.playSong(song, wrapped.topSongs.map { it.song })
                        },
                    )
                    else -> WrappedSummaryShareSlide(
                        wrapped = wrapped,
                        isActive = pagerState.currentPage == 7,
                        playlistSaved = uiState.wrappedPlaylistSaved,
                        isSharing = isSharing,
                        isSavingImage = isSavingImage,
                        onSavePlaylist = { viewModel.saveWrappedPlaylist() },
                        onSaveImage = {
                            if (!isSavingImage) {
                                scope.launch {
                                    isSavingImage = true
                                    try {
                                        saveWrappedSlideToGallery(
                                            context = context,
                                            wrapped = wrapped,
                                            slideIndex = 7,
                                            bgInt = scheme.primaryContainer.toArgb(),
                                            cardInt = scheme.surface.toArgb(),
                                            accentInt = scheme.primary.toArgb(),
                                            secondaryInt = scheme.tertiaryContainer.toArgb(),
                                            textInt = scheme.onSurface.toArgb(),
                                            subTextInt = scheme.onSurfaceVariant.toArgb(),
                                        )
                                    } finally {
                                        isSavingImage = false
                                    }
                                }
                            }
                        },
                        onShareCard = {
                            if (!isSharing) {
                                scope.launch {
                                    isSharing = true
                                    try {
                                        shareWrappedCard(
                                            context = context,
                                            wrapped = wrapped,
                                            bgInt = scheme.primaryContainer.toArgb(),
                                            cardInt = scheme.surface.toArgb(),
                                            accentInt = scheme.primary.toArgb(),
                                            secondaryInt = scheme.tertiaryContainer.toArgb(),
                                            textInt = scheme.onSurface.toArgb(),
                                            subTextInt = scheme.onSurfaceVariant.toArgb(),
                                        )
                                    } finally {
                                        isSharing = false
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        // Top story progress bar & actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(WRAPPED_SLIDE_COUNT) { index ->
                    val segmentProgress = when {
                        index < pagerState.currentPage -> 1f
                        index == pagerState.currentPage -> slideProgress.coerceIn(0f, 1f)
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(animatedOnBg.copy(alpha = 0.24f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(segmentProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(animatedOnBg),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = animatedOnBg.copy(alpha = 0.12f),
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sonora_logo),
                            contentDescription = "Sonora",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "SONORA WRAPPED ${wrapped.year}",
                            style = MaterialTheme.typography.labelMedium,
                            color = animatedOnBg,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = { isAutoPlaying = !isAutoPlaying }) {
                        Icon(
                            imageVector = if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isAutoPlaying) "Jeda auto geser" else "Putar auto geser",
                            tint = animatedOnBg,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!isSavingImage) {
                                scope.launch {
                                    isSavingImage = true
                                    try {
                                        saveWrappedSlideToGallery(
                                            context = context,
                                            wrapped = wrapped,
                                            slideIndex = pagerState.currentPage,
                                            bgInt = scheme.primaryContainer.toArgb(),
                                            cardInt = scheme.surface.toArgb(),
                                            accentInt = scheme.primary.toArgb(),
                                            secondaryInt = scheme.tertiaryContainer.toArgb(),
                                            textInt = scheme.onSurface.toArgb(),
                                            subTextInt = scheme.onSurfaceVariant.toArgb(),
                                        )
                                    } finally {
                                        isSavingImage = false
                                    }
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Simpan slide ke gambar",
                            tint = animatedOnBg,
                        )
                    }
                    IconButton(onClick = { viewModel.saveWrappedPlaylist() }) {
                        Icon(
                            imageVector = if (uiState.wrappedPlaylistSaved) {
                                Icons.AutoMirrored.Rounded.PlaylistAddCheck
                            } else {
                                Icons.AutoMirrored.Rounded.PlaylistAdd
                            },
                            contentDescription = if (uiState.wrappedPlaylistSaved) {
                                "Playlist tersimpan"
                            } else {
                                "Simpan playlist Wrapped"
                            },
                            tint = animatedOnBg,
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup Wrapped",
                            tint = animatedOnBg,
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.wrappedEnter(
    isActive: Boolean,
    delayMs: Int = 0,
    startScale: Float = 0.92f,
): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(isActive) {
        if (isActive) {
            if (delayMs > 0) delay(delayMs.toLong())
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "wrappedAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else startScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "wrappedScale",
    )
    val translateY by animateFloatAsState(
        targetValue = if (visible) 0f else 28f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "wrappedTranslateY",
    )
    graphicsLayer {
        this.alpha = alpha
        this.scaleX = scale
        this.scaleY = scale
        this.translationY = translateY
    }
}

@Composable
private fun WrappedExpressiveBackdrop(
    page: Int,
    accentColor: Color,
    onBgColor: Color,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "backdropMotion")
    val slowSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "slowSpin",
    )
    val gentleFloat by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gentleFloat",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        val flowerShape = remember { ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.08f) }
        val burstShape = remember { ExpressiveFlowerShape(petals = 14, amplitudeRatio = 0.06f) }

        when (page % 3) {
            0 -> {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 74.dp, y = 46.dp + gentleFloat.dp)
                        .rotate(slowSpin)
                        .clip(flowerShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                )
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.BottomStart)
                        .offset(x = (-70).dp, y = 70.dp - gentleFloat.dp)
                        .clip(RoundedCornerShape(64.dp))
                        .rotate(-22f + gentleFloat * 0.6f)
                        .background(onBgColor.copy(alpha = 0.08f)),
                )
            }
            1 -> {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .align(Alignment.TopStart)
                        .offset(x = (-88).dp, y = 80.dp + gentleFloat.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                )
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 76.dp, y = 60.dp - gentleFloat.dp)
                        .rotate(-slowSpin * 0.8f)
                        .clip(burstShape)
                        .background(onBgColor.copy(alpha = 0.09f)),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .align(Alignment.CenterEnd)
                        .offset(x = 110.dp, y = (-120).dp + gentleFloat.dp)
                        .rotate(24f + gentleFloat)
                        .clip(RoundedCornerShape(72.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                )
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .align(Alignment.BottomStart)
                        .offset(x = (-54).dp, y = 40.dp - gentleFloat.dp)
                        .rotate(slowSpin * 0.6f)
                        .clip(flowerShape)
                        .background(onBgColor.copy(alpha = 0.08f)),
                )
            }
        }
    }
}

@Composable
private fun WrappedIntroSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    var countTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(isActive) {
        if (isActive) countTrigger = true
    }
    val animMinutes by animateIntAsState(
        targetValue = if (countTrigger) wrapped.totalMinutes.toInt() else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "animMinutes",
    )
    val animPlays by animateIntAsState(
        targetValue = if (countTrigger) wrapped.totalPlays else 0,
        animationSpec = tween(durationMillis = 900, delayMillis = 120, easing = FastOutSlowInEasing),
        label = "animPlays",
    )
    val animStreak by animateIntAsState(
        targetValue = if (countTrigger) wrapped.streakDays else 0,
        animationSpec = tween(durationMillis = 800, delayMillis = 220, easing = FastOutSlowInEasing),
        label = "animStreak",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            modifier = Modifier.wrappedEnter(isActive, delayMs = 40),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = scheme.primary,
                shape = CircleShape,
            ) {
                Text(
                    text = "Kilas Balik Musikmu",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            if (wrapped.isLateJoiner) {
                Surface(
                    color = scheme.tertiary,
                    shape = CircleShape,
                ) {
                    Text(
                        text = "Bergabung di Akhir Tahun",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onTertiary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "${wrapped.year}",
            fontSize = 84.sp,
            fontWeight = FontWeight.Black,
            color = onBg,
            lineHeight = 86.sp,
            letterSpacing = (-2).sp,
            modifier = Modifier.wrappedEnter(isActive, delayMs = 90, startScale = 0.84f),
        )
        Text(
            text = "dalam suara &\nirama pilihanmu.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = onBg.copy(alpha = 0.88f),
            modifier = Modifier.wrappedEnter(isActive, delayMs = 150),
        )
        Spacer(modifier = Modifier.height(30.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .wrappedEnter(isActive, delayMs = 200),
                color = scheme.surface,
                shape = RoundedCornerShape(28.dp),
            ) {
                WrappedBlockStat(
                    icon = Icons.Rounded.Schedule,
                    value = "$animMinutes",
                    label = "Menit",
                    tint = scheme.onSurface,
                    accent = scheme.primary,
                )
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .wrappedEnter(isActive, delayMs = 280),
                color = scheme.tertiaryContainer,
                shape = RoundedCornerShape(
                    topStart = 32.dp,
                    topEnd = 12.dp,
                    bottomStart = 12.dp,
                    bottomEnd = 32.dp,
                ),
            ) {
                WrappedBlockStat(
                    icon = Icons.Rounded.GraphicEq,
                    value = "$animPlays",
                    label = "Putaran",
                    tint = scheme.onTertiaryContainer,
                    accent = scheme.tertiary,
                )
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .wrappedEnter(isActive, delayMs = 360),
                color = scheme.secondary,
                shape = CircleShape,
            ) {
                WrappedBlockStat(
                    icon = Icons.Rounded.LocalFireDepartment,
                    value = "${animStreak}h",
                    label = "Hari Aktif",
                    tint = scheme.onSecondary,
                    accent = scheme.onSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = "Geser atau ketuk sisi kanan layar →",
            style = MaterialTheme.typography.labelLarge,
            color = onBg.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun WrappedBlockStat(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    accent: Color,
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = tint,
            fontWeight = FontWeight.Black,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.8f),
            maxLines = 1,
        )
    }
}

@Composable
private fun WrappedPersonaSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "KEPRIBADIAN MUSIKMU",
            style = MaterialTheme.typography.labelLarge,
            color = onBg.copy(alpha = 0.78f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.wrappedEnter(isActive, delayMs = 40),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            color = scheme.tertiary,
            shape = RoundedCornerShape(
                topStart = 36.dp,
                topEnd = 14.dp,
                bottomStart = 14.dp,
                bottomEnd = 36.dp,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .wrappedEnter(isActive, delayMs = 110, startScale = 0.88f),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = wrapped.personaTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = scheme.onTertiary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = wrapped.personaSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onTertiary.copy(alpha = 0.9f),
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        val rows = listOf(
            Triple(Icons.Rounded.Schedule, "Waktu Paling Aktif", wrapped.peakTimeSlot),
            Triple(Icons.Rounded.CalendarMonth, "Hari Paling Sering", wrapped.activeDayLabel),
            Triple(Icons.Rounded.Verified, "Tingkat Tuntas Lagu", "${wrapped.completionRatePercent}%"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEachIndexed { index, (icon, label, value) ->
                Surface(
                    color = scheme.surface,
                    shape = expressiveSegmentedShape(index, rows.size),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrappedEnter(isActive, delayMs = 200 + index * 80),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = scheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedGenresSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val genres = wrapped.topGenres
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = onBg)
            Text(
                text = "GENRE KESUKAAN",
                style = MaterialTheme.typography.labelLarge,
                color = onBg.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = genres.firstOrNull()?.genre ?: "Pop",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Black,
            color = onBg,
        )
        Text(
            text = "warna musik paling dominan sepanjang ${wrapped.year}.",
            style = MaterialTheme.typography.bodyLarge,
            color = onBg.copy(alpha = 0.84f),
        )
        Spacer(modifier = Modifier.height(26.dp))

        val pillColors = listOf(
            scheme.primary to scheme.onPrimary,
            scheme.secondary to scheme.onSecondary,
            scheme.tertiary to scheme.onTertiary,
            scheme.surface to scheme.onSurface,
            scheme.secondaryContainer to scheme.onSecondaryContainer,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            genres.forEachIndexed { index, stat ->
                val (fillColor, textColor) = pillColors[index % pillColors.size]
                var barTrigger by remember { mutableStateOf(false) }
                LaunchedEffect(isActive) {
                    if (isActive) {
                        delay((120 + index * 90).toLong())
                        barTrigger = true
                    }
                }
                val animFraction by animateFloatAsState(
                    targetValue = if (barTrigger) stat.fraction.coerceIn(0.28f, 1f) else 0.12f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                    label = "genreBar$index",
                )
                Surface(
                    color = scheme.surface.copy(alpha = 0.45f),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .wrappedEnter(isActive, delayMs = 80 + index * 70),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(fillColor),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${index + 1}. ${stat.genre}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                            )
                            Surface(
                                color = scheme.surface.copy(alpha = 0.9f),
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = "${stat.percent}% · ${stat.totalMinutes} mnt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedTopArtistSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val topArtist = wrapped.topArtists.firstOrNull()
    val artistCover = wrapped.topSongs.firstOrNull {
        topArtist != null && it.song.artist.equals(topArtist.name, ignoreCase = true)
    }?.song?.thumbnailUrl ?: wrapped.topSongs.firstOrNull()?.song?.thumbnailUrl
    val flower = remember { ExpressiveFlowerShape(petals = 12, amplitudeRatio = 0.075f) }
    val infiniteTransition = rememberInfiniteTransition(label = "artistFlower")
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "haloRotation",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = scheme.tertiaryContainer,
            shape = CircleShape,
            modifier = Modifier.wrappedEnter(isActive, delayMs = 40),
        ) {
            Text(
                text = "ARTIS #1 TAHUN INI",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onTertiaryContainer,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            )
        }
        Spacer(modifier = Modifier.height(26.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(236.dp)
                .wrappedEnter(isActive, delayMs = 120, startScale = 0.78f),
        ) {
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .rotate(haloRotation)
                    .clip(flower)
                    .background(scheme.tertiaryContainer),
            )
            Box(
                modifier = Modifier
                    .size(214.dp)
                    .clip(flower)
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!artistCover.isNullOrBlank()) {
                    AsyncImage(
                        model = artistCover,
                        contentDescription = topArtist?.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(64.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = topArtist?.name ?: "-",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = onBg,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (topArtist != null) {
            Surface(
                color = scheme.surface,
                shape = CircleShape,
            ) {
                Text(
                    text = "${topArtist.playCount}x diputar · ${topArtist.totalMinutes} menit menemanimu",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun WrappedTopFiveArtistsSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val artists = wrapped.topArtists.take(5)
    val badgeColors = listOf(
        scheme.primary to scheme.onPrimary,
        scheme.tertiary to scheme.onTertiary,
        scheme.secondary to scheme.onSecondary,
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "TOP 5 ARTIS TERATAS",
            style = MaterialTheme.typography.labelLarge,
            color = onBg.copy(alpha = 0.78f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Musisi yang paling sering menemanimu.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = onBg,
        )
        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            artists.forEachIndexed { index, artist ->
                val (badgeBg, badgeFg) = badgeColors[index % badgeColors.size]
                val coverUrl = wrapped.topSongs.firstOrNull {
                    it.song.artist.equals(artist.name, ignoreCase = true)
                }?.song?.thumbnailUrl

                Surface(
                    color = if (index == 0) scheme.primaryContainer else scheme.surface,
                    shape = expressiveSegmentedShape(index, artists.size),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrappedEnter(isActive, delayMs = 80 + index * 70),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = if (index == 0) {
                                ExpressiveFlowerShape(petals = 8, amplitudeRatio = 0.08f)
                            } else {
                                CircleShape
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }

                        if (!coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = artist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (index == 0) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = 0.1f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(artist.fraction.coerceIn(0.14f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(badgeBg),
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${artist.totalMinutes} mnt",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (index == 0) scheme.onPrimaryContainer else scheme.onSurface,
                            )
                            Text(
                                text = "${artist.playCount}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (index == 0) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
                                    .copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedTopSongSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
    onPlaySong: (Song) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topSong = wrapped.topSongs.firstOrNull()
    val coverShape = RoundedCornerShape(
        topStart = 44.dp,
        topEnd = 16.dp,
        bottomStart = 16.dp,
        bottomEnd = 44.dp,
    )
    val pulseTransition = rememberInfiniteTransition(label = "playPulse")
    val buttonPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "buttonPulse",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = scheme.primaryContainer,
            shape = CircleShape,
        ) {
            Text(
                text = "LAGU PALING SERING DIPUTAR",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onPrimaryContainer,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Surface(
            color = scheme.surface,
            shape = coverShape,
            modifier = Modifier
                .size(236.dp)
                .wrappedEnter(isActive, delayMs = 100, startScale = 0.8f),
        ) {
            if (!topSong?.song?.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = topSong?.song?.thumbnailUrl,
                    contentDescription = topSong?.song?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(64.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = topSong?.song?.title ?: "-",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = onBg,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = topSong?.song?.artist ?: "-",
            style = MaterialTheme.typography.titleMedium,
            color = onBg.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (topSong != null) {
            Surface(
                color = scheme.surface,
                shape = CircleShape,
            ) {
                Text(
                    text = "${topSong.playCount} putaran · ${topSong.totalMinutes} menit",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onPlaySong(topSong.song) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
                shape = CircleShape,
                modifier = Modifier.graphicsLayer {
                    scaleX = buttonPulse
                    scaleY = buttonPulse
                },
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Putar Lagu #1", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun WrappedTopFiveSongsSlide(
    wrapped: WrappedSummary,
    onBg: Color,
    isActive: Boolean,
    playlistSaved: Boolean,
    onSavePlaylist: () -> Unit,
    onPlaySong: (Song) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val songs = wrapped.topSongs.take(5)
    val badgeColors = listOf(
        scheme.primary to scheme.onPrimary,
        scheme.tertiary to scheme.onTertiary,
        scheme.secondary to scheme.onSecondary,
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "TOP 5 LAGU TERATAS",
            style = MaterialTheme.typography.labelLarge,
            color = onBg.copy(alpha = 0.78f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Soundtrack andalanmu di ${wrapped.year}.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = onBg,
        )
        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            songs.forEachIndexed { index, item ->
                val (badgeBg, badgeFg) = badgeColors[index % badgeColors.size]
                Surface(
                    color = if (index == 0) scheme.tertiaryContainer else scheme.surface,
                    shape = expressiveSegmentedShape(index, songs.size),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrappedEnter(isActive, delayMs = 80 + index * 70)
                        .clickable { onPlaySong(item.song) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = if (index == 0) {
                                ExpressiveFlowerShape(petals = 8, amplitudeRatio = 0.08f)
                            } else {
                                CircleShape
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        AsyncImage(
                            model = item.song.thumbnailUrl,
                            contentDescription = item.song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.surfaceContainerHigh),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.song.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (index == 0) scheme.onTertiaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (index == 0) scheme.onTertiaryContainer else scheme.onSurfaceVariant)
                                    .copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${item.playCount}x",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (index == 0) scheme.onTertiaryContainer else scheme.onSurface,
                            )
                            Text(
                                text = "${item.totalMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (index == 0) scheme.onTertiaryContainer else scheme.onSurfaceVariant)
                                    .copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onSavePlaylist,
            enabled = !playlistSaved && wrapped.topSongs.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (playlistSaved) scheme.tertiary else scheme.primary,
                contentColor = if (playlistSaved) scheme.onTertiary else scheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = if (playlistSaved) {
                    Icons.AutoMirrored.Rounded.PlaylistAddCheck
                } else {
                    Icons.AutoMirrored.Rounded.PlaylistAdd
                },
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (playlistSaved) {
                    "Tersimpan: Sonora Wrapped ${wrapped.year}"
                } else {
                    "Simpan Playlist Sonora Wrapped ${wrapped.year}"
                },
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun WrappedSummaryShareSlide(
    wrapped: WrappedSummary,
    isActive: Boolean,
    playlistSaved: Boolean,
    isSharing: Boolean,
    isSavingImage: Boolean,
    onSavePlaylist: () -> Unit,
    onSaveImage: () -> Unit,
    onShareCard: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topSong = wrapped.topSongs.firstOrNull()
    val topArtist = wrapped.topArtists.firstOrNull()
    val topGenre = wrapped.topGenres.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = scheme.primaryContainer,
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .wrappedEnter(isActive, delayMs = 80, startScale = 0.88f),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = scheme.primary,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sonora_logo),
                                contentDescription = "Sonora",
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "SONORA WRAPPED ${wrapped.year}",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onPrimary,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                            )
                        }
                    }
                    Text(
                        text = "${wrapped.totalMinutes} mnt",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onPrimaryContainer,
                        fontWeight = FontWeight.Black,
                    )
                }

                if (topSong != null) {
                    Surface(
                        color = scheme.surface,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                model = topSong.song.thumbnailUrl,
                                contentDescription = topSong.song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(scheme.surfaceContainerHigh),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAGU #1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = topSong.song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = topSong.song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = scheme.tertiaryContainer,
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "ARTIS #1",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onTertiaryContainer.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = topArtist?.name ?: "-",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onTertiaryContainer,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = scheme.secondaryContainer,
                        shape = CircleShape,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = "GENRE #1",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSecondaryContainer.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = topGenre?.genre ?: "-",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSecondaryContainer,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Surface(
                    color = scheme.tertiary,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wrapped.personaTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onTertiary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${wrapped.totalPlays} putaran · ${wrapped.streakDays} hari aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onTertiary.copy(alpha = 0.85f),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = scheme.onTertiary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onShareCard,
            enabled = !isSharing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ),
        ) {
            if (isSharing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(Icons.Rounded.Share, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Bagikan Kartu Wrapped", fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Connected Expressive Buttons: Save Image (left) + Save Playlist (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Button(
                onClick = onSaveImage,
                enabled = !isSavingImage,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = expressiveConnectedShape(index = 0, count = 2),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ),
            ) {
                if (isSavingImage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Simpan Gambar",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onSavePlaylist,
                enabled = !playlistSaved && wrapped.topSongs.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = expressiveConnectedShape(index = 1, count = 2),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    disabledContainerColor = scheme.tertiaryContainer,
                    disabledContentColor = scheme.onTertiaryContainer,
                ),
            ) {
                Icon(
                    imageVector = if (playlistSaved) {
                        Icons.AutoMirrored.Rounded.PlaylistAddCheck
                    } else {
                        Icons.AutoMirrored.Rounded.PlaylistAdd
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (playlistSaved) "Tersimpan" else "Simpan Playlist",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private suspend fun renderWrappedSlideBitmap(
    context: Context,
    wrapped: WrappedSummary,
    slideIndex: Int,
    bgInt: Int,
    cardInt: Int,
    accentInt: Int,
    secondaryInt: Int,
    textInt: Int,
    subTextInt: Int,
): Bitmap = withContext(Dispatchers.IO) {
    val width = 1080
    val height = 1440
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Material You vibrant solid backdrop + geometric color-blocking
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgInt }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryInt }
    canvas.drawCircle(width - 90f, 130f, 240f, decoPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardInt }
    canvas.drawRoundRect(RectF(64f, 92f, width - 64f, height - 92f), 64f, 64f, cardPaint)

    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt }
    canvas.drawRoundRect(RectF(112f, 148f, 640f, 224f), 38f, 38f, pillPaint)

    val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cardInt
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textInt
        textSize = 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val accentTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentInt
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textInt
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subTextInt
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    canvas.drawText("SONORA WRAPPED ${wrapped.year}", 144f, 198f, pillTextPaint)

    suspend fun loadCoverBitmap(url: String?, targetSize: Int): Bitmap? {
        if (url.isNullOrBlank()) return null
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()
        val result = loader.execute(request)
        val raw = result.image?.toBitmap() ?: return null
        return Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
    }

    when (slideIndex) {
        0 -> {
            canvas.drawText("${wrapped.year}", 112f, 360f, titlePaint.apply { textSize = 112f })
            titlePaint.textSize = 68f
            canvas.drawText("dalam suara & irama.", 112f, 440f, boldBodyPaint)
            canvas.drawText("TOTAL MENDENGARKAN", 112f, 560f, accentTextPaint)
            canvas.drawText("${wrapped.totalMinutes} menit", 112f, 622f, titlePaint)
            canvas.drawText("TOTAL PUTARAN", 112f, 740f, accentTextPaint)
            canvas.drawText("${wrapped.totalPlays} putaran", 112f, 802f, titlePaint)
            canvas.drawText("HARI AKTIF", 112f, 920f, accentTextPaint)
            canvas.drawText("${wrapped.streakDays} hari", 112f, 982f, titlePaint)
        }
        1 -> {
            canvas.drawText("KEPRIBADIAN MUSIKMU", 112f, 300f, accentTextPaint)
            canvas.drawText(
                TextUtils.ellipsize(wrapped.personaTitle, titlePaint, 840f, TextUtils.TruncateAt.END).toString(),
                112f, 390f, titlePaint,
            )
            canvas.drawText("Waktu Paling Aktif: ${wrapped.peakTimeSlot}", 112f, 540f, boldBodyPaint)
            canvas.drawText("Hari Paling Sering: ${wrapped.activeDayLabel}", 112f, 620f, boldBodyPaint)
            canvas.drawText("Tingkat Tuntas Lagu: ${wrapped.completionRatePercent}%", 112f, 700f, boldBodyPaint)
        }
        2 -> {
            canvas.drawText("GENRE KESUKAAN", 112f, 300f, accentTextPaint)
            canvas.drawText(wrapped.topGenres.firstOrNull()?.genre ?: "Pop", 112f, 390f, titlePaint)
            var y = 500f
            wrapped.topGenres.take(5).forEachIndexed { idx, genre ->
                canvas.drawText(
                    "${idx + 1}. ${genre.genre} — ${genre.percent}% (${genre.totalMinutes} mnt)",
                    112f, y, boldBodyPaint,
                )
                y += 88f
            }
        }
        3 -> {
            val topArtist = wrapped.topArtists.firstOrNull()
            val artistCover = wrapped.topSongs.firstOrNull {
                topArtist != null && it.song.artist.equals(topArtist.name, ignoreCase = true)
            }?.song?.thumbnailUrl ?: wrapped.topSongs.firstOrNull()?.song?.thumbnailUrl
            canvas.drawText("ARTIS #1 TAHUN INI", 112f, 300f, accentTextPaint)
            loadCoverBitmap(artistCover, 360)?.let { canvas.drawBitmap(it, 112f, 360f, null) }
            canvas.drawText(
                TextUtils.ellipsize(topArtist?.name ?: "-", titlePaint, 840f, TextUtils.TruncateAt.END).toString(),
                112f, 820f, titlePaint,
            )
            if (topArtist != null) {
                canvas.drawText(
                    "${topArtist.playCount}x diputar · ${topArtist.totalMinutes} menit",
                    112f, 890f, subBodyPaint,
                )
            }
        }
        4 -> {
            canvas.drawText("TOP 5 ARTIS TERATAS", 112f, 300f, accentTextPaint)
            var y = 410f
            wrapped.topArtists.take(5).forEachIndexed { idx, artist ->
                val line = TextUtils.ellipsize("${idx + 1}. ${artist.name}", boldBodyPaint, 840f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(line, 112f, y, boldBodyPaint)
                canvas.drawText("${artist.playCount}x · ${artist.totalMinutes} mnt", 160f, y + 48f, subBodyPaint)
                y += 130f
            }
        }
        5 -> {
            val topSong = wrapped.topSongs.firstOrNull()
            canvas.drawText("LAGU #1 TAHUN INI", 112f, 300f, accentTextPaint)
            loadCoverBitmap(topSong?.song?.thumbnailUrl, 360)?.let { canvas.drawBitmap(it, 112f, 360f, null) }
            if (topSong != null) {
                canvas.drawText(
                    TextUtils.ellipsize(topSong.song.title, titlePaint, 840f, TextUtils.TruncateAt.END).toString(),
                    112f, 820f, titlePaint,
                )
                canvas.drawText(
                    TextUtils.ellipsize(topSong.song.artist, boldBodyPaint, 840f, TextUtils.TruncateAt.END).toString(),
                    112f, 892f, boldBodyPaint,
                )
                canvas.drawText("${topSong.playCount} putaran · ${topSong.totalMinutes} menit", 112f, 960f, subBodyPaint)
            }
        }
        6 -> {
            canvas.drawText("TOP 5 LAGU TERATAS", 112f, 300f, accentTextPaint)
            var y = 410f
            wrapped.topSongs.take(5).forEachIndexed { idx, item ->
                val title = TextUtils.ellipsize("${idx + 1}. ${item.song.title}", boldBodyPaint, 840f, TextUtils.TruncateAt.END).toString()
                val artist = TextUtils.ellipsize("${item.song.artist} · ${item.playCount}x", subBodyPaint, 800f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(title, 112f, y, boldBodyPaint)
                canvas.drawText(artist, 160f, y + 46f, subBodyPaint)
                y += 130f
            }
        }
        else -> {
            canvas.drawText(
                TextUtils.ellipsize(wrapped.personaTitle, titlePaint, 840f, TextUtils.TruncateAt.END).toString(),
                112f, 320f, titlePaint,
            )
            canvas.drawText(
                "${wrapped.totalMinutes} menit · ${wrapped.totalPlays} putaran · ${wrapped.streakDays} hari aktif",
                112f, 382f, subBodyPaint,
            )
            val topSong = wrapped.topSongs.firstOrNull()
            val yOffsetStart = 450f
            loadCoverBitmap(topSong?.song?.thumbnailUrl, 260)?.let {
                canvas.drawBitmap(it, 112f, yOffsetStart, null)
            }
            if (topSong != null) {
                val songTitle = TextUtils.ellipsize(topSong.song.title, boldBodyPaint, 540f, TextUtils.TruncateAt.END).toString()
                val songArtist = TextUtils.ellipsize(topSong.song.artist, subBodyPaint, 540f, TextUtils.TruncateAt.END).toString()
                canvas.drawText("LAGU #1", 404f, yOffsetStart + 64f, accentTextPaint)
                canvas.drawText(songTitle, 404f, yOffsetStart + 128f, boldBodyPaint)
                canvas.drawText(songArtist, 404f, yOffsetStart + 184f, subBodyPaint)
            }

            var yOffset = 790f
            canvas.drawText("TOP ARTIS", 112f, yOffset, accentTextPaint)
            yOffset += 56f
            wrapped.topArtists.take(3).forEachIndexed { index, artist ->
                val line = TextUtils.ellipsize("${index + 1}. ${artist.name}", boldBodyPaint, 840f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(line, 112f, yOffset, boldBodyPaint)
                yOffset += 56f
            }

            yOffset += 38f
            canvas.drawText("GENRE KESUKAAN", 112f, yOffset, accentTextPaint)
            yOffset += 56f
            wrapped.topGenres.take(3).forEachIndexed { index, genre ->
                canvas.drawText("${index + 1}. ${genre.genre} (${genre.percent}%)", 112f, yOffset, subBodyPaint)
                yOffset += 50f
            }
        }
    }

    // Draw Sonora Logo + "Sonora Music" footer (use explicit RectF to avoid Bitmap density auto-scaling)
    val logoDrawable = ContextCompat.getDrawable(context, R.drawable.sonora_logo)
    val logoBitmap = logoDrawable?.toBitmap(width = 128, height = 128)
    if (logoBitmap != null) {
        val destRect = RectF(112f, height - 184f, 164f, height - 132f)
        canvas.drawBitmap(logoBitmap, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.drawText("Sonora Music", 182f, height - 146f, accentTextPaint)
    } else {
        canvas.drawText("Sonora Music", 112f, height - 146f, accentTextPaint)
    }

    bitmap
}

private suspend fun shareWrappedCard(
    context: Context,
    wrapped: WrappedSummary,
    bgInt: Int,
    cardInt: Int,
    accentInt: Int,
    secondaryInt: Int,
    textInt: Int,
    subTextInt: Int,
) {
    val shareResult = runCatching {
        val uri = withContext(Dispatchers.IO) {
            val bitmap = renderWrappedSlideBitmap(
                context = context,
                wrapped = wrapped,
                slideIndex = 7,
                bgInt = bgInt,
                cardInt = cardInt,
                accentInt = accentInt,
                secondaryInt = secondaryInt,
                textInt = textInt,
                subTextInt = subTextInt,
            )
            val dir = File(context.cacheDir, "wrapped_cards").apply { mkdirs() }
            val file = File(dir, "sonora_wrapped_${wrapped.year}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Sonora Wrapped ${wrapped.year}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Sonora Wrapped"))
    }
    if (shareResult.isFailure) {
        Toast.makeText(context, "Gagal membagikan kartu Wrapped", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun saveWrappedSlideToGallery(
    context: Context,
    wrapped: WrappedSummary,
    slideIndex: Int,
    bgInt: Int,
    cardInt: Int,
    accentInt: Int,
    secondaryInt: Int,
    textInt: Int,
    subTextInt: Int,
) {
    val result = runCatching {
        val bitmap = renderWrappedSlideBitmap(
            context = context,
            wrapped = wrapped,
            slideIndex = slideIndex,
            bgInt = bgInt,
            cardInt = cardInt,
            accentInt = accentInt,
            secondaryInt = secondaryInt,
            textInt = textInt,
            subTextInt = subTextInt,
        )
        withContext(Dispatchers.IO) {
            val fileName = "Sonora_Wrapped_${wrapped.year}_slide_${slideIndex + 1}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Sonora")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Gagal membuat file di Galeri")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Gagal menulis gambar")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        }
    }
    if (result.isSuccess) {
        Toast.makeText(context, "Gambar disimpan ke Galeri (Pictures/Sonora)", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Gagal menyimpan gambar ke Galeri", Toast.LENGTH_SHORT).show()
    }
}
