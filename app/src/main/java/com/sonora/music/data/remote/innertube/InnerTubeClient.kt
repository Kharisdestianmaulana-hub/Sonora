package com.sonora.music.data.remote.innertube

import com.sonora.music.data.local.SecureSessionStore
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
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

    companion object {
        private const val STREAM_CACHE_TTL_MS = 2L * 60L * 60L * 1000L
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

    suspend fun resolveAudioStream(videoId: String): StreamInfo = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        streamCache[videoId]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it.info }

        inFlightStreams[videoId]?.let { existing ->
            return@withContext existing.await()
        }

        coroutineScope {
            val deferred = async {
                withRetry {
                    check(newPipeInitialized)
                    val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
                    extractor.fetchPage()
                    val bestAudio = extractor.audioStreams
                        .filter { !it.content.isNullOrBlank() }
                        .maxWithOrNull(
                            compareBy<org.schabi.newpipe.extractor.stream.AudioStream> {
                                it.format?.mimeType?.contains("opus", ignoreCase = true) == true
                            }.thenBy { it.averageBitrate },
                        ) ?: error("Tidak ada stream audio untuk videoId=$videoId")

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
                    StreamInfo(
                        videoId = videoId,
                        url = resolvedUrl,
                        mimeType = mime,
                        bitrate = bestAudio.averageBitrate * 1000,
                    ).also { info ->
                        streamCache[videoId] = CachedStream(
                            info = info,
                            expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
                        )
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

    suspend fun resolveMusicVideoStreamUrl(videoId: String, title: String, artist: String): String? {
        val cacheKey = "mv_$videoId"
        val now = System.currentTimeMillis()
        videoUrlCache[cacheKey]?.takeIf { it.expiresAtMs > now }?.let { cached ->
            return cached.url.ifEmpty { null }
        }

        val cleanTitle = title.replace(Regex("\\(.*?\\)|\\[.*?]"), "").trim().ifBlank { title }
        val normalizedTarget = cleanTitle.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").trim()
        val targetWords = normalizedTarget.split(Regex("\\s+")).filter { it.length >= 2 }
        val primaryArtist = ArtistNameSplitter.primaryArtist(artist).lowercase()
        val artistHints = buildList {
            if (primaryArtist.length >= 2) add(primaryArtist)
            Regex("\\(([^)]+)\\)|\\[([^]]+)]").findAll(title).forEach { match ->
                val inside = (match.groupValues[1].ifBlank { match.groupValues[2] })
                    .lowercase()
                    .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                inside.split(Regex("\\s+"))
                    .filter { it.length >= 3 && it !in setOf("solo", "ver", "version", "remix", "live", "feat", "audio", "inst", "instrumental") }
                    .forEach { add(it) }
            }
        }.distinct()

        val blacklistedKeywords = listOf(
            "color coded", "lyric", "lyrics", "han/rom", "rom/han", "eng/rom", "romanized",
            "karaoke", "instrumental", "cover", "fancam", "reaction", "teaser",
            "dance practice", "choreography", "nightcore", "slowed", "sped up", "1 hour",
            "amv", "gacha", "eng sub", "indo sub", "sub indo", "parody",
        )
        val officialLabels = listOf(
            "vevo", "1thek", "smtown", "hybe", "jyp", "yg", "stone music",
            "genie", "warner", "sony", "universal", "starship", "cube", "rbw",
        )

        val mvVideoId = runCatching {
            val query = "$cleanTitle $artist official music video"
            val results = search(query, YTM_VIDEOS_FILTER_PARAMS)
            results.filterIsInstance<SearchItem.SongItem>()
                .filter { item ->
                    if (item.song.videoId.isBlank()) return@filter false
                    val rawLower = item.song.title.lowercase()
                    if (blacklistedKeywords.any { rawLower.contains(it) }) return@filter false

                    val candTitle = rawLower.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    val candArtist = item.song.artist.lowercase()
                    val titleMatch = if (normalizedTarget.isNotBlank() && candTitle.contains(normalizedTarget)) {
                        true
                    } else if (targetWords.isNotEmpty()) {
                        targetWords.count { candTitle.contains(it) } * 2 >= targetWords.size
                    } else {
                        false
                    }
                    if (!titleMatch) return@filter false

                    val artistMatch = artistHints.any { hint ->
                        candArtist.contains(hint) || candTitle.contains(hint)
                    } || officialLabels.any { candArtist.contains(it) }
                    artistMatch
                }
                .maxByOrNull { item ->
                    val rawLower = item.song.title.lowercase()
                    val candTitle = rawLower.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    val candArtist = item.song.artist.lowercase()
                    var score = 0
                    if (rawLower.contains("official music video") ||
                        rawLower.contains("official mv") ||
                        rawLower.contains("official m/v") ||
                        rawLower.contains("official video")
                    ) {
                        score += 60
                    } else if (rawLower.contains("m/v") ||
                        Regex("\\bmv\\b").containsMatchIn(candTitle) ||
                        rawLower.contains("music video")
                    ) {
                        score += 40
                    }
                    if ((primaryArtist.isNotBlank() && candArtist.contains(primaryArtist)) ||
                        officialLabels.any { candArtist.contains(it) }
                    ) {
                        score += 30
                    }
                    if (normalizedTarget.isNotBlank() && candTitle.contains(normalizedTarget)) {
                        score += 20
                    }
                    if (rawLower.contains("live") ||
                        rawLower.contains("stage") ||
                        rawLower.contains("performance") ||
                        rawLower.contains("audio")
                    ) {
                        score -= 35
                    }
                    score
                }
                ?.song
                ?.videoId
        }.getOrNull()

        if (mvVideoId == null) {
            videoUrlCache[cacheKey] = CachedVideoUrl(
                url = "",
                expiresAtMs = System.currentTimeMillis() + STREAM_CACHE_TTL_MS,
            )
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
