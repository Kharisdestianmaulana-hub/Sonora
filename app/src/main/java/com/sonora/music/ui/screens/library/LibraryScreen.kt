package com.sonora.music.ui.screens.library

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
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
import com.sonora.music.ui.components.ExpressiveConnectedButton
import com.sonora.music.ui.components.ExpressiveFlowerShape
import com.sonora.music.ui.components.SongListItem
import com.sonora.music.ui.components.expressiveConnectedShape
import com.sonora.music.ui.components.expressiveSegmentedShape
import com.sonora.music.ui.theme.LocalSonoraSpacing

enum class LibraryFilter(val label: String) {
    LIKED("Disukai"),
    DOWNLOADED("Unduhan"),
    PLAYLISTS("Playlist"),
    LOCAL("Lokal"),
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
    val localSongs by viewModel.localSongs.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanningLocal by viewModel.isScanningLocal.collectAsStateWithLifecycle()
    val pendingDeleteSender by viewModel.pendingDeleteSender.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingConfirmLocalDelete by remember { mutableStateOf<Song?>(null) }
    var playlistLinkUrl by remember { mutableStateOf("") }
    val bottomPadding = if (hasMiniPlayer) 156.dp else 88.dp

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.refreshLocalPermissionAndScan()
        }
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.onLocalDeleteConfirmed(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingDeleteSender) {
        val sender = pendingDeleteSender ?: return@LaunchedEffect
        deleteSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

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
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LibraryFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                val corner by animateDpAsState(
                    targetValue = if (selected) 24.dp else 10.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "lib_tab_corner",
                )
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = if (selected) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(corner))
                        .clickable { activeFilter = filter },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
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
                        extraActionLabel = "Unduh",
                        extraActionIcon = Icons.Filled.DownloadForOffline,
                        onExtraAction = { viewModel.downloadAll(likedSongs) },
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
                        extraActionLabel = "Folder",
                        extraActionIcon = Icons.Outlined.FolderOpen,
                        onExtraAction = { openSonoraDownloadsFolder(context) },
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

            LibraryFilter.LOCAL -> {
                when {
                    !hasAudioPermission -> {
                        EmptyStateView(
                            icon = Icons.Filled.MusicNote,
                            title = "Izinkan Akses Musik Lokal",
                            description = "Sonora dapat memindai file MP3, M4A, FLAC, dan audio lainnya di penyimpanan HP untuk diputar offline beserta lirik LRCLIB.",
                            primaryActionLabel = "Izinkan Akses Audio",
                            onPrimaryAction = {
                                audioPermissionLauncher.launch(viewModel.requiredAudioPermission())
                            },
                        )
                    }

                    isScanningLocal && localSongs.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    localSongs.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Filled.MusicNote,
                            title = "Belum ada musik lokal ditemukan",
                            description = "Simpan file audio di folder Music atau Downloads pada penyimpanan perangkatmu, lalu pindai ulang.",
                            primaryActionLabel = "Pindai Ulang",
                            onPrimaryAction = viewModel::scanLocalMusic,
                        )
                    }

                    else -> {
                        val totalMinutes = (localSongs.sumOf { it.durationMs } / 60_000L).coerceAtLeast(1L)
                        LibrarySongCollectionView(
                            title = "Musik Lokal HP",
                            subtitle = "${localSongs.size} lagu • $totalMinutes mnt",
                            headerIcon = Icons.Filled.MusicNote,
                            songs = localSongs,
                            currentVideoId = playbackState.currentSong?.videoId,
                            bottomPadding = bottomPadding,
                            onPlayAll = { shuffle ->
                                viewModel.playCollection(localSongs, shuffle = shuffle, sourceLabel = "Musik Lokal")
                            },
                            extraActionLabel = "Pindai",
                            extraActionIcon = Icons.Filled.Refresh,
                            onExtraAction = viewModel::scanLocalMusic,
                            onSongClick = { song, list ->
                                viewModel.playSong(song, list, "Musik Lokal")
                            },
                            trailingContent = { song ->
                                IconButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            viewModel.deleteLocalSong(song)
                                        } else {
                                            pendingConfirmLocalDelete = song
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Hapus file audio",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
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
                        contentPadding = PaddingValues(
                            start = spacing.spaceLg,
                            end = spacing.spaceLg,
                            top = spacing.spaceSm,
                            bottom = bottomPadding + 72.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        itemsIndexed(playlists, key = { _, it -> it.playlistId }) { idx, playlist ->
                            val itemShape = expressiveSegmentedShape(idx, playlists.size)
                            Surface(
                                shape = itemShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(itemShape)
                                    .clickable {
                                        onOpenBrowseDetail(
                                            playlist.externalId ?: "local:${playlist.playlistId}",
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = if (!playlist.coverUrl.isNullOrBlank()) {
                                            RoundedCornerShape(14.dp)
                                        } else {
                                            remember { ExpressiveFlowerShape(petals = 10) }
                                        },
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier.size(52.dp),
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
                                                Icon(
                                                    Icons.AutoMirrored.Filled.QueueMusic,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                )
                                            }
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${playlist.songs.size} lagu",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                            ) {
                                                Text(
                                                    text = playlist.source.name,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (playlist.source == PlaylistSource.LOCAL) {
                                        IconButton(onClick = { viewModel.deletePlaylist(playlist.playlistId) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Hapus playlist",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

        pendingConfirmLocalDelete?.let { songToDelete ->
            AlertDialog(
                onDismissRequest = { pendingConfirmLocalDelete = null },
                title = { Text("Hapus File Audio?") },
                text = {
                    Text("File \"${songToDelete.title}\" akan dihapus permanen dari penyimpanan perangkat.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingConfirmLocalDelete = null
                            viewModel.deleteLocalSong(songToDelete)
                        },
                    ) {
                        Text("Hapus")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingConfirmLocalDelete = null }) {
                        Text("Batal")
                    }
                },
            )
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
    extraActionLabel: String? = null,
    extraActionIcon: ImageVector? = null,
    onExtraAction: (() -> Unit)? = null,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
    Column(
        modifier = Modifier.fillMaxSize(),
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
                                shape = remember { ExpressiveFlowerShape() },
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(58.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = headerIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                        }
                        val buttonCount = if (onExtraAction != null && extraActionLabel != null && extraActionIcon != null) 3 else 2
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ExpressiveConnectedButton(
                                text = "Putar",
                                icon = Icons.Filled.PlayArrow,
                                shape = expressiveConnectedShape(0, buttonCount),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = { onPlayAll(false) },
                            )
                            ExpressiveConnectedButton(
                                text = "Acak",
                                icon = Icons.Filled.Shuffle,
                                shape = expressiveConnectedShape(1, buttonCount),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { onPlayAll(true) },
                            )
                            if (onExtraAction != null && extraActionLabel != null && extraActionIcon != null) {
                                ExpressiveConnectedButton(
                                    text = extraActionLabel,
                                    icon = extraActionIcon,
                                    shape = expressiveConnectedShape(2, buttonCount),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    onClick = onExtraAction,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "collection_songs_card") {
                if (visibleSongs.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.spaceLg),
                    ) {
                        Text(
                            text = "Tidak ada lagu yang cocok dengan \"$filterQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.spaceLg),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        visibleSongs.forEachIndexed { idx, song ->
                            SongListItem(
                                song = song,
                                isCurrentlyPlaying = song.videoId == currentVideoId,
                                shape = expressiveSegmentedShape(idx, visibleSongs.size),
                                tonalColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { onSongClick(song, visibleSongs) },
                                trailingContent = { trailingContent(song) },
                            )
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

            val isSorted = sortMode != LibrarySortMode.DEFAULT
            Surface(
                shape = CircleShape,
                color = when {
                    showSortMenu -> MaterialTheme.colorScheme.primary
                    isSorted -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
                shadowElevation = if (showSortMenu) 6.dp else 0.dp,
                modifier = Modifier.size(52.dp),
            ) {
                IconButton(
                    onClick = { showSortMenu = !showSortMenu },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Icon(
                        imageVector = if (showSortMenu) Icons.Filled.Close else Icons.AutoMirrored.Filled.Sort,
                        contentDescription = if (showSortMenu) "Tutup menu urutkan" else "Urutkan",
                        tint = when {
                            showSortMenu -> MaterialTheme.colorScheme.onPrimary
                            isSorted -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }

        if (showSortMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showSortMenu = false },
            )
        }

        AnimatedVisibility(
            visible = showSortMenu,
            enter = fadeIn() + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = spacing.spaceLg, bottom = effectiveBottomPadding + 62.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibrarySortMode.entries.forEach { mode ->
                    val isSelected = sortMode == mode
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        shadowElevation = 6.dp,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                sortMode = mode
                                showSortMenu = false
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Check else Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                        }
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
