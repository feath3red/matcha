package com.feath3red.matcha.hooks

import android.media.PlaybackParams
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.os.Bundle
import android.os.SystemClock
import com.feath3red.matcha.*
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/** Observe standard video controls without replacing the app's touch or seek listeners. */
internal object Playback {
    private class State(var last: Float, var advanced: Boolean = false, var lastSkip: Long = -10000L)
    private val progress = WeakHashMap<ProgressBar,State>()
    private var active = WeakReference<ProgressBar>(null)

    internal fun completed(previous: Float, current: Float): Boolean =
        (previous in 0.80f..0.99999f && current >= .99999f) || (previous >= .95f && current < .05f)

    fun tick(bar: ProgressBar) {
        if (!bar.isShown || !bar.hasWindowFocus() || bar.max <= 0 || bar.isPressed) return
        active = WeakReference(bar)
        val ratio = bar.progress.toFloat() / bar.max
        val state = progress.getOrPut(bar) { State(ratio) }
        if (ratio in 0.1f..0.75f) state.advanced = false
        val advance = !state.advanced && completed(state.last, ratio)
        state.last = ratio
        if (Film.attached || !advance || !Matcha.config[Keys.autoScroll]) return
        var parent = bar.parent as? View
        while (parent != null) {
            val pager = parent
            val name = pager.matchaName()
            if ("verticalviewpager" in name || "feed_pager" in name || "feedviewpager" in name ||
                "vertical_view_pager" in name) {
                state.advanced = true
                pager.post {
                    if (bar.isShown && bar.hasWindowFocus() && active.get() === bar && Matcha.config[Keys.autoScroll]) {
                        try { pager.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null) }
                        catch (_: Exception) {}
                    }
                }
                return
            }
            parent = pager.parent as? View
        }
    }

    /** Visible caption fallback for video ProgressBars whose maximum is the duration in ms. */
    fun caption(view: TextView, text: CharSequence?) {
        if (!Matcha.config[Keys.skipSponsors] || text.isNullOrBlank() || !view.isShown) return
        val bar = active.get() ?: return
        if (bar.rootView !== view.rootView || !bar.isShown || bar.isPressed || !bar.hasWindowFocus()) return
        val state = progress[bar] ?: return
        val name = view.matchaName()
        if (listOf("video_subtitle", "closed_caption", "video_caption").none { it in name } &&
            (view.parent as? View)?.matchaName()?.contains("video_caption_layout") != true) return
        if (bar.max !in 10001..3600000 || bar.progress + 4000 >= bar.max) return
        val now = SystemClock.elapsedRealtime()
        if (now - state.lastSkip < 4500L) return
        val words = text.toString().lowercase()
        if (splitWords(Matcha.config[Keys.sponsorWords]).none { it in words }) return
        state.lastSkip = now
        val target = bar.progress + 4000
        bar.post {
            if (!bar.isShown || bar.isPressed || active.get() !== bar || !Matcha.config[Keys.skipSponsors]) return@post
            try {
                val args = Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, target.toFloat()) }
                if (bar.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id, args))
                    Toast.makeText(bar.context, "MaTcha · +4 s", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {}
        }
    }
}

object Hold {
    @JvmStatic fun speed(params: PlaybackParams, requested: Float): PlaybackParams =
        params.setSpeed(if (requested == 2f) Matcha.config[Keys.holdSpeed].toFloat() else requested)
}
