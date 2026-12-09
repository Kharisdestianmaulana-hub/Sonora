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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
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
import com.sonora.music.ui.components.ExpressiveConnectedButton
import com.sonora.music.ui.components.ExpressiveFlowerShape
import com.sonora.music.ui.components.ExpressiveSectionHeader
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.components.expressiveConnectedShape
import com.sonora.music.ui.components.expressiveSegmentedShape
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
    onOpenWrapped: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenVibes: () -> Unit = {},
    analyticsEnabled: Boolean = true,
    onSearchQuery: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val wrappedSummary by viewModel.wrappedSummary.collectAsStateWithLifecycle()
    val heavyRotationSongs by viewModel.heavyRotationSongs.collectAsStateWithLifecycle()
    val favoriteArtists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
    val currentVideoId by viewModel.currentVideoId.collectAsStateWithLifecycle()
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
                            if (analyticsEnabled) {
                                IconButton(onClick = onOpenAnalytics) {
                                    Icon(imageVector = Icons.Filled.BarChart, contentDescription = "Analitik")
                                }
                            }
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
                            if (analyticsEnabled) {
                                IconButton(onClick = onOpenAnalytics) {
                                    Icon(imageVector = Icons.Filled.BarChart, contentDescription = "Analitik")
                                }
                            }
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
                val bottomPadding = if (hasMiniPlayer) 184.dp else 112.dp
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
                            shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 38.dp, y = (-16).dp)
                                        .size(164.dp)
                                        .clip(remember { ExpressiveFlowerShape(petals = 10) })
                                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
                                )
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (analyticsEnabled) {
                                            IconButton(onClick = onOpenAnalytics) {
                                                Icon(
                                                    imageVector = Icons.Filled.BarChart,
                                                    contentDescription = "Analitik",
                                                )
                                            }
                                        }
                                        IconButton(onClick = onOpenSettings) {
                                            Icon(
                                                imageVector = Icons.Outlined.Settings,
                                                contentDescription = "Pengaturan",
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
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
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(top = 6.dp),
                                ) {
                                    val canShuffle = likedSongs.isNotEmpty() || recentlyPlayed.isNotEmpty()
                                    ExpressiveConnectedButton(
                                        text = "Acak Favorit",
                                        icon = Icons.Filled.Shuffle,
                                        shape = expressiveConnectedShape(0, 2),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        onClick = viewModel::shuffleFavorites,
                                        enabled = canShuffle,
                                    )
                                    ExpressiveConnectedButton(
                                        text = "Unduhan",
                                        icon = Icons.Filled.DownloadForOffline,
                                        shape = expressiveConnectedShape(1, 2),
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        onClick = onOpenDownloads,
                                    )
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
                    }

                        wrappedSummary?.let { wrapped ->
                            item(key = "home_wrapped_banner") {
                                com.sonora.music.ui.screens.analytics.WrappedSeasonBannerCard(
                                    summary = wrapped,
                                    onClick = onOpenWrapped,
                                    modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                )
                            }
                        }

                        item(key = "home_vibes_card") {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 28.dp,
                                    topEnd = 16.dp,
                                    bottomStart = 16.dp,
                                    bottomEnd = 28.dp,
                                ),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.spaceLg)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 28.dp,
                                            topEnd = 16.dp,
                                            bottomStart = 16.dp,
                                            bottomEnd = 28.dp,
                                        ),
                                    )
                                    .clickable(onClick = onOpenVibes),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Surface(
                                        shape = remember { ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.08f) },
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sonora Vibes",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        Text(
                                            text = "Temukan lagu baru lewat video musik vertikal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = "Jelajahi",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (recentlyPlayed.isNotEmpty()) {
                            item(key = "speed_dial_recent") {
                                val speedDialSongs = recentlyPlayed.take(6)
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceSm)) {
                                    ExpressiveSectionHeader(
                                        title = "Baru Diputar",
                                        badge = "${speedDialSongs.size} lagu",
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
                                                        isCurrentlyPlaying = song.videoId == currentVideoId,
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
                                    ExpressiveSectionHeader(
                                        title = "Playlist Kamu",
                                        badge = "${userPlaylists.size}",
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        itemsIndexed(userPlaylists, key = { _, it -> it.playlistId }) { idx, playlist ->
                                            PlaylistExpressiveCard(
                                                title = playlist.name,
                                                songCount = playlist.songs.size,
                                                thumbnailUrl = playlist.coverUrl,
                                                toneIndex = idx,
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

                        if (heavyRotationSongs.isNotEmpty()) {
                            item(key = "home_heavy_rotation") {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                    ExpressiveSectionHeader(
                                        title = "Paling Sering Diputar",
                                        badge = "${heavyRotationSongs.size} lagu",
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        itemsIndexed(heavyRotationSongs, key = { _, it -> "heavy_${it.videoId}" }) { idx, song ->
                                            MediaCard(
                                                title = song.title,
                                                subtitle = song.artist,
                                                thumbnailUrl = song.thumbnailUrl,
                                                showPlayBadge = true,
                                                toneIndex = idx,
                                                onClick = {
                                                    viewModel.playSong(song, heavyRotationSongs, "Paling Sering Diputar")
                                                },
                                                onLongClick = { optionsSong = song },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (favoriteArtists.isNotEmpty()) {
                            item(key = "home_favorite_artists") {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                    ExpressiveSectionHeader(
                                        title = "Artis Favoritmu",
                                        badge = "${favoriteArtists.size}",
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        items(favoriteArtists, key = { "fav_artist_${it.name}" }) { artist ->
                                            ArtistCircleCard(
                                                name = artist.name,
                                                thumbnailUrl = artist.thumbnailUrl,
                                                onClick = { onOpenArtist(artist.name) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.releaseRadar.isNotEmpty()) {
                            item(key = "home_release_radar") {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                    ExpressiveSectionHeader(
                                        title = "Baru dari Artis Favoritmu",
                                        badge = "Release Radar",
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        itemsIndexed(
                                            uiState.releaseRadar,
                                            key = { _, it -> "radar_${it.browseId}" },
                                        ) { idx, album ->
                                            val subtitle = if (!album.year.isNullOrBlank()) {
                                                "${album.artist} • ${album.year}"
                                            } else {
                                                album.artist
                                            }
                                            MediaCard(
                                                title = album.title,
                                                subtitle = subtitle,
                                                thumbnailUrl = album.thumbnailUrl,
                                                showPlayBadge = false,
                                                toneIndex = idx,
                                                onClick = { onOpenBrowseDetail(album.browseId) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.chartSongs.isNotEmpty() || uiState.isLoadingCharts) {
                            item(key = "home_music_charts") {
                                MusicChartsSection(
                                    region = uiState.chartRegion,
                                    songs = uiState.chartSongs,
                                    isLoading = uiState.isLoadingCharts,
                                    currentVideoId = currentVideoId,
                                    onSelectRegion = viewModel::selectChartRegion,
                                    onSongClick = { song ->
                                        viewModel.playSong(
                                            song,
                                            uiState.chartSongs,
                                            "Tangga Lagu ${uiState.chartRegion.label}",
                                        )
                                    },
                                    onSongLongClick = { song -> optionsSong = song },
                                )
                            }
                        }

                        if (likedSongs.isNotEmpty()) {
                            item(key = "home_liked_songs") {
                                val displayedLiked = likedSongs.take(12)
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                    ExpressiveSectionHeader(
                                        title = "Lagu Disukai",
                                        badge = "${likedSongs.size} lagu",
                                        modifier = Modifier.padding(horizontal = spacing.spaceLg),
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                                    ) {
                                        itemsIndexed(displayedLiked, key = { _, it -> "liked_${it.videoId}" }) { idx, song ->
                                            MediaCard(
                                                title = song.title,
                                                subtitle = song.artist,
                                                thumbnailUrl = song.thumbnailUrl,
                                                showPlayBadge = true,
                                                toneIndex = idx + 1,
                                                onClick = {
                                                    viewModel.playSong(song, likedSongs, "Lagu Disukai")
                                                },
                                                onLongClick = { optionsSong = song },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(uiState.sections, key = { it.title }) { section ->
                            HomeSectionBlock(
                                section = section,
                                currentVideoId = currentVideoId,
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
    toneIndex: Int = 0,
    onClick: () -> Unit,
) {
    val (containerColor, contentColor, badgeColor, badgeContentColor) = when (toneIndex % 3) {
        0 -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
        )
        1 -> listOf(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.onTertiary,
        )
        else -> listOf(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.onSecondary,
        )
    }
    val coverShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 28.dp,
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
            ) {
                Surface(
                    shape = coverShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxSize(),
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
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = badgeContentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                ) {
                    Text(
                        text = "$songCount lagu",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor,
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
        ExpressiveSectionHeader(
            title = section.title,
            modifier = Modifier.padding(horizontal = spacing.spaceLg),
        )

        if (songs.size == section.items.size && songs.size <= 6) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.spaceLg),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                songs.forEachIndexed { idx, song ->
                    SongListItem(
                        song = song,
                        isCurrentlyPlaying = song.videoId == currentVideoId,
                        shape = expressiveSegmentedShape(idx, songs.size),
                        tonalColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                itemsIndexed(
                    items = section.items,
                    key = { idx, item ->
                        when (item) {
                            is SearchItem.SongItem -> "s_${item.song.videoId}_$idx"
                            is SearchItem.AlbumItem -> "al_${item.browseId}_$idx"
                            is SearchItem.PlaylistItem -> "pl_${item.browseId}_$idx"
                            is SearchItem.ArtistItem -> "ar_${item.browseId}_$idx"
                        }
                    },
                ) { idx, item ->
                    when (item) {
                        is SearchItem.SongItem -> MediaCard(
                            title = item.song.title,
                            subtitle = item.song.artist,
                            thumbnailUrl = item.song.thumbnailUrl,
                            showPlayBadge = true,
                            toneIndex = idx,
                            onClick = { onSongClick(item.song, songs) },
                            onLongClick = { onMoreClick(item.song) },
                        )

                        is SearchItem.AlbumItem -> MediaCard(
                            title = item.title,
                            subtitle = item.artist,
                            thumbnailUrl = item.thumbnailUrl,
                            showPlayBadge = false,
                            toneIndex = idx,
                            onClick = { onOpenBrowseDetail(item.browseId) },
                        )

                        is SearchItem.PlaylistItem -> MediaCard(
                            title = item.title,
                            subtitle = item.author ?: "YT Music",
                            thumbnailUrl = item.thumbnailUrl,
                            showPlayBadge = true,
                            toneIndex = idx,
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
            shape = remember { ExpressiveFlowerShape(petals = 12, amplitudeRatio = 0.055f) },
            color = MaterialTheme.colorScheme.tertiaryContainer,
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
    showPlayBadge: Boolean = false,
    toneIndex: Int = 0,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val coverShape = RoundedCornerShape(
        topStart = 26.dp,
        topEnd = 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 26.dp,
    )
    val badgeColor = when (toneIndex % 3) {
        0 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.secondary
    }
    val badgeContentColor = when (toneIndex % 3) {
        0 -> MaterialTheme.colorScheme.onPrimary
        1 -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onSecondary
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .width(160.dp)
            .clip(RoundedCornerShape(24.dp))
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
            ),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
            ) {
                Surface(
                    shape = coverShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (showPlayBadge) {
                    Surface(
                        shape = CircleShape,
                        color = badgeColor,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = badgeContentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MusicChartsSection(
    region: MusicChartRegion,
    songs: List<Song>,
    isLoading: Boolean,
    currentVideoId: String?,
    onSelectRegion: (MusicChartRegion) -> Unit,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
) {
    val spacing = LocalSonoraSpacing.current
    val haptic = LocalHapticFeedback.current
    val displayedSongs = remember(songs) { songs.take(12) }
    val columns = remember(displayedSongs) { displayedSongs.chunked(3) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.spaceLg),
            verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
        ) {
            ExpressiveSectionHeader(
                title = "Tangga Lagu Musik",
                badge = if (displayedSongs.isNotEmpty()) "Top ${displayedSongs.size}" else null,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicChartRegion.entries.forEachIndexed { idx, item ->
                    val selected = region == item
                    Surface(
                        shape = expressiveConnectedShape(idx, MusicChartRegion.entries.size),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .clip(expressiveConnectedShape(idx, MusicChartRegion.entries.size))
                            .clickable { onSelectRegion(item) },
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (isLoading && displayedSongs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
            ) {
                itemsIndexed(
                    items = columns,
                    key = { colIdx, _ -> "chart_col_${region.code}_$colIdx" },
                ) { colIdx, colSongs ->
                    Column(
                        modifier = Modifier.width(292.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        colSongs.forEachIndexed { rowIdx, song ->
                            val rank = colIdx * 3 + rowIdx + 1
                            val isPlaying = currentVideoId == song.videoId
                            val rowShape = expressiveSegmentedShape(rowIdx, colSongs.size)
                            val (rankBg, rankFg) = when (rank) {
                                1 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                2 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                3 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Surface(
                                shape = rowShape,
                                color = if (isPlaying) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .combinedClickable(
                                        onClick = { onSongClick(song) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSongLongClick(song)
                                        },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 28.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(rankBg),
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = rankFg,
                                        )
                                    }
                                    AsyncImage(
                                        model = song.thumbnailUrl,
                                        contentDescription = song.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                                            ),
                                            color = if (isPlaying) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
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
                            }
                        }
                    }
                }
            }
        }
    }
}
