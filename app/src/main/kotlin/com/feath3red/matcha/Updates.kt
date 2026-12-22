package com.feath3red.matcha

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

const val REPO_URL = "https://github.com/feath3red/matcha"
private const val RELEASES_API = "https://api.github.com/repos/feath3red/matcha/releases?per_page=100"
private val tagPattern = Regex("v?[0-9]{1,9}([.][0-9]{1,9}){1,3}")

data class Release(val version: String, val notes: String, val url: String)

fun isNewer(candidate: String, current: String): Boolean {
    val installed = current.substringBefore('-')
    if (!tagPattern.matches(candidate) || !tagPattern.matches(installed)) return false
    fun parts(version: String) = version.removePrefix("v").split('.').map { it.toInt() }
    val a = parts(candidate)
    val b = parts(installed)
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return current.endsWith("-dev")
}

/** Published numeric tags, including numeric previews used by this repository. */
fun parseRelease(json: String): Release? {
    val releases = JSONArray(json)
    var best: Release? = null
    for (i in 0 until releases.length()) {
        val row = releases.optJSONObject(i) ?: continue
        if (row.optBoolean("draft") || row.isNull("published_at") || row.optString("published_at").isBlank()) continue
        val tag = row.optString("tag_name")
        if (!tagPattern.matches(tag)) continue
        val url = "$REPO_URL/releases/tag/$tag"
        if (row.optString("html_url") != url) continue
        val previous = best
        if (previous == null || isNewer(tag, previous.version)) {
            val notes = if (row.isNull("body")) "" else row.optString("body")
            best = Release(tag.removePrefix("v"), notes.take(6000), url)
        }
    }
    return best
}

fun fetchLatestRelease(): Release? {
    val connection = URL(RELEASES_API).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 4000
        connection.readTimeout = 5000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "MaTcha")
        check(connection.responseCode == 200)
        return parseRelease(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}

/** Called on IO threads only. Both apps use the installed companion version. */
internal object LaunchUpdates {
    private var lastAttempt = -1L
    private var result: Release? = null

    @Synchronized fun check(): Release? {
        val now = android.os.SystemClock.elapsedRealtime()
        if (lastAttempt >= 0 && now - lastAttempt < 120_000) return result
        lastAttempt = now
        result = try {
            fetchLatestRelease()?.takeIf { isNewer(it.version, BuildConfig.VERSION_NAME) }
        } catch (_: Exception) { null }
        return result
    }
}
