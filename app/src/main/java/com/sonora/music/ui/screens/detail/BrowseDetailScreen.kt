package com.sonora.music.ui.screens.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.ExpressiveLoadingIndicator
import com.sonora.music.ui.components.ExpressiveSectionHeader
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.components.expressiveSegmentedShape
import com.sonora.music.ui.theme.LocalSonoraSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseDetailScreen(
    browseId: String,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    viewModel: BrowseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val batchMessage by viewModel.batchMessage.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    var optionsSong by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(batchMessage) {
        val msg = batchMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBatchMessage()
    }

    LaunchedEffect(browseId) {
        viewModel.load(browseId)
    }

    // Infinite scroll pagination when nearing end of list
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 12
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.detail?.continuationToken) {
        if (shouldLoadMore && uiState.detail?.continuationToken != null && !uiState.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    val prefetchSong = com.sonora.music.ui.components.LocalSongPrefetcher.current
    LaunchedEffect(uiState.detail?.songs?.firstOrNull()?.videoId) {
        uiState.detail?.songs?.take(2)?.forEach { prefetchSong(it.videoId) }
    }

    val showCollapsedCover by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380
        }
    }
    val isOverlayTopBar = uiState.detail != null && !uiState.isLoading && uiState.error == null && !showCollapsedCover
    val topBarContainerColor by animateColorAsState(
        targetValue = if (isOverlayTopBar) Color.Transparent else MaterialTheme.colorScheme.surface,
        label = "browseTopBarBg",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    ExpressiveLoadingIndicator(size = 54.dp)
                }
            }

            uiState.error != null || uiState.detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.spaceLg),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = uiState.error ?: "Gagal memuat playlist",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                    Button(onClick = { viewModel.load(browseId) }) {
                        Text("Coba Lagi")
                    }
                }
            }

            else -> {
                val detail = uiState.detail!!
                val bottomPadding = if (hasMiniPlayer) 184.dp else 112.dp
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item(key = "header") {
                        DetailHeroHeader(
                            title = detail.title,
                            subtitle = detail.subtitle,
                            thumbnailUrl = detail.thumbnailUrl,
                            fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic,
                            playLabel = "Putar Semua",
                            canPlay = detail.songs.isNotEmpty(),
                            onPlay = { viewModel.playAll(shuffle = false) },
                            onShuffle = { viewModel.playAll(shuffle = true) },
                        )
                    }

                    if (detail.songs.isNotEmpty()) {
                        item(key = "songs_section_header") {
                            ExpressiveSectionHeader(
                                title = "Daftar Lagu",
                                badge = "${detail.songs.size} lagu",
                                modifier = Modifier.padding(
                                    start = spacing.spaceLg,
                                    end = spacing.spaceLg,
                                    top = spacing.spaceMd,
                                    bottom = spacing.spaceSm,
                                ),
                            )
                        }
                    }

                    itemsIndexed(
                        items = detail.songs,
                        key = { index, song -> "${index}_${song.videoId}" },
                        contentType = { _, _ -> "song" },
                    ) { index, song ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = spacing.spaceLg)
                                .padding(bottom = 3.dp),
                        ) {
                            SongListItem(
                                song = song,
                                isCurrentlyPlaying = song.videoId == playbackState.currentSong?.videoId,
                                shape = expressiveSegmentedShape(index, detail.songs.size),
                                tonalColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { viewModel.playSong(index) },
                                onMoreClick = { optionsSong = song },
                            )
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.spaceLg),
                                contentAlignment = Alignment.Center,
                            ) {
                                ExpressiveLoadingIndicator(size = 36.dp)
                            }
                        }
                    }
                }
            }
        }

        TopAppBar(
            title = {
                AnimatedVisibility(
                    visible = !isOverlayTopBar,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(
                            visible = showCollapsedCover && uiState.detail != null,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally(),
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.size(34.dp),
                            ) {
                                AsyncImage(
                                    model = uiState.detail?.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Text(
                            text = uiState.detail?.title ?: "Playlist",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = if (isOverlayTopBar) {
                        Modifier
                            .padding(start = 4.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                    } else {
                        Modifier
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = if (isOverlayTopBar) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
            actions = {
                val detail = uiState.detail
                if (detail != null) {
                    if (detail.songs.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::downloadAll,
                            modifier = if (isOverlayTopBar) {
                                Modifier
                                    .padding(end = 4.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.35f))
                            } else {
                                Modifier
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadForOffline,
                                contentDescription = "Unduh Semua",
                                tint = if (isOverlayTopBar) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareText = when {
                                detail.browseId.startsWith("VL") ->
                                    "${detail.title}\nhttps://music.youtube.com/playlist?list=${detail.browseId.removePrefix("VL")}"
                                detail.browseId.startsWith("local:") ->
                                    "${detail.title} (${detail.songs.size} lagu)"
                                else ->
                                    "${detail.title}\nhttps://music.youtube.com/browse/${detail.browseId}"
                            }
                            shareDetailText(context, shareText)
                        },
                        modifier = if (isOverlayTopBar) {
                            Modifier
                                .padding(end = 4.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f))
                        } else {
                            Modifier
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Bagikan",
                            tint = if (isOverlayTopBar) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarContainerColor,
            ),
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hasMiniPlayer) 180.dp else 108.dp),
        )
    }

    SongOptionsHost(
        song = optionsSong,
        onDismiss = { optionsSong = null },
        onOpenArtist = onOpenArtist,
        localPlaylistId = browseId.takeIf { it.startsWith("local:") }?.removePrefix("local:"),
        onSongRemovedFromPlaylist = { viewModel.load(browseId) },
    )
}
