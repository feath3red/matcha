package com.feath3red.matcha.hooks

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ReplacementSpan
import android.widget.EditText
import android.widget.TextView
import com.feath3red.matcha.Keys
import com.feath3red.matcha.badgeOrigin
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.*

private data class Badge(val label: String, val color: Int, val icon: String)

object Badges {
    @Volatile private var directory = emptyMap<String, Badge>()
    private val handle = Regex("@[A-Za-z0-9_.]{2,24}")

    private fun parse(raw: String): Map<String, Badge> {
        val json = JSONObject(raw)
        return json.keys().asSequence().take(1000).associateWith { name ->
            val entry = json.getJSONObject(name)
            Badge(entry.getString("label").take(24), Color.parseColor(entry.getString("color")), entry.optString("icon","leaf"))
        }
    }

    fun refresh(context: Context) {
        val origin = badgeOrigin(Matcha.config[Keys.badgeServer]) ?: return
        thread(name = "MaTcha badges") {
            try {
                val prefs = context.getSharedPreferences("matcha_directory", Context.MODE_PRIVATE)
                val age = System.currentTimeMillis() - prefs.getLong("time", 0)
                if (prefs.getString("origin", "") == origin && age in 0L..86400000L) {
                    directory = parse(prefs.getString("json","{}") ?: "{}")
                    if (age < 300000) return@thread
                }
                val connection = URL("$origin/v1/directory").openConnection() as HttpURLConnection
                try {
                    connection.instanceFollowRedirects = false
                    connection.connectTimeout = 4000
                    connection.readTimeout = 5000
                    if (connection.responseCode != 200) return@thread
                    val raw = connection.inputStream.bufferedReader().use { reader ->
                        val buffer = CharArray(4096)
                        buildString {
                            while (true) {
                                val count = reader.read(buffer)
                                if (count < 0) break
                                require(length + count <= 256000)
                                append(String(buffer, 0, count))
                            }
                        }
                    }
                    directory = parse(raw)
                    prefs.edit().putString("origin", origin).putString("json", raw)
                        .putLong("time", System.currentTimeMillis()).apply()
                } finally { connection.disconnect() }
            } catch (_: Exception) { /* Offline: retain the last valid directory for this launch. */ }
        }
    }

    @JvmStatic fun bind(view: TextView, text: CharSequence?) {
        if (android.os.Looper.getMainLooper().isCurrentThread) {
            try { Playback.caption(view, text) } catch (_: Exception) {}
        }
        val badge = if (directory.isNotEmpty() && view !is EditText && text != null &&
            text.length in 3..25 && handle.matches(text)) directory[text.substring(1).lowercase()] else null
        if (badge == null || text == null) {
            view.text = text
            return
        }
        view.text = SpannableStringBuilder(text).apply {
            append("  ")
            append(badge.label, Pill(view, badge), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}

private class Pill(view: TextView, private val badge: Badge) : ReplacementSpan() {
    private val owner = WeakReference(view)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyph = Path().apply {
        when (badge.icon) {
            "gem" -> { moveTo(0f,4f); lineTo(2f,1f); lineTo(8f,1f); lineTo(10f,4f); lineTo(5f,10f) }
            "star" -> {
                moveTo(5f,0f)
                for (i in 1..7) {
                    val angle = i * PI / 4
                    val r = if (i % 2 == 0) 5f else 2f
                    lineTo(5f + sin(angle).toFloat()*r,5f - cos(angle).toFloat()*r)
                }
            }
            else -> { moveTo(1f,9f); quadTo(-1f,2f,9f,0f); quadTo(10f,9f,3f,9f); lineTo(7f,3f) }
        }
        close()
    }
    private fun width(paint: Paint): Float {
        ink.set(paint)
        ink.shader = null
        ink.textSize = paint.textSize * .72f
        ink.isFakeBoldText = true
        return paint.textSize * 1.8f + ink.measureText(badge.label)
    }
    override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?) =
        ceil(width(paint)).toInt()

    override fun draw(canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
                      top: Int, y: Int, bottom: Int, paint: Paint) {
        val w = width(paint)
        val h = paint.textSize
        val cy = y - h * .34f
        ink.color = badge.color
        canvas.drawRoundRect(x,cy-h*.55f,x+w,cy+h*.55f,h,h,ink)
        ink.color = if (Color.luminance(badge.color) > .179f) Color.BLACK else Color.WHITE
        canvas.drawText(badge.label,x+h*1.25f,cy-(ink.ascent()+ink.descent())/2,ink)
        canvas.save()
        canvas.translate(x+h*.29f,cy-h*.37f)
        canvas.scale(h*.074f,h*.074f)
        canvas.drawPath(glyph,ink)
        canvas.restore()
        val view = owner.get() ?: return
        if (Matcha.config[Keys.particles] && view.isShown && ValueAnimator.areAnimatorsEnabled()) {
            val phase = android.os.SystemClock.uptimeMillis() % 2400 / 2400f
            repeat(6) {
                val t = (phase + it / 6f) % 1f
                ink.alpha = (220 * sin(PI * t)).toInt()
                canvas.drawCircle(x+w*(.12f+.76f*((it*5)%6)/5),cy+h*(if (it%2==0) -.42f else .42f),h*.065f,ink)
            }
            view.postInvalidateDelayed(50)
        }
    }
}
