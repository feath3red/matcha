package com.feath3red.matcha.hooks

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.feath3red.matcha.CONFIG_AUTHORITY
import com.feath3red.matcha.CONFIG_METHOD
import com.feath3red.matcha.Config
import com.feath3red.matcha.Keys
import com.feath3red.matcha.Snapshot

/** Holds the settings inside TikTok. A problem here must never stop TikTok from starting. */
object Matcha {
    private val uri = Uri.parse("content://$CONFIG_AUTHORITY")

    @Volatile var config: Config = Snapshot()
        private set

    /** Called before TikTok's own startup code. */
    @JvmStatic
    fun start(context: Context) = safely {
        val saved = context.getSharedPreferences("matcha_hooks", Context.MODE_PRIVATE)
        val resolver = context.contentResolver
        config = Snapshot(saved.all)
        // Region is consumed during startup. Read the provider before returning to TikTok.
        refresh(resolver, saved)
        safely {
            val report = Bundle().apply {
                putStringArrayList("supported", ArrayList(Privacy.installed))
            }
            resolver.call(uri, com.feath3red.matcha.PATCH_REPORT, null, report)
        }
        safely { Badges.refresh(context) }
        safely {
            resolver.registerContentObserver(uri, true, object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) = refresh(resolver, saved)
            })
        }
    }

    /** Keeps the last known settings when MaTcha can't be reached. */
    private fun refresh(resolver: ContentResolver, saved: SharedPreferences) = safely {
        resolver.call(uri, CONFIG_METHOD, null, null)?.let { accept(it, saved) }
    }

    internal fun accept(bundle: Bundle, saved: SharedPreferences) {
        @Suppress("DEPRECATION")
        val received = Snapshot(bundle.keySet().associateWith { bundle.get(it) })
        config = received
        saved.edit().clear().apply {
            Keys.all.forEach { key ->
                when (val value = received[key]) {
                    is Boolean -> putBoolean(key.id, value)
                    is Int -> putInt(key.id, value)
                    else -> putString(key.id, value.toString())
                }
            }
        }.apply()
    }

    private inline fun safely(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w("MaTcha", "Settings are unavailable", e)
        }
    }
}
