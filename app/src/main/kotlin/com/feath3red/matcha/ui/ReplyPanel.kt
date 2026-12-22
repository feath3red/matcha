package com.feath3red.matcha.ui

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.*
import com.feath3red.matcha.R

@Composable
internal fun ReplyPanel(settings: Settings) {
    val context = LocalContext.current
    val store = remember { ReplyStore(context) }
    val minute = settings[Keys.streakMinute]
    val daily = settings[Keys.streakReminder]
    var plan by remember(minute, daily) { mutableStateOf(store.plan()) }
    var connected by remember { mutableStateOf(StreakReplies.available()) }
    var chats by remember { mutableStateOf(emptyMap<String, String>()) }
    var confirm by remember { mutableStateOf(false) }
    fun save(value: ReplyPlan) {
        try {
            store.configure(value)
            plan = value
        } catch (_: Exception) { toast(context, context.getString(R.string.file_failed)) }
    }
    Section(R.string.reply_title) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.reply_about), style = MaterialTheme.typography.bodyMedium)
            if (Build.VERSION.SDK_INT >= 28) {
                OutlinedButton(onClick = {
                    try { context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    catch (_: android.content.ActivityNotFoundException) { toast(context, context.getString(R.string.no_app)) }
                }) { Text(stringResource(R.string.reply_access)) }
                FilledTonalButton(onClick = {
                    connected = StreakReplies.available()
                    chats = StreakReplies.targets().associate { it.id to it.name }
                    plan = store.plan()
                }) { Text(stringResource(R.string.reply_scan)) }
                if (chats.isEmpty()) Text(stringResource(if (connected) R.string.reply_empty else R.string.reply_off))
                (chats + plan.selected).forEach { (id, name) ->
                    SwitchRow(name, id in plan.selected, store.status(id).ifEmpty { null }) { on ->
                        save(plan.copy(selected = if (on) plan.selected + (id to name) else plan.selected - id, enabled = false))
                    }
                }
                OutlinedTextField(plan.message, { save(plan.copy(message = it.take(100), enabled = false)) },
                    label = { Text(stringResource(R.string.reply_message)) }, modifier = Modifier.fillMaxWidth())
                if (plan.enabled) {
                    Button({ save(plan.copy(enabled = false)) }) { Text(stringResource(R.string.reply_stop)) }
                } else {
                    Button({ confirm = true }, enabled = connected && daily && plan.selected.isNotEmpty() &&
                        plan.message.isNotBlank() && plan.selected.all { chats[it.key] == it.value }) {
                        Text(stringResource(R.string.reply_enable, clock(minute)))
                    }
                }
                Text(stringResource(R.string.reply_legend), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.reply_enable, clock(minute))) },
        text = { Text(stringResource(R.string.reply_confirm, plan.selected.values.joinToString(), plan.message)) },
        confirmButton = { TextButton({
            if (daily && StreakReplies.available()) save(plan.copy(enabled = true, minute = minute))
            confirm = false
        }) { Text(stringResource(R.string.reply_allow)) } },
        dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.close)) } },
    )
}
