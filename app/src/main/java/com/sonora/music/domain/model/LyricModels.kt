package com.sonora.music.domain.model

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

data class LyricsResult(
    val synced: List<LyricLine> = emptyList(),
    val plain: String? = null,
) {
    val hasSynced: Boolean get() = synced.isNotEmpty()
    val isEmpty: Boolean get() = synced.isEmpty() && plain.isNullOrBlank()
}
