package com.feath3red.matcha.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.*
import com.feath3red.matcha.R
import kotlin.math.roundToInt

@Composable
fun MatchaCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainer)
    val shape = MaterialTheme.shapes.extraLarge
    if (onClick == null) {
        Card(modifier.fillMaxWidth(), shape, colors, content = content)
    } else {
        Card(onClick, modifier.fillMaxWidth(), shape = shape, colors = colors, content = content)
    }
}

@Composable
private fun IconBubble(@DrawableRes icon: Int) {
    Box(
        Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun Tile(@DrawableRes icon: Int, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    MatchaCard(modifier, onClick) {
        Column(Modifier.padding(16.dp)) {
            IconBubble(icon)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ActionCard(@DrawableRes icon: Int, title: String, subtitle: String? = null, badge: String? = null, onClick: () -> Unit) {
    MatchaCard(onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            badge?.let {
                Text(
                    it,
                    Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SectionTitle(@StringRes title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(start = 6.dp, top = 12.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    SectionTitle(title)
    MatchaCard { Column(Modifier.padding(vertical = 6.dp), content = content) }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, subtitle: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
fun FlagRow(settings: Settings, key: Flag, @StringRes title: Int) =
    SwitchRow(stringResource(title), settings[key]) { settings[key] = it }

@Composable
fun SliderRow(settings: Settings, key: Num, @StringRes title: Int) {
    val label = stringResource(title)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("${settings[key]}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = settings[key].toFloat(),
            onValueChange = { settings[key] = it.roundToInt().coerceIn(key.range) },
            valueRange = key.range.first.toFloat()..key.range.last.toFloat(),
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
fun NumberRow(settings: Settings, key: Num, @StringRes title: Int, @StringRes hint: Int = R.string.zero_off) {
    var text by rememberSaveable { mutableStateOf(settings[key].toString()) }
    val valid = text.toIntOrNull()?.let { it in key.range } == true
    OutlinedTextField(
        value = text,
        onValueChange = { typed ->
            text = typed.filter { it in '0'..'9' }.take(10)
            text.toIntOrNull()?.takeIf { it in key.range }?.let { settings[key] = it }
        },
        label = { Text(stringResource(title)) },
        supportingText = {
            Text(
                if (valid) stringResource(hint)
                else stringResource(R.string.number_error, key.range.first, key.range.last),
            )
        },
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
fun WordsRow(settings: Settings, key: Words, @StringRes title: Int, @StringRes hint: Int) {
    OutlinedTextField(
        value = settings[key],
        onValueChange = { settings[key] = it.take(4000) },
        label = { Text(stringResource(title)) },
        supportingText = { Text(stringResource(hint)) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
fun ChoiceRow(settings: Settings, key: Choice, labels: List<String>, title: String? = null, onPicked: () -> Unit = {}) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        title?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            key.options.forEachIndexed { index, option ->
                FilterChip(
                    selected = settings[key] == option,
                    onClick = {
                        if (settings[key] != option) {
                            settings[key] = option
                            onPicked()
                        }
                    },
                    label = { Text(labels[index]) },
                )
            }
        }
    }
}

private val swatches = listOf("#88B06A", "#A3C985", "#3FB7A5", "#5B9DF0", "#9B7BEA", "#E86A92", "#EE8A4A", "#E5C04B")

@Composable
fun ColorRow(settings: Settings, key: Hex, @StringRes title: Int) {
    val saved = settings[key]
    var text by rememberSaveable(saved) { mutableStateOf(saved) }
    val valid = key.parse(text) != null
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
        FlowRow(Modifier.padding(vertical = 4.dp), maxItemsInEachRow = 4) {
            swatches.forEach { hex ->
                val label = stringResource(R.string.pick_color, hex)
                val ring = if (saved == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(saved == hex, role = Role.RadioButton) { settings[key] = hex }
                        .semantics { contentDescription = label }
                        .padding(4.dp)
                        .border(2.dp, ring, RoundedCornerShape(14.dp))
                        .padding(5.dp)
                        .background(hexColor(hex), RoundedCornerShape(10.dp)),
                )
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { typed ->
                text = typed.take(7)
                key.parse(text)?.let { settings[key] = it }
            },
            label = { Text(stringResource(R.string.hex_label)) },
            isError = !valid,
            supportingText = if (valid) null else ({ Text(stringResource(R.string.hex_error)) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
