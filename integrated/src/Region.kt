package com.feath3red.matcha

import java.util.Locale

/** [language] is null when MaTcha doesn't know it. [operator] is empty when there is no network to report. */
data class Region(val code: String, val language: String?, val operator: String)

/** Regions offered as buttons. Any other country code can be typed in. */
val REGIONS = listOf(
    Region("US", "en", "310260"),
    Region("GB", "en", "23410"),
    Region("DE", "de", "26201"),
    Region("JP", "ja", "44010"),
    Region("KR", "ko", "45005"),
    Region("TR", "tr", "28601"),
    Region("KZ", "kk", "40101"),
    Region("UA", "uk", "25503"),
    Region("BY", "be", "25701"),
    Region("RU", "ru", "25001"),
)

/** The region to report, or null to leave the phone's own. */
fun Config.region(): Region? {
    val code = this[Keys.regionCode].ifEmpty { return null }
    val known = REGIONS.firstOrNull { it.code == code }
    return Region(
        code,
        known?.language?.takeIf { this[Keys.regionLanguage] },
        known?.operator ?: this[Keys.regionOperator],
    )
}

/** The phone's locale moved to this region. */
fun Region.locale(phone: Locale): Locale = Locale(language ?: phone.language, code)

/** The new value of a request parameter, or null if this parameter doesn't describe the region. */
fun Region.parameter(name: String): String? = when (name.lowercase(Locale.ROOT)) {
    "carrier_region", "sys_region", "region", "sim_region", "sim_country_iso", "carrier_region_v2" -> code
    "mcc_mnc", "sim_operator" -> operator
    "app_language" -> language
    else -> null
}

private val TIKTOK_HOSTS =
    listOf("tiktok.com", "tiktokv.com", "tiktokv.us", "tiktokv.eu", "byteoversea.com", "ibytedtos.com", "musical.ly")

private fun isTikTok(url: String): Boolean {
    val authority = url.substringAfter("://", "").takeWhile { it != '/' && it != '?' && it != '#' }
    val host = authority.substringAfterLast('@').substringBefore(':').lowercase(Locale.ROOT)
    return TIKTOK_HOSTS.any { host == it || host.endsWith(".$it") }
}

/** Replaces region parameters that are already in a TikTok address. It adds none and leaves other sites alone. */
fun Region.rewrite(url: String): String {
    val start = url.indexOf('?')
    if (start < 0 || !isTikTok(url)) return url
    val end = url.indexOf('#', start).let { if (it < 0) url.length else it }
    val query = url.substring(start + 1, end).split('&').joinToString("&") { part ->
        val name = part.substringBefore('=')
        parameter(name)?.let { "$name=$it" } ?: part
    }
    return url.substring(0, start + 1) + query + url.substring(end)
}
