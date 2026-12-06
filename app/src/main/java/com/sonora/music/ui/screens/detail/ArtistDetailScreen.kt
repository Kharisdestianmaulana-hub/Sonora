package com.sonora.music.ui.screens.detail

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.ExpressiveLoadingIndicator
import com.sonora.music.ui.components.ExpressiveSectionHeader
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.components.expressiveSegmentedShape
import com.sonora.music.ui.theme.LocalSonoraSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    browseIdOrName: String,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit = {},
    viewModel: ArtistDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var optionsSong by remember { mutableStateOf<Song?>(null) }

    val showCollapsedBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380
        }
    }
    val isOverlayTopBar = uiState.detail != null && !uiState.isLoading && uiState.error == null && !showCollapsedBar
    val topBarContainerColor by animateColorAsState(
        targetValue = if (isOverlayTopBar) Color.Transparent else MaterialTheme.colorScheme.surface,
        label = "artistTopBarBg",
    )

    LaunchedEffect(browseIdOrName) {
        viewModel.load(browseIdOrName)
    }

    val prefetchSong = com.sonora.music.ui.components.LocalSongPrefetcher.current
    LaunchedEffect(uiState.detail?.topSongs?.firstOrNull()?.videoId) {
        uiState.detail?.topSongs?.take(2)?.forEach { prefetchSong(it.videoId) }
    }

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
                EmptyStateView(
                    icon = Icons.Filled.Person,
                    title = "Artis tidak ditemukan",
                    description = uiState.error ?: "Gagal memuat halaman artis.",
                    primaryActionLabel = "Coba Lagi",
                    onPrimaryAction = { viewModel.load(browseIdOrName) },
                    modifier = Modifier.padding(top = 64.dp),
                )
            }

            else -> {
                val detail = uiState.detail!!
                val bottomPadding = if (hasMiniPlayer) 184.dp else 112.dp
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item(key = "artist_header") {
                        DetailHeroHeader(
                            title = detail.name,
                            subtitle = detail.subtitle,
                            thumbnailUrl = detail.thumbnailUrl,
                            fallbackIcon = Icons.Filled.Person,
                            playLabel = "Putar",
                            canPlay = detail.topSongs.isNotEmpty(),
                            onPlay = { viewModel.playAll(shuffle = false) },
                            onShuffle = { viewModel.playAll(shuffle = true) },
                        )
                    }

                    if (detail.topSongs.isNotEmpty()) {
                        item(key = "songs_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.spaceLg,
                                        end = spacing.spaceLg,
                                        top = spacing.spaceMd,
                                        bottom = spacing.spaceSm,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                ExpressiveSectionHeader(
                                    title = "Lagu Populer",
                                    badge = "${detail.topSongs.size} lagu",
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                val allSongsBrowseId = detail.songsBrowseId
                                if (!allSongsBrowseId.isNullOrBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onOpenAlbum(allSongsBrowseId) },
                                    ) {
                                        Text(
                                            text = "Lihat Semua",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                        itemsIndexed(
                            items = detail.topSongs,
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
                                    shape = expressiveSegmentedShape(index, detail.topSongs.size),
                                    tonalColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = { viewModel.playSong(index) },
                                    onMoreClick = { optionsSong = song },
                                )
                            }
                        }
                    }

                    if (detail.albums.isNotEmpty()) {
                        item(key = "albums_section") {
                            Column(
                                modifier = Modifier.padding(top = spacing.spaceLg),
                                verticalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                            ) {
                                ExpressiveSectionHeader(
                                    title = "Album & Single",
                                    badge = "${detail.albums.size}",
                                    modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                ) {
                                    itemsIndexed(detail.albums, key = { _, it -> it.browseId }) { idx, album ->
                                        val (cardBg, textColor) = when (idx % 3) {
                                            0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                            1 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                            else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                        val coverShape = RoundedCornerShape(
                                            topStart = 28.dp,
                                            topEnd = 10.dp,
                                            bottomStart = 10.dp,
                                            bottomEnd = 28.dp,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = cardBg,
                                            modifier = Modifier
                                                .width(154.dp)
                                                .clip(RoundedCornerShape(24.dp))
                                                .clickable { onOpenAlbum(album.browseId) },
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Surface(
                                                    shape = coverShape,
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(138.dp),
                                                ) {
                                                    AsyncImage(
                                                        model = album.thumbnailUrl,
                                                        contentDescription = album.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = album.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = textColor,
                                                    minLines = 2,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = album.artist,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = textColor.copy(alpha = 0.8f),
                                                    minLines = 1,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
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

        TopAppBar(
            title = {
                AnimatedVisibility(
                    visible = !isOverlayTopBar,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = uiState.detail?.name ?: "Artis",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                    IconButton(
                        onClick = {
                            val url = if (detail.browseId.startsWith("UC")) {
                                "https://music.youtube.com/channel/${detail.browseId}"
                            } else {
                                "https://music.youtube.com/search?q=${Uri.encode(detail.name)}"
                            }
                            shareDetailText(context, "${detail.name}\n$url")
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
    }

    SongOptionsHost(
        song = optionsSong,
        onDismiss = { optionsSong = null },
        onOpenArtist = onOpenArtist,
    )
}
