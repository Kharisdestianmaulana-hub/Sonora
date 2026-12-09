package com.sonora.music.data.remote.innertube

import com.sonora.music.domain.model.ArtistDetail
import com.sonora.music.domain.model.ArtistRef
import com.sonora.music.domain.model.BrowseDetail
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.model.StreamInfo
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Pure parser for YouTube Music InnerTube JSON responses.
 * Isolated from UI and player layers so protocol changes only affect `data`.
 */
object InnerTubeParser {

    fun parseHomeSections(root: JsonObject): List<HomeSection> {
        val sections = mutableListOf<HomeSection>()
        val sectionList = root
            .obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return emptyList()

        for (element in sectionList) {
            val carousel = element.jsonObject.obj("musicCarouselShelfRenderer") ?: continue
            val title = carousel
                .obj("header")
                ?.obj("musicCarouselShelfBasicHeaderRenderer")
                ?.obj("title")
                ?.extractRunsText()
                ?: continue

            if (title.contains("shows", ignoreCase = true) ||
                title.contains("podcast", ignoreCase = true) ||
                title.contains("acara", ignoreCase = true)
            ) {
                continue
            }

            val items = carousel.arr("contents")?.mapNotNull { content ->
                val obj = content.jsonObject
                obj.obj("musicResponsiveListItemRenderer")?.let(::parseResponsiveItem)
                    ?: obj.obj("musicTwoRowItemRenderer")?.let(::parseTwoRowItem)
            }?.filterNot { item ->
                (item is SearchItem.AlbumItem && item.browseId.startsWith("MPSP")) ||
                    (item is SearchItem.PlaylistItem && item.browseId.startsWith("MPSP"))
            }.orEmpty()

            if (items.isNotEmpty()) {
                sections += HomeSection(title = title, items = items)
            }
        }
        return sections
    }

