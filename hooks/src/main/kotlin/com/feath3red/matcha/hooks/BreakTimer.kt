package com.feath3red.matcha.hooks

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import com.feath3red.matcha.Keys
import java.util.Locale

internal class BreakTimer {
    private val handler = Handler(Looper.getMainLooper())
    private var elapsed = 0L
    private var start = 0L
    private var paused: Long? = null
    private var foreground: Activity? = null
    private val timer = object : Runnable {
        override fun run() {
            val activity = foreground ?: return
            val minutes = Matcha.config[Keys.breakMinutes]
            val now = SystemClock.elapsedRealtime()
            if (minutes == 0) {
                elapsed = 0L
                start = now
            } else if (elapsed + now - start >= minutes * 60000L) {
                val ru = when (Matcha.config[Keys.language]) {
                    "ru" -> true
                    "en" -> false
                    else -> Locale.getDefault().language == "ru"
                }
                val message = if (ru) "MaTcha · Прошло $minutes мин. Пора передохнуть" else "MaTcha · $minutes min. Take a break"
                Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
                elapsed = 0L
                start = now
            }
            handler.postDelayed(this, 5000)
        }
    }
    fun resume(activity: Activity) {
        handler.removeCallbacks(timer)
        start = SystemClock.elapsedRealtime()
        if (paused?.let { start - it > 30000 } == true) elapsed = 0
        foreground = activity
        timer.run()
    }
    fun pause(activity: Activity) {
        if (foreground !== activity) return
        handler.removeCallbacks(timer)
        val now = SystemClock.elapsedRealtime()
        elapsed += now - start
        paused = now
        foreground = null
    }
}
