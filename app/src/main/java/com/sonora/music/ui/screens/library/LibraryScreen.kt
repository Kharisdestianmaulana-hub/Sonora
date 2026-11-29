package com.sonora.music.ui.screens.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.domain.model.PlaylistSource
import com.sonora.music.domain.model.Song
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.theme.LocalSonoraSpacing

enum class LibraryFilter(val label: String) {
    LIKED("Liked Songs"),
    DOWNLOADED("Downloaded"),
    PLAYLISTS("Playlists"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    hasMiniPlayer: Boolean,
    onOpenSettings: () -> Unit,
    onExploreMusic: () -> Unit = {},
    initialFilter: LibraryFilter = LibraryFilter.LIKED,
    onOpenBrowseDetail: (String) -> Unit = {},
    onUnlikeWithUndo: (com.sonora.music.domain.model.Song) -> Unit = {},
    onDownloadRemoved: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val downloadedSongs by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var showImportDialog by remember { mutableStateOf(false) }
    var playlistLinkUrl by remember { mutableStateOf("") }
    val bottomPadding = if (hasMiniPlayer) 88.dp else spacing.spaceLg

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            TopAppBar(
                title = {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                actions = {
                    IconButton(onClick = viewModel::syncYouTubeMusic) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = "Sinkronisasi YouTube Music",
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Pengaturan",
                        )
                    }
                },
            scrollBehavior = scrollBehavior,
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
            horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
        ) {
            items(LibraryFilter.entries) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label) },
                )
            }
        }

        if (importState.isImporting || importState.message != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceXs),
            ) {
                ListItem(
                    headlineContent = { Text(importState.message.orEmpty()) },
                    leadingContent = {
                        if (importState.isImporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    },
                    trailingContent = {
                        if (!importState.isImporting) {
                            TextButton(onClick = viewModel::clearImportMessage) {
                                Text("Tutup")
                            }
                        }
                    },
                )
            }
        }

        when (activeFilter) {
            LibraryFilter.LIKED -> {
                if (likedSongs.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "Belum ada lagu favorit",
                        description = "Ketuk ikon hati di Now Playing untuk menyimpan lagu kesukaanmu.",
                        primaryActionLabel = "Jelajahi Musik",
                        onPrimaryAction = onExploreMusic,
                    )
                } else {
                    val totalMinutes = (likedSongs.sumOf { it.durationMs } / 60_000L).coerceAtLeast(1L)
                    LibrarySongCollectionView(
                        title = "Lagu Disukai",
                        subtitle = "${likedSongs.size} lagu • $totalMinutes mnt",
                        headerIcon = Icons.Filled.Favorite,
                        songs = likedSongs,
                        currentVideoId = playbackState.currentSong?.videoId,
                        bottomPadding = bottomPadding,
                        onPlayAll = { shuffle ->
                            viewModel.playCollection(likedSongs, shuffle = shuffle, sourceLabel = "Liked Songs")
                        },
                        onSongClick = { song, list ->
                            viewModel.playSong(song, list, "Liked Songs")
                        },
                        trailingContent = { song ->
                            IconButton(
                                onClick = {
                                    viewModel.unlikeSong(song)
                                    onUnlikeWithUndo(song)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Batal sukai lagu",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }
            }

            LibraryFilter.DOWNLOADED -> {
                if (downloadedSongs.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.DownloadForOffline,
                        title = "Belum ada unduhan luring",
                        description = "Unduh lagu dari Now Playing agar tetap bisa diputar tanpa koneksi internet.",
                    )
                } else {
                    val context = LocalContext.current
                    LibrarySongCollectionView(
                        title = "Unduhan Offline",
                        subtitle = "${downloadedSongs.size} lagu • Folder Downloads/Sonora",
                        headerIcon = Icons.Filled.DownloadDone,
                        songs = downloadedSongs,
                        currentVideoId = playbackState.currentSong?.videoId,
                        bottomPadding = bottomPadding,
                        onPlayAll = { shuffle ->
                            viewModel.playCollection(downloadedSongs, shuffle = shuffle, sourceLabel = "Downloads")
                        },
                        onOpenFolder = { openSonoraDownloadsFolder(context) },
                        onSongClick = { song, list ->
                            viewModel.playSong(song, list, "Downloads")
                        },
                        trailingContent = { song ->
                            IconButton(
                                onClick = {
                                    viewModel.removeDownload(song.videoId)
                                    onDownloadRemoved()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Hapus unduhan",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                }
            }

            LibraryFilter.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.QueueMusic,
                        title = "Belum ada playlist",
                        description = "Sinkronkan playlist dari YouTube Music atau tambahkan playlist lewat link YouTube Music / Spotify.",
                        primaryActionLabel = "Sync YT Music",
                        onPrimaryAction = viewModel::syncYouTubeMusic,
                        secondaryActionLabel = "Tambah Link",
                        onSecondaryAction = { showImportDialog = true },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding + 72.dp),
                    ) {
                        items(playlists, key = { it.playlistId }) { playlist ->
                            ListItem(
                                headlineContent = { Text(playlist.name) },
                                supportingContent = {
                                    Text("${playlist.songs.size} lagu • ${playlist.source.name}")
                                },
                                leadingContent = {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        if (!playlist.coverUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = playlist.coverUrl,
                                                contentDescription = playlist.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null)
                                            }
                                        }
                                    }
                                },
                                trailingContent = {
                                    if (playlist.source == PlaylistSource.LOCAL) {
                                        IconButton(onClick = { viewModel.deletePlaylist(playlist.playlistId) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Hapus playlist",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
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
        }

        if (activeFilter == LibraryFilter.PLAYLISTS) {
            FloatingActionButton(
                onClick = { showImportDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = spacing.spaceLg, bottom = bottomPadding),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Tambah Playlist dari Link",
                )
            }
        }
    }

    if (showImportDialog) {
        var isCreateMode by remember { mutableStateOf(true) }
        var localPlaylistName by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showImportDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Tambah Playlist",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(spacing.spaceSm))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm)) {
                    FilterChip(
                        selected = isCreateMode,
                        onClick = { isCreateMode = true },
                        label = { Text("Buat Playlist Baru") },
                    )
                    FilterChip(
                        selected = !isCreateMode,
                        onClick = { isCreateMode = false },
                        label = { Text("Tambah dari Link") },
                    )
                }
                Spacer(modifier = Modifier.height(spacing.spaceMd))
                if (isCreateMode) {
                    OutlinedTextField(
                        value = localPlaylistName,
                        onValueChange = { localPlaylistName = it },
                        label = { Text("Nama Playlist") },
                        placeholder = { Text("Misal: Lagu Santai") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                    Button(
                        onClick = {
                            viewModel.createLocalPlaylist(localPlaylistName)
                            localPlaylistName = ""
                            activeFilter = LibraryFilter.PLAYLISTS
                            showImportDialog = false
                        },
                        enabled = localPlaylistName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Buat Playlist")
                    }
                } else {
                    Text(
                        text = "Tempel link playlist YouTube Music atau Spotify",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(spacing.spaceSm))
                    OutlinedTextField(
                        value = playlistLinkUrl,
                        onValueChange = { playlistLinkUrl = it },
                        label = { Text("Link Playlist (YT Music / Spotify)") },
                        placeholder = { Text("https://music.youtube.com/playlist?list=...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(spacing.spaceMd))
                    Button(
                        onClick = {
                            viewModel.importPlaylistFromLink(playlistLinkUrl)
                            playlistLinkUrl = ""
                            activeFilter = LibraryFilter.PLAYLISTS
                            showImportDialog = false
                        },
                        enabled = playlistLinkUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Tambah")
                    }
                }
                Spacer(modifier = Modifier.height(spacing.spaceMd))
            }
        }
    }
}

private enum class LibrarySortMode(val label: String) {
    DEFAULT("Default"),
    TITLE("Judul A–Z"),
    ARTIST("Artis A–Z"),
}

@Composable
private fun LibrarySongCollectionView(
    title: String,
    subtitle: String,
    headerIcon: ImageVector,
    songs: List<Song>,
    currentVideoId: String?,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlayAll: (shuffle: Boolean) -> Unit,
    onOpenFolder: (() -> Unit)? = null,
    onSongClick: (Song, List<Song>) -> Unit,
    trailingContent: @Composable (Song) -> Unit,
) {
    val spacing = LocalSonoraSpacing.current
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isImeOpen = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
    val effectiveBottomPadding = if (isImeOpen) 8.dp else bottomPadding
    var filterQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(LibrarySortMode.DEFAULT) }
    var showSortMenu by remember { mutableStateOf(false) }

    val visibleSongs = remember(songs, filterQuery, sortMode) {
        val filtered = if (filterQuery.isBlank()) {
            songs
        } else {
            val q = filterQuery.trim()
            songs.filter {
                it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
            }
        }
        when (sortMode) {
            LibrarySortMode.DEFAULT -> filtered
            LibrarySortMode.TITLE -> filtered.sortedBy { it.title.lowercase() }
            LibrarySortMode.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = spacing.spaceSm, bottom = spacing.spaceMd),
            verticalArrangement = Arrangement.spacedBy(spacing.spaceMd),
        ) {
            item(key = "collection_hero") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = headerIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                        ) {
                            Button(onClick = { onPlayAll(false) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Putar")
                            }
                            FilledTonalButton(onClick = { onPlayAll(true) }) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Acak")
                            }
                            if (onOpenFolder != null) {
                                OutlinedButton(onClick = onOpenFolder) {
                                    Icon(
                                        Icons.Outlined.FolderOpen,
                                        contentDescription = "Buka Folder",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Folder")
                                }
                            }
                        }
                    }
                }
            }

            item(key = "collection_songs_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg),
                ) {
                    if (visibleSongs.isEmpty()) {
                        Text(
                            text = "Tidak ada lagu yang cocok dengan \"$filterQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    } else {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            visibleSongs.forEachIndexed { idx, song ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                                SongListItem(
                                    song = song,
                                    isCurrentlyPlaying = song.videoId == currentVideoId,
                                    onClick = { onSongClick(song, visibleSongs) },
                                    trailingContent = { trailingContent(song) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.spaceLg,
                    end = spacing.spaceLg,
                    top = spacing.spaceXs,
                    bottom = effectiveBottomPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                TextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Cari lagu...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = "Cari")
                    },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = "Hapus teks")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboard?.hide() },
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

            Box {
                val isSorted = sortMode != LibrarySortMode.DEFAULT
                Surface(
                    shape = CircleShape,
                    color = if (isSorted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.size(52.dp),
                ) {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Urutkan",
                            tint = if (isSorted) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    LibrarySortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.label) },
                            trailingIcon = {
                                if (sortMode == mode) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            onClick = {
                                sortMode = mode
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun openSonoraDownloadsFolder(context: Context) {
    val folderIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2FSonora"),
            "vnd.android.document/directory",
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val downloadsAppIntent = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching {
        context.startActivity(folderIntent)
        true
    }.getOrElse {
        runCatching {
            context.startActivity(downloadsAppIntent)
            true
        }.getOrDefault(false)
    }
    if (!launched) {
        Toast.makeText(context, "Folder unduhan: Download/Sonora", Toast.LENGTH_LONG).show()
    }
}
