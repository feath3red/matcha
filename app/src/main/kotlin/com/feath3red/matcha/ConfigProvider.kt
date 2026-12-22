package com.feath3red.matcha

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.os.Bundle

/** Lets the patched TikTok read MaTcha's settings. Nothing can be written, and other apps are refused. */
class ConfigProvider : ContentProvider() {
    // Preferences keep only a weak reference, so the listener needs a field.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        context?.contentResolver?.notifyChange(Uri.parse("content://$CONFIG_AUTHORITY"), null)
    }

    override fun onCreate(): Boolean {
        requireNotNull(context).getSharedPreferences("matcha", Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(listener)
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        // Android checks that this package really belongs to the caller.
        if (callingPackage !in TIKTOK_PACKAGES) throw SecurityException("Only TikTok can read MaTcha settings")
        if (method == PATCH_REPORT) {
            val app = requireNotNull(context)
            val packageName = callingPackage ?: return null
            @Suppress("DEPRECATION")
            val info = app.packageManager.getPackageInfo(packageName, 0)
            val allowed = Keys.ghost.map { it.id }.toSet() + "feed"
            val matched = extras?.getStringArrayList("supported").orEmpty().filter { it in allowed }.toSet()
            app.getSharedPreferences("patch_state", Context.MODE_PRIVATE).edit()
                .putString("package", packageName).putLong("installed", info.lastUpdateTime)
                .putStringSet("matched", matched).putLong("seen", System.currentTimeMillis()).apply()
            return Bundle()
        }
        if (method == UPDATE_METHOD) {
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) return null
            val release = LaunchUpdates.check() ?: return null
            val app = requireNotNull(context)
            val strings = localized(app, Settings.open(app))
            return Bundle().apply {
                putString("title", strings.getString(R.string.update_found, release.version))
                putString("close", strings.getString(R.string.close))
                putString("link", strings.getString(R.string.open_release))
                putString("url", release.url)
            }
        }
        return if (method == CONFIG_METHOD) Settings.open(requireNotNull(context)).toBundle() else null
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int =
        throw UnsupportedOperationException()
}

fun Settings.toBundle() = Bundle().apply {
    Keys.all.forEach { key ->
        when (val value = this@toBundle[key]) {
            is Boolean -> putBoolean(key.id, value)
            is Int -> putInt(key.id, value)
            else -> putString(key.id, value.toString())
        }
    }
}
