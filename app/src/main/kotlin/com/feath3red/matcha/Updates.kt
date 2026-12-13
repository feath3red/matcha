package com.feath3red.matcha

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

const val REPO_URL = "https://github.com/feath3red/matcha"
private const val RELEASES_API = "https://api.github.com/repos/feath3red/matcha/releases?per_page=1"

data class Release(val version: String, val notes: String, val url: String)

/** Compares versions such as 0.2.0 and 0.10.0 number by number. */
fun isNewer(candidate: String, current: String): Boolean {
    fun parts(version: String) =
        version.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val a = parts(candidate)
    val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

fun parseRelease(json: String): Release? {
    val release = JSONArray(json).optJSONObject(0) ?: return null
    val url = release.getString("html_url")
    require(url.startsWith("$REPO_URL/")) { "Unexpected release address" }
    return Release(release.getString("tag_name").removePrefix("v"), release.optString("body"), url)
}

/** Asks GitHub for the newest release, previews included. Call it off the main thread. */
fun fetchLatestRelease(): Release? {
    val connection = URL(RELEASES_API).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "MaTcha")
        return parseRelease(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}
