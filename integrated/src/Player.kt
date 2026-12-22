package com.feath3red.matcha.hooks

import android.animation.ValueAnimator
import android.graphics.*
import android.graphics.drawable.Drawable
import android.widget.SeekBar
import android.widget.ProgressBar
import com.feath3red.matcha.Keys
import java.util.WeakHashMap
import kotlin.math.*

object Player {
    private val candidates = WeakHashMap<SeekBar, Boolean>()

    @JvmStatic fun progress(bar: SeekBar, value: Int) {
        bar.progress = value
        if (!android.os.Looper.getMainLooper().isCurrentThread) return
        if (!candidates.getOrPut(bar) {
            val id = try { bar.resources.getResourceEntryName(bar.id) }
                catch (_: android.content.res.Resources.NotFoundException) { "" }
            val name = (id + "_" + bar.javaClass.simpleName).lowercase()
            listOf("video", "player", "playback", "feed", "aweme").any { it in name }
        }) return
        observe(bar)
    }
    fun observe(bar: ProgressBar) {
        if (bar.isIndeterminate) return
        try { Playback.tick(bar) } catch (_: Exception) {}
        if(Film.attached || bar.id==0x7f0a9c7b)return
        val cfg = Matcha.config
        if (bar.progressDrawable is Wave) {
            if (!cfg[Keys.materialTikTok] || !cfg[Keys.wavyBar]) {
                bar.progressDrawable = (bar.progressDrawable as Wave).original
            }
            return
        }
        if (!cfg[Keys.materialTikTok] || !cfg[Keys.wavyBar]) return
        val original = bar.progressDrawable ?: return
        bar.progressDrawable = Wave(original, bar.resources.displayMetrics.density)
    }
}

private class Wave(val original: Drawable, private val dp: Float) : Drawable() {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val curve = Path()
    private var opacity = 255
    override fun setAlpha(alpha: Int) { opacity = alpha; invalidateSelf() }
    override fun setColorFilter(filter: ColorFilter?) { stroke.colorFilter = filter; invalidateSelf() }
    @Deprecated("Android drawable contract")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun getIntrinsicHeight() = max(original.intrinsicHeight, (24*dp).toInt())
    override fun onLevelChange(level: Int): Boolean { invalidateSelf(); return true }

    override fun draw(canvas: Canvas) {
        val cfg = Matcha.config
        val mid = bounds.exactCenterY()
        val start = bounds.left.toFloat()
        val end = start + bounds.width() * level / 10000f
        val speed = if (ValueAnimator.areAnimatorsEnabled()) cfg[Keys.waveSpeed] else 0
        val phase = (android.os.SystemClock.uptimeMillis() % 8000L) * speed * 2 * PI / 8000
        val amp = min(dp * cfg[Keys.waveHeight], bounds.height() / 2f)
        val length = dp * cfg[Keys.waveLength]
        stroke.color = Color.parseColor(cfg[Keys.accent])
        stroke.strokeWidth = dp * cfg[Keys.waveThickness]
        stroke.alpha = opacity / 3
        if (end < bounds.right) canvas.drawLine(end, mid, bounds.right.toFloat(), mid, stroke)
        stroke.alpha = opacity
        curve.reset()
        curve.moveTo(start, mid)
        var x = start
        while (x < end) {
            x = min(x + dp * 1.5f, end)
            val taper = min(1f, min(end-x, x-start) / (dp*8))
            curve.lineTo(x, mid + amp*taper*sin((x-start)*2*PI/length - phase).toFloat())
        }
        canvas.drawPath(curve, stroke)
        if (speed != 0 && level in 1..9999 && isVisible)
            scheduleSelf(redraw, android.os.SystemClock.uptimeMillis()+33)
    }
    private val redraw = Runnable { invalidateSelf() }
}
