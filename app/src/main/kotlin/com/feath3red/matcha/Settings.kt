package com.feath3red.matcha

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONObject

/** One stored setting. [parse] returns null for anything that isn't a valid value. */
sealed class Key<T : Any>(val id: String, val default: T) {
    abstract fun parse(raw: Any?): T?
}

class Flag(id: String, default: Boolean = false) : Key<Boolean>(id, default) {
    override fun parse(raw: Any?) = raw as? Boolean
}

class Num(id: String, default: Int, val range: IntRange) : Key<Int>(id, default) {
    override fun parse(raw: Any?) = (raw as? Number)?.toInt()?.takeIf { it in range }
}

class Choice(id: String, val options: List<String>, default: String = options.first()) : Key<String>(id, default) {
    override fun parse(raw: Any?) = (raw as? String)?.takeIf { it in options }
}

class Words(id: String, default: String = "") : Key<String>(id, default) {
    override fun parse(raw: Any?) = (raw as? String)?.take(4000)
}

class Hex(id: String, default: String) : Key<String>(id, default) {
    override fun parse(raw: Any?) = (raw as? String)?.uppercase()?.takeIf { PATTERN.matches(it) }

    private companion object { val PATTERN = Regex("#[0-9A-F]{6}") }
}

object Keys {
    val all = mutableListOf<Key<*>>()
    private fun <K : Key<*>> K.add(): K = also { all += it }

    val language = Choice("language", listOf("system", "en", "ru")).add()

    // Feed
    val hideAds = Flag("hide_ads", true).add()
    val hideLive = Flag("hide_live").add()
    val hidePhotos = Flag("hide_photos").add()
    val hideStories = Flag("hide_stories").add()
    val minLikes = Num("min_likes", 0, 0..100_000_000).add()
    val minViews = Num("min_views", 0, 0..1_000_000_000).add()
    val minSeconds = Num("min_seconds", 0, 0..3600).add()
    val maxSeconds = Num("max_seconds", 0, 0..3600).add()
    val stopWords = Words("stop_words").add()
    val skipSponsors = Flag("skip_sponsors").add()
    val sponsorWords = Words(
        "sponsor_words",
        "промокод, переходи по ссылке, спонсор, розыгрыш, ставки, казино, promo code, sponsored by, link in bio",
    ).add()

    // Appearance
    val theme = Choice("theme", listOf("system", "light", "dark")).add()
    val dynamicColor = Flag("dynamic_color").add()
    val accent = Hex("accent", "#88B06A").add()
    val likeColor = Hex("like_color", "#A3C985").add()
    val materialTikTok = Flag("material_tiktok", true).add()
    val fluentTikTokBar = Flag("fluent_tiktok_bar", true).add()
    val avatarShape = Choice(
        "avatar_shape", listOf("circle", "squircle", "flower", "hexagon", "heart", "star", "diamond"),
    ).add()
    val avatarSpin = Flag("avatar_spin").add()
    val avatarRpm = Num("avatar_rpm", 6, 1..30).add()
    val hideShop = Flag("hide_shop").add()
    val hideFriends = Flag("hide_friends").add()
    val hidePromos = Flag("hide_promos").add()

    // Player
    val wavyBar = Flag("wavy_bar", true).add()
    val waveHeight = Num("wave_height", 4, 1..10).add()
    val waveLength = Num("wave_length", 32, 16..64).add()
    val waveSpeed = Num("wave_speed", 4, 0..10).add()
    val waveThickness = Num("wave_thickness", 4, 2..10).add()
    val autoScroll = Flag("auto_scroll").add()
    val holdSpeed = Choice("hold_speed", listOf("1.5", "2.0", "2.5", "3.0"), default = "2.0").add()
    val breakMinutes = Num("break_minutes", 0, 0..120).add()

    // Ghost mode
    val hideOnline = Flag("hide_online").add()
    val hideRead = Flag("hide_read").add()
    val hideStoryViews = Flag("hide_story_views").add()
    val hideProfileViews = Flag("hide_profile_views").add()
    val hideTyping = Flag("hide_typing").add()
    val ghost = listOf(hideOnline, hideRead, hideStoryViews, hideProfileViews, hideTyping)

    // Streak reminder
    val streakReminder = Flag("streak_reminder").add()
    val streakMinute = Num("streak_minute", 21 * 60, 0..1439).add()
}

/** Settings saved on the device. Compose screens redraw when a value changes. */
class Settings(private val prefs: SharedPreferences) {
    private val values = mutableStateMapOf<String, Any>()

    init {
        val saved = prefs.all
        Keys.all.forEach { key -> key.parse(saved[key.id])?.let { values[key.id] = it } }
    }

    operator fun <T : Any> get(key: Key<T>): T = key.parse(values[key.id]) ?: key.default

    operator fun <T : Any> set(key: Key<T>, value: T) {
        put(key, requireNotNull(key.parse(value)) { "Invalid value for ${key.id}" })
    }

    private fun put(key: Key<*>, value: Any) {
        values[key.id] = value
        prefs.edit().apply {
            when (value) {
                is Boolean -> putBoolean(key.id, value)
                is Int -> putInt(key.id, value)
                else -> putString(key.id, value.toString())
            }
        }.apply()
    }

    fun export(): String {
        val body = JSONObject()
        Keys.all.forEach { body.put(it.id, get(it)) }
        return JSONObject().put("app", "matcha").put("format", 1).put("settings", body).toString(2)
    }

    /** Returns how many settings were loaded. Throws if the text isn't a MaTcha settings file. */
    fun import(text: String): Int {
        val root = JSONObject(text)
        require(root.optString("app") == "matcha") { "Not a MaTcha settings file" }
        val body = root.getJSONObject("settings")
        return Keys.all.count { key -> key.parse(body.opt(key.id))?.let { put(key, it) } != null }
    }

    companion object {
        fun open(context: Context) = Settings(context.getSharedPreferences("matcha", Context.MODE_PRIVATE))
    }
}
