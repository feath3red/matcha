package com.feath3red.matcha.hooks

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Keeps messages this phone has received, so they can still be read after the sender deletes them.
 * No patch uses it yet. Plain SQLite avoids adding a second copy of Room to TikTok.
 */
class DeletedMessages(context: Context, name: String? = "matcha_messages.db") : SQLiteOpenHelper(context, name, null, 1) {
    data class Message(val id: String, val chat: String, val text: String, val sentAt: Long, val deleted: Boolean) {
        val label get() = if (deleted) "$text\n$DELETED" else text
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE message(id TEXT PRIMARY KEY, chat TEXT NOT NULL, text TEXT NOT NULL, " +
                "sent_at INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)",
        )
        db.execSQL("CREATE INDEX message_age ON message(sent_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Saves a message once. A later copy, such as the empty one sent when it's deleted, changes nothing. */
    fun received(id: String, chat: String, text: String, sentAt: Long) {
        writableDatabase.insertWithOnConflict("message", null, ContentValues().apply {
            put("id", id)
            put("chat", chat)
            put("text", text)
            put("sent_at", sentAt)
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    /** Marks a message as deleted and returns it, or null if it was never saved. */
    fun deleted(id: String): Message? {
        writableDatabase.execSQL("UPDATE message SET deleted = 1 WHERE id = ?", arrayOf(id))
        return find(id)
    }

    fun find(id: String): Message? =
        readableDatabase.rawQuery("SELECT id, chat, text, sent_at, deleted FROM message WHERE id = ?", arrayOf(id)).use {
            if (it.moveToFirst()) Message(it.getString(0), it.getString(1), it.getString(2), it.getLong(3), it.getInt(4) != 0)
            else null
        }

    /** Removes messages sent before [time]. */
    fun forgetBefore(time: Long) = writableDatabase.delete("message", "sent_at < ?", arrayOf(time.toString()))

    companion object { const val DELETED = "Удалено отправителем" }
}
