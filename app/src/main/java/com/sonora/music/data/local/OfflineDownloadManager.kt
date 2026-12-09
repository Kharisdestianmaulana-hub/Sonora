package com.sonora.music.data.local

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.local.entity.SongEntity
import com.sonora.music.data.remote.innertube.AudioFormatOption
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.domain.model.Song
import com.sonora.music.util.SonoraLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpClient: HttpClient,
    private val innerTubeClient: InnerTubeClient,
    private val dao: SonoraDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    val downloadingIds: StateFlow<Set<String>> = _downloadProgress
        .map { it.keys }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    private val _downloadErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val downloadErrors: SharedFlow<String> = _downloadErrors.asSharedFlow()

    suspend fun getAvailableFormats(videoId: String): Result<List<AudioFormatOption>> =
        withContext(Dispatchers.IO) {
            runCatching { innerTubeClient.getAvailableAudioFormats(videoId) }
        }

    fun downloadAll(songs: List<Song>): Int {
        val pending = songs
            .distinctBy { it.videoId }
            .filter { song ->
                !song.isDownloaded &&
                    !song.videoId.startsWith("local_") &&
                    song.videoId !in _downloadProgress.value
            }
        if (pending.isEmpty()) return 0

        scope.launch(Dispatchers.IO) {
            for (song in pending) {
                val existing = dao.getSongById(song.videoId)
                if (existing?.isDownloaded == true) continue
                downloadSong(song)
            }
        }
        return pending.size
    }

    suspend fun downloadSong(
        song: Song,
        selectedFormat: AudioFormatOption? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (song.videoId in _downloadProgress.value) {
            return@withContext Result.failure(IllegalStateException("Sedang mengunduh"))
        }
        _downloadProgress.update { it + (song.videoId to 0f) }

        var pendingUri: Uri? = null
        var legacyFile: File? = null

        try {
            dao.insertSongsIfAbsent(listOf(song.toEntity()))
            val resolvedUrl: String
            val mimeType: String
            val ext: String
            if (selectedFormat != null) {
                resolvedUrl = selectedFormat.url
                mimeType = selectedFormat.mimeType
                ext = selectedFormat.extension
            } else {
                val stream = innerTubeClient.resolveAudioStream(song.videoId)
                val isWebm = stream.mimeType.contains("webm", ignoreCase = true)
                resolvedUrl = stream.url
                ext = if (isWebm) "webm" else "m4a"
                mimeType = if (isWebm) "audio/webm" else "audio/mp4"
            }
            val safeBaseName = sanitizeFileName("${song.title} - ${song.artist}")
            val displayName = "${safeBaseName.take(80)} (${song.videoId}).$ext"

            var bytesWritten = 0L
            val savedPath: String

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/Sonora",
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values,
                ) ?: error("Gagal membuat file di folder Downloads/Sonora")
                pendingUri = uri

                context.contentResolver.openOutputStream(uri)?.use { output ->
                    bytesWritten = streamToOutput(resolvedUrl, song.videoId, output)
                } ?: error("Gagal membuka output stream MediaStore")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                context.contentResolver.update(uri, doneValues, null, null)
                pendingUri = null
                savedPath = uri.toString()
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Sonora",
                ).apply { mkdirs() }
                val targetDir = if (dir.exists() && dir.canWrite()) {
                    dir
                } else {
                    File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Sonora")
                        .apply { mkdirs() }
                }
                val targetFile = File(targetDir, displayName)
                legacyFile = targetFile
                targetFile.outputStream().use { output ->
                    bytesWritten = streamToOutput(resolvedUrl, song.videoId, output)
                }
                legacyFile = null
                savedPath = targetFile.absolutePath
            }

            if (bytesWritten <= 0L) {
                error("File unduhan kosong (0 byte)")
            }

            dao.updateDownloadStatus(
                videoId = song.videoId,
                downloaded = true,
                localPath = savedPath,
            )
            SonoraLogger.log("Download", "Downloaded ${song.videoId} ($bytesWritten bytes) -> $savedPath")
            Result.success(savedPath)
        } catch (t: Throwable) {
            pendingUri?.let { uri ->
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
            legacyFile?.let { file ->
                runCatching { file.delete() }
            }
            val msg = t.message ?: "Gagal mengunduh lagu"
            SonoraLogger.log("Download", "Failed ${song.videoId}: $msg")
            _downloadErrors.tryEmit("Gagal mengunduh \"${song.title}\": $msg")
            Result.failure(t)
        } finally {
            _downloadProgress.update { it - song.videoId }
        }
    }

    private suspend fun streamToOutput(
        url: String,
        videoId: String,
        output: OutputStream,
    ): Long {
        var totalWritten = 0L
        var totalBytes = -1L
        var handledAsFullStream = false

        httpClient.prepareGet(url) {
            header(HttpHeaders.Range, "bytes=0-${CHUNK_SIZE_BYTES - 1}")
            timeout {
                requestTimeoutMillis = 60_000L
                socketTimeoutMillis = 20_000L
            }
        }.execute { response ->
            if (!response.status.isSuccess()) {
                error("HTTP ${response.status.value}")
            }
            if (response.status != HttpStatusCode.PartialContent) {
                handledAsFullStream = true
                val totalLength = response.contentLength() ?: -1L
                if (totalLength <= 0L) {
                    _downloadProgress.update { it + (videoId to -1f) }
                }
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var lastReported = -1f
                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read < 0) break
                    if (read > 0) {
                        output.write(buffer, 0, read)
                        totalWritten += read
                        if (totalLength > 0L) {
                            val fraction = (totalWritten.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
                            if (fraction - lastReported >= 0.02f || fraction >= 1f) {
                                lastReported = fraction
                                _downloadProgress.update { it + (videoId to fraction) }
                            }
                        }
                    }
                }
            } else {
                totalBytes = response.headers[HttpHeaders.ContentRange]
                    ?.substringAfter('/')
                    ?.toLongOrNull()
                    ?: -1L
                val firstChunk = response.readRawBytes()
                output.write(firstChunk)
                totalWritten += firstChunk.size
                if (totalBytes > 0L) {
                    _downloadProgress.update {
                        it + (videoId to (totalWritten.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
        }

        if (!handledAsFullStream && totalBytes > totalWritten) {
            val remainingRanges = buildList {
                var start = totalWritten
                while (start < totalBytes) {
                    val end = minOf(start + CHUNK_SIZE_BYTES - 1, totalBytes - 1)
                    add(start to end)
                    start = end + 1
                }
            }

            remainingRanges.chunked(PARALLEL_CHUNKS).forEach { batch ->
                val chunkBytesList = coroutineScope {
                    batch.map { (start, end) ->
                        async { fetchRangeChunk(url, start, end) }
                    }.awaitAll()
                }
                chunkBytesList.forEach { chunkBytes ->
                    output.write(chunkBytes)
                    totalWritten += chunkBytes.size
                    _downloadProgress.update {
                        it + (videoId to (totalWritten.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
        }

        output.flush()
        return totalWritten
    }

    private suspend fun fetchRangeChunk(
        url: String,
        start: Long,
        end: Long,
    ): ByteArray {
        var bytes = ByteArray(0)
        httpClient.prepareGet(url) {
            header(HttpHeaders.Range, "bytes=$start-$end")
            timeout {
                requestTimeoutMillis = 60_000L
                socketTimeoutMillis = 20_000L
            }
        }.execute { response ->
            if (!response.status.isSuccess()) {
                error("HTTP ${response.status.value}")
            }
            bytes = response.readRawBytes()
        }
        return bytes
    }

    private companion object {
        private const val CHUNK_SIZE_BYTES = 512L * 1024L
        private const val PARALLEL_CHUNKS = 3
    }

    suspend fun removeDownload(videoId: String) = withContext(Dispatchers.IO) {
        val entity: SongEntity? = dao.getSongById(videoId)
        entity?.localFilePath?.let { path ->
            runCatching {
                if (path.startsWith("content://")) {
                    context.contentResolver.delete(Uri.parse(path), null, null)
                } else {
                    File(path).delete()
                }
            }
        }
        dao.updateDownloadStatus(videoId = videoId, downloaded = false, localPath = null)
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "Sonora Track" }
}
