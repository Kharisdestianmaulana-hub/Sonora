package com.sonora.music.ui.screens.player

import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.data.local.LyricsStyle
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.theme.LyricTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val MAX_SELECTABLE_LYRIC_LINES = 5

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SyncedLyricsView(
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    lyricsStyle: LyricsStyle = LyricsStyle.CLASSIC,
    lyricsOffsetMs: Long = 0L,
    isPlaying: Boolean = true,
    songTitle: String = "",
    songArtist: String = "",
    songThumbnailUrl: String? = null,
    artworkModifier: Modifier = Modifier,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    var smoothPositionMs by remember { mutableLongStateOf(positionMs) }
    LaunchedEffect(positionMs, isPlaying, lyricsStyle) {
        smoothPositionMs = positionMs
        if (isPlaying && lyricsStyle == LyricsStyle.APPLE_MUSIC) {
            val baseElapsed = SystemClock.elapsedRealtime()
            while (true) {
                withFrameMillis {
                    smoothPositionMs = positionMs + (SystemClock.elapsedRealtime() - baseElapsed)
                }
            }
        }
    }
    val effectivePositionMs = (if (lyricsStyle == LyricsStyle.APPLE_MUSIC) smoothPositionMs else positionMs) + lyricsOffsetMs
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var isUserPausedScroll by remember { mutableStateOf(false) }
    var scrollInteractionToken by remember { mutableLongStateOf(0L) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIndices by remember(lyricsState.result.synced) { mutableStateOf(emptySet<Int>()) }
    var isGeneratingCard by remember { mutableStateOf(false) }
    var previewCard by remember { mutableStateOf<RenderedLyricCard?>(null) }

    val synced = lyricsState.result.synced
    val activeIndex = remember(synced, effectivePositionMs) {
        if (synced.isEmpty()) -1
        else synced.indexOfLast { it.timestampMs <= effectivePositionMs }.coerceAtLeast(0)
    }

    LaunchedEffect(scrollInteractionToken) {
        if (scrollInteractionToken > 0L) {
            delay(4_000L)
            isUserPausedScroll = false
        }
    }

    val showJumpButton by remember {
        derivedStateOf {
            if (!isUserPausedScroll || isSelectionMode || activeIndex < 0 || synced.isEmpty()) {
                return@derivedStateOf false
            }
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            activeIndex !in visibleIndices
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    isUserPausedScroll = true
                    scrollInteractionToken = System.currentTimeMillis()
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(activeIndex, isUserPausedScroll, isSelectionMode) {
        if (activeIndex >= 0 && !isUserPausedScroll && !isSelectionMode) {
            listState.animateScrollToItem(index = (activeIndex - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (songTitle.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .size(38.dp)
                        .then(artworkModifier),
                ) {
                    if (!songThumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = songThumbnailUrl,
                            contentDescription = songTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = songTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = songArtist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (synced.isNotEmpty() && !isSelectionMode) {
                    IconButton(
                        onClick = {
                            selectedIndices = if (activeIndex >= 0) setOf(activeIndex) else emptySet()
                            isSelectionMode = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Bagikan Lirik",
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (isSelectionMode) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Pilih lirik (${selectedIndices.size}/$MAX_SELECTABLE_LYRIC_LINES)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                isSelectionMode = false
                                selectedIndices = emptySet()
                            },
                            enabled = !isGeneratingCard,
                        ) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                val chosenLines = selectedIndices.sorted()
                                    .mapNotNull { synced.getOrNull(it)?.text }
                                    .filter { it.isNotBlank() }
                                if (chosenLines.isNotEmpty() && !isGeneratingCard) {
                                    isGeneratingCard = true
                                    coroutineScope.launch {
                                        runCatching {
                                            LyricCardRenderer.render(
                                                context = context,
                                                title = songTitle,
                                                artist = songArtist,
                                                thumbnailUrl = songThumbnailUrl,
                                                lines = chosenLines,
                                            )
                                        }.onSuccess { rendered ->
                                            previewCard = rendered
                                            isSelectionMode = false
                                            selectedIndices = emptySet()
                                        }
                                        isGeneratingCard = false
                                    }
                                }
                            },
                            enabled = selectedIndices.isNotEmpty() && !isGeneratingCard,
                        ) {
                            if (isGeneratingCard) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Selesai")
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                lyricsState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                synced.isNotEmpty() -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(nestedScrollConnection)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.08f to Color.Black,
                                        0.90f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                        contentPadding = PaddingValues(vertical = 44.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(
                            items = synced,
                            key = { idx, line -> "${idx}_${line.timestampMs}" },
                        ) { index, line ->
                            val isSelected = index in selectedIndices
                            val isActive = index == activeIndex
                            val isPassed = index < activeIndex
                            val alpha = when {
                                isSelectionMode -> if (isSelected) 1f else 0.65f
                                isActive -> 1f
                                isPassed -> 0.32f
                                else -> 0.48f
                            }

                            val isAppleMusicActive = !isSelectionMode && lyricsStyle == LyricsStyle.APPLE_MUSIC && isActive
                            val nextTimestampMs = synced.getOrNull(index + 1)?.timestampMs ?: (line.timestampMs + 4_500L)
                            val rawGapMs = (nextTimestampMs - line.timestampMs).coerceAtLeast(300L)
                            val estimatedSungMs = (line.text.length * 75L).coerceIn(1_800L, 6_000L)
                            val lineDurationMs = minOf(rawGapMs, estimatedSungMs).coerceAtLeast(300L)
                            val animatedProgress = if (isAppleMusicActive) {
                                (((effectivePositionMs + 120L) - line.timestampMs).toFloat() / lineDurationMs.toFloat())
                                    .coerceIn(0f, 1f)
                            } else if (isPassed) {
                                1f
                            } else {
                                0f
                            }
                            val animatedScale by animateFloatAsState(
                                targetValue = if (isAppleMusicActive) 1.02f else 1f,
                                animationSpec = tween(durationMillis = 220),
                                label = "lyricLineScale",
                            )
                            val spotlightBg by animateColorAsState(
                                targetValue = when {
                                    isSelectionMode && isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    !isSelectionMode && isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "lyricSpotlightBg",
                            )

                            val activeColor = MaterialTheme.colorScheme.onSurface
                            val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
                            val appleDimColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            var textLayoutResult by remember(line.text) { mutableStateOf<TextLayoutResult?>(null) }

                            val layout = textLayoutResult
                            val useMultiLineAppleFill = isAppleMusicActive && layout != null && layout.lineCount > 1

                            val displayText = if (useMultiLineAppleFill) {
                                val nonNullLayout = layout!!
                                val lineWidths = (0 until nonNullLayout.lineCount).map {
                                    (nonNullLayout.getLineRight(it) - nonNullLayout.getLineLeft(it)).coerceAtLeast(1f)
                                }
                                val totalWidth = lineWidths.sum().coerceAtLeast(1f)
                                buildAnnotatedString {
                                    append(line.text)
                                    var accumulated = 0f
                                    for (visualLine in 0 until nonNullLayout.lineCount) {
                                        val w = lineWidths[visualLine]
                                        val startFrac = accumulated / totalWidth
                                        val endFrac = (accumulated + w) / totalWidth
                                        accumulated += w

                                        val startChar = nonNullLayout.getLineStart(visualLine)
                                        val endChar = nonNullLayout.getLineEnd(visualLine).coerceAtMost(line.text.length)
                                        if (startChar >= endChar) continue

                                        val segProgress = ((animatedProgress - startFrac) /
                                            (endFrac - startFrac).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                                        when {
                                            segProgress <= 0f -> addStyle(
                                                SpanStyle(color = appleDimColor),
                                                startChar,
                                                endChar,
                                            )
                                            segProgress >= 1f -> addStyle(
                                                SpanStyle(color = activeColor),
                                                startChar,
                                                endChar,
                                            )
                                            else -> {
                                                val left = nonNullLayout.getLineLeft(visualLine)
                                                val right = nonNullLayout.getLineRight(visualLine).coerceAtLeast(left + 1f)
                                                val lead = (segProgress - 0.08f).coerceAtLeast(0f)
                                                val trail = (segProgress + 0.04f).coerceAtMost(1f)
                                                addStyle(
                                                    SpanStyle(
                                                        brush = Brush.horizontalGradient(
                                                            0f to activeColor,
                                                            lead to activeColor,
                                                            trail to appleDimColor,
                                                            1f to appleDimColor,
                                                            startX = left,
                                                            endX = right,
                                                        ),
                                                    ),
                                                    startChar,
                                                    endChar,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                AnnotatedString(line.text)
                            }

                            val lineStyle = when {
                                useMultiLineAppleFill -> LyricTypography.ActiveLine
                                isAppleMusicActive -> {
                                    val lead = (animatedProgress - 0.06f).coerceAtLeast(0f)
                                    val trail = (animatedProgress + 0.04f).coerceAtMost(1f)
                                    LyricTypography.ActiveLine.copy(
                                        brush = Brush.horizontalGradient(
                                            0f to activeColor,
                                            lead to activeColor,
                                            trail to appleDimColor,
                                            1f to appleDimColor,
                                        ),
                                    )
                                }
                                isSelectionMode && isSelected -> LyricTypography.ActiveLine.copy(color = activeColor)
                                !isSelectionMode && isActive -> LyricTypography.ActiveLine.copy(color = activeColor)
                                else -> LyricTypography.InactiveLine.copy(color = inactiveColor)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(spotlightBg)
                                    .then(
                                        if (isSelectionMode && isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        if (isSelectionMode) {
                                            selectedIndices = if (isSelected) {
                                                selectedIndices - index
                                            } else if (selectedIndices.size < MAX_SELECTABLE_LYRIC_LINES) {
                                                selectedIndices + index
                                            } else {
                                                selectedIndices
                                            }
                                        } else {
                                            onSeekTo(line.timestampMs)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = if (isActive || isSelected) 10.dp else 5.dp),
                            ) {
                                if (isSelectionMode) {
                                    Icon(
                                        imageVector = if (isSelected) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = displayText,
                                    style = lineStyle,
                                    onTextLayout = { textLayoutResult = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = animatedScale
                                            scaleY = animatedScale
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                        },
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showJumpButton,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 12.dp),
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                isUserPausedScroll = false
                                scrollInteractionToken = 0L
                                if (activeIndex >= 0) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                                    }
                                }
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Kembali ke lirik aktif",
                            )
                        }
                    }
                }

                !lyricsState.result.plain.isNullOrBlank() -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 16.dp),
                    ) {
                        item {
                            Text(
                                text = lyricsState.result.plain,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                else -> {
                    EmptyStateView(
                        icon = Icons.Outlined.Lyrics,
                        title = "Lirik belum tersedia",
                        description = "Kami belum menemukan lirik untuk lagu ini.",
                    )
                }
            }
        }
    }

    val activePreview = previewCard
    if (activePreview != null) {
        ModalBottomSheet(onDismissRequest = { previewCard = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Preview Kartu Lirik",
                    style = MaterialTheme.typography.titleMedium,
                )
                Image(
                    bitmap = activePreview.bitmap.asImageBitmap(),
                    contentDescription = "Preview Kartu Lirik",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                LyricCardRenderer.saveToGallery(context, activePreview.bitmap)
                                    .onSuccess {
                                        Toast.makeText(
                                            context,
                                            "Tersimpan di Galeri (Pictures/Sonora)",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        previewCard = null
                                    }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            "Gagal menyimpan ke Galeri",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unduh")
                    }
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, activePreview.shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu Lirik"))
                            previewCard = null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bagikan")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
