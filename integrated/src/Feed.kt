package com.feath3red.matcha.hooks

import com.feath3red.matcha.*

/** Only for the recommendation model. Unknown fields are never interpreted as zero engagement. */
object Feed {
    val batches=java.util.concurrent.atomic.AtomicInteger()
    val removed=java.util.concurrent.atomic.AtomicInteger()
    private fun Any.read(name: String): Any? = try {
        javaClass.getMethod(name).invoke(this)
    } catch (_: Exception) { null }

    private fun Any.number(name: String) = (read(name) as? Number)?.toLong()

    internal fun hidden(post: Any, config: Config, now: Long): Boolean {
        val days = config[Keys.maxAgeDays]
        if (days > 0) {
            val stamp = post.number("getCreateTime") ?: 0
            val seconds = if (stamp > 100_000_000_000L) stamp / 1000 else stamp
            if (seconds > 0 && seconds < now - days * 86400L) return true
        }
        val stats = if (config[Keys.minLikes] > 0 || config[Keys.minViews] > 0) post.read("getStatistics") else null
        val duration = if (config[Keys.minSeconds] > 0 || config[Keys.maxSeconds] > 0)
            post.read("getVideo")?.number("getDuration") else null
        val clip = Clip(
            likes = stats?.number("getDiggCount") ?: Long.MAX_VALUE,
            views = stats?.number("getPlayCount") ?: Long.MAX_VALUE,
            seconds = duration?.let { (it / 1000).toInt() } ?: config[Keys.minSeconds],
            description = if (config[Keys.stopWords].isBlank()) "" else post.read("getDesc") as? String ?: "",
            isAd = post.read("isAd") == true,
            isLive = post.read("getRoomFeedCellStruct") != null || post.number("getAwemeType") == 101L,
            isPhoto = post.read("getPhotoModeImageInfo") != null || post.number("getAwemeType") == 150L,
            isStory = post.read("getIsTikTokStory") == true,
        )
        return config.hides(clip)
    }

    @JvmStatic fun filter(items: List<Any?>?): List<Any?>? {
        if (items.isNullOrEmpty()) return items
        val config = Matcha.config
        val now = System.currentTimeMillis() / 1000
        return try {
            batches.incrementAndGet()
            val kept = items.filterNot { it != null && hidden(it, config, now) }
            if(kept.isNotEmpty())removed.addAndGet(items.size-kept.size)
            if (kept.isEmpty() || kept.size == items.size) items else kept
        } catch (_: Exception) { items }
    }
}
