package com.feath3red.matcha.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.feath3red.matcha.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private val flower =
    RoundedPolygon.star(12, innerRadius = 0.84f, rounding = CornerRounding(0.2f), innerRounding = CornerRounding(0.2f))
private val squircle = RoundedPolygon.rectangle(1.75f, 1.75f, CornerRounding(0.65f, 0.6f))
private val softStar =
    RoundedPolygon.star(8, innerRadius = 0.78f, rounding = CornerRounding(0.28f), innerRounding = CornerRounding(0.28f))
private val badgeMorphs = listOf(Morph(flower, squircle), Morph(squircle, softStar), Morph(softStar, flower))

/** The logo on a badge that changes shape when idle or tapped. */
@Composable
fun MorphingBadge(color: Color, modifier: Modifier = Modifier) {
    var step by remember { mutableIntStateOf(0) }
    var tapped by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(step, tapped) {
        if (!tapped) delay(3500)
        progress.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow))
        progress.snapTo(0f)
        step = (step + 1) % badgeMorphs.size
        tapped = false
    }
    Box(
        modifier
            .size(124.dp)
            .clickable(remember { MutableInteractionSource() }, indication = null) { tapped = true },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = badgeMorphs[step].toPath(progress.value).asComposePath()
            val radius = size.minDimension / 2 * 0.96f
            translate(center.x, center.y) {
                scale(radius, radius, Offset.Zero) {
                    drawPath(path, color)
                }
            }
        }
        Image(painterResource(R.drawable.ic_matcha_logo), contentDescription = null, Modifier.size(72.dp))
    }
}

private fun polygonShape(polygon: RoundedPolygon) = GenericShape { size, _ ->
    val bounds = polygon.calculateBounds()
    val matrix = android.graphics.Matrix()
    matrix.setRectToRect(
        android.graphics.RectF(bounds[0], bounds[1], bounds[2], bounds[3]),
        android.graphics.RectF(0f, 0f, size.width, size.height),
        android.graphics.Matrix.ScaleToFit.CENTER,
    )
    addPath(polygon.toPath().apply { transform(matrix) }.asComposePath())
}

private val heart = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, h * 0.95f)
    cubicTo(w * 0.1f, h * 0.65f, 0f, h * 0.45f, 0f, h * 0.3f)
    cubicTo(0f, h * 0.02f, w * 0.38f, -h * 0.02f, w * 0.5f, h * 0.22f)
    cubicTo(w * 0.62f, -h * 0.02f, w, h * 0.02f, w, h * 0.3f)
    cubicTo(w, h * 0.45f, w * 0.9f, h * 0.65f, w * 0.5f, h * 0.95f)
    close()
}

val avatarShapes: Map<String, Shape> = mapOf(
    "circle" to CircleShape,
    "squircle" to polygonShape(squircle),
    "flower" to polygonShape(flower),
    "hexagon" to polygonShape(RoundedPolygon(6, rounding = CornerRounding(0.15f))),
    "heart" to heart,
    "star" to polygonShape(
        RoundedPolygon.star(5, innerRadius = 0.55f, rounding = CornerRounding(0.15f), innerRounding = CornerRounding(0.1f)),
    ),
    "diamond" to polygonShape(RoundedPolygon(4, rounding = CornerRounding(0.15f))),
)

/** Live preview of the seek bar. [speed] is in waves per six seconds, and 0 keeps the wave still. */
@Composable
fun SeekBarPreview(
    wavy: Boolean, height: Int, length: Int, speed: Int, thickness: Int,
    color: Color, track: Color, modifier: Modifier = Modifier,
) {
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, if (speed == 0) 0f else 1f,
        infiniteRepeatable(tween(6000 / speed.coerceAtLeast(1), easing = LinearEasing)), label = "phase",
    )
    Canvas(modifier) {
        val stroke = thickness.dp.toPx()
        val end = size.width * 0.6f
        val middle = size.height / 2
        drawLine(track, Offset(end, middle), Offset(size.width - stroke, middle), stroke, StrokeCap.Round)
        val path = Path()
        val wave = length.dp.toPx()
        var x = stroke
        while (x <= end) {
            val y = if (wavy) middle + height.dp.toPx() * sin((x / wave - phase) * 2 * PI).toFloat() else middle
            if (x == stroke) path.moveTo(x, y) else path.lineTo(x, y)
            x += 2f
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        drawCircle(color, 8.dp.toPx(), Offset(end, middle))
    }
}

@Composable
fun spinAngle(enabled: Boolean, rpm: Int): Float {
    if (!enabled) return 0f
    val angle by rememberInfiniteTransition(label = "spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(60_000 / rpm, easing = LinearEasing)), label = "angle",
    )
    return angle
}
