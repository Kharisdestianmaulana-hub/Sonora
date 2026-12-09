package com.sonora.music.data.remote.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sonora.music.BuildConfig
import com.sonora.music.data.local.UpdateChannel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class UpdateKind(val label: String) {
    MAJOR("Rilis Besar"),
    MINOR("Fitur Baru"),
    PATCH("Update Minor"),
}

data class AppUpdateRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val apkUrl: String?,
    val htmlUrl: String,
    val isBeta: Boolean,
    val kind: UpdateKind,
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val release: AppUpdateRelease) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(val progress: Float) : ApkDownloadState
    data class ReadyToInstall(val apkFile: File) : ApkDownloadState
    data class Error(val message: String) : ApkDownloadState
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _latestAvailable = MutableStateFlow<AppUpdateRelease?>(null)
    val latestAvailable: StateFlow<AppUpdateRelease?> = _latestAvailable.asStateFlow()

    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var lastCheckedAtMs: Long = 0L

    @Volatile
    private var lastCheckedChannel: UpdateChannel? = null

    suspend fun checkForUpdate(
        channel: UpdateChannel,
        force: Boolean = false,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && lastCheckedChannel == channel && now - lastCheckedAtMs < CACHE_TTL_MS) {
            val cached = _latestAvailable.value
            return@withContext if (cached != null) {
                UpdateCheckResult.Available(cached)
            } else {
                UpdateCheckResult.UpToDate
            }
        }

        runCatching {
            val response = httpClient.get(RELEASES_API_URL) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, "Sonora-Android/${BuildConfig.VERSION_NAME}")
                timeout {
                    requestTimeoutMillis = 15_000L
                    connectTimeoutMillis = 10_000L
                }
            }
            if (!response.status.isSuccess()) {
                error("HTTP ${response.status.value}")
            }
            val array: JsonArray = json.parseToJsonElement(response.bodyAsText()).jsonArray
            val currentSemVer = parseSemVer(BuildConfig.VERSION_NAME)

            val candidates = array.mapNotNull { elem ->
                val obj = elem.jsonObject
                if (obj["draft"]?.jsonPrimitive?.booleanOrNull == true) return@mapNotNull null

                val tagName = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (tagName.isBlank()) return@mapNotNull null

                val prerelease = obj["prerelease"]?.jsonPrimitive?.booleanOrNull == true
                val isBeta = prerelease ||
                    tagName.contains("beta", ignoreCase = true) ||
                    tagName.contains("alpha", ignoreCase = true) ||
                    tagName.contains("rc", ignoreCase = true)

                if (channel == UpdateChannel.STABLE && isBeta) return@mapNotNull null

                val candidateSemVer = parseSemVer(tagName)
                if (!isNewerVersion(candidateSemVer, currentSemVer)) return@mapNotNull null

                val apkUrl = obj["assets"]?.jsonArray
                    ?.mapNotNull { it as? JsonObject }
                    ?.firstOrNull { asset ->
                        val name = asset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        name.endsWith(".apk", ignoreCase = true)
                    }
                    ?.get("browser_download_url")
                    ?.jsonPrimitive
                    ?.contentOrNull

                val title = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: tagName
                val notes = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull
                    ?: "https://github.com/Kharisdestianmaulana-hub/Sonora/releases"

                AppUpdateRelease(
                    tagName = tagName,
                    versionName = tagName.removePrefix("v").removePrefix("V"),
                    title = title,
                    notes = notes,
                    apkUrl = apkUrl,
                    htmlUrl = htmlUrl,
                    isBeta = isBeta,
                    kind = classifyUpdateKind(candidateSemVer, currentSemVer),
                )
            }

            val best = candidates.maxWithOrNull { a, b ->
                compareSemVer(parseSemVer(a.tagName), parseSemVer(b.tagName))
            }

            lastCheckedAtMs = now
            lastCheckedChannel = channel
            _latestAvailable.value = best

            if (best != null) {
                UpdateCheckResult.Available(best)
            } else {
                UpdateCheckResult.UpToDate
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Gagal memeriksa pembaruan")
        }
    }

    suspend fun downloadApk(release: AppUpdateRelease): Result<File> = withContext(Dispatchers.IO) {
        val url = release.apkUrl
            ?: return@withContext Result.failure(IllegalStateException("File APK tidak tersedia di rilis ini"))

        _downloadState.value = ApkDownloadState.Downloading(0f)
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val targetFile = File(updatesDir, "sonora-${release.versionName.replace('/', '_')}.apk")

            httpClient.prepareGet(url) {
                header(HttpHeaders.UserAgent, "Sonora-Android/${BuildConfig.VERSION_NAME}")
                timeout {
                    requestTimeoutMillis = 300_000L
                    socketTimeoutMillis = 30_000L
                }
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    error("Gagal mengunduh APK (HTTP ${response.status.value})")
                }
                val total = response.contentLength() ?: -1L
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L

                targetFile.outputStream().use { output ->
                    while (true) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            _downloadState.value = ApkDownloadState.Downloading(
                                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                            )
                        }
                    }
                    output.flush()
                }
            }

            _downloadState.value = ApkDownloadState.ReadyToInstall(targetFile)
            targetFile
        }.onFailure { err ->
            _downloadState.value = ApkDownloadState.Error(err.localizedMessage ?: "Gagal mengunduh pembaruan")
        }
    }

    fun resetDownloadState() {
        _downloadState.value = ApkDownloadState.Idle
    }

    fun canRequestPackageInstalls(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun buildUnknownSourcesIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val isPrerelease: Boolean,
    )

    private fun parseSemVer(raw: String): SemVer {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        val isPrerelease = clean.contains("-")
        val numericPart = clean.substringBefore("-")
        val parts = numericPart.split(".")
        return SemVer(
            major = parts.getOrNull(0)?.toIntOrNull() ?: 0,
            minor = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            patch = parts.getOrNull(2)?.toIntOrNull() ?: 0,
            isPrerelease = isPrerelease,
        )
    }

    private fun compareSemVer(a: SemVer, b: SemVer): Int {
        if (a.major != b.major) return a.major.compareTo(b.major)
        if (a.minor != b.minor) return a.minor.compareTo(b.minor)
        if (a.patch != b.patch) return a.patch.compareTo(b.patch)
        // Stable release (isPrerelease == false) is newer than prerelease of same X.Y.Z
        return when {
            !a.isPrerelease && b.isPrerelease -> 1
            a.isPrerelease && !b.isPrerelease -> -1
            else -> 0
        }
    }

    private fun isNewerVersion(candidate: SemVer, current: SemVer): Boolean =
        compareSemVer(candidate, current) > 0

    private fun classifyUpdateKind(candidate: SemVer, current: SemVer): UpdateKind = when {
        candidate.major > current.major -> UpdateKind.MAJOR
        candidate.minor > current.minor -> UpdateKind.MINOR
        else -> UpdateKind.PATCH
    }

    private companion object {
        private const val RELEASES_API_URL =
            "https://api.github.com/repos/Kharisdestianmaulana-hub/Sonora/releases?per_page=10"
        private const val CACHE_TTL_MS = 15L * 60L * 1000L
    }
}
