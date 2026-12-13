package com.feath3red.matcha

/** What a feed filter needs to know about a post. */
data class Clip(
    val likes: Long = 0,
    val views: Long = 0,
    val seconds: Int = 0,
    val description: String = "",
    val isAd: Boolean = false,
    val isLive: Boolean = false,
    val isPhoto: Boolean = false,
    val isStory: Boolean = false,
)

data class Caption(val startMs: Long, val endMs: Long, val text: String)

fun splitWords(text: String): List<String> =
    text.split(',', '\n').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()

/** Decides which posts the feed hides. It has no TikTok code in it, so it can be tested alone. */
fun Settings.hides(clip: Clip): Boolean {
    if (clip.isAd) return this[Keys.hideAds]
    if (clip.isLive) return this[Keys.hideLive]
    if (clip.isStory) return this[Keys.hideStories]
    if (clip.isPhoto && this[Keys.hidePhotos]) return true
    if (clip.likes < this[Keys.minLikes] || clip.views < this[Keys.minViews]) return true
    if (!clip.isPhoto) {
        if (clip.seconds < this[Keys.minSeconds]) return true
        val max = this[Keys.maxSeconds]
        if (max > 0 && clip.seconds > max) return true
    }
    val description = clip.description.lowercase()
    return splitWords(this[Keys.stopWords]).any { it in description }
}

/** Finds ad reads in captions. Matches at most [gapMs] apart count as one segment. */
fun sponsorSegments(captions: List<Caption>, keywords: List<String>, gapMs: Long = 4000): List<LongRange> {
    val merged = mutableListOf<LongRange>()
    captions.sortedBy { it.startMs }
        .filter { caption -> caption.text.lowercase().let { text -> keywords.any { it in text } } }
        .forEach { caption ->
            val last = merged.lastOrNull()
            if (last != null && caption.startMs - last.last <= gapMs) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, caption.endMs)
            } else {
                merged += caption.startMs..caption.endMs
            }
        }
    return merged
}

/** Where to jump to from [positionMs], or null when no ad read is playing. */
fun skipTarget(segments: List<LongRange>, positionMs: Long): Long? =
    segments.firstOrNull { positionMs >= it.first && positionMs < it.last }?.last
