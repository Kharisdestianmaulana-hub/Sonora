package com.sonora.music.ui.screens.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.BuildConfig
import com.sonora.music.R
import com.sonora.music.data.local.LyricsStyle
import com.sonora.music.data.local.ThemeMode
import com.sonora.music.ui.theme.LocalSonoraSpacing
import com.sonora.music.ui.theme.PastelPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasSpotifySession by viewModel.hasSpotifySession.collectAsStateWithLifecycle()
    val hasGoogleSession by viewModel.hasGoogleSession.collectAsStateWithLifecycle()
    val googleAccountName by viewModel.googleAccountName.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current
    val snackbarHostState = remember { SnackbarHostState() }
    var hexInput by remember(settings.seedColorArgb) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and settings.seedColorArgb.toInt()))
    }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showYouTubeLogin by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(uri)
        }
    }

    LaunchedEffect(backupStatus) {
        val message = backupStatus ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearBackupStatus()
    }

    if (showYouTubeLogin) {
        YouTubeLoginScreen(
            onLoginSuccess = { cookie ->
                viewModel.saveGoogleCookie(cookie)
                showYouTubeLogin = false
            },
            onBack = { showYouTubeLogin = false },
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = spacing.space2xl),
        ) {
            item {
                SectionHeader("Appearance")
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                ) {
                    Text("Mode Tema", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = {
                                    Text(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> "System"
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.DARK -> "Dark"
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
            }

            item {
                ListItem(
                    headlineContent = { Text("AMOLED Pure Black") },
                    supportingContent = { Text("Latar hitam murni #000000 pada mode gelap") },
                    trailingContent = {
                        Switch(
                            checked = settings.amoledBlack,
                            onCheckedChange = viewModel::setAmoledBlack,
                        )
                    },
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    ListItem(
                        headlineContent = { Text("System Dynamic Color") },
                        supportingContent = { Text("Ikuti palet wallpaper Android 12+") },
                        trailingContent = {
                            Switch(
                                checked = settings.systemDynamicColor,
                                onCheckedChange = viewModel::setSystemDynamicColor,
                            )
                        },
                    )
                }
            }

            item {
                ListItem(
                    headlineContent = { Text("Now Playing Dynamic Color") },
                    supportingContent = { Text("Ekstrak warna pastel dari cover album saat diputar") },
                    trailingContent = {
                        Switch(
                            checked = settings.artworkDynamicColor,
                            onCheckedChange = viewModel::setArtworkDynamicColor,
                        )
                    },
                )
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                ) {
                    Text("Preset Pastel", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                        PastelPreset.entries.forEach { preset ->
                            val argb = preset.seedColor.toArgb().toLong() and 0xFFFFFFFFL
                            val isSelected = settings.seedColorArgb == argb && !settings.systemDynamicColor
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(preset.seedColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        viewModel.setSystemDynamicColor(false)
                                        viewModel.setSeedColor(argb)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = preset.displayName,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it },
                            label = { Text("Custom Seed HEX") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                val parsed = parseHexColorOrNull(hexInput)
                                if (parsed != null) {
                                    viewModel.setSystemDynamicColor(false)
                                    viewModel.setSeedColor(parsed)
                                }
                            },
                        ) {
                            Text("Terapkan")
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                ) {
                    Text("Gaya Lirik", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.spaceSm)) {
                        LyricsStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.lyricsStyle == style,
                                onClick = { viewModel.setLyricsStyle(style) },
                                label = {
                                    Text(
                                        when (style) {
                                            LyricsStyle.CLASSIC -> "Classic"
                                            LyricsStyle.APPLE_MUSIC -> "Apple Music (Progress)"
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceSm))
                SectionHeader("Analitik Mendengarkan")
            }

            item {
                ListItem(
                    headlineContent = { Text("Aktifkan Analitik") },
                    supportingContent = { Text("Catat statistik waktu dengar, lagu & artis teratas secara lokal") },
                    trailingContent = {
                        Switch(
                            checked = settings.analyticsEnabled,
                            onCheckedChange = viewModel::setAnalyticsEnabled,
                        )
                    },
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Reset Data Analitik") },
                    supportingContent = { Text("Hapus seluruh riwayat statistik mendengarkan") },
                    trailingContent = {
                        TextButton(onClick = viewModel::clearAnalyticsData) {
                            Text("Reset")
                        }
                    },
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceSm))
                SectionHeader("Storage & Cache")
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.spaceLg, vertical = spacing.spaceSm),
                ) {
                    Text(
                        text = "Batas Smart Cache: ${settings.maxCacheSizeMb} MB",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Slider(
                        value = settings.maxCacheSizeMb.toFloat(),
                        onValueChange = { viewModel.setMaxCacheSizeMb(it.toInt()) },
                        valueRange = 100f..2048f,
                    )
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceSm))
                SectionHeader("Accounts & Diagnostics")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg, vertical = spacing.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(spacing.spaceSm),
                ) {
                    // YouTube Music Account Card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.spaceLg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_youtube_music),
                                contentDescription = "YouTube Music",
                                modifier = Modifier.size(44.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YouTube Music",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (hasGoogleSession) {
                                        googleAccountName?.let { "Terhubung sebagai $it" } ?: "Terhubung"
                                    } else {
                                        "Belum terhubung • Sinkronkan playlist"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hasGoogleSession) {
                                FilledTonalButton(onClick = viewModel::clearAllSessions) {
                                    Text("Putuskan")
                                }
                            } else {
                                Button(onClick = { showYouTubeLogin = true }) {
                                    Text("Login")
                                }
                            }
                        }
                    }

                    // Spotify Account Card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.spaceLg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_spotify),
                                contentDescription = "Spotify",
                                modifier = Modifier.size(44.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Spotify",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (hasSpotifySession) {
                                        "Sesi terenkripsi aktif"
                                    } else {
                                        "Impor playlist publik via tab Library"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                ListItem(
                    headlineContent = { Text("Log Diagnostik Lokal") },
                    supportingContent = { Text("Token & cookie otomatis disaring (redacted)") },
                    modifier = Modifier.clickable { showLogsDialog = true },
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceSm))
                SectionHeader("Backup & Pulihkan")
                ListItem(
                    headlineContent = { Text("Buat Backup") },
                    supportingContent = {
                        Text("Simpan playlist, lagu disukai, riwayat & tema (tanpa sesi login)")
                    },
                    modifier = Modifier.clickable {
                        exportBackupLauncher.launch("sonora-backup.sonora")
                    },
                )
                ListItem(
                    headlineContent = { Text("Pulihkan Backup") },
                    supportingContent = {
                        Text("Kembalikan playlist lokal, riwayat & pengaturan dari file .sonora")
                    },
                    modifier = Modifier.clickable {
                        restoreBackupLauncher.launch(arrayOf("*/*"))
                    },
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.spaceSm))
                SectionHeader("About")
                ListItem(
                    headlineContent = { Text("Sonora v${BuildConfig.VERSION_NAME}") },
                    supportingContent = {
                        Text(
                            "Studio Kharis • Open-source Material You music player.\n" +
                                "Sonora tidak berafiliasi dengan Google LLC, YouTube Music, maupun Spotify AB.",
                        )
                    },
                )
            }
        }
    }

    if (showLogsDialog) {
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            title = { Text("Log Diagnostik (Redacted)") },
            text = {
                Text(
                    text = viewModel.getRedactedDiagnosticLogs(),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLogsDialog = false }) {
                    Text("Tutup")
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

private fun parseHexColorOrNull(hex: String): Long? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}
