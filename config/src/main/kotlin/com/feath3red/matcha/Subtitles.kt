package com.feath3red.matcha

private val TIMES = Regex("""((?:\d+:)?\d{1,2}:\d{2}[.,]\d{3})\s*-->\s*((?:\d+:)?\d{1,2}:\d{2}[.,]\d{3})""")
private val TAG = Regex("<[^>]*>")

private fun millis(time: String): Long {
    val (clock, fraction) = time.split('.', ',')
    return clock.split(':').fold(0L) { total, part -> total * 60 + part.toLong() } * 1000 + fraction.toLong()
}

/** Reads WebVTT or SRT subtitles. Anything that isn't a cue is skipped. */
fun parseSubtitles(text: String): List<Caption> =
    text.replace("\r\n", "\n").split(Regex("\n[ \t]*\n")).mapNotNull { block ->
        val lines = block.lines()
        val at = lines.indexOfFirst { TIMES.containsMatchIn(it) }
        if (at < 0) return@mapNotNull null
        val (start, end) = TIMES.find(lines[at])!!.destructured
        val words = lines.drop(at + 1).joinToString(" ").replace(TAG, "").trim()
        Caption(millis(start), millis(end), words).takeIf { words.isNotEmpty() && it.endMs > it.startMs }
    }

/** Ad reads to skip in a video, using the words from settings. */
fun Config.adReads(subtitles: String): List<LongRange> =
    if (this[Keys.skipSponsors]) sponsorSegments(parseSubtitles(subtitles), splitWords(this[Keys.sponsorWords]))
    else emptyList()
