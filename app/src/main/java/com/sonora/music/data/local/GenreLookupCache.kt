package com.sonora.music.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class GenreItunesResponse(
    @SerialName("results") val results: List<GenreItunesTrack> = emptyList(),
)

@Serializable
private data class GenreItunesTrack(
    @SerialName("primaryGenreName") val primaryGenreName: String? = null,
)

/**
 * Caches resolved iTunes `primaryGenreName` per `videoId` in SharedPreferences
 * so genre analytics improve over time without blocking UI or repeating network calls.
 */
@Singleton
class GenreLookupCache @Inject constructor(
    @ApplicationContext context: Context,
    private val httpClient: HttpClient,
) {
    private val prefs = context.getSharedPreferences("sonora_genre_cache", Context.MODE_PRIVATE)
    private val memoryCache = ConcurrentHashMap<String, String>()
    private val json = Json { ignoreUnknownKeys = true }

    fun hasViewedWrappedYear(year: Int): Boolean =
        prefs.getBoolean("wrapped_viewed_$year", false)

    fun markWrappedYearViewed(year: Int) {
        prefs.edit().putBoolean("wrapped_viewed_$year", true).apply()
    }

    init {
        prefs.all.forEach { (key, value) ->
            if (value is String && value.isNotBlank()) {
                memoryCache[key] = value
            }
        }
    }

    fun getCachedGenre(videoId: String): String? = memoryCache[videoId]

    suspend fun resolveAndCacheIfMissing(videoId: String, title: String, artist: String): String? {
        memoryCache[videoId]?.let { return it }
        val term = "$title $artist".trim()
        if (term.isBlank()) return null

        val fetched = runCatching {
            val response = httpClient.get("https://itunes.apple.com/search") {
                timeout {
                    requestTimeoutMillis = 4_000L
                    socketTimeoutMillis = 4_000L
                }
                parameter("term", term)
                parameter("entity", "song")
                parameter("limit", 1)
            }
            if (!response.status.isSuccess()) return@runCatching null
            val parsed = json.decodeFromString<GenreItunesResponse>(response.bodyAsText())
            parsed.results.firstOrNull()?.primaryGenreName?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: return null

        memoryCache[videoId] = fetched
        prefs.edit().putString(videoId, fetched).apply()
        return fetched
    }
}