    fun parseSearchResults(root: JsonObject): List<SearchItem> {
        val results = mutableListOf<SearchItem>()
        val sections = root
            .obj("contents")
            ?.obj("tabbedSearchResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return emptyList()

        for (section in sections) {
            val secObj = section.jsonObject
            secObj.obj("musicShelfRenderer")?.arr("contents")?.forEach { entry ->
                entry.jsonObject.obj("musicResponsiveListItemRenderer")
                    ?.let(::parseResponsiveItem)
                    ?.let(results::add)
            }
            secObj.obj("itemSectionRenderer")?.arr("contents")?.forEach { entry ->
                val entryObj = entry.jsonObject
                entryObj.obj("musicResponsiveListItemRenderer")
                    ?.let(::parseResponsiveItem)
                    ?.let(results::add)
                entryObj.obj("musicShelfRenderer")?.arr("contents")?.forEach { inner ->
                    inner.jsonObject.obj("musicResponsiveListItemRenderer")
                        ?.let(::parseResponsiveItem)
                        ?.let(results::add)
                }
            }
            secObj.obj("musicCardShelfRenderer")?.let { cardShelf ->
                parseCardShelfTopResult(cardShelf)?.let(results::add)
                cardShelf.arr("contents")?.forEach { entry ->
                    entry.jsonObject.obj("musicResponsiveListItemRenderer")
                        ?.let(::parseResponsiveItem)
                        ?.let(results::add)
                }
            }
        }
        return results
    }

    fun parseBrowseDetail(browseId: String, root: JsonObject): BrowseDetail {
        val twoCol = root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
        val singleCol = root.obj("contents")?.obj("singleColumnBrowseResultsRenderer")

        val rawHeader = twoCol
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?.firstOrNull()?.jsonObject
            ?: root.obj("header")

        val headerObj = rawHeader?.let {
            val editable = it.obj("musicEditablePlaylistDetailHeaderRenderer")?.obj("header")
            val target = editable ?: it
            target.obj("musicResponsiveHeaderRenderer") ?: target.obj("musicDetailHeaderRenderer")
        }

        val title = headerObj?.obj("title")?.extractRunsText() ?: "Playlist"
        val subtitle = headerObj?.obj("subtitle")?.extractRunsText().orEmpty()
        val thumbnailUrl = headerObj
            ?.obj("thumbnail")
            ?.let { it.obj("musicThumbnailRenderer") ?: it.obj("croppedSquareThumbnailRenderer") }
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.extractBestThumbnail()

        val secondaryContents = twoCol
            ?.obj("secondaryContents")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: singleCol
                ?.arr("tabs")
                ?.firstOrNull()?.jsonObject
                ?.obj("tabRenderer")
                ?.obj("content")
                ?.obj("sectionListRenderer")
                ?.arr("contents")
            ?: emptyList<JsonElement>()

        val songs = mutableListOf<Song>()
        var continuationToken: String? = null

        for (sec in secondaryContents) {
            val secObj = sec.jsonObject
            val shelfObj = secObj.obj("musicPlaylistShelfRenderer")
                ?: secObj.obj("musicShelfRenderer")
                ?: continue

            if (continuationToken == null) {
                continuationToken = shelfObj.extractLegacyContinuation()
            }

            val items = shelfObj.arr("contents") ?: continue
            for (entry in items) {
                val entryObj = entry.jsonObject
                val renderer = entryObj.obj("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    val parsed = parseResponsiveItem(renderer)
                    if (parsed is SearchItem.SongItem) {
                        songs += parsed.song
                    }
                } else if (continuationToken == null) {
                    continuationToken = entryObj.extractContinuationItemToken()
                }
            }
        }

        return BrowseDetail(
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumbnailUrl,
            songs = songs,
            continuationToken = continuationToken,
        )
    }

    fun parseBrowseContinuation(root: JsonObject): Pair<List<Song>, String?> {
        val songs = mutableListOf<Song>()
        var nextToken: String? = null

        val contContents = root.obj("continuationContents")
        val shelfCont = contContents?.obj("musicPlaylistShelfContinuation")
            ?: contContents?.obj("musicShelfContinuation")

        if (shelfCont != null) {
            nextToken = shelfCont.extractLegacyContinuation()
            shelfCont.arr("contents")?.forEach { entry ->
                val entryObj = entry.jsonObject
                val renderer = entryObj.obj("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    val parsed = parseResponsiveItem(renderer)
                    if (parsed is SearchItem.SongItem) songs += parsed.song
                } else if (nextToken == null) {
                    nextToken = entryObj.extractContinuationItemToken()
                }
            }
        }

        root.arr("onResponseReceivedActions")?.forEach { action ->
            val items = action.jsonObject
                .obj("appendContinuationItemsAction")
                ?.arr("continuationItems")
                ?: return@forEach
            for (entry in items) {
                val entryObj = entry.jsonObject
                val renderer = entryObj.obj("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    val parsed = parseResponsiveItem(renderer)
                    if (parsed is SearchItem.SongItem) songs += parsed.song
                } else if (nextToken == null) {
                    nextToken = entryObj.extractContinuationItemToken()
                }
            }
        }

        return songs to nextToken
    }

    private fun JsonObject.extractLegacyContinuation(): String? {
        return arr("continuations")
            ?.firstOrNull()?.jsonObject
            ?.obj("nextContinuationData")
            ?.str("continuation")
    }

    private fun JsonObject.extractContinuationItemToken(): String? {
        return obj("continuationItemRenderer")
            ?.obj("continuationEndpoint")
            ?.obj("continuationCommand")
            ?.str("token")
    }

    fun parseLibraryGrid(root: JsonObject): List<SearchItem.PlaylistItem> {
        val sections = root
            .obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return emptyList()

        val items = mutableListOf<SearchItem.PlaylistItem>()
        for (sec in sections) {
            val gridItems = sec.jsonObject.obj("gridRenderer")?.arr("items") ?: continue
            for (entry in gridItems) {
                val twoRow = entry.jsonObject.obj("musicTwoRowItemRenderer") ?: continue
                val parsed = parseTwoRowItem(twoRow)
                if (parsed is SearchItem.PlaylistItem) {
                    items += parsed
                }
            }
        }
        return items
    }

    fun parseAccountName(root: JsonObject): String? {
        val actions = root.arr("actions") ?: return null
        for (action in actions) {
            val header = action.jsonObject
                .obj("openPopupAction")
                ?.obj("popup")
                ?.obj("multiPageMenuRenderer")
                ?.obj("header")
                ?.obj("activeAccountHeaderRenderer")
            val name = header?.obj("accountName")?.extractRunsText()
            if (!name.isNullOrBlank()) return name
        }
        return null
    }

    fun parseArtistDetail(browseId: String, root: JsonObject): ArtistDetail {
        val headerRoot = root.obj("header")
        val headerObj = headerRoot?.obj("musicImmersiveHeaderRenderer")
            ?: headerRoot?.obj("musicVisualHeaderRenderer")
            ?: headerRoot?.obj("musicDetailHeaderRenderer")

        val name = headerObj?.obj("title")?.extractRunsText() ?: "Artist"
        val subtitle = headerObj
            ?.obj("subscriptionButton")
            ?.obj("subscribeButtonRenderer")
            ?.obj("subscriberCountText")
            ?.extractRunsText()
            ?: headerObj?.obj("description")?.extractRunsText()
            ?: ""

        val thumbnailUrl = headerObj
            ?.obj("thumbnail")
            ?.let { it.obj("musicThumbnailRenderer") ?: it.obj("croppedSquareThumbnailRenderer") }
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.extractBestThumbnail()

        val sections = root
            .obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: emptyList<JsonElement>()

        val topSongs = mutableListOf<Song>()
        val albums = mutableListOf<SearchItem.AlbumItem>()
        var songsBrowseId: String? = null

        for (sec in sections) {
            val secObj = sec.jsonObject
            secObj.obj("musicShelfRenderer")?.let { shelf ->
                var hasSongInShelf = false
                shelf.arr("contents")?.forEach { entry ->
                    val renderer = entry.jsonObject.obj("musicResponsiveListItemRenderer") ?: return@forEach
                    val parsed = parseResponsiveItem(renderer)
                    if (parsed is SearchItem.SongItem) {
                        topSongs += parsed.song
                        hasSongInShelf = true
                    }
                }
                if (hasSongInShelf && songsBrowseId == null) {
                    songsBrowseId = shelf.obj("bottomEndpoint")
                        ?.obj("browseEndpoint")
                        ?.str("browseId")
                        ?.takeIf { it.isNotBlank() }
                        ?: shelf.obj("title")
                            ?.arr("runs")
                            ?.firstOrNull()?.jsonObject
                            ?.obj("navigationEndpoint")
                            ?.obj("browseEndpoint")
                            ?.str("browseId")
                            ?.takeIf { it.isNotBlank() }
                }
            }
            secObj.obj("musicCarouselShelfRenderer")?.arr("contents")?.forEach { entry ->
                val twoRow = entry.jsonObject.obj("musicTwoRowItemRenderer") ?: return@forEach
                val parsed = parseTwoRowItem(twoRow)
                if (parsed is SearchItem.AlbumItem) {
                    albums += parsed
                }
            }
        }

        return ArtistDetail(
            browseId = browseId,
            name = name,
            subtitle = subtitle,
            thumbnailUrl = thumbnailUrl,
            topSongs = topSongs,
            albums = albums,
            songsBrowseId = songsBrowseId,
        )
    }

    private fun parseCardShelfTopResult(cardShelf: JsonObject): SearchItem? {
        val title = cardShelf.obj("title")?.extractRunsText() ?: return null
        val subtitle = cardShelf.obj("subtitle")?.extractRunsText().orEmpty()
        val thumbnailUrl = cardShelf
            .obj("thumbnail")
            ?.obj("musicThumbnailRenderer")
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.extractBestThumbnail()

        val onTap = cardShelf.obj("onTap")
        val videoId = onTap?.obj("watchEndpoint")?.str("videoId")
        if (!videoId.isNullOrBlank()) {
            val parts = subtitle.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
            val artist = parts.firstOrNull { !isTypePrefix(it) && parseDurationMs(it) == 0L } ?: subtitle
            return SearchItem.SongItem(
                Song(
                    videoId = videoId,
                    title = title,
                    artist = artist.ifBlank { "Unknown Artist" },
                    thumbnailUrl = thumbnailUrl,
                ),
            )
        }
        val browseId = onTap?.obj("browseEndpoint")?.str("browseId") ?: return null
        return when {
            browseId.startsWith("MPRE") -> SearchItem.AlbumItem(
                browseId = browseId,
                title = title,
                artist = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
            browseId.startsWith("UC") -> SearchItem.ArtistItem(
                browseId = browseId,
                name = title,
                subtitle = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
            else -> SearchItem.PlaylistItem(
                browseId = browseId,
                title = title,
                author = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
        }
    }

    fun parseSearchSuggestions(root: JsonObject): List<String> {
        val suggestions = mutableListOf<String>()
        val contents = root.arr("contents") ?: return emptyList()
        for (section in contents) {
            val renderer = section.jsonObject.obj("searchSuggestionsSectionRenderer") ?: continue
            val items = renderer.arr("contents") ?: continue
            for (item in items) {
                val text = item.jsonObject
                    .obj("searchSuggestionRenderer")
                    ?.obj("suggestion")
                    ?.extractRunsText()
                if (!text.isNullOrBlank()) {
                    suggestions += text
                }
            }
        }
        return suggestions
    }

    fun parseAudioStream(videoId: String, root: JsonObject): StreamInfo? {
        val streamingData = root.obj("streamingData") ?: return null
        val adaptiveFormats = streamingData.arr("adaptiveFormats") ?: return null

        val audioFormats = adaptiveFormats.mapNotNull { element ->
            val obj = element.jsonObject
            val mimeType = obj.str("mimeType") ?: return@mapNotNull null
            if (!mimeType.startsWith("audio/")) return@mapNotNull null
            val url = obj.str("url") ?: return@mapNotNull null
            val bitrate = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            val contentLength = obj.str("contentLength")?.toLongOrNull()
            StreamInfo(
                videoId = videoId,
                url = url,
                mimeType = mimeType,
                bitrate = bitrate,
                contentLength = contentLength,
            )
        }

        // Prefer Opus/WebM or AAC/MP4 with highest bitrate
        return audioFormats.maxWithOrNull(
            compareBy<StreamInfo> { it.mimeType.contains("opus", ignoreCase = true) }
                .thenBy { it.bitrate },
        )
    }

    private fun parseResponsiveItem(renderer: JsonObject): SearchItem? {
        val flexColumns = renderer.arr("flexColumns") ?: return null
        val title = flexColumns.getOrNull(0)
            ?.jsonObject
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
            ?.extractRunsText()
            ?: return null

        val subtitle = flexColumns.getOrNull(1)
            ?.jsonObject
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
            ?.extractRunsText()
            .orEmpty()

        val thumbnailUrl = renderer
            .obj("thumbnail")
            ?.obj("musicThumbnailRenderer")
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.extractBestThumbnail()

        val videoId = renderer
            .obj("playlistItemData")
            ?.str("videoId")
            ?: renderer.obj("overlay")
                ?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")
                ?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")
                ?.obj("watchEndpoint")
                ?.str("videoId")

        if (!videoId.isNullOrBlank()) {
            val parts = subtitle.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
            val durationMs = parts.lastOrNull()?.let(::parseDurationMs) ?: 0L
            val metadataParts = parts.filter { !isTypePrefix(it) && parseDurationMs(it) == 0L }
            val artist = metadataParts.firstOrNull() ?: subtitle
            val album = metadataParts.getOrNull(1)

            return SearchItem.SongItem(
                Song(
                    videoId = videoId,
                    title = title,
                    artist = artist.ifBlank { "Unknown Artist" },
                    album = album,
                    durationMs = durationMs,
                    thumbnailUrl = thumbnailUrl,
                ),
            )
        }

        val browseEndpoint = renderer.obj("navigationEndpoint")?.obj("browseEndpoint")
        val browseId = browseEndpoint?.str("browseId") ?: return null
        val pageType = browseEndpoint
            .obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")
            ?.str("pageType")

        return when {
            pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPRE") -> SearchItem.AlbumItem(
                browseId = browseId,
                title = title,
                artist = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
            pageType == "MUSIC_PAGE_TYPE_ARTIST" || browseId.startsWith("UC") -> SearchItem.ArtistItem(
                browseId = browseId,
                name = title,
                subtitle = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
            else -> SearchItem.PlaylistItem(
                browseId = browseId,
                title = title,
                author = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
        }
    }

    private fun parseTwoRowItem(renderer: JsonObject): SearchItem? {
        val title = renderer.obj("title")?.extractRunsText() ?: return null
        val subtitle = renderer.obj("subtitle")?.extractRunsText().orEmpty()
        val thumbnailUrl = renderer
            .obj("thumbnailRenderer")
            ?.obj("musicThumbnailRenderer")
            ?.obj("thumbnail")
            ?.arr("thumbnails")
            ?.extractBestThumbnail()

        val nav = renderer.obj("navigationEndpoint")
        val watchVideoId = nav?.obj("watchEndpoint")?.str("videoId")
        if (!watchVideoId.isNullOrBlank()) {
            return SearchItem.SongItem(
                Song(
                    videoId = watchVideoId,
                    title = title,
                    artist = subtitle.ifBlank { "Unknown Artist" },
                    thumbnailUrl = thumbnailUrl,
                ),
            )
        }

        val browseId = nav?.obj("browseEndpoint")?.str("browseId") ?: return null
        return if (browseId.startsWith("MPRE")) {
            SearchItem.AlbumItem(
                browseId = browseId,
                title = title,
                artist = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
        } else {
            SearchItem.PlaylistItem(
                browseId = browseId,
                title = title,
                author = subtitle,
                thumbnailUrl = thumbnailUrl,
            )
        }
    }

    internal fun parseDurationMs(text: String): Long {
        val parts = text.trim().split(":")
        if (parts.size !in 2..3) return 0L
        val nums = parts.map { it.toLongOrNull() ?: return 0L }
        val seconds = when (nums.size) {
            2 -> nums[0] * 60 + nums[1]
            3 -> nums[0] * 3600 + nums[1] * 60 + nums[2]
            else -> 0L
        }
        return seconds * 1000L
    }

    private fun isTypePrefix(part: String): Boolean {
        return part.equals("Song", ignoreCase = true) ||
            part.equals("Video", ignoreCase = true) ||
            part.equals("Album", ignoreCase = true) ||
            part.equals("Single", ignoreCase = true) ||
            part.equals("EP", ignoreCase = true)
    }

    fun parseSongArtists(response: JsonObject, targetVideoId: String): List<ArtistRef> {
        val contents = response
            .obj("contents")
            ?.obj("singleColumnMusicWatchNextRenderer")
            ?.obj("tabbedRenderer")
            ?.obj("watchNextTabbedResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()
            ?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("musicQueueRenderer")
            ?.obj("content")
            ?.obj("playlistPanelRenderer")
            ?.arr("contents")
            ?: return emptyList()

        val panelRenderer = contents
            .mapNotNull { it.jsonObject.obj("playlistPanelVideoRenderer") }
            .firstOrNull { it.str("videoId") == targetVideoId }
            ?: contents.firstOrNull()?.jsonObject?.obj("playlistPanelVideoRenderer")
            ?: return emptyList()

        val runs = panelRenderer.obj("longBylineText")?.arr("runs")
            ?: panelRenderer.obj("shortBylineText")?.arr("runs")
            ?: return emptyList()

        return runs.mapNotNull { element ->
            val runObj = element.jsonObject
            val text = runObj.str("text")?.trim().orEmpty()
            if (text.isBlank()) return@mapNotNull null
            val browseEndpoint = runObj.obj("navigationEndpoint")?.obj("browseEndpoint") ?: return@mapNotNull null
            val browseId = browseEndpoint.str("browseId") ?: return@mapNotNull null
            val pageType = browseEndpoint
                .obj("browseEndpointContextSupportedConfigs")
                ?.obj("browseEndpointContextMusicConfig")
                ?.str("pageType")
            val isArtist = pageType == "MUSIC_PAGE_TYPE_ARTIST" ||
                (pageType == null && browseId.startsWith("UC"))
            if (!isArtist) return@mapNotNull null
            ArtistRef(name = text, browseId = browseId)
        }.distinctBy { it.browseId ?: it.name }
    }

    private fun JsonObject.obj(key: String): JsonObject? =
        (this[key] as? JsonObject)

    private fun JsonObject.arr(key: String): JsonArray? =
        (this[key] as? JsonArray)

    private fun JsonObject.str(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.extractRunsText(): String? {
        val runs = arr("runs") ?: return str("simpleText")
        return runs.mapNotNull { it.jsonObject.str("text") }.joinToString("")
    }

    private fun JsonArray.extractBestThumbnail(): String? {
        val raw = maxByOrNull { element ->
            element.jsonObject["width"]?.jsonPrimitive?.intOrNull ?: 0
        }?.jsonObject?.str("url")
        return upgradeThumbnailUrl(raw)
    }

    fun parseChartSongs(root: JsonObject): List<Song> {
        val sectionList = root
            .obj("contents")
            ?.obj("singleColumnBrowseResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.jsonObject
            ?.obj("tabRenderer")
            ?.obj("content")
            ?.obj("sectionListRenderer")
            ?.arr("contents")
            ?: return emptyList()

        val prioritizedSongs = mutableListOf<Song>()
        val fallbackSongs = mutableListOf<Song>()

        for (element in sectionList) {
            val secObj = element.jsonObject
            val carousel = secObj.obj("musicCarouselShelfRenderer")
            val shelf = secObj.obj("musicShelfRenderer")

            val title = carousel
                ?.obj("header")
                ?.obj("musicCarouselShelfBasicHeaderRenderer")
                ?.obj("title")
                ?.extractRunsText()
                ?: shelf
                    ?.obj("title")
                    ?.extractRunsText()
                ?: ""

            val isExcluded = title.contains("video", ignoreCase = true) ||
                title.contains("podcast", ignoreCase = true) ||
                title.contains("artist", ignoreCase = true) ||
                title.contains("artis", ignoreCase = true)
            if (isExcluded) continue

            val isPrioritized = title.contains("song", ignoreCase = true) ||
                title.contains("lagu", ignoreCase = true) ||
                title.contains("trending", ignoreCase = true) ||
                title.contains("top", ignoreCase = true)

            val entries = carousel?.arr("contents") ?: shelf?.arr("contents") ?: continue
            for (entry in entries) {
                val obj = entry.jsonObject
                val parsed = obj.obj("musicResponsiveListItemRenderer")?.let(::parseResponsiveItem)
                    ?: obj.obj("musicTwoRowItemRenderer")?.let(::parseTwoRowItem)
                if (parsed is SearchItem.SongItem) {
                    if (isPrioritized) {
                        prioritizedSongs += parsed.song
                    } else {
                        fallbackSongs += parsed.song
                    }
                }
            }
        }

        val combined = if (prioritizedSongs.isNotEmpty()) prioritizedSongs else fallbackSongs
        return combined.distinctBy { it.videoId }.take(20)
    }

    internal fun upgradeThumbnailUrl(url: String?, size: Int = 544): String? {
        if (url.isNullOrBlank()) return null
        return when {
            url.contains("googleusercontent.com") || url.contains("ggpht.com") -> {
                url.replace(Regex("""=w\d+-h\d+"""), "=w$size-h$size")
                    .replace(Regex("""=s\d+"""), "=s$size")
            }
            else -> url
        }
    }
}
