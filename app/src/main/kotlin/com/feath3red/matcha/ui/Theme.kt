package com.feath3red.matcha.ui

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.feath3red.matcha.Keys
import com.feath3red.matcha.Settings

val Moss = Color(0xFF121613)

fun hexColor(hex: String) = Color(android.graphics.Color.parseColor(hex))

private fun contrast(a: Color, b: Color): Float {
    val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
    return (high + 0.05f) / (low + 0.05f)
}

/** Moves [color] towards white or black until text in it is readable on [background]. */
private fun readable(color: Color, background: Color): Color {
    val target = if (background.luminance() < 0.2f) Color.White else Color.Black
    var step = 0f
    while (step < 1f) {
        val candidate = lerp(color, target, step)
        if (contrast(candidate, background) >= 4.5f) return candidate
        step += 0.05f
    }
    return target
}

private fun onColor(color: Color) =
    if (contrast(Color.White, color) >= contrast(Moss, color)) Color.White else Moss

@Composable
fun MatchaTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings[Keys.theme]) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val accent = hexColor(settings[Keys.accent])
    val scheme = when {
        settings[Keys.dynamicColor] && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        dark -> {
            val primary = readable(accent, Color(0xFF202722))
            val container = lerp(Moss, accent, 0.28f)
            darkColorScheme(
                primary = primary, onPrimary = onColor(primary),
                primaryContainer = container, onPrimaryContainer = Color(0xFFEAF3E1),
                secondaryContainer = container, onSecondaryContainer = Color(0xFFEAF3E1),
                background = Moss, onBackground = Color(0xFFE4E9E1),
                surface = Moss, onSurface = Color(0xFFE4E9E1),
                surfaceVariant = Color(0xFF2A322C), onSurfaceVariant = Color(0xFFB5BFB2),
                surfaceContainer = Color(0xFF202722), surfaceContainerHigh = Color(0xFF262E28),
                surfaceContainerHighest = Color(0xFF2E3730),
                outline = Color(0xFF7D897B), outlineVariant = Color(0xFF3A443C),
            )
        }

        else -> {
            val primary = readable(accent, Color(0xFFE6EDDF))
            val container = lerp(Color.White, accent, 0.35f)
            lightColorScheme(
                primary = primary, onPrimary = onColor(primary),
                primaryContainer = container, onPrimaryContainer = Color(0xFF17210F),
                secondaryContainer = container, onSecondaryContainer = Color(0xFF17210F),
                background = Color(0xFFF8FAF3), onBackground = Color(0xFF181D16),
                surface = Color(0xFFF8FAF3), onSurface = Color(0xFF181D16),
                surfaceVariant = Color(0xFFDDE5D6), onSurfaceVariant = Color(0xFF465042),
                surfaceContainer = Color(0xFFECF1E5), surfaceContainerHigh = Color(0xFFE6ECDF),
                surfaceContainerHighest = Color(0xFFE0E7D8),
                outline = Color(0xFF727D6E), outlineVariant = Color(0xFFC6D0BF),
            )
        }
    }
    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(dark, activity) {
        val clear = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
        activity?.enableEdgeToEdge(style, style)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
