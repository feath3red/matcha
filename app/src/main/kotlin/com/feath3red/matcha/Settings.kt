package com.feath3red.matcha

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONObject

/** Settings saved on the device. Compose screens redraw when a value changes. */
class Settings(private val prefs: SharedPreferences) : Config {
    private val values = mutableStateMapOf<String, Any>()

    init {
        val saved = prefs.all
        Keys.all.forEach { key -> key.parse(saved[key.id])?.let { values[key.id] = it } }
    }

    override operator fun <T : Any> get(key: Key<T>): T = key.parse(values[key.id]) ?: key.default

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
        return Keys.all.count { key ->
            // An imported preset must never silently opt someone into another server.
            if (key === Keys.badgeServer && body.opt(key.id) != this[Keys.badgeServer]) return@count false
            key.parse(body.opt(key.id))?.let { put(key, it) } != null
        }
    }

    companion object {
        fun open(context: Context) = Settings(context.getSharedPreferences("matcha", Context.MODE_PRIVATE))
    }
}
