package com.sonora.music.util

/**
 * Classifies tracks into broad listening genres using cached iTunes metadata
 * with deterministic script and artist/keyword heuristics for offline/legacy history.
 */
object GenreClassifier {

    private val KPOP_ARTISTS = setOf(
        "bts", "blackpink", "rose", "rosé", "ateez", "aespa", "newjeans", "ive", "twice",
        "seventeen", "stray kids", "exo", "iu", "bibi", "yena", "taeyeon", "jungkook",
        "jimin", "lisa", "jennie", "jisoo", "nct", "enhypen", "txt", "itzy", "le sserafim",
        "illit", "babymonster", "kiss of life", "day6", "dept", "bigbang", "2ne1",
        "girls generation", "red velvet", "mamamoo", "gidle", "nmixx", "riize", "boynextdoor",
    )

    private val JPOP_ARTISTS = setOf(
        "yoasobi", "ado", "kenshi yonezu", "ai otsuka", "moona hoshinova", "hololive",
        "fujii kaze", "vaundy", "official hige dandism", "king gnu", "aimyon", "radwimps",
        "eve", "mrs. green apple", "babymetal", "one ok rock", "kobo kanaeru", "suisei",
        "hoshimachi suisei", "mori calliope", "reona", "aimer", "sawano", "yuki", "creepy nuts",
    )

    private val HIPHOP_RNB_ARTISTS = setOf(
        "big sean", "money man", "drake", "kendrick lamar", "travis scott", "kanye west",
        "future", "playboi carti", "metro boomin", "sza", "frank ocean", "the weeknd",
        "21 savage", "post malone", "nicki minaj", "cardi b", "eminem", "j. cole",
        "tyler, the creator", "daniel caesar", "keshi", "chris brown", "usher", "lil baby",
        "gunna", "don toliver", "doja cat", "megan thee stallion", "rich brian", "niki",
    )

    private val INDO_ARTISTS = setOf(
        "doel sumbang", "tulus", "mahalini", "tiara andini", "lyodra", "hindia", "feast",
        "pamungkas", "nadin amizah", "raisa", "isyana sarasvati", "judika", "noah",
        "sheila on 7", "dewa 19", "rossa", "afgan", "rizky febian", "bernadya",
        "sal priadi", "for revenge", "last child", "juicy luicy", "maliq & d'essentials",
        "happy asmara", "denny caknan", "vierratale", "peterpan", "ari lasso", "rossa",
    )

    private val ROCK_ALT_ARTISTS = setOf(
        "coldplay", "oasis", "radiohead", "arctic monkeys", "linkin park", "green day",
        "paramore", "muse", "queen", "nirvana", "the 1975", "bring me the horizon",
        "foo fighters", "red hot chili peppers", "the strokes", "imagine dragons",
        "twenty one pilots", "fall out boy", "my chemical romance",
    )

    private val ELECTRONIC_ARTISTS = setOf(
        "alan walker", "marshmello", "calvin harris", "martin garrix", "zedd",
        "illenium", "david guetta", "the chainsmokers", "porter robinson", "madeon",
        "kygo", "avicii", "tiesto", "tiësto", "skrillex", "fred again", "disclosure",
    )

    fun normalizeRemoteGenre(rawGenre: String): String {
        val g = rawGenre.trim().lowercase()
        return when {
            g.contains("k-pop") || g.contains("kpop") || g.contains("korean") -> "K-Pop"
            g.contains("j-pop") || g.contains("jpop") || g.contains("anime") || g.contains("japanese") -> "J-Pop"
            g.contains("mandopop") || g.contains("cantopop") || g.contains("chinese") -> "Mandopop"
            g.contains("hip-hop") || g.contains("hip hop") || g.contains("rap") -> "Hip-Hop / R&B"
            g.contains("r&b") || g.contains("soul") -> "Hip-Hop / R&B"
            g.contains("rock") || g.contains("metal") || g.contains("punk") || g.contains("alternative") || g.contains("indie") -> "Rock / Alt"
            g.contains("electronic") || g.contains("dance") || g.contains("edm") || g.contains("house") -> "Electronic"
            g.contains("indo") || g.contains("dangdut") -> "Indo Pop"
            g.contains("jazz") || g.contains("blues") -> "Jazz & Soul"
            g.contains("classical") || g.contains("soundtrack") -> "Soundtrack"
            else -> "Pop"
        }
    }

    fun classify(title: String, artist: String, cachedRemoteGenre: String? = null): String {
        if (!cachedRemoteGenre.isNullOrBlank()) {
            return normalizeRemoteGenre(cachedRemoteGenre)
        }

        val combined = "$title $artist"
        val lowerArtist = artist.lowercase()
        val lowerTitle = title.lowercase()

        // 1. Script detection (Hangul, Kana/Kanji, Hanzi)
        if (combined.any { it in '\uAC00'..'\uD7AF' || it in '\u1100'..'\u11FF' || it in '\u3130'..'\u318F' }) {
            return "K-Pop"
        }
        if (combined.any { it in '\u3040'..'\u30FF' }) {
            return "J-Pop"
        }

        // 2. Curated artist matching
        if (KPOP_ARTISTS.any { lowerArtist.contains(it) }) return "K-Pop"
        if (JPOP_ARTISTS.any { lowerArtist.contains(it) }) return "J-Pop"
        if (INDO_ARTISTS.any { lowerArtist.contains(it) }) return "Indo Pop"
        if (HIPHOP_RNB_ARTISTS.any { lowerArtist.contains(it) }) return "Hip-Hop / R&B"
        if (ROCK_ALT_ARTISTS.any { lowerArtist.contains(it) }) return "Rock / Alt"
        if (ELECTRONIC_ARTISTS.any { lowerArtist.contains(it) }) return "Electronic"

        // 3. Hanzi without Hangul/Kana -> Mandopop
        if (combined.any { it in '\u4E00'..'\u9FFF' }) {
            return "Mandopop"
        }

        // 4. Title/keyword hints
        if (lowerTitle.contains("remix") || lowerTitle.contains("nightcore") || lowerTitle.contains("edm")) {
            return "Electronic"
        }
        if (lowerTitle.contains("ost") || lowerTitle.contains("soundtrack")) {
            return "Soundtrack"
        }

        return "Pop"
    }
}
