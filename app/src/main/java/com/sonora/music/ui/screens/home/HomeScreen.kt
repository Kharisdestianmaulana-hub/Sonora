package com.sonora.music.ui.screens.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.R
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.theme.LocalSonoraSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    hasMiniPlayer: Boolean,
    onOpenSettings: () -> Unit,
    onOpenYouTubeLogin: () -> Unit = {},
    onOpenBrowseDetail: (String) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
    onSearchQuery: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var optionsSong by remember { mutableStateOf<Song?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshAuthStatus()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAuthStatus()
        if (uiState.sections.isEmpty() && !uiState.isLoading) {
            viewModel.loadHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            uiState.isLoading && uiState.sections.isEmpty() -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopAppBar(
                        title = {
                            Image(
                                painter = painterResource(id = R.drawable.sonora_logo),
                                contentDescription = "Sonora",
                                modifier = Modifier.height(28.dp),
                            )
                        },
                        actions = {
                            IconButton(onClick = onOpenSettings) {
                                Icon(imageVector = Icons.Outlined.Settings, contentDescription = "Pengaturan")
                            }
                        },
                    )
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            uiState.errorMessage != null && uiState.sections.isEmpty() -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopAppBar(
                        title = {
                            Image(
                                painter = painterResource(id = R.drawable.sonora_logo),
                                contentDescription = "Sonora",
                                modifier = Modifier.height(28.dp),
                            )
                        },
                        actions = {
                            IconButton(onClick = onOpenSettings) {
                                Icon(imageVector = Icons.Outlined.Settings, contentDescription = "Pengaturan")
                            }
                        },
                    )
                    EmptyStateView(
                        icon = Icons.Outlined.WifiOff,
                        title = "Tidak dapat memuat beranda",
                        description = uiState.errorMessage ?: "Periksa koneksi internet kamu.",
                        primaryActionLabel = "Coba Lagi",
                        onPrimaryAction = viewModel::loadHome,
                        secondaryActionLabel = "Buka Unduhan Offline",
                        onSecondaryAction = onOpenDownloads,
                    )
                }
            }

            else -> {
                val bottomPadding = if (hasMiniPlayer) 88.dp else spacing.spaceLg
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceLg),
                ) {
                    item(key = "curved_top_header") {
                        val titleText = if (uiState.isYouTubeConnected && !uiState.accountName.isNullOrBlank()) {
                            "${uiState.greeting}, ${uiState.accountName}"
                        } else {
                            uiState.greeting
                        }
                        Surface(
                            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(
                                        start = spacing.spaceLg,
                                        end = spacing.spaceLg,
                                        top = spacing.spaceSm,
                                        bottom = spacing.spaceLg,
                                    ),
                                verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.sonora_logo),
                                        contentDescription = "Sonora",
                                        modifier = Modifier.height(28.dp),
                                    )
                                    IconButton(onClick = onOpenSettings) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Pengaturan",
                                        )
                                    }
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                val lastSong = recentlyPlayed.firstOrNull()
                                Text(
                                    text = if (lastSong != null) {
                                        "Terakhir: ${lastSong.title} • ${lastSong.artist}"
                                    } else {
                                        "Temukan musik favoritmu hari ini"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    val canShuffle = likedSongs.isNotEmpty() || recentlyPlayed.isNotEmpty()
                                    FilledTonalButton(
                                        onClick = viewModel::shuffleFavorites,
                                        enabled = canShuffle,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Acak Favorit")
                                    }
                                    FilledTonalButton(onClick = onOpenDownloads) {
                                        Icon(
                                            imageVector = Icons.Filled.DownloadForOffline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Unduhan")
                                    }
                                }
                                if (!uiState.isYouTubeConnected) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                                    ) {
                                        Text(
                                            text = "Login YouTube Music untuk sinkronkan playlist",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(onClick = onOpenYouTubeLogin) {
                                            Text("Login")
                                        }
                                    }
                                }
                            }
                        }
                    }

                        if (recentlyPlayed.isNotEmpty()) {
                            item(key = "speed_dial_recent") {
                                val speedDialSongs = recentlyPlayed.take(6)
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceSm)) {
                                    Text(
                                        text = "Baru Diputar",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = spacing.spaceLg),
                                        verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                                    ) {
                                        speedDialSongs.chunked(2).forEach { rowSongs ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                                            ) {
                                                rowSongs.forEach { song ->
                                                    SpeedDialTile(
                                                        song = song,
                                                        isCurrentlyPlaying = song.videoId == playbackState.currentSong?.videoId,
                                                        onClick = { viewModel.playSong(song, recentlyPlayed) },
                                                        onLongClick = { optionsSong = song },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                if (rowSongs.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (userPlaylists.isNotEmpty()) {
                            item(key = "user_playlists") {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                    Text(
                                        text = "Playlist Kamu",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        items(userPlaylists, key = { it.playlistId }) { playlist ->
                                            PlaylistExpressiveCard(
                                                title = playlist.name,
                                                songCount = playlist.songs.size,
                                                thumbnailUrl = playlist.coverUrl,
                                                onClick = {
                                                    onOpenBrowseDetail(
                                                        playlist.externalId ?: "local:${playlist.playlistId}",
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(uiState.sections, key = { it.title }) { section ->
                            HomeSectionBlock(
                                section = section,
                                currentVideoId = playbackState.currentSong?.videoId,
                                onSongClick = { song, allSongs ->
                                    viewModel.playSong(song, allSongs, section.title)
                                },
                                onMoreClick = { song -> optionsSong = song },
                                onOpenBrowseDetail = onOpenBrowseDetail,
                                onOpenArtist = onOpenArtist,
                            )
                        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialTile(
    song: Song,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentlyPlaying) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.size(60.dp),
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
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlaylistExpressiveCard(
    title: String,
    songCount: Int,
    thumbnailUrl: String?,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "$songCount lagu",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSectionBlock(
    section: HomeSection,
    currentVideoId: String?,
    onSongClick: (Song, List<Song>) -> Unit,
    onMoreClick: (Song) -> Unit,
    onOpenBrowseDetail: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val spacing = LocalSonoraSpacing.current
    val songs = section.items.filterIsInstance<SearchItem.SongItem>().map { it.song }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = spacing.spaceLg),
        )

        if (songs.size == section.items.size && songs.size <= 6) {
            Column {
                songs.forEach { song ->
                    SongListItem(
                        song = song,
                        isCurrentlyPlaying = song.videoId == currentVideoId,
                        onClick = { onSongClick(song, songs) },
                        onMoreClick = { onMoreClick(song) },
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
            ) {
                items(section.items) { item ->
                    when (item) {
                        is SearchItem.SongItem -> MediaCard(
                            title = item.song.title,
                            subtitle = item.song.artist,
                            thumbnailUrl = item.song.thumbnailUrl,
                            onClick = { onSongClick(item.song, songs) },
                            onLongClick = { onMoreClick(item.song) },
                        )

                        is SearchItem.AlbumItem -> MediaCard(
                            title = item.title,
                            subtitle = item.artist,
                            thumbnailUrl = item.thumbnailUrl,
                            onClick = { onOpenBrowseDetail(item.browseId) },
                        )

                        is SearchItem.PlaylistItem -> MediaCard(
                            title = item.title,
                            subtitle = item.author ?: "YT Music",
                            thumbnailUrl = item.thumbnailUrl,
                            onClick = { onOpenBrowseDetail(item.browseId) },
                        )

                        is SearchItem.ArtistItem -> ArtistCircleCard(
                            name = item.name,
                            thumbnailUrl = item.thumbnailUrl,
                            onClick = { onOpenArtist(item.browseId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistCircleCard(
    name: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.size(116.dp),
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaCard(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else {
                    null
                },
            )
            .padding(bottom = 4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.size(152.dp),
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
