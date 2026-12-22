package com.feath3red.matcha.hooks

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.animation.LinearInterpolator
import android.widget.*
import com.feath3red.matcha.*
import java.util.WeakHashMap
import kotlin.math.*

internal fun View.matchaName(): String {
    val resource = if (id == View.NO_ID) "" else try { resources.getResourceEntryName(id) }
        catch (_: android.content.res.Resources.NotFoundException) { "" }
    return (resource + "_" + javaClass.simpleName).lowercase()
}

internal fun avatarPath(shape: String, w: Int, h: Int): Path {
    val cx = w / 2f
    val cy = h / 2f
    val r = min(cx, cy)
    val path = Path()
    if (shape == "heart") {
        path.moveTo(50f, 96f)
        path.cubicTo(-34f, 36f, 11f, -16f, 50f, 19f)
        path.cubicTo(89f, -16f, 134f, 36f, 50f, 96f)
        path.transform(Matrix().apply { setScale(r/50, r/50); postTranslate(cx-r, cy-r) })
    } else {
        val count = when (shape) { "star" -> 10; "hexagon" -> 6; "diamond" -> 4; else -> 120 }
        for (i in 0 until count) {
            val a = 2 * PI * i / count
            val radius = when (shape) {
                "star" -> if (i % 2 == 0) 1.0 else .60
                "flower" -> .91 + .09 * cos(8*a)
                "squircle" -> (sin(a).pow(4) + cos(a).pow(4)).pow(-.25)
                else -> 1.0
            }
            val x = cx + (r * radius * sin(a)).toFloat()
            val y = cy - (r * radius * cos(a)).toFloat()
            if (i == 0) path.moveTo(x,y) else path.lineTo(x,y)
        }
    }
    path.close()
    return path
}

private class AvatarOutline(val shape: String) : ViewOutlineProvider() {
    override fun getOutline(view: View, out: Outline) {
        if (view.width == 0 || view.height == 0) return
        if (Build.VERSION.SDK_INT >= 33) out.setPath(avatarPath(shape,view.width,view.height))
        else if (shape == "circle") out.setOval(0,0,view.width,view.height)
        else out.setRoundRect(0,0,view.width,view.height,view.width*.26f)
    }
}

private class Spin(private val rpm: Int) : View.OnAttachStateChangeListener {
    private var animation: ObjectAnimator? = null
    override fun onViewAttachedToWindow(v: View) {
        if (!ValueAnimator.areAnimatorsEnabled() || animation != null) return
        animation = ObjectAnimator.ofFloat(v, View.ROTATION, 0f, 360f).apply {
            duration = 60000L / rpm
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }
    }
    override fun onViewDetachedFromWindow(v: View) {
        animation?.cancel()
        animation = null
        v.rotation = 0f
    }
}

/** Inspect each attached widget once. Do not infer roles from user-generated text. */
internal class Appearance(private val activity: Activity) : ViewTreeObserver.OnGlobalLayoutListener {
    private val root = activity.window.decorView
    private val skin=HostSkin(activity)
    private val seen = WeakHashMap<View, Boolean>()
    private var scheduled = false
    private val bars = WeakHashMap<ProgressBar, Boolean>()
    private val tick = object : Runnable {
        override fun run() {
            if (!root.isAttachedToWindow) return
            for (bar in bars.keys.toList()) {
                if (bar.isShown && bar.hasWindowFocus()) {
                    try { Player.observe(bar) } catch (_: Exception) {}
                }
            }
            if (bars.isNotEmpty()) root.postDelayed(this, 180)
        }
    }
    private val scan = Runnable {
        scheduled = false
        if (!root.isAttachedToWindow) return@Runnable
        val queue = java.util.ArrayDeque<View>()
        queue.add(root)
        runCatching{skin.begin()}
        var budget = 1800
        while (queue.isNotEmpty() && budget-- > 0) {
            val view = queue.removeFirst()
            if(view.tag==Host.DOCK||view.tag==Host.INTRO)continue
            runCatching{skin.inspect(view)}
            if (seen.put(view, true) == null) {
                try { style(view, view.matchaName(), Matcha.config) } catch (_: Exception) {}
            }
            if (view is ViewGroup && view.visibility == View.VISIBLE) {
                for (i in 0 until min(view.childCount, budget)) view.getChildAt(i)?.let { queue.add(it) }
            }
        }
        runCatching{skin.finish()}
    }
    override fun onGlobalLayout() {
        if (!scheduled) scheduled = root.postDelayed(scan, 100)
    }
    fun start() {
        root.viewTreeObserver.addOnGlobalLayoutListener(this)
        onGlobalLayout()
    }
    fun stop() {
        if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(this)
        root.removeCallbacks(scan)
        root.removeCallbacks(tick)
        scheduled = false
    }

    internal fun style(view: View, name: String, cfg: Config) {
        val id = name.substringBeforeLast('_')
        if (view is ProgressBar && (view.id==0x7f0a9c7b || id in setOf("video_seek_bar","video_progress_bar","video_player_progress","video_anim_seek_bar") ||
            (view is SeekBar && generateSequence(view.parent) { it.parent }.filterIsInstance<View>().any {
                it.javaClass.simpleName == "VerticalViewPager" }))) {
            if (bars.isEmpty()) root.postDelayed(tick, 200)
            bars[view] = true
        }
        when {
            cfg[Keys.hideShop] && id in setOf("shop_tab","tab_shop","mall_tab","bottom_tab_shop") ||
            cfg[Keys.hideFriends] && id in setOf("friends_tab","tab_friends","bottom_tab_friends") ||
            cfg[Keys.hidePromos] && id in setOf("floating_promo","promo_banner","promotion_banner","floating_ad") ->
                view.visibility = View.GONE
            view is ImageView && ("avatar" in name || id == "user_head") -> {
                if (view.outlineProvider !is AvatarOutline) {
                    view.outlineProvider = AvatarOutline(cfg[Keys.avatarShape])
                    view.clipToOutline = true
                    if (cfg[Keys.avatarSpin]) {
                        val spin = Spin(cfg[Keys.avatarRpm])
                        view.addOnAttachStateChangeListener(spin)
                        if (view.isAttachedToWindow) spin.onViewAttachedToWindow(view)
                    }
                }
            }
            view is ImageView && id in setOf("like_icon","digg_icon","like_button","iv_digg") -> {
                val enabled = Color.parseColor(cfg[Keys.likeColor])
                val states = arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf(android.R.attr.state_activated), intArrayOf())
                view.imageTintList = ColorStateList(states, intArrayOf(enabled,enabled,Color.WHITE))
            }
            cfg[Keys.materialTikTok] && cfg[Keys.fluentTikTokBar] && view is ViewGroup &&
                id in setOf("bottom_navigation","bottom_tab_bar","main_tab_bar","bottom_nav") -> {
                val dp = view.resources.displayMetrics.density
                val tint = Color.parseColor(cfg[Keys.accent])
                val dark = cfg[Keys.theme] != "light"
                view.background = GradientDrawable().apply {
                    setColor(if (dark) Color.argb(235,21,30,24) else Color.argb(245,243,248,240))
                    cornerRadius = 28*dp
                    setStroke(max(1,dp.toInt()), (tint and 0xffffff) or 0x66000000)
                }
                view.elevation = 8*dp
            }
        }
    }
}
