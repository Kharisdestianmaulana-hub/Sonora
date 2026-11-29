package com.sonora.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import com.sonora.music.player.PlayerConnection
import com.sonora.music.ui.components.FloatingMiniPlayer
import com.sonora.music.ui.components.LocalDownloadProgress
import com.sonora.music.ui.components.LocalDownloadedSongIds
import kotlinx.coroutines.flow.map
import com.sonora.music.ui.screens.analytics.AnalyticsScreen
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
import com.sonora.music.ui.screens.settings.SettingsScreen
import com.sonora.music.ui.screens.settings.YouTubeLoginScreen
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val loadedSettings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = null,
            )
            val downloadedIds by remember {
                sonoraDao.observeDownloadedSongs().map { list -> list.mapTo(HashSet()) { it.videoId } }
            }.collectAsStateWithLifecycle(initialValue = emptySet())
            val downloadProgress by offlineDownloadManager.downloadProgress.collectAsStateWithLifecycle()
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
                ) {
                    SonoraAppShell(
                        playerConnection = playerConnection,
                        analyticsEnabled = settings.analyticsEnabled,
                        showOnboarding = loadedSettings != null && !settings.hasCompletedOnboarding,
                        onCompleteOnboarding = {
                            scope.launch {
                                settingsDataStore.setOnboardingCompleted(true)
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
    SEARCH("Search"),
    ANALYTICS("Analitik"),
    LIBRARY("Library"),
}

@Composable
private fun SonoraAppShell(
    playerConnection: PlayerConnection,
    analyticsEnabled: Boolean,
    showOnboarding: Boolean,
    onCompleteOnboarding: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(TopLevelTab.HOME) }
    val visibleTabs = remember(analyticsEnabled) {
        if (analyticsEnabled) {
            TopLevelTab.entries
        } else {
            listOf(TopLevelTab.HOME, TopLevelTab.SEARCH, TopLevelTab.LIBRARY)
        }
    }
    LaunchedEffect(analyticsEnabled) {
        if (!analyticsEnabled && selectedTab == TopLevelTab.ANALYTICS) {
            selectedTab = TopLevelTab.HOME
        }
    }
    var libraryInitialFilter by remember { mutableStateOf(LibraryFilter.LIKED) }
    var showSettings by remember { mutableStateOf(false) }
    var showYouTubeLogin by remember { mutableStateOf(false) }
    var activeBrowseId by remember { mutableStateOf<String?>(null) }
    var activeArtistTarget by remember { mutableStateOf<String?>(null) }
    var showNowPlaying by remember { mutableStateOf(false) }
    val playbackState by playerConnection.state.collectAsStateWithLifecycle()
    val homeViewModel: HomeViewModel = hiltViewModel()
    val searchViewModel: SearchViewModel = hiltViewModel()
    val libraryViewModel: LibraryViewModel = hiltViewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(playbackState.playbackError) {
        val error = playbackState.playbackError
        if (error != null) {
            snackbarHostState.showSnackbar("Pemutaran gagal: $error")
            playerConnection.clearError()
        }
    }

    BackHandler(
        enabled = showNowPlaying || showSettings || showYouTubeLogin ||
            activeBrowseId != null || activeArtistTarget != null,
    ) {
        when {
            showNowPlaying -> showNowPlaying = false
            showYouTubeLogin -> showYouTubeLogin = false
            showSettings -> showSettings = false
            activeBrowseId != null -> activeBrowseId = null
            activeArtistTarget != null -> activeArtistTarget = null
        }
    }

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
            )
        } else if (showSettings) {
            SettingsScreen(onBack = { showSettings = false })
        } else {
            val density = LocalDensity.current
            val isImeVisible = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isImeVisible) {
                        NavigationBar {
                            visibleTabs.forEach { tab ->
                                val selected = selectedTab == tab
                                val icon = when (tab) {
                                    TopLevelTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                    TopLevelTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                                    TopLevelTab.ANALYTICS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                                    TopLevelTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        activeBrowseId = null
                                        activeArtistTarget = null
                                        selectedTab = tab
                                    },
                                    icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                                    label = { Text(text = tab.label) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                val currentSong = playbackState.currentSong
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    val browseId = activeBrowseId
                    val artistTarget = activeArtistTarget
                    if (browseId != null) {
                        BrowseDetailScreen(
                            browseId = browseId,
                            hasMiniPlayer = currentSong != null,
                            onBack = { activeBrowseId = null },
                            onOpenArtist = {
                                activeBrowseId = null
                                activeArtistTarget = it
                            },
                        )
                    } else if (artistTarget != null) {
                        ArtistDetailScreen(
                            browseIdOrName = artistTarget,
                            hasMiniPlayer = currentSong != null,
                            onBack = { activeArtistTarget = null },
                            onOpenAlbum = { albumBrowseId -> activeBrowseId = albumBrowseId },
                            onOpenArtist = { activeArtistTarget = it },
                        )
                    } else {
                        when (selectedTab) {
                            TopLevelTab.HOME -> HomeScreen(
                                hasMiniPlayer = currentSong != null,
                                onOpenSettings = { showSettings = true },
                                onOpenYouTubeLogin = { showYouTubeLogin = true },
                                onOpenBrowseDetail = { activeBrowseId = it },
                                onOpenDownloads = {
                                    libraryInitialFilter = LibraryFilter.DOWNLOADED
                                    selectedTab = TopLevelTab.LIBRARY
                                },
                                onOpenArtist = { activeArtistTarget = it },
                                onSearchQuery = { query ->
                                    selectedTab = TopLevelTab.SEARCH
                                    searchViewModel.submitSearch(query)
                                },
                                viewModel = homeViewModel,
                            )

                            TopLevelTab.SEARCH -> SearchScreen(
                                hasMiniPlayer = currentSong != null,
                                onOpenBrowseDetail = { activeBrowseId = it },
                                onOpenArtistDetail = { activeArtistTarget = it },
                                viewModel = searchViewModel,
                            )

                            TopLevelTab.ANALYTICS -> AnalyticsScreen(
                                hasMiniPlayer = currentSong != null,
                                onOpenSettings = { showSettings = true },
                                onOpenArtist = { activeArtistTarget = it },
                            )

                            TopLevelTab.LIBRARY -> LibraryScreen(
                                hasMiniPlayer = currentSong != null,
                                onOpenSettings = { showSettings = true },
                                onExploreMusic = { selectedTab = TopLevelTab.HOME },
                                initialFilter = libraryInitialFilter,
                                onOpenBrowseDetail = { activeBrowseId = it },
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

                    if (currentSong != null) {
                        FloatingMiniPlayer(
                            song = currentSong,
                            isPlaying = playbackState.isPlaying,
                            positionMsFlow = playerConnection.positionMs,
                            durationMs = playbackState.durationMs,
                            onTogglePlayPause = playerConnection::togglePlayPause,
                            onSkipNext = playerConnection::skipNext,
                            onSkipPrevious = playerConnection::skipPrevious,
                            onDismiss = playerConnection::stopAndClear,
                            onClick = { showNowPlaying = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentSong != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                initialOffsetY = { it },
            ),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                targetOffsetY = { it },
            ),
        ) {
            NowPlayingScreen(
                onCollapse = { showNowPlaying = false },
                onArtistClick = { artistName -> activeArtistTarget = artistName },
            )
        }

        SonoraSplashOverlay()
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
