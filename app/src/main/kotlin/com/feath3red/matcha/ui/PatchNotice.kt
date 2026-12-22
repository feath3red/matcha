package com.feath3red.matcha.ui

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.feath3red.matcha.*
import com.feath3red.matcha.R

@Composable
internal fun patchInfo(context: Context): Pair<String, Set<String>>? {
    val prefs = remember(context) { context.getSharedPreferences("patch_state", Context.MODE_PRIVATE) }
    var seen by remember { mutableLongStateOf(prefs.getLong("seen", 0)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            seen = prefs.getLong("seen", 0)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return remember(seen) {
        try {
            val pkg = prefs.getString("package", null) ?: return@remember null
            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageInfo(pkg, 0)
            if (info.lastUpdateTime != prefs.getLong("installed", -1)) null
            else (info.versionName ?: pkg) to prefs.getStringSet("matched", emptySet()).orEmpty()
        } catch (_: Exception) { null }
    }
}

@Composable
internal fun PatchNotice() {
    val status = patchInfo(LocalContext.current)
    if (status == null) Notice(stringResource(R.string.preview_title), stringResource(R.string.preview_text))
    else Notice(stringResource(R.string.linked_title, status.first),
        stringResource(if ("feed" in status.second) R.string.feed_found else R.string.feed_missing))
}

@Composable
internal fun PrivacyRow(settings: Settings, key: Flag, label: Int, matched: Set<String>) {
    val found = key.id in matched
    SwitchRow(stringResource(label), found && settings[key],
        if (found) null else stringResource(R.string.guard_missing), enabled = found) { settings[key] = it }
}
