package com.sonora.music.util

/**
 * Splits collaboration artist strings while preserving well-known band/artist names
 * that naturally contain commas or ampersands (e.g., "Earth, Wind & Fire").
 */
object ArtistNameSplitter {

    private val protectedNames = listOf(
        "Crosby, Stills, Nash & Young",
        "Crosby, Stills & Nash",
        "Earth, Wind & Fire",
        "Blood, Sweat & Tears",
        "Emerson, Lake & Palmer",
        "Tyler, The Creator",
        "Kool & The Gang",
        "Sly & The Family Stone",
        "Bob Marley & The Wailers",
        "Nick Cave & The Bad Seeds",
        "Florence & The Machine",
        "Hootie & the Blowfish",
        "Simon & Garfunkel",
        "Daryl Hall & John Oates",
        "Hall & Oates",
        "Mumford & Sons",
        "Above & Beyond",
        "Chase & Status",
        "She & Him",
        "Tegan & Sara",
        "Angus & Julia Stone",
        "Matt & Kim",
        "Ashford & Simpson",
        "Captain & Tennille",
        "Ike & Tina Turner",
        "Sonny & Cher",
        "Brooks & Dunn",
    )

    private val splitRegex = Regex(
        """\s*(?:,|&|\bfeat\.|\bft\.|\bfeaturing\b|\bwith\b|\s+x\s+|·|/)\s*""",
        RegexOption.IGNORE_CASE,
    )

    fun splitArtists(rawArtist: String): List<String> {
        var working = rawArtist.trim()
        if (working.isBlank()) return emptyList()

        val placeholders = mutableListOf<Pair<String, String>>()
        protectedNames.forEachIndexed { index, band ->
            val regex = Regex(Regex.escape(band), RegexOption.IGNORE_CASE)
            val match = regex.find(working)
            if (match != null) {
                val token = "__ARTIST_TOKEN_${index}__"
                placeholders += token to match.value
                working = working.replace(match.value, token)
            }
        }

        return working
            .split(splitRegex)
            .map { part ->
                var restored = part.trim()
                placeholders.forEach { (token, original) ->
                    restored = restored.replace(token, original)
                }
                restored
            }
            .filter { it.isNotBlank() && it != "..." }
            .distinct()
    }

    fun primaryArtist(rawArtist: String): String =
        splitArtists(rawArtist).firstOrNull() ?: rawArtist.trim()
}
