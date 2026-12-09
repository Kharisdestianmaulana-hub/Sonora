package com.sonora.music.data.remote.innertube

import com.sonora.music.data.local.SecureSessionStore
import com.sonora.music.data.local.StreamUrlDiskCache
import com.sonora.music.domain.model.ArtistDetail
import com.sonora.music.domain.model.ArtistRef
import com.sonora.music.domain.model.BrowseDetail
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.model.StreamInfo
import com.sonora.music.util.ArtistNameSplitter
import com.sonora.music.util.SonoraLogger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class AudioFormatOption(
    val url: String,
    val mimeType: String,
    val codecLabel: String,
    val extension: String,
    val bitrateKbps: Int,
)

@Singleton
class InnerTubeClient @Inject constructor(
    private val httpClient: HttpClient,
    private val sessionStore: SecureSessionStore,
    private val newPipeDownloader: SonoraNewPipeDownloader,
    private val streamUrlDiskCache: StreamUrlDiskCache,
) {
    private val newPipeInitialized by lazy {
        NewPipe.init(newPipeDownloader)
        true
    }

    private data class CachedStream(val info: StreamInfo, val expiresAtMs: Long)
    private data class CachedFormats(val formats: List<AudioFormatOption>, val expiresAtMs: Long)
    private data class CachedVideoUrl(val url: String, val expiresAtMs: Long)

    private val streamCache = ConcurrentHashMap<String, CachedStream>()
    private val inFlightStreams = ConcurrentHashMap<String, Deferred<StreamInfo>>()
    private val audioFormatsCache = ConcurrentHashMap<String, CachedFormats>()
    private val inFlightFormats = ConcurrentHashMap<String, Deferred<List<AudioFormatOption>>>()
    private val videoUrlCache = ConcurrentHashMap<String, CachedVideoUrl>()
    private val chartSongsCache = ConcurrentHashMap<String, CachedChartSongs>()

    private data class CachedChartSongs(
        val songs: List<Song>,
        val expiresAtMs: Long,
    )

    companion object {
        private const val STREAM_CACHE_TTL_MS = 2L * 60L * 60L * 1000L
        private const val CHARTS_CACHE_TTL_MS = 30L * 60L * 1000L
        private const val YTM_VIDEOS_FILTER_PARAMS = "EgWKAQIQAWoMEAMQBBAJEAoQBRAV"
    }

    suspend fun getHomeSections(): List<HomeSection> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("browseId", "FEmusic_home")
        }
        val response: JsonObject = postWebRemix("browse", body)
        InnerTubeParser.parseHomeSections(response)
    }

    suspend fun getMusicCharts(countryCode: String = "ID"): List<Song> {
        val normalizedCountry = countryCode.uppercase().ifBlank { "ID" }
        val now = System.currentTimeMillis()
        chartSongsCache[normalizedCountry]?.let { cached ->
            if (cached.expiresAtMs > now && cached.songs.isNotEmpty()) {
                return cached.songs
            }
        }
        val gl = if (normalizedCountry == "GLOBAL") "ZZ" else normalizedCountry
        val chartSongs = runCatching {
            withRetry {
                val body = buildJsonObject {
                    put("context", InnerTubeConfig.webRemixContext(gl = gl))
                    put("browseId", "FEmusic_charts")
                }
                val response: JsonObject = postWebRemix("browse", body)
                InnerTubeParser.parseChartSongs(response)
            }
        }.getOrDefault(emptyList())

        val resolved = chartSongs.ifEmpty {
            val fallbackQuery = if (normalizedCountry == "ID") {
                "top lagu indonesia terpopuler"
            } else {
                "top 50 global songs hits"
            }
            search(fallbackQuery, com.sonora.music.domain.model.SearchFilter.SONGS.innerTubeParams)
                .filterIsInstance<SearchItem.SongItem>()
                .map { it.song }
                .distinctBy { it.videoId }
                .take(20)
        }

        if (resolved.isNotEmpty()) {
            chartSongsCache[normalizedCountry] = CachedChartSongs(
                songs = resolved,
                expiresAtMs = now + CHARTS_CACHE_TTL_MS,
            )
        }
        return resolved
    }

    suspend fun getBrowseDetail(browseId: String): BrowseDetail = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("browseId", browseId)
        }
        val response: JsonObject = postWebRemix("browse", body)
        InnerTubeParser.parseBrowseDetail(browseId, response)
    }

    suspend fun getBrowseContinuation(continuationToken: String): Pair<List<Song>, String?> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("continuation", continuationToken)
        }
        val response: JsonObject = postWebRemix("browse", body)
        InnerTubeParser.parseBrowseContinuation(response)
    }

    suspend fun getArtistDetail(browseId: String): ArtistDetail = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("browseId", browseId)
        }
        val response: JsonObject = postWebRemix("browse", body)
        InnerTubeParser.parseArtistDetail(browseId, response)
    }

    suspend fun getSongArtists(videoId: String): List<ArtistRef> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("videoId", videoId)
        }
        val response: JsonObject = postWebRemix("next", body)
        InnerTubeParser.parseSongArtists(response, videoId)
    }

    suspend fun search(query: String, params: String? = null): List<SearchItem> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("query", query)
            if (!params.isNullOrBlank()) {
                put("params", params)
            }
        }
        val response: JsonObject = postWebRemix("search", body)
        InnerTubeParser.parseSearchResults(response)
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("input", query)
        }
        val response: JsonObject = postWebRemix("music/get_search_suggestions", body)
        InnerTubeParser.parseSearchSuggestions(response)
    }

    suspend fun getLibraryPlaylists(): List<SearchItem.PlaylistItem> = withRetry {
        val body = buildJsonObject {
            put("context", InnerTubeConfig.webRemixContext())
            put("browseId", "FEmusic_liked_playlists")
        }
        val response: JsonObject = postWebRemix("browse", body)
        InnerTubeParser.parseHomeSections(response)
            .flatMap { it.items }
            .filterIsInstance<SearchItem.PlaylistItem>()
            .ifEmpty { InnerTubeParser.parseLibraryGrid(response) }
    }

    suspend fun getAccountName(): String? {
        if (sessionStore.getGoogleCookie() == null) return null
        return runCatching {
            val body = buildJsonObject {
                put("context", InnerTubeConfig.webRemixContext())
            }
            val response: JsonObject = postWebRemix("account/account_menu", body)
            InnerTubeParser.parseAccountName(response)
        }.getOrNull()
    }

    suspend fun resolveAudioStream(
        videoId: String,
        preferDataSaver: Boolean = false,
    ): StreamInfo = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        streamCache[videoId]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it.info }
        streamUrlDiskCache.get(videoId, now)?.let { diskInfo ->
            streamCache[videoId] = CachedStream(info = diskInfo, expiresAtMs = now + STREAM_CACHE_TTL_MS)
            return@withContext diskInfo
        }

        inFlightStreams[videoId]?.let { existing ->
            return@withContext existing.await()
        }

        coroutineScope {
            val deferred = async {
                resolveAudioStreamRacing(videoId, preferDataSaver)?.let { fastInfo ->
                    return@async fastInfo
                }
                withTimeout(18_000L) {
                    withRetry {
                        check(newPipeInitialized)
                        val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
                        extractor.fetchPage()
                        val bestAudio = pickBestNewPipeAudio(extractor.audioStreams, preferDataSaver)
                            ?: error("Tidak ada stream audio untuk videoId=$videoId")

                        val resolvedUrl = bestAudio.content
                        val mime = bestAudio.format?.mimeType ?: "audio/mp4"
                        SonoraLogger.log("NewPipe", "Resolved $videoId (${bestAudio.averageBitrate} kbps, $mime)")
                        val formats = mapAudioFormatOptions(extractor.audioStreams)
                        if (formats.isNotEmpty()) {
                            audioFormatsCache[videoId] = CachedFormats(
                                formats = formats,
                                expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
                            )
                        }
                        val expiresAt = System.currentTimeMillis() + STREAM_CACHE_TTL_MS
                        StreamInfo(
                            videoId = videoId,
                            url = resolvedUrl,
                            mimeType = mime,
                            bitrate = bestAudio.averageBitrate * 1000,
                        ).also { info ->
                            streamCache[videoId] = CachedStream(info = info, expiresAtMs = expiresAt)
                            streamUrlDiskCache.put(info, expiresAt)
                        }
                    }
                }
            }
            val prior = inFlightStreams.putIfAbsent(videoId, deferred)
            if (prior != null) {
                deferred.cancel()
                return@coroutineScope prior.await()
            }
            try {
                deferred.await()
            } finally {
                inFlightStreams.remove(videoId, deferred)
            }
        }
    }

    private fun pickBestNewPipeAudio(
        streams: List<org.schabi.newpipe.extractor.stream.AudioStream>,
        preferDataSaver: Boolean,
    ): org.schabi.newpipe.extractor.stream.AudioStream? {
        val valid = streams.filter { !it.content.isNullOrBlank() }
        if (valid.isEmpty()) return null
        if (preferDataSaver) {
            valid.filter { it.averageBitrate in 32..80 }.maxByOrNull { it.averageBitrate }?.let { return it }
            return valid.minByOrNull { it.averageBitrate }
        }
        return valid.maxWithOrNull(
            compareBy<org.schabi.newpipe.extractor.stream.AudioStream> {
                it.format?.mimeType?.contains("opus", ignoreCase = true) == true
            }.thenBy { it.averageBitrate },
        )
    }

    /**
     * Races IOS and ANDROID_VR InnerTube player requests in parallel;
     * the first client returning a playable direct URL wins immediately.
     */
    private suspend fun resolveAudioStreamRacing(
        videoId: String,
        preferDataSaver: Boolean,
    ): StreamInfo? = coroutineScope {
        val iosDeferred = async {
            resolveAudioStreamFastViaClient(
                videoId = videoId,
                clientName = "IOS",
                contextObj = InnerTubeConfig.iosContext(),
                userAgent = InnerTubeConfig.IOS_USER_AGENT,
                clientId = InnerTubeConfig.IOS_CLIENT_ID,
                clientVersion = InnerTubeConfig.IOS_CLIENT_VERSION,
                preferDataSaver = preferDataSaver,
            )
        }
        val vrDeferred = async {
            resolveAudioStreamFastViaClient(
                videoId = videoId,
                clientName = "ANDROID_VR",
                contextObj = InnerTubeConfig.androidVrContext(),
                userAgent = InnerTubeConfig.ANDROID_VR_USER_AGENT,
                clientId = InnerTubeConfig.ANDROID_VR_CLIENT_ID,
                clientVersion = InnerTubeConfig.ANDROID_VR_CLIENT_VERSION,
                preferDataSaver = preferDataSaver,
            )
        }

        val winner = select<StreamInfo?> {
            iosDeferred.onAwait { res ->
                res ?: vrDeferred.await()
            }
            vrDeferred.onAwait { res ->
                res ?: iosDeferred.await()
            }
        }
        if (iosDeferred.isActive) iosDeferred.cancel()
        if (vrDeferred.isActive) vrDeferred.cancel()
        winner
    }

    private suspend fun resolveAudioStreamFastViaClient(
        videoId: String,
        clientName: String,
        contextObj: JsonObject,
        userAgent: String,
        clientId: String,
        clientVersion: String,
        preferDataSaver: Boolean,
    ): StreamInfo? {
        return runCatching {
            withTimeoutOrNull(3_000L) {
                val body = buildJsonObject {
                    put("context", contextObj)
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }
                val root: JsonObject = httpClient.post(InnerTubeConfig.YOUTUBE_PLAYER_URL) {
                    contentType(ContentType.Application.Json)
                    header("User-Agent", userAgent)
                    header("X-YouTube-Client-Name", clientId)
                    header("X-YouTube-Client-Version", clientVersion)
                    setBody(body)
                }.body()

                val status = root["playabilityStatus"]?.jsonObject
                    ?.get("status")?.jsonPrimitive?.contentOrNull
                if (status != "OK") return@withTimeoutOrNull null

                val adaptiveFormats = root["streamingData"]?.jsonObject
                    ?.get("adaptiveFormats")?.jsonArray
                    ?: return@withTimeoutOrNull null

                val audioOptions = adaptiveFormats.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val rawMime = obj["mimeType"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    if (!rawMime.startsWith("audio/", ignoreCase = true)) return@mapNotNull null
                    val url = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val bitrateBps = obj["averageBitrate"]?.jsonPrimitive?.intOrNull
                        ?: obj["bitrate"]?.jsonPrimitive?.intOrNull
                        ?: 128_000
                    val mime = rawMime.substringBefore(";").trim()
                    val isWebm = mime.contains("webm", ignoreCase = true) ||
                        rawMime.contains("opus", ignoreCase = true)
                    AudioFormatOption(
                        url = url,
                        mimeType = mime,
                        codecLabel = if (isWebm) "WEBM (Opus)" else "M4A (AAC)",
                        extension = if (isWebm) "webm" else "m4a",
                        bitrateKbps = (bitrateBps / 1000).coerceAtLeast(32),
                    )
                }
                    .distinctBy { it.extension to it.bitrateKbps }
                    .sortedWith(
                        compareByDescending<AudioFormatOption> { it.bitrateKbps }
                            .thenBy { if (it.extension == "m4a") 0 else 1 },
                    )

                if (audioOptions.isEmpty()) return@withTimeoutOrNull null

                val chosen = if (preferDataSaver) {
                    audioOptions.filter { it.bitrateKbps in 32..80 }.maxByOrNull { it.bitrateKbps }
                        ?: audioOptions.minByOrNull { it.bitrateKbps }
                } else {
                    audioOptions.maxWithOrNull(
                        compareBy<AudioFormatOption> { it.extension == "webm" }
                            .thenBy { it.bitrateKbps },
                    )
                } ?: return@withTimeoutOrNull null

                val expiresAt = System.currentTimeMillis() + STREAM_CACHE_TTL_MS
                audioFormatsCache[videoId] = CachedFormats(
                    formats = audioOptions,
                    expiresAtMs = expiresAt,
                )
                SonoraLogger.log("InnerTubeFast/$clientName", "Resolved $videoId (${chosen.bitrateKbps} kbps, ${chosen.mimeType})")
                StreamInfo(
                    videoId = videoId,
                    url = chosen.url,
                    mimeType = chosen.mimeType,
                    bitrate = chosen.bitrateKbps * 1000,
                ).also { info ->
                    streamCache[videoId] = CachedStream(info = info, expiresAtMs = expiresAt)
                    streamUrlDiskCache.put(info, expiresAt)
                }
            }
        }.getOrNull()
    }

    suspend fun getAvailableAudioFormats(videoId: String): List<AudioFormatOption> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        audioFormatsCache[videoId]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it.formats }

        inFlightFormats[videoId]?.let { existing ->
            return@withContext existing.await()
        }

        coroutineScope {
            val deferred = async {
                withRetry {
                    check(newPipeInitialized)
                    val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
                    extractor.fetchPage()
                    mapAudioFormatOptions(extractor.audioStreams).also { formats ->
                        if (formats.isNotEmpty()) {
                            audioFormatsCache[videoId] = CachedFormats(
                                formats = formats,
                                expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
                            )
                        }
                    }
                }
            }
            val prior = inFlightFormats.putIfAbsent(videoId, deferred)
            if (prior != null) {
                deferred.cancel()
                return@coroutineScope prior.await()
            }
            try {
                deferred.await()
            } finally {
                inFlightFormats.remove(videoId, deferred)
            }
        }
    }

    private fun mapAudioFormatOptions(
        streams: List<org.schabi.newpipe.extractor.stream.AudioStream>,
    ): List<AudioFormatOption> =
        streams
            .filter { !it.content.isNullOrBlank() }
            .map { stream ->
                val mime = stream.format?.mimeType ?: "audio/mp4"
                val isWebm = mime.contains("webm", ignoreCase = true) ||
                    mime.contains("opus", ignoreCase = true)
                AudioFormatOption(
                    url = stream.content,
                    mimeType = mime,
                    codecLabel = if (isWebm) "WEBM (Opus)" else "M4A (AAC)",
                    extension = if (isWebm) "webm" else "m4a",
                    bitrateKbps = stream.averageBitrate.coerceAtLeast(32),
                )
            }
            .distinctBy { it.extension to it.bitrateKbps }
            .sortedWith(
                compareByDescending<AudioFormatOption> { it.bitrateKbps }
                    .thenBy { if (it.extension == "m4a") 0 else 1 },
            )

    suspend fun resolveVideoStreamUrl(videoId: String): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        videoUrlCache[videoId]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it.url }

        resolveVideoStreamFastViaPlayer(videoId)?.let { fastUrl ->
            return@withContext fastUrl
        }

        withRetry {
            check(newPipeInitialized)
            val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
            extractor.fetchPage()
            val candidates = (extractor.videoOnlyStreams + extractor.videoStreams)
                .filter { !it.content.isNullOrBlank() }
            val picked = candidates.minWithOrNull(
                compareBy<org.schabi.newpipe.extractor.stream.VideoStream> {
                    if (it.format?.mimeType?.contains("mp4", ignoreCase = true) == true) 0 else 1
                }.thenBy {
                    val h = it.resolution?.removeSuffix("p")?.toIntOrNull() ?: 480
                    kotlin.math.abs(h - 480)
                },
            ) ?: error("Tidak ada stream video untuk videoId=$videoId")

            val url = picked.content
            videoUrlCache[videoId] = CachedVideoUrl(
                url = url,
                expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
            )
            url
        }
    }

    private suspend fun resolveVideoStreamFastViaPlayer(videoId: String): String? {
        return runCatching {
            withTimeoutOrNull(4_000L) {
                val body = buildJsonObject {
                    put("context", InnerTubeConfig.androidVrContext())
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }
                val root: JsonObject = httpClient.post(InnerTubeConfig.YOUTUBE_PLAYER_URL) {
                    contentType(ContentType.Application.Json)
                    header("User-Agent", InnerTubeConfig.ANDROID_VR_USER_AGENT)
                    header("X-YouTube-Client-Name", InnerTubeConfig.ANDROID_VR_CLIENT_ID)
                    header("X-YouTube-Client-Version", InnerTubeConfig.ANDROID_VR_CLIENT_VERSION)
                    setBody(body)
                }.body()

                val status = root["playabilityStatus"]?.jsonObject
                    ?.get("status")?.jsonPrimitive?.contentOrNull
                if (status != "OK") return@withTimeoutOrNull null

                val adaptiveFormats = root["streamingData"]?.jsonObject
                    ?.get("adaptiveFormats")?.jsonArray
                    ?: return@withTimeoutOrNull null

                val bestVideoUrl = adaptiveFormats.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val rawMime = obj["mimeType"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    if (!rawMime.startsWith("video/", ignoreCase = true)) return@mapNotNull null
                    val url = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val height = obj["height"]?.jsonPrimitive?.intOrNull ?: 480
                    val isMp4 = rawMime.contains("mp4", ignoreCase = true)
                    Triple(url, isMp4, height)
                }.minWithOrNull(
                    compareBy<Triple<String, Boolean, Int>> { if (it.second) 0 else 1 }
                        .thenBy { kotlin.math.abs(it.third - 480) },
                )?.first ?: return@withTimeoutOrNull null

                videoUrlCache[videoId] = CachedVideoUrl(
                    url = bestVideoUrl,
                    expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
                )
                bestVideoUrl
            }
        }.getOrNull()
    }

    suspend fun resolveMusicVideoStreamUrl(videoId: String, title: String, artist: String): String? {
        val cacheKey = "mv_$videoId"
        val now = System.currentTimeMillis()
        videoUrlCache[cacheKey]?.takeIf { it.expiresAtMs > now }?.let { cached ->
            return cached.url.ifEmpty { null }
        }

        val cleanTitle = title.replace(Regex("\\(.*?\\)|\\[.*?]"), "").trim().ifBlank { title }
        val searchOutcome = runCatching {
            val query = "$cleanTitle $artist official music video"
            val results = search(query, YTM_VIDEOS_FILTER_PARAMS)
            MusicVideoMatcher.pickBestMusicVideo(
                results = results,
                title = title,
                artist = artist,
            )?.song?.videoId
        }
        val mvVideoId = searchOutcome.getOrNull()

        if (mvVideoId == null) {
            if (searchOutcome.isSuccess) {
                videoUrlCache[cacheKey] = CachedVideoUrl(
                    url = "",
                    expiresAtMs = System.currentTimeMillis() + 2L * 60L * 1000L,
                )
            }
            return null
        }

        val url = resolveVideoStreamUrl(mvVideoId)
        videoUrlCache[cacheKey] = CachedVideoUrl(
            url = url,
            expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
        )
        return url
    }

    private suspend fun postWebRemix(endpoint: String, body: JsonObject): JsonObject {
        return httpClient.post("${InnerTubeConfig.BASE_URL}/$endpoint") {
            contentType(ContentType.Application.Json)
            header("User-Agent", InnerTubeConfig.WEB_USER_AGENT)
            header("Origin", "https://music.youtube.com")
            header("Referer", "https://music.youtube.com/")
            header("X-YouTube-Client-Name", InnerTubeConfig.WEB_REMIX_CLIENT_ID)
            header("X-YouTube-Client-Version", InnerTubeConfig.WEB_REMIX_CLIENT_VERSION)
            attachAuthHeadersIfLoggedIn()
            setBody(body)
        }.body()
    }

    private fun HttpRequestBuilder.attachAuthHeadersIfLoggedIn() {
        val cookie = sessionStore.getGoogleCookie() ?: return
        header("Cookie", cookie)
        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: return
        val timestamp = System.currentTimeMillis() / 1000L
        val hash = sha1Hex("$timestamp $sapisid https://music.youtube.com")
        header("Authorization", "SAPISIDHASH ${timestamp}_$hash")
    }

    private fun extractCookieValue(cookieHeader: String, name: String): String? {
        return cookieHeader.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$name=") }
            ?.substringAfter("=")
            ?.takeIf { it.isNotBlank() }
    }

    private fun sha1Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private suspend fun <T> withRetry(
        maxAttempts: Int = 2,
        initialDelayMs: Long = 300L,
        block: suspend () -> T,
    ): T = withTimeout(20_000L) {
        var currentDelay = initialDelayMs
        repeat(maxAttempts - 1) { attempt ->
            try {
                return@withTimeout block()
            } catch (e: IOException) {
                delay(currentDelay * (attempt + 1))
                currentDelay *= 2
            }
        }
        block()
    }
}
