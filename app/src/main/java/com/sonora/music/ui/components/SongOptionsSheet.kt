package com.sonora.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.sonora.music.data.local.OfflineDownloadManager
import com.sonora.music.data.remote.innertube.AudioFormatOption
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.PlaylistSource
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import com.sonora.music.ui.theme.LocalSonoraSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SongActionsViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val downloadManager: OfflineDownloadManager,
) : ViewModel() {

    val likedVideoIds: StateFlow<Set<String>> = repository.observeLikedSongs()
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedVideoIds: StateFlow<Set<String>> = repository.observeDownloadedSongs()
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val localPlaylists: StateFlow<List<Playlist>> = repository.observePlaylists()
        .map { list -> list.filter { it.source == PlaylistSource.LOCAL } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _downloadFormatState = kotlinx.coroutines.flow.MutableStateFlow(DownloadFormatUiState())
    val downloadFormatState: StateFlow<DownloadFormatUiState> = _downloadFormatState.asStateFlow()

    fun playNext(song: Song) = playerConnection.playNext(song)

    fun addToQueue(song: Song) = playerConnection.addToQueue(song)

    fun toggleLike(song: Song, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.upsertSong(song.copy(isLiked = !currentlyLiked))
            repository.toggleLike(song.videoId, !currentlyLiked)
        }
    }

    fun toggleDownload(song: Song, currentlyDownloaded: Boolean) {
        if (currentlyDownloaded) {
            viewModelScope.launch {
                downloadManager.removeDownload(song.videoId)
            }
        } else {
            _downloadFormatState.value = DownloadFormatUiState(song = song, isLoading = true)
            viewModelScope.launch {
                downloadManager.getAvailableFormats(song.videoId)
                    .onSuccess { formats ->
                        _downloadFormatState.value = DownloadFormatUiState(
                            song = song,
                            isLoading = false,
                            formats = formats,
                        )
                    }
                    .onFailure { err ->
                        _downloadFormatState.value = DownloadFormatUiState(
                            song = song,
                            isLoading = false,
                            error = err.localizedMessage ?: "Gagal memuat format audio",
                        )
                    }
            }
        }
    }

    fun dismissDownloadFormatPicker() {
        _downloadFormatState.value = DownloadFormatUiState()
    }

    fun downloadWithFormat(song: Song, format: AudioFormatOption) {
        _downloadFormatState.value = DownloadFormatUiState()
        viewModelScope.launch {
            downloadManager.downloadSong(song, format)
        }
    }

    fun addSongToPlaylist(playlistId: String, song: Song) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, song)
        }
    }

    fun createPlaylistAndAddSong(name: String, song: Song) {
        viewModelScope.launch {
            val playlistId = repository.createLocalPlaylist(name)
            repository.addSongToPlaylist(playlistId, song)
        }
    }

    fun removeFromPlaylist(playlistId: String, videoId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, videoId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsHost(
    song: Song?,
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit,
    localPlaylistId: String? = null,
    onSongRemovedFromPlaylist: () -> Unit = {},
    viewModel: SongActionsViewModel = hiltViewModel(),
) {
    val downloadFormatState by viewModel.downloadFormatState.collectAsStateWithLifecycle()
    downloadFormatState.song?.let { formatSong ->
        DownloadFormatSheet(
            song = formatSong,
            formats = downloadFormatState.formats,
            isLoading = downloadFormatState.isLoading,
            errorMessage = downloadFormatState.error,
            onSelectFormat = { format -> viewModel.downloadWithFormat(formatSong, format) },
            onDismiss = viewModel::dismissDownloadFormatPicker,
        )
    }

    val targetSong = song ?: return
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedVideoIds.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current

    var showPlaylistPicker by remember(targetSong.videoId) { mutableStateOf(false) }
    var showNewPlaylistInput by remember(targetSong.videoId) { mutableStateOf(false) }
    var newPlaylistName by remember(targetSong.videoId) { mutableStateOf("") }

    val isLiked = targetSong.videoId in likedIds
    val isDownloaded = targetSong.videoId in downloadedIds

    if (!showPlaylistPicker) {
        ModalBottomSheet(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.size(48.dp),
                    ) {
                        if (!targetSong.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = targetSong.thumbnailUrl,
                                contentDescription = targetSong.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = targetSong.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = targetSong.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceXs))

                ListItem(
                    headlineContent = { Text("Putar Selanjutnya") },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        viewModel.playNext(targetSong)
                        onDismiss()
                    },
                )
                ListItem(
                    headlineContent = { Text("Tambah ke Antrean") },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        viewModel.addToQueue(targetSong)
                        onDismiss()
                    },
                )
                ListItem(
                    headlineContent = { Text("Tambah ke Playlist") },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        showPlaylistPicker = true
                    },
                )
                ListItem(
                    headlineContent = { Text(if (isLiked) "Hapus dari Disukai" else "Sukai Lagu") },
                    leadingContent = {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    modifier = Modifier.clickable {
                        viewModel.toggleLike(targetSong, isLiked)
                        onDismiss()
                    },
                )
                ListItem(
                    headlineContent = { Text(if (isDownloaded) "Hapus Unduhan" else "Download Offline") },
                    leadingContent = {
                        Icon(
                            imageVector = if (isDownloaded) Icons.Filled.DeleteOutline else Icons.Filled.Download,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        viewModel.toggleDownload(targetSong, isDownloaded)
                        onDismiss()
                    },
                )
                ListItem(
                    headlineContent = { Text("Lihat Artis") },
                    leadingContent = {
                        Icon(Icons.Filled.Person, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        onDismiss()
                        onOpenArtist(targetSong.artist)
                    },
                )
                if (localPlaylistId != null) {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Hapus dari Playlist",
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.RemoveCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        modifier = Modifier.clickable {
                            viewModel.removeFromPlaylist(localPlaylistId, targetSong.videoId)
                            onSongRemovedFromPlaylist()
                            onDismiss()
                        },
                    )
                }
                Spacer(modifier = Modifier.height(spacing.spaceMd))
            }
        }
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Tambahkan ke Playlist",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(spacing.spaceSm))

                if (showNewPlaylistInput) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Nama Playlist Baru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(spacing.spaceSm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showNewPlaylistInput = false }) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                viewModel.createPlaylistAndAddSong(newPlaylistName, targetSong)
                                onDismiss()
                            },
                            enabled = newPlaylistName.isNotBlank(),
                        ) {
                            Text("Buat & Tambah")
                        }
                    }
                } else {
                    ListItem(
                        headlineContent = { Text("Buat Playlist Baru") },
                        leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { showNewPlaylistInput = true },
                    )
                }

                if (localPlaylists.isEmpty() && !showNewPlaylistInput) {
                    Text(
                        text = "Belum ada playlist lokal. Buat playlist baru di atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = spacing.spaceMd),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((localPlaylists.size.coerceAtMost(5) * 64).dp),
                    ) {
                        items(localPlaylists, key = { it.playlistId }) { playlist ->
                            ListItem(
                                headlineContent = { Text(playlist.name) },
                                supportingContent = { Text("${playlist.songs.size} lagu") },
                                leadingContent = {
                                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null)
                                },
                                modifier = Modifier.clickable {
                                    viewModel.addSongToPlaylist(playlist.playlistId, targetSong)
                                    onDismiss()
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(spacing.spaceMd))
            }
        }
    }
}
