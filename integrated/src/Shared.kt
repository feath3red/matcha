package com.feath3red.matcha

/** How MaTcha hands its settings to the patched TikTok. */
const val CONFIG_AUTHORITY = "com.feath3red.matcha.config"
const val CONFIG_METHOD = "settings"

val TIKTOK_PACKAGES = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")

/** Restrict imported settings to a Workers origin with no credentials, query or path. */
fun badgeOrigin(raw: String): String? = raw.trim().trimEnd('/').lowercase().takeIf {
    Regex("https://[a-z0-9-]{1,63}[.][a-z0-9-]{1,63}[.]workers[.]dev").matches(it)
}

const val UPDATE_METHOD = "matcha_release"
const val PATCH_REPORT = "patch_report"
