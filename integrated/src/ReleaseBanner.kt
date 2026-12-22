package com.feath3red.matcha.hooks

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.feath3red.matcha.CONFIG_AUTHORITY
import com.feath3red.matcha.UPDATE_METHOD
import java.lang.ref.WeakReference
import kotlin.concurrent.thread

/** One non-modal notice per process with a foreground Activity. No TikTok version checks. */
class ReleaseBanner private constructor() : Application.ActivityLifecycleCallbacks {
    companion object {
        @JvmStatic fun install(app: Application) {
            try { app.registerActivityLifecycleCallbacks(ReleaseBanner()) } catch (_: Exception) {}
        }
    }

    private var current = WeakReference<Activity>(null)
    private val breaks = BreakTimer()
    private var appearance: Appearance? = null
    private var started = false
    private var pending: Bundle? = null

    override fun onActivityResumed(activity: Activity) {
        if(activity is ModScreen)return
        current = WeakReference(activity)
        if (activity.javaClass.name=="com.ss.android.ugc.aweme.main.MainActivity") {
            activity.window.decorView.post { try { Host.splash(activity); Film.refresh(); Host.adapt(activity) } catch (_: Exception) {} }
        }
        breaks.resume(activity)
        appearance?.stop()
        appearance = Appearance(activity).also { it.start() }
        if (!started) {
            started = true
            if (Matcha.config[com.feath3red.matcha.Keys.streakReminder]) Daily.ensure(activity)

            thread(name = "MaTcha release") {
                val result = try {
                    com.feath3red.matcha.LaunchUpdates.check()?.let {
                        Bundle().apply {
                            putString("title","Доступна MaTcha " + it.version)
                            putString("url",it.url)
                            putString("link","GitHub")
                            putString("close","Закрыть")
                        }
                    }
                } catch (_: Exception) { null }
                Handler(Looper.getMainLooper()).post {
                    pending = result
                    current.get()?.let { show(it) }
                }
            }
        }
        show(activity)
    }

    private fun show(activity: Activity) {
        val data = pending ?: return
        activity.window.decorView.postDelayed({
            if (pending !== data || activity !== current.get() || activity.isFinishing || activity.isDestroyed)
                return@postDelayed
            try {
                val url = data.getString("url") ?: return@postDelayed
                if (!Regex("https://github[.]com/feath3red/matcha/releases/tag/v?[0-9]+([.][0-9]+){1,3}").matches(url))
                    return@postDelayed
                val root = activity.findViewById<FrameLayout>(android.R.id.content) ?: return@postDelayed
                fun dp(n: Int) = (n * activity.resources.displayMetrics.density).toInt()
                val card = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    elevation = dp(12).toFloat()
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(28, 39, 29))
                        cornerRadius = dp(22).toFloat()
                    }
                    setPadding(dp(16), dp(12), dp(16), dp(4))
                    isClickable = true
                }
                card.addView(TextView(activity).apply {
                    text = data.getString("title")
                    setTextColor(Color.WHITE)
                    textSize = 17f
                })
                val actions = LinearLayout(activity).apply { gravity = Gravity.END }
                fun action(key: String, click: () -> Unit) {
                    actions.addView(Button(activity, null, android.R.attr.borderlessButtonStyle).apply {
                        text = data.getString(key)
                        isAllCaps = false
                        setTextColor(Color.rgb(189, 231, 157))
                        setOnClickListener { root.removeView(card); click() }
                    })
                }
                action("close") {}
                action("link") {
                    try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    catch (_: Exception) {}
                }
                card.addView(actions)
                card.arrive()
                root.addView(card, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP,
                ).apply { setMargins(dp(14), dp(48), dp(14), 0) })
                pending = null
            } catch (_: Exception) { /* An unsupported window must not interrupt playback. */ }
        }, 850)
    }

    override fun onActivityPaused(activity: Activity) {
        breaks.pause(activity)
        if (activity === current.get()) {
            appearance?.stop()
            appearance = null
            current.clear()
        }
    }
    override fun onActivityCreated(activity: Activity, state: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
