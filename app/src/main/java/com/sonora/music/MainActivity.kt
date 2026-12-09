package com.sonora.music

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.data.local.OfflineDownloadManager
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.ThemeMode
import com.sonora.music.data.local.UserSettings
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.remote.share.ShareLinkResolver
import com.sonora.music.data.remote.share.SharedLinkAction
import com.sonora.music.player.PlayerConnection
import com.sonora.music.player.SonoraPlaybackService
import com.sonora.music.worker.UpdateCheckWorker
import com.sonora.music.ui.components.FloatingMiniPlayer
import com.sonora.music.ui.components.LocalDownloadProgress
import com.sonora.music.ui.components.LocalDownloadedSongIds
import com.sonora.music.ui.components.LocalIsAudioPlaying
import com.sonora.music.ui.components.LocalSongPrefetcher
import com.sonora.music.ui.components.expressivePressScale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.sonora.music.ui.screens.analytics.AnalyticsScreen
import com.sonora.music.ui.screens.analytics.AnalyticsViewModel
import com.sonora.music.ui.screens.analytics.WrappedHubScreen
import com.sonora.music.ui.screens.analytics.WrappedScreen
import com.sonora.music.ui.screens.analytics.WrappedSeasonHelper
import com.sonora.music.ui.screens.detail.ArtistDetailScreen
import com.sonora.music.ui.screens.detail.BrowseDetailScreen
import com.sonora.music.ui.screens.home.HomeScreen
import com.sonora.music.ui.screens.home.HomeViewModel
import com.sonora.music.ui.screens.library.LibraryFilter
import com.sonora.music.ui.screens.library.LibraryScreen
import com.sonora.music.ui.screens.library.LibraryViewModel
import com.sonora.music.ui.screens.onboarding.OnboardingScreen
import com.sonora.music.ui.screens.player.NowPlayingScreen
import com.sonora.music.ui.screens.search.SearchScreen
import com.sonora.music.ui.screens.search.SearchViewModel
import com.sonora.music.ui.screens.settings.AboutScreen
import com.sonora.music.ui.screens.settings.EqualizerScreen
import com.sonora.music.ui.screens.settings.SettingsScreen
import com.sonora.music.ui.screens.settings.YouTubeLoginScreen
import com.sonora.music.ui.screens.vibes.VibesScreen
import com.sonora.music.ui.screens.vibes.VibesViewModel
import com.sonora.music.ui.theme.SonoraTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.ui.platform.LocalDensity
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    @Inject
    lateinit var playerConnection: PlayerConnection

    @Inject
    lateinit var offlineDownloadManager: OfflineDownloadManager

    @Inject
    lateinit var sonoraDao: SonoraDao

    @Inject
    lateinit var shareLinkResolver: ShareLinkResolver

    private var openNowPlayingSignal by mutableIntStateOf(0)
    private var openUpdateSignal by mutableIntStateOf(0)
    private var pendingSharedText by mutableStateOf<String?>(null)
    private var sharedTextSignal by mutableIntStateOf(0)

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(SonoraPlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlayingSignal++
        }
        if (intent.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATE_DIALOG, false)) {
            openUpdateSignal++
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
            if (shared != null) {
                pendingSharedText = shared
                sharedTextSignal++
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge()
        setContent {
            val loadedSettings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = null,
            )
            val downloadedIds by remember {
                sonoraDao.observeDownloadedSongs().map { list -> list.mapTo(HashSet()) { it.videoId } }
            }.collectAsStateWithLifecycle(initialValue = emptySet())
            val downloadProgress by offlineDownloadManager.downloadProgress.collectAsStateWithLifecycle()
            val isAudioPlaying by remember {
                playerConnection.state.map { it.isPlaying }.distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = false)
            val settings = loadedSettings ?: UserSettings()
            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()
            SonoraTheme(
                seedColor = Color(settings.seedColorArgb),
                darkTheme = isDark,
                amoledBlack = settings.amoledBlack,
                dynamicColor = settings.systemDynamicColor,
            ) {
                CompositionLocalProvider(
                    LocalDownloadedSongIds provides downloadedIds,
                    LocalDownloadProgress provides downloadProgress,
                    LocalIsAudioPlaying provides isAudioPlaying,
                    LocalSongPrefetcher provides playerConnection::prefetchAudio,
                ) {
                    val isFreshOnboarding = loadedSettings != null && !settings.hasCompletedOnboarding
                    val isUpdateOnboarding = loadedSettings != null &&
                        settings.hasCompletedOnboarding &&
                        settings.lastSeenVersionCode < BuildConfig.VERSION_CODE

                    SonoraAppShell(
                        playerConnection = playerConnection,
                        shareLinkResolver = shareLinkResolver,
                        analyticsEnabled = settings.analyticsEnabled,
                        showOnboarding = isFreshOnboarding || isUpdateOnboarding,
                        isUpdateOnboarding = isUpdateOnboarding,
                        openNowPlayingSignal = openNowPlayingSignal,
                        openUpdateSignal = openUpdateSignal,
                        sharedText = pendingSharedText,
                        sharedTextSignal = sharedTextSignal,
                        onConsumeSharedText = { pendingSharedText = null },
                        onCompleteOnboarding = {
                            scope.launch {
                                settingsDataStore.setOnboardingCompleted(true)
                                settingsDataStore.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
                            }
                        },
                    )
                }
            }
        }
    }
}

