package com.feath3red.matcha.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.Keys
import com.feath3red.matcha.R
import com.feath3red.matcha.Settings
import kotlin.math.*

@Composable
internal fun BadgePreview(settings: Settings) {
    val color = Color(android.graphics.Color.parseColor(settings[Keys.accent]))
    val ink = if (color.luminance() > .179f) Color.Black else Color.White
    Box(Modifier.fillMaxWidth().height(88.dp), contentAlignment = Alignment.Center) {
        if (settings[Keys.particles]) {
            val loop = rememberInfiniteTransition(label = "sparkles")
            val phase by loop.animateFloat(0f, 1f,
                infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "phase")
            Canvas(Modifier.size(210.dp, 86.dp)) {
                repeat(22) { i ->
                    val angle = 2 * PI * i / 22
                    val t = (phase + .37f * i) % 1f
                    val spark = Offset(
                        (cos(angle) * (65 + t * 32)).toFloat().dp.toPx(),
                        (sin(angle) * (21 + t * 18)).toFloat().dp.toPx(),
                    )
                    drawCircle(color.copy(alpha = sin(PI * t).toFloat()), (1 + i%3 * .6f).dp.toPx(), center + spark)
                }
            }
        }
        Row(
            Modifier.background(color, CircleShape).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_matcha_leaf), null, Modifier.size(20.dp), tint = ink)
            Spacer(Modifier.width(6.dp))
            Text("MaTcha", color = ink, style = MaterialTheme.typography.titleSmall)
        }
    }
}
