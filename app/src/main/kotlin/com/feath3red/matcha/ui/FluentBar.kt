package com.feath3red.matcha.ui

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.R

enum class Tab(val screen: Screen, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(Screen.Home, R.string.tab_home, R.drawable.ic_home),
    Feed(Screen.Feed, R.string.feed, R.drawable.ic_filter),
    Look(Screen.Look, R.string.tab_look, R.drawable.ic_palette),
    Player(Screen.Player, R.string.player, R.drawable.ic_play),
    Ghost(Screen.Ghost, R.string.tab_ghost, R.drawable.ic_ghost),
}

/** Space a page leaves at the bottom so its last item can scroll above the bar. */
val BarSpace = 92.dp

private val BarShape = RoundedCornerShape(14.dp)

/** Keeps a copy of what is drawn, so the bar can blur it. */
fun Modifier.captureTo(layer: GraphicsLayer) = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/** The one Fluent part of the app: a floating acrylic bar with a short line under the open tab. */
@Composable
fun FluentBar(selected: Screen, behind: GraphicsLayer, modifier: Modifier = Modifier, onSelect: (Screen) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.2f
    val canBlur = Build.VERSION.SDK_INT >= 31
    val tint = colors.surfaceContainerHigh.copy(alpha = if (canBlur) 0.86f else 0.97f)
    val stroke = if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }

    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .fillMaxWidth()
            .height(64.dp)
            .onGloballyPositioned { position = it.positionInRoot() }
            .clip(BarShape)
            .drawBehind {
                if (canBlur) {
                    val radius = 24.dp.toPx()
                    blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    blurred.record { translate(-position.x, -position.y) { drawLayer(behind) } }
                    drawLayer(blurred)
                }
                drawRect(tint)
            }
            .border(1.dp, stroke, BarShape)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Tab.entries.forEach { tab ->
            val open = tab.screen == selected
            val color = if (open) colors.primary else colors.onSurfaceVariant
            val line by animateDpAsState(
                if (open) 18.dp else 0.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "line",
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (open) colors.onSurface.copy(alpha = 0.07f) else Color.Transparent)
                    .selectable(open, role = Role.Tab) { onSelect(tab.screen) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(painterResource(tab.icon), null, Modifier.size(22.dp), color)
                Text(
                    stringResource(tab.label), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(Modifier.height(2.dp))
                Box(Modifier.width(line).height(3.dp).background(colors.primary, CircleShape))
            }
        }
    }
}
