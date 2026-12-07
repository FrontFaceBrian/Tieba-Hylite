package com.huanchengfly.tieba.post.api.im

import android.content.Context

/**
 * Phase 128: local bookkeeping for private messages.
 *
 * The protocol's pull stream only ever returns INCOMING messages
 * (TiebaFrosted skips self-authored echoes for the same reason):
 * messages the user sends never come back from the server, so
 * they are kept here per peer and merged back into the chat page
 * on open -- the same trick the official client uses. Also holds
 * the per-peer local record id counter for the send command and,
 * as a fallback, the private group id learned from send receipts.
 */
class ImStore(context: Context) {
    private val prefs = context.getSharedPreferences("im_store", Context.MODE_PRIVATE)

    fun groupIdOf(userId: Long): Long = prefs.getLong("group_$userId", 0)

    fun saveGroup(userId: Long, groupId: Long) {
        if (userId == 0L || groupId == 0L) return
        prefs.edit().putLong("group_$userId", groupId).apply()
    }

    fun lastLocalId(userId: Long): Long = prefs.getLong("local_$userId", 0)

    fun saveLocalId(userId: Long, localId: Long) {
        prefs.edit().putLong("local_$userId", localId).apply()
    }

    /** One own sent message, kept locally (see class doc). */
    data class OwnMessage(val msgId: Long, val content: String, val createTime: Int)

    fun saveOwnMessage(userId: Long, msgId: Long, content: String, createTime: Int) {
        val list = ownMessages(userId).toMutableList()
        if (list.any { it.msgId == msgId }) return
        list += OwnMessage(msgId, content, createTime)
        list.sortBy { it.msgId }
        val capped = list.takeLast(100)
        val raw = capped.joinToString("\n") { m ->
            "${m.msgId}\t${m.createTime}\t${escape(m.content)}"
        }
        prefs.edit().putString("own_$userId", raw).apply()
    }

    fun ownMessages(userId: Long): List<OwnMessage> {
        val raw = prefs.getString("own_$userId", null) ?: return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("\t", limit = 3)
            if (parts.size < 3) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val time = parts[1].toIntOrNull() ?: return@mapNotNull null
            OwnMessage(id, unescape(parts[2]), time)
        }
    }

    private fun escape(text: String): String =
        text.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

    private fun unescape(text: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                when (text[i + 1]) {
                    't' -> out.append('\t')
                    'n' -> out.append('\n')
                    '\\' -> out.append('\\')
                    else -> out.append(text[i + 1])
                }
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}
