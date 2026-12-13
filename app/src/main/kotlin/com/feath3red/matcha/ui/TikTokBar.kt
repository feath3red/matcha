package com.feath3red.matcha.ui

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.R

private class Item(@StringRes val label: Int, @DrawableRes val icon: Int, val badge: String? = null)

private val left = listOf(Item(R.string.bar_home, R.drawable.ic_home), Item(R.string.bar_friends, R.drawable.ic_friends))
private val right = listOf(
    Item(R.string.bar_inbox, R.drawable.ic_inbox, badge = "6"),
    Item(R.string.bar_profile, R.drawable.ic_profile),
)

/** Plain shapes that stand in for a video. */
@Composable
private fun SampleVideo(accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF1B2A33))
        drawCircle(accent, size.width * 0.22f, Offset(size.width * 0.2f, size.height))
        drawCircle(Color(0xFFD98F5C), size.width * 0.18f, Offset(size.width * 0.78f, size.height * 0.75f))
        drawCircle(Color(0xFF4E7FA8), size.width * 0.14f, Offset(size.width * 0.5f, size.height * 0.2f))
    }
}

/** Shows how TikTok's bottom bar should look. It is only a picture, so nothing in it can be pressed. */
@Composable
fun TikTokBarPreview(fluent: Boolean, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.bar_preview)
    Box(
        modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        SampleVideo(accent, Modifier.fillMaxSize())
        if (fluent) {
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .padding(10.dp)
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(shape)
                    .border(1.dp, Color.White.copy(alpha = 0.18f), shape),
            ) {
                SampleVideo(accent, Modifier.matchParentSize().blur(24.dp))
                // Android 11 and older can't blur, so the bar is more solid there.
                val solid = if (Build.VERSION.SDK_INT >= 31) 0.62f else 0.9f
                Box(Modifier.matchParentSize().background(Color(0xFF1C201D).copy(alpha = solid)))
                Items(accent, fluent = true)
            }
        } else {
            Box(Modifier.fillMaxWidth().height(64.dp).background(Color.Black)) { Items(accent, fluent = false) }
        }
    }
}

@Composable
private fun Items(accent: Color, fluent: Boolean) {
    Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        left.forEachIndexed { index, item -> BarItem(item, open = index == 0, accent, fluent, Modifier.weight(1f)) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(if (fluent) 10.dp else 12.dp)
            Box(
                Modifier.width(46.dp).height(34.dp).background(if (fluent) accent else Color.White, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.size(22.dp), onColor(if (fluent) accent else Color.White))
            }
        }
        right.forEach { BarItem(it, open = false, accent, fluent, Modifier.weight(1f)) }
    }
}

@Composable
private fun BarItem(item: Item, open: Boolean, accent: Color, fluent: Boolean, modifier: Modifier) {
    val color = if (open) Color.White else Color.White.copy(alpha = 0.72f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        BadgedBox(badge = { item.badge?.let { Badge { Text(it) } } }) {
            Icon(painterResource(item.icon), null, Modifier.size(22.dp), color)
        }
        Text(
            stringResource(item.label), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
        )
        if (fluent) {
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier.width(18.dp).height(3.dp)
                    .background(if (open) accent else Color.Transparent, CircleShape),
            )
        }
    }
}
