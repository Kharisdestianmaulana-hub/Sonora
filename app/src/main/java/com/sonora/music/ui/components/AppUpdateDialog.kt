package com.sonora.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sonora.music.data.remote.update.ApkDownloadState
import com.sonora.music.data.remote.update.AppUpdateRelease
import java.io.File

@Composable
fun AppUpdateDialog(
    release: AppUpdateRelease,
    downloadState: ApkDownloadState,
    onDownloadAndInstall: (AppUpdateRelease) -> Unit,
    onInstallDownloaded: (File) -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {
            if (downloadState !is ApkDownloadState.Downloading) onDismiss()
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pembaruan Sonora ${release.tagName}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (release.isBeta) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    ) {
                        Text(
                            text = if (release.isBeta) "Beta" else "Stabil",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (release.isBeta) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = release.kind.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (release.notes.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = release.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = "Versi terbaru ${release.title} siap diunduh dan dipasang langsung.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                when (downloadState) {
                    is ApkDownloadState.Downloading -> {
                        val pct = (downloadState.progress * 100).toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Mengunduh APK... $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    is ApkDownloadState.ReadyToInstall -> {
                        Text(
                            text = "APK selesai diunduh dan siap dipasang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is ApkDownloadState.Error -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    ApkDownloadState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when {
                downloadState is ApkDownloadState.Downloading -> {
                    Button(onClick = {}, enabled = false) {
                        Text("Mengunduh...")
                    }
                }
                downloadState is ApkDownloadState.ReadyToInstall -> {
                    Button(onClick = { onInstallDownloaded(downloadState.apkFile) }) {
                        Text("Pasang Sekarang")
                    }
                }
                release.apkUrl != null -> {
                    Button(onClick = { onDownloadAndInstall(release) }) {
                        Text("Unduh & Pasang")
                    }
                }
                else -> {
                    Button(onClick = { onOpenReleasePage(release.htmlUrl) }) {
                        Text("Buka Halaman Rilis")
                    }
                }
            }
        },
        dismissButton = {
            if (downloadState !is ApkDownloadState.Downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Nanti")
                }
            }
        },
    )
}
