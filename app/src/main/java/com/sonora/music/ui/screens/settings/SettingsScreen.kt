package com.sonora.music.ui.screens.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.BuildConfig
import com.sonora.music.R
import com.sonora.music.data.local.LyricsStyle
import com.sonora.music.data.local.PlaybackNetworkMode
import com.sonora.music.data.local.ThemeMode
import com.sonora.music.data.local.UpdateChannel
import com.sonora.music.ui.components.AppUpdateDialog
import com.sonora.music.ui.components.ExpressiveFlowerShape
import com.sonora.music.ui.components.ExpressiveSectionHeader
import com.sonora.music.ui.components.expressiveConnectedShape
import com.sonora.music.ui.components.expressiveSegmentedShape
import com.sonora.music.ui.theme.LocalSonoraSpacing
import com.sonora.music.ui.theme.PastelPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasSpotifySession by viewModel.hasSpotifySession.collectAsStateWithLifecycle()
    val hasGoogleSession by viewModel.hasGoogleSession.collectAsStateWithLifecycle()
    val googleAccountName by viewModel.googleAccountName.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val isUnmeteredWifi by viewModel.isUnmeteredWifi.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val pendingInstallIntent by viewModel.pendingInstallIntent.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
        viewModel.clearBackupStatus()
        snackbarHostState.showSnackbar(message)
    }

    LaunchedEffect(updateStatusMessage) {
        val message = updateStatusMessage ?: return@LaunchedEffect
        viewModel.clearUpdateStatusMessage()
        snackbarHostState.showSnackbar(message)
    }

    LaunchedEffect(pendingInstallIntent) {
        val intent = pendingInstallIntent ?: return@LaunchedEffect
        runCatching { context.startActivity(intent) }
        viewModel.consumePendingInstallIntent()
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
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                },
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
            contentPadding = PaddingValues(
                start = spacing.spaceLg,
                end = spacing.spaceLg,
                top = spacing.spaceSm,
                bottom = spacing.space2xl,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.spaceLg),
        ) {
            // 1. Tampilan & Tema
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Tampilan",
                        badge = "Material You",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    val appearanceRowsCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 6 else 5
                    var rowIndex = 0

                    Surface(
                        shape = expressiveSegmentedShape(rowIndex++, appearanceRowsCount),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.DarkMode,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Mode Tema",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    val selected = settings.themeMode == mode
                                    Surface(
                                        shape = expressiveConnectedShape(idx, ThemeMode.entries.size),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, ThemeMode.entries.size))
                                            .clickable { viewModel.setThemeMode(mode) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = when (mode) {
                                                    ThemeMode.SYSTEM -> "System"
                                                    ThemeMode.LIGHT -> "Light"
                                                    ThemeMode.DARK -> "Dark"
                                                },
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
                        }
                    }

                    SettingsSegmentedRow(
                        icon = Icons.Filled.Contrast,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "AMOLED Pure Black",
                        subtitle = "Latar hitam murni #000000 pada mode gelap",
                        shape = expressiveSegmentedShape(rowIndex++, appearanceRowsCount),
                        trailing = {
                            SonoraExpressiveSwitch(
                                checked = settings.amoledBlack,
                                onCheckedChange = viewModel::setAmoledBlack,
                            )
                        },
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSegmentedRow(
                            icon = Icons.Filled.Palette,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            title = "System Dynamic Color",
                            subtitle = "Ikuti palet wallpaper Android 12+",
                            shape = expressiveSegmentedShape(rowIndex++, appearanceRowsCount),
                            trailing = {
                                SonoraExpressiveSwitch(
                                    checked = settings.systemDynamicColor,
                                    onCheckedChange = viewModel::setSystemDynamicColor,
                                )
                            },
                        )
                    }

                    SettingsSegmentedRow(
                        icon = Icons.Filled.AutoAwesome,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Now Playing Dynamic Color",
                        subtitle = "Ekstrak warna pastel dari cover album saat diputar",
                        shape = expressiveSegmentedShape(rowIndex++, appearanceRowsCount),
                        trailing = {
                            SonoraExpressiveSwitch(
                                checked = settings.artworkDynamicColor,
                                onCheckedChange = viewModel::setArtworkDynamicColor,
                            )
                        },
                    )

                    Surface(
                        shape = expressiveSegmentedShape(rowIndex++, appearanceRowsCount),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Preset Pastel & Seed HEX",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.spaceMd)) {
                                PastelPreset.entries.forEach { preset ->
                                    val argb = preset.seedColor.toArgb().toLong() and 0xFFFFFFFFL
                                    val isSelected = settings.seedColorArgb == argb && !settings.systemDynamicColor
                                    val swatchShape = if (isSelected) {
                                        remember { ExpressiveFlowerShape(petals = 10) }
                                    } else {
                                        CircleShape
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(swatchShape)
                                            .background(preset.seedColor)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                                shape = swatchShape,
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
                                                modifier = Modifier.size(18.dp),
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
                                FilledTonalButton(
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

                    Surface(
                        shape = expressiveSegmentedShape(rowIndex, appearanceRowsCount),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Lyrics,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "Gaya Lirik",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                LyricsStyle.entries.forEachIndexed { idx, style ->
                                    val selected = settings.lyricsStyle == style
                                    Surface(
                                        shape = expressiveConnectedShape(idx, LyricsStyle.entries.size),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, LyricsStyle.entries.size))
                                            .clickable { viewModel.setLyricsStyle(style) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        ) {
                                            Text(
                                                text = when (style) {
                                                    LyricsStyle.CLASSIC -> "Classic"
                                                    LyricsStyle.APPLE_MUSIC -> "Apple Music"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1.5 Audio & Pemutaran (Crossfade + Equalizer)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Audio & Pemutaran",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.PlayArrow,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "Crossfade",
                        subtitle = if (settings.crossfadeEnabled) {
                            "Aktif • Transisi halus otomatis 6 detik antar lagu"
                        } else {
                            "Transisi halus otomatis antar lagu tanpa jeda"
                        },
                        shape = expressiveSegmentedShape(0, 5),
                        trailing = {
                            SonoraExpressiveSwitch(
                                checked = settings.crossfadeEnabled,
                                onCheckedChange = viewModel::setCrossfadeEnabled,
                            )
                        },
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.GraphicEq,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Equalizer, Bass Boost & Kecepatan",
                        subtitle = if (settings.equalizerEnabled) {
                            "Aktif • ${settings.equalizerPreset} • ${settings.playbackSpeed}x"
                        } else {
                            "Atur 5-band EQ, bass boost, loudness & speed"
                        },
                        shape = expressiveSegmentedShape(1, 5),
                        onClick = onOpenEqualizer,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    Surface(
                        shape = expressiveSegmentedShape(2, 5),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.FastForward,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "Durasi Lompat Cepat (Skip)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            val skipChoices = listOf(5, 10)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                skipChoices.forEachIndexed { idx, secs ->
                                    val selected = settings.skipIntervalSec == secs
                                    Surface(
                                        shape = expressiveConnectedShape(idx, skipChoices.size),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, skipChoices.size))
                                            .clickable { viewModel.setSkipIntervalSec(secs) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = "$secs detik",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        shape = expressiveSegmentedShape(3, 5),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val offsetSec = settings.lyricsOffsetMs / 1000.0
                            val offsetLabel = when {
                                settings.lyricsOffsetMs > 0L -> "+${String.format(java.util.Locale.US, "%.1f", offsetSec)}d (lebih cepat)"
                                settings.lyricsOffsetMs < 0L -> "${String.format(java.util.Locale.US, "%.1f", offsetSec)}d (lebih lambat)"
                                else -> "0.0d (sinkron normal)"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Lyrics,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offset Timing Lirik",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = offsetLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                listOf(
                                    "-0.5d" to (settings.lyricsOffsetMs - 500L),
                                    "Reset" to 0L,
                                    "+0.5d" to (settings.lyricsOffsetMs + 500L),
                                ).forEachIndexed { idx, (label, targetMs) ->
                                    val isReset = label == "Reset" && settings.lyricsOffsetMs == 0L
                                    Surface(
                                        shape = expressiveConnectedShape(idx, 3),
                                        color = if (isReset) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, 3))
                                            .clickable { viewModel.setLyricsOffsetMs(targetMs) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isReset) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        shape = expressiveSegmentedShape(4, 5),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val networkLabel = if (isUnmeteredWifi) {
                                "Wi-Fi aktif • Pre-buffer 256 KB instan menyala"
                            } else {
                                "Data seluler • Disarankan pakai Wi-Fi untuk putar tanpa tunggu"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Speed,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mode Pemutaran & Jaringan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = networkLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            val modes = listOf(
                                PlaybackNetworkMode.AUTO_WIFI to "Otomatis",
                                PlaybackNetworkMode.ALWAYS_INSTANT to "Instan",
                                PlaybackNetworkMode.DATA_SAVER to "Hemat",
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                modes.forEachIndexed { idx, (mode, label) ->
                                    val selected = settings.playbackNetworkMode == mode
                                    Surface(
                                        shape = expressiveConnectedShape(idx, modes.size),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, modes.size))
                                            .clickable { viewModel.setPlaybackNetworkMode(mode) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            val modeHint = when (settings.playbackNetworkMode) {
                                PlaybackNetworkMode.AUTO_WIFI ->
                                    "Otomatis: Pre-buffer lagu di Wi-Fi agar instan, hemat kuota otomatis saat pakai seluler."
                                PlaybackNetworkMode.ALWAYS_INSTANT ->
                                    "Selalu Instan: Tetap siapkan 256 KB awal lagu di semua jaringan (lebih boros kuota)."
                                PlaybackNetworkMode.DATA_SAVER ->
                                    "Hemat Kuota: Tanpa pre-buffer latar & pilih kualitas audio ringan di semua jaringan."
                            }
                            Text(
                                text = modeHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2. Analitik & Cache
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Analitik & Cache",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.Analytics,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Aktifkan Analitik",
                        subtitle = "Catat statistik waktu dengar, lagu & artis teratas secara lokal",
                        shape = expressiveSegmentedShape(0, 3),
                        trailing = {
                            SonoraExpressiveSwitch(
                                checked = settings.analyticsEnabled,
                                onCheckedChange = viewModel::setAnalyticsEnabled,
                            )
                        },
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.DeleteSweep,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "Reset Data Analitik",
                        subtitle = "Hapus seluruh riwayat statistik mendengarkan",
                        shape = expressiveSegmentedShape(1, 3),
                        trailing = {
                            TextButton(onClick = viewModel::clearAnalyticsData) {
                                Text("Reset")
                            }
                        },
                    )
                    Surface(
                        shape = expressiveSegmentedShape(2, 3),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SettingsIconBadge(
                                    icon = Icons.Filled.Storage,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "Batas Smart Cache: ${settings.maxCacheSizeMb} MB",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Slider(
                                value = settings.maxCacheSizeMb.toFloat(),
                                onValueChange = { viewModel.setMaxCacheSizeMb(it.toInt()) },
                                valueRange = 100f..2048f,
                            )
                        }
                    }
                }
            }

            // 3. Akun & Diagnostik
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Akun & Diagnostik",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = expressiveSegmentedShape(0, 3),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_youtube_music),
                                contentDescription = "YouTube Music",
                                modifier = Modifier.size(40.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YouTube Music",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = expressiveSegmentedShape(1, 3),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_spotify),
                                contentDescription = "Spotify",
                                modifier = Modifier.size(40.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Spotify",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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

                    SettingsSegmentedRow(
                        icon = Icons.Filled.BugReport,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "Log Diagnostik Lokal",
                        subtitle = "Token & cookie otomatis disaring (redacted)",
                        shape = expressiveSegmentedShape(2, 3),
                        onClick = { showLogsDialog = true },
                    )
                }
            }

            // 4. Backup & Pulihkan
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Backup & Pulihkan",
                        badge = ".sonora",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.Backup,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Buat Backup",
                        subtitle = "Simpan playlist, lagu disukai, riwayat & tema (tanpa sesi login)",
                        shape = expressiveSegmentedShape(0, 2),
                        onClick = { exportBackupLauncher.launch("sonora-backup.sonora") },
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.Restore,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = "Pulihkan Backup",
                        subtitle = "Kembalikan playlist lokal, riwayat & pengaturan dari file .sonora",
                        shape = expressiveSegmentedShape(1, 2),
                        onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                    )
                }
            }

            // 4.5 Pembaruan Aplikasi
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ExpressiveSectionHeader(
                        title = "Pembaruan Aplikasi",
                        badge = "v${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SettingsSegmentedRow(
                        icon = Icons.Filled.NewReleases,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "Cek Pembaruan Otomatis",
                        subtitle = if (settings.autoUpdateCheckEnabled) {
                            "Aktif • Cek otomatis di latar belakang tiap 6 jam & kirim notifikasi"
                        } else {
                            "Mati secara default • Aktifkan untuk notifikasi rilis baru"
                        },
                        shape = expressiveSegmentedShape(0, 3),
                        trailing = {
                            SonoraExpressiveSwitch(
                                checked = settings.autoUpdateCheckEnabled,
                                onCheckedChange = viewModel::setAutoUpdateCheckEnabled,
                            )
                        },
                    )
                    Surface(
                        shape = expressiveSegmentedShape(1, 3),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Saluran Pembaruan",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                UpdateChannel.entries.forEachIndexed { idx, channel ->
                                    val selected = settings.updateChannel == channel
                                    Surface(
                                        shape = expressiveConnectedShape(idx, UpdateChannel.entries.size),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(expressiveConnectedShape(idx, UpdateChannel.entries.size))
                                            .clickable { viewModel.setUpdateChannel(channel) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = channel.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SettingsSegmentedRow(
                        icon = Icons.Filled.SystemUpdate,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = if (isCheckingUpdate) "Memeriksa Pembaruan..." else "Cek Pembaruan Sekarang",
                        subtitle = "Unduh & pasang APK rilis terbaru langsung dari GitHub",
                        shape = expressiveSegmentedShape(2, 3),
                        onClick = viewModel::checkForUpdatesManual,
                    )
                }
            }

            // 5. About Hero Card (opens AboutScreen)
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(onClick = onOpenAbout),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = remember { ExpressiveFlowerShape(petals = 10) },
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(id = R.drawable.sonora_logo),
                                    contentDescription = "Sonora",
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Tentang Sonora v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                ) {
                                    Text(
                                        text = "GPLv3",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Ketuk untuk info pengembang, pembaruan & lisensi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Buka Tentang Sonora",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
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

    availableUpdate?.let { release ->
        AppUpdateDialog(
            release = release,
            downloadState = updateDownloadState,
            onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
            onInstallDownloaded = viewModel::installDownloadedApk,
            onOpenReleasePage = { url ->
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            },
            onDismiss = viewModel::dismissUpdateDialog,
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsSegmentedRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    shape: Shape,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(
                icon = icon,
                containerColor = iconBg,
                contentColor = iconTint,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
private fun SonoraExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else {
            null
        },
    )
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
