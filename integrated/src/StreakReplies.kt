package com.feath3red.matcha

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.service.notification.StatusBarNotification
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File

/** No collection of notifications. Query active TikTok conversations only on explicit refresh or alarm. */
internal object StreakReplies {
        internal fun targets(context: Context): List<ReplyTarget> = try {
            context.getSystemService(android.app.NotificationManager::class.java)!!.activeNotifications
                .filter { it.packageName in TIKTOK_PACKAGES && it.user == android.os.Process.myUserHandle() }
                .mapNotNull { runCatching { target(it) }.getOrNull() }
                .sortedByDescending { it.timestamp }.distinctBy { it.id }
        } catch (_: Exception) { emptyList() }

        internal fun target(item: StatusBarNotification): ReplyTarget? {
            if (item.packageName !in TIKTOK_PACKAGES || item.user != android.os.Process.myUserHandle()) return null
            if (Build.VERSION.SDK_INT < 30) return null
            val n = item.notification
            if (n.category != Notification.CATEGORY_MESSAGE || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
            val shortcut = n.shortcutId?.takeIf { it.isNotBlank() } ?: return null
            val extras = n.extras
            if (extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION) ||
                extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) != null) return null
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
            val incoming = Notification.MessagingStyle.Message.getMessagesFromBundleArray(messages).lastOrNull() ?: return null
            val sender = incoming.senderPerson ?: return null
            val name = sender.name?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (sender.isBot) return null
            val action = n.actions.orEmpty().singleOrNull {
                it.semanticAction == Notification.Action.SEMANTIC_ACTION_REPLY &&
                    it.actionIntent?.creatorPackage == item.packageName &&
                    (Build.VERSION.SDK_INT < 31 || (!it.isAuthenticationRequired && !it.actionIntent.isImmutable))
            } ?: return null
            val input = action.remoteInputs.orEmpty().singleOrNull { it.allowFreeFormInput } ?: return null
            val id = org.json.JSONArray(listOf(item.packageName, shortcut, sender.key ?: name)).toString()
            val media = (action.remoteInputs.orEmpty().toList()+action.dataOnlyRemoteInputs.orEmpty().toList())
                .filter { it.allowedDataTypes.isNotEmpty() }
            return ReplyTarget(id, name, incoming.timestamp,media.flatMap{it.allowedDataTypes}.toSet()) { context, plan ->
                val intent = Intent()
                if(plan.sticker.isNotBlank()){
                    val selected=media.firstOrNull{plan.mime in it.allowedDataTypes||"image/*" in it.allowedDataTypes||"*/*" in it.allowedDataTypes}
                        ?:error("Unsupported reply type")
                    val uri=Uri.parse(plan.sticker)
                    require(uri.scheme=="content"&&context.contentResolver.getType(uri)==plan.mime)
                    context.contentResolver.openFileDescriptor(uri,"r")?.use{require(it.statSize in 1L..8_388_608L)}?:error("No file")
                    RemoteInput.addDataResultToIntent(selected,intent,mapOf(plan.mime to uri))
                }else RemoteInput.addResultsToIntent(arrayOf(input),intent,Bundle().apply{
                    putCharSequence(input.resultKey,plan.message)
                })
                action.actionIntent.send(context, 0, intent)
            }
        }
}

internal data class ReplyTarget(
    val id: String, val name: String, val timestamp: Long, val types:Set<String>, val send: (Context, ReplyPlan) -> Unit,
){
    fun accepts(mime:String) = mime.startsWith("image/") && (mime in types||"image/*" in types||"*/*" in types)
}

internal data class ReplyPlan(
    val selected: Map<String, String> = emptyMap(),
    val message: String = "🔥",
    val enabled: Boolean = false,
    val minute: Int = -1,
    val sticker:String="",val mime:String="",
)

/** Kept out of backups, exports, and the configuration provider. */
internal class ReplyStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "streak-replies.json"))
    private fun load() = try { JSONObject(String(file.readFully(), Charsets.UTF_8)) } catch (_: Exception) { JSONObject() }
    private fun save(json: JSONObject) {
        val stream = file.startWrite()
        try {
            stream.write(json.toString().toByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }
    fun plan(): ReplyPlan {
        val data = load()
        val chats = data.optJSONObject("chats") ?: JSONObject()
        return ReplyPlan(chats.keys().asSequence().associateWith { chats.getString(it) },
            data.optString("message", "🔥"), data.optBoolean("enabled"), data.optInt("minute", -1), data.optString("sticker",""),data.optString("mime",""))
    }
    fun configure(plan: ReplyPlan) {
        require(!plan.enabled || (plan.selected.isNotEmpty() && plan.message.isNotBlank() &&
            plan.message.length <= 100 && plan.minute in 0..1439))
        save(load().put("chats", JSONObject(plan.selected)).put("message", plan.message)
            .put("sticker",plan.sticker).put("mime",plan.mime).put("enabled", plan.enabled).put("minute", plan.minute))
    }
    fun disable() {
        val value = plan()
        if (value.enabled) configure(value.copy(enabled = false))
    }
    fun status(id: String): String = load().optJSONObject("log")?.optString(id).orEmpty()

    // Main thread only. Persist the reservation before dispatch, including on process death.
    fun run(context: Context, minute: Int, targets: List<ReplyTarget>, now: Long = System.currentTimeMillis()): Int {
        val plan = plan()
        if (!plan.enabled || plan.minute != minute || plan.message.isBlank()) return 0
        val data = load()
        val log = data.optJSONObject("log") ?: JSONObject()
        val seen = data.optJSONObject("seen") ?: JSONObject()
        val days = data.optJSONObject("days") ?: JSONObject()
        data.put("log", log).put("seen", seen).put("days", days)
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toString()
        var sent = 0
        for ((id, name) in plan.selected) {
            if (days.optString(id) == date) continue
            val candidate = targets.singleOrNull { it.id == id && it.name == name }
            if (candidate == null || (plan.sticker.isNotEmpty()&&!candidate.accepts(plan.mime)) || now - candidate.timestamp !in 0L until 86_400_000L ||
                candidate.timestamp <= seen.optLong(id, 0L)) {
                log.put(id, "$date · —")
                continue
            }
            days.put(id, date)
            seen.put(id, candidate.timestamp)
            log.put(id, "$date · ?")
            save(data)
            try {
                candidate.send(context, plan)
                log.put(id, "$date · ↗")
                sent++
            } catch (_: Exception) { log.put(id, "$date · ×") }
        }
        save(data)
        return sent
    }
}
