package com.sonora.music.ui.screens.search

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.ExpressiveLoadingIndicator
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.SongOptionsHost
import com.sonora.music.ui.theme.LocalSonoraSpacing

@Composable
fun SearchScreen(
    hasMiniPlayer: Boolean,
    onOpenBrowseDetail: (String) -> Unit = {},
    onOpenArtistDetail: (String) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isImeOpen = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
    val bottomPadding = if (isImeOpen) 8.dp else if (hasMiniPlayer) 80.dp else spacing.spaceMd
    var optionsSong by remember { mutableStateOf<Song?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
    ) {
        val showResultsHeader = uiState.hasSearched && uiState.query.isNotBlank()
        val showHistoryHeader = !uiState.hasSearched && uiState.suggestions.isEmpty() && history.isNotEmpty()
        if (showResultsHeader || showHistoryHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (showResultsHeader) {
                        "Hasil Pencarian \"${uiState.query.trim()}\""
                    } else {
                        "Riwayat Pencarian"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showHistoryHeader) {
                    TextButton(onClick = viewModel::clearHistory) {
                        Text("Hapus Semua")
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                uiState.isSearching -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ExpressiveLoadingIndicator(size = 54.dp)
                    }
                }

                uiState.suggestions.isNotEmpty() && !uiState.hasSearched -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        items(uiState.suggestions, key = { it }) { suggestion ->
                            ListItem(
                                headlineContent = { Text(suggestion) },
                                leadingContent = {
                                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                                },
                                modifier = Modifier.clickable {
                                    keyboard?.hide()
                                    viewModel.submitSearch(suggestion)
                                },
                            )
                        }
                    }
                }

                !uiState.hasSearched -> {
                    if (history.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.MusicNote,
                            title = "Cari musik favoritmu",
                            description = "Temukan lagu, album, artis, atau playlist dari YouTube Music.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            items(history, key = { it }) { item ->
                                ListItem(
                                    headlineContent = { Text(item) },
                                    leadingContent = {
                                        Icon(imageVector = Icons.Filled.History, contentDescription = null)
                                    },
                                    trailingContent = {
                                        IconButton(onClick = { viewModel.deleteHistoryItem(item) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Hapus riwayat",
                                            )
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        keyboard?.hide()
                                        viewModel.submitSearch(item)
                                    },
                                )
                            }
                        }
                    }
                }

                uiState.errorMessage != null -> {
                    EmptyStateView(
                        icon = Icons.Outlined.SearchOff,
                        title = "Pencarian gagal",
                        description = uiState.errorMessage ?: "Periksa koneksi internet kamu lalu coba lagi.",
                        primaryActionLabel = "Coba Lagi",
                        onPrimaryAction = { viewModel.submitSearch() },
                    )
                }

                uiState.results.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Outlined.SearchOff,
                        title = "Tidak ada hasil untuk \"${uiState.query}\"",
                        description = "Coba kata kunci lain atau ubah filter kategori di bawah.",
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = uiState.results,
                            key = { item ->
                                when (item) {
                                    is SearchItem.SongItem -> "song_${item.song.videoId}"
                                    is SearchItem.AlbumItem -> "album_${item.browseId}"
                                    is SearchItem.ArtistItem -> "artist_${item.browseId}"
                                    is SearchItem.PlaylistItem -> "playlist_${item.browseId}"
                                }
                            },
                        ) { item ->
                            when (item) {
                                is SearchItem.SongItem -> SongListItem(
                                    song = item.song,
                                    isCurrentlyPlaying = item.song.videoId == playbackState.currentSong?.videoId,
                                    onClick = { viewModel.playSong(item.song) },
                                    onMoreClick = { optionsSong = item.song },
                                )

                                is SearchItem.AlbumItem -> SearchEntityRow(
                                    title = item.title,
                                    subtitle = "Album • ${item.artist}",
                                    thumbnailUrl = item.thumbnailUrl,
                                    onClick = { onOpenBrowseDetail(item.browseId) },
                                )

                                is SearchItem.ArtistItem -> SearchEntityRow(
                                    title = item.name,
                                    subtitle = item.subtitle ?: "Artist",
                                    thumbnailUrl = item.thumbnailUrl,
                                    onClick = { onOpenArtistDetail(item.browseId) },
                                )

                                is SearchItem.PlaylistItem -> SearchEntityRow(
                                    title = item.title,
                                    subtitle = "Playlist • ${item.author.orEmpty()}",
                                    thumbnailUrl = item.thumbnailUrl,
                                    onClick = { onOpenBrowseDetail(item.browseId) },
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.spaceLg, vertical = spacing.spaceXs),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = uiState.activeFilter == filter
                val corner by animateDpAsState(
                    targetValue = if (selected) 22.dp else 10.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "search_filter_corner",
                )
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(corner))
                        .clickable { viewModel.selectFilter(filter) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.spaceLg, end = spacing.spaceLg, top = spacing.spaceXs, bottom = bottomPadding),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            TextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Cari lagu, artis, atau album...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = "Cari")
                },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "Hapus teks")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        viewModel.submitSearch()
                    },
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    SongOptionsHost(
        song = optionsSong,
        onDismiss = { optionsSong = null },
        onOpenArtist = onOpenArtistDetail,
    )
}

@Composable
private fun SearchEntityRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, maxLines = 1) },
        supportingContent = { Text(subtitle, maxLines = 1) },
        leadingContent = {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.size(48.dp),
            ) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