private enum class TopLevelTab(val label: String) {
    HOME("Home"),
    VIBES("Vibes"),
    SEARCH("Search"),
    LIBRARY("Library"),
}

private sealed interface DetailRoute {
    data class Browse(val id: String) : DetailRoute
    data class Artist(val target: String) : DetailRoute
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SonoraAppShell(
    playerConnection: PlayerConnection,
    shareLinkResolver: ShareLinkResolver,
    analyticsEnabled: Boolean,
    showOnboarding: Boolean,
    isUpdateOnboarding: Boolean,
    openNowPlayingSignal: Int,
    openUpdateSignal: Int,
    sharedText: String?,
    sharedTextSignal: Int,
    onConsumeSharedText: () -> Unit,
    onCompleteOnboarding: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(TopLevelTab.HOME) }
    val visibleTabs = TopLevelTab.entries
    var libraryInitialFilter by remember { mutableStateOf(LibraryFilter.LIKED) }
    var showSettings by remember { mutableStateOf(false) }
    var showAnalytics by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showWrappedStory by remember { mutableStateOf(false) }
    var wrappedStoryInitialSlide by remember { mutableIntStateOf(0) }
    var showWrappedHub by remember { mutableStateOf(false) }
    var showYouTubeLogin by remember { mutableStateOf(false) }
    var detailStack by remember { mutableStateOf<List<DetailRoute>>(emptyList()) }
    var showNowPlaying by remember { mutableStateOf(false) }
    val hasCurrentSong by remember {
        playerConnection.state.map { it.currentSong != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val playbackError by remember {
        playerConnection.state.map { it.playbackError }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0 && hasCurrentSong) {
            showNowPlaying = true
        }
    }
    val homeViewModel: HomeViewModel = hiltViewModel()
    val analyticsViewModel: AnalyticsViewModel = hiltViewModel()
    val vibesViewModel: VibesViewModel = hiltViewModel()
    val searchViewModel: SearchViewModel = hiltViewModel()
    val libraryViewModel: LibraryViewModel = hiltViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(openUpdateSignal) {
        if (openUpdateSignal > 0) {
            showSettings = true
        }
    }

    LaunchedEffect(sharedTextSignal) {
        val text = sharedText
        if (sharedTextSignal > 0 && !text.isNullOrBlank()) {
            onConsumeSharedText()
            when (val action = shareLinkResolver.resolve(text)) {
                is SharedLinkAction.PlaySong -> {
                    playerConnection.playQueue(
                        songs = listOf(action.song),
                        startIndex = 0,
                        sourceLabel = "Share to Sonora",
                    )
                    showNowPlaying = true
                }
                is SharedLinkAction.OpenBrowse -> {
                    detailStack = detailStack + DetailRoute.Browse(action.browseId)
                }
                is SharedLinkAction.ImportedPlaylist -> {
                    libraryInitialFilter = LibraryFilter.PLAYLISTS
                    selectedTab = TopLevelTab.LIBRARY
                    snackbarHostState.showSnackbar("Berhasil impor '${action.title}' (${action.songCount} lagu)")
                }
                is SharedLinkAction.Error -> {
                    snackbarHostState.showSnackbar(action.message)
                }
            }
        }
    }

    LaunchedEffect(playbackError) {
        val error = playbackError
        if (error != null) {
            snackbarHostState.showSnackbar("Pemutaran gagal: $error")
            playerConnection.clearError()
        }
    }

    BackHandler(
        enabled = showNowPlaying || showWrappedStory || showWrappedHub || showAnalytics || showEqualizer || showAbout || showSettings || showYouTubeLogin ||
            detailStack.isNotEmpty() || selectedTab == TopLevelTab.VIBES,
    ) {
        when {
            showNowPlaying -> showNowPlaying = false
            showWrappedStory -> showWrappedStory = false
            showWrappedHub -> showWrappedHub = false
            showEqualizer -> showEqualizer = false
            showAbout -> showAbout = false
            showYouTubeLogin -> showYouTubeLogin = false
            showSettings -> showSettings = false
            showAnalytics -> showAnalytics = false
            detailStack.isNotEmpty() -> detailStack = detailStack.dropLast(1)
            selectedTab == TopLevelTab.VIBES -> selectedTab = TopLevelTab.HOME
        }
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val sharedTransitionScope = this
        Box(modifier = Modifier.fillMaxSize()) {
        if (showYouTubeLogin) {
            YouTubeLoginScreen(
                onLoginSuccess = { cookie ->
                    homeViewModel.onYouTubeLoginSuccess(cookie)
                    showYouTubeLogin = false
                },
                onBack = { showYouTubeLogin = false },
            )
        } else if (showOnboarding) {
            OnboardingScreen(
                onOpenYouTubeLogin = { showYouTubeLogin = true },
                onComplete = onCompleteOnboarding,
                isUpdateFlow = isUpdateOnboarding,
            )
        } else if (showWrappedStory) {
            WrappedScreen(
                initialSlide = wrappedStoryInitialSlide,
                onClose = { showWrappedStory = false },
                viewModel = analyticsViewModel,
            )
        } else if (showWrappedHub) {
            WrappedHubScreen(
                onBack = { showWrappedHub = false },
                onOpenStory = { slide ->
                    wrappedStoryInitialSlide = slide
                    showWrappedStory = true
                },
                onOpenArtist = { target ->
                    showWrappedHub = false
                    detailStack = detailStack + DetailRoute.Artist(target)
                },
                viewModel = analyticsViewModel,
            )
        } else if (showAnalytics) {
            AnalyticsScreen(
                hasMiniPlayer = false,
                onOpenSettings = { showSettings = true },
                onOpenArtist = { target ->
                    showAnalytics = false
                    detailStack = detailStack + DetailRoute.Artist(target)
                },
                onOpenWrapped = {
                    val year = WrappedSeasonHelper.targetWrappedYear()
                    if (analyticsViewModel.hasViewedWrappedYear(year)) {
                        showWrappedHub = true
                    } else {
                        analyticsViewModel.markWrappedYearViewed(year)
                        wrappedStoryInitialSlide = 0
                        showWrappedStory = true
                    }
                },
                onBack = { showAnalytics = false },
                viewModel = analyticsViewModel,
            )
        } else if (showEqualizer) {
            EqualizerScreen(onBack = { showEqualizer = false })
        } else if (showAbout) {
            AboutScreen(onBack = { showAbout = false })
        } else if (showSettings) {
            SettingsScreen(
                onBack = { showSettings = false },
                onOpenEqualizer = { showEqualizer = true },
                onOpenAbout = { showAbout = true },
            )
        } else {
            val density = LocalDensity.current
            val isImeVisible = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = if (hasCurrentSong) 164.dp else 92.dp),
                    )
                },
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val topDetail = detailStack.lastOrNull()) {
                        is DetailRoute.Browse -> BrowseDetailScreen(
                            browseId = topDetail.id,
                            hasMiniPlayer = hasCurrentSong,
                            onBack = { detailStack = detailStack.dropLast(1) },
                            onOpenArtist = { target ->
                                detailStack = detailStack + DetailRoute.Artist(target)
                            },
                        )

                        is DetailRoute.Artist -> ArtistDetailScreen(
                            browseIdOrName = topDetail.target,
                            hasMiniPlayer = hasCurrentSong,
                            onBack = { detailStack = detailStack.dropLast(1) },
                            onOpenAlbum = { albumBrowseId ->
                                detailStack = detailStack + DetailRoute.Browse(albumBrowseId)
                            },
                            onOpenArtist = { target ->
                                detailStack = detailStack + DetailRoute.Artist(target)
                            },
                        )

                        null -> when (selectedTab) {
                            TopLevelTab.HOME -> HomeScreen(
                                hasMiniPlayer = hasCurrentSong,
                                onOpenSettings = { showSettings = true },
                                onOpenYouTubeLogin = { showYouTubeLogin = true },
                                onOpenBrowseDetail = { id ->
                                    detailStack = detailStack + DetailRoute.Browse(id)
                                },
                                onOpenDownloads = {
                                    libraryInitialFilter = LibraryFilter.DOWNLOADED
                                    selectedTab = TopLevelTab.LIBRARY
                                },
                                onOpenArtist = { target ->
                                    detailStack = detailStack + DetailRoute.Artist(target)
                                },
                                onOpenWrapped = {
                                    val year = WrappedSeasonHelper.targetWrappedYear()
                                    if (analyticsViewModel.hasViewedWrappedYear(year)) {
                                        showWrappedHub = true
                                    } else {
                                        analyticsViewModel.markWrappedYearViewed(year)
                                        wrappedStoryInitialSlide = 0
                                        showWrappedStory = true
                                    }
                                },
                                onOpenAnalytics = { showAnalytics = true },
                                onOpenVibes = { selectedTab = TopLevelTab.VIBES },
                                analyticsEnabled = analyticsEnabled,
                                onSearchQuery = { query ->
                                    selectedTab = TopLevelTab.SEARCH
                                    searchViewModel.submitSearch(query)
                                },
                                viewModel = homeViewModel,
                            )

                            TopLevelTab.VIBES -> VibesScreen(
                                onBack = { selectedTab = TopLevelTab.HOME },
                                onOpenArtist = { target ->
                                    detailStack = detailStack + DetailRoute.Artist(target)
                                },
                                onPlayFullSong = { showNowPlaying = true },
                                viewModel = vibesViewModel,
                            )

                            TopLevelTab.SEARCH -> SearchScreen(
                                hasMiniPlayer = hasCurrentSong,
                                onOpenBrowseDetail = { id ->
                                    detailStack = detailStack + DetailRoute.Browse(id)
                                },
                                onOpenArtistDetail = { target ->
                                    detailStack = detailStack + DetailRoute.Artist(target)
                                },
                                viewModel = searchViewModel,
                            )

                            TopLevelTab.LIBRARY -> LibraryScreen(
                                hasMiniPlayer = hasCurrentSong,
                                onOpenSettings = { showSettings = true },
                                onExploreMusic = { selectedTab = TopLevelTab.HOME },
                                initialFilter = libraryInitialFilter,
                                onOpenBrowseDetail = { id ->
                                    detailStack = detailStack + DetailRoute.Browse(id)
                                },
                                onUnlikeWithUndo = { song ->
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Dihapus dari Lagu Disukai",
                                            actionLabel = "Urungkan",
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            libraryViewModel.likeSong(song)
                                        }
                                    }
                                },
                                onDownloadRemoved = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Unduhan dihapus")
                                    }
                                },
                                viewModel = libraryViewModel,
                            )
                        }
                    }

                    val isVibesDocked = selectedTab == TopLevelTab.VIBES && detailStack.isEmpty()
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        val miniPlayerState by playerConnection.state.collectAsStateWithLifecycle()
                        val miniSong = miniPlayerState.currentSong
                        AnimatedVisibility(
                            visible = (miniSong != null || miniPlayerState.isPreparingQueue) && !showNowPlaying && !isVibesDocked,
                            enter = fadeIn(animationSpec = tween(durationMillis = 200)),
                            exit = fadeOut(animationSpec = tween(durationMillis = 150)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                        ) {
                            FloatingMiniPlayer(
                                song = miniSong,
                                isPlaying = miniPlayerState.isPlaying,
                                positionMsFlow = playerConnection.positionMs,
                                durationMs = miniPlayerState.durationMs,
                                onTogglePlayPause = playerConnection::togglePlayPause,
                                onSkipNext = playerConnection::skipNext,
                                onSkipPrevious = playerConnection::skipPrevious,
                                onDismiss = playerConnection::stopAndClear,
                                onClick = { if (miniSong != null) showNowPlaying = true },
                                isPreparing = miniPlayerState.isPreparingQueue,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = this@AnimatedVisibility,
                            )
                        }

                        if (!isImeVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isVibesDocked) {
                                            Modifier
                                        } else {
                                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        },
                                    ),
                            ) {
                                Surface(
                                    shape = if (isVibesDocked) RectangleShape else CircleShape,
                                    color = if (isVibesDocked) {
                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    tonalElevation = if (isVibesDocked) 0.dp else 6.dp,
                                    shadowElevation = if (isVibesDocked) 0.dp else 8.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        visibleTabs.forEach { tab ->
                                            val selected = selectedTab == tab
                                            val icon = when (tab) {
                                                TopLevelTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                                TopLevelTab.VIBES -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle
                                                TopLevelTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                                                TopLevelTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                                            }
                                            val interactionSource = remember { MutableInteractionSource() }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    Color.Transparent
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .expressivePressScale(interactionSource, pressedScale = 0.94f)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = interactionSource,
                                                        indication = null,
                                                    ) {
                                                        detailStack = emptyList()
                                                        selectedTab = tab
                                                    },
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = tab.label,
                                                        tint = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                    Text(
                                                        text = tab.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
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
        }

        AnimatedVisibility(
            visible = showNowPlaying && hasCurrentSong,
            enter = fadeIn(animationSpec = tween(durationMillis = 240)) +
                slideInVertically(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 8 },
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 220)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    targetOffsetY = { it / 8 },
                ),
        ) {
            NowPlayingScreen(
                onCollapse = { showNowPlaying = false },
                onArtistClick = { artistName ->
                    detailStack = detailStack + DetailRoute.Artist(artistName)
                },
                onOpenEqualizer = { showEqualizer = true },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = this@AnimatedVisibility,
            )
        }

        SonoraSplashOverlay()
    }
    }
}

@Composable
private fun SonoraSplashOverlay() {
    var visible by remember { mutableStateOf(true) }
    var animateLogo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        animateLogo = true
        kotlinx.coroutines.delay(850L)
        visible = false
    }

    val scale by animateFloatAsState(
        targetValue = if (animateLogo) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "splashScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (animateLogo) 1f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "splashAlpha",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(animationSpec = tween(durationMillis = 320)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sonora_logo),
                    contentDescription = "Sonora",
                    modifier = Modifier.size(104.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Sonora",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
