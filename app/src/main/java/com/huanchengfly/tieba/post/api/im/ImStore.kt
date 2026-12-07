package com.huanchengfly.tieba.post.api.im

import android.content.Context

/**
 * Phase 128: local bookkeeping for private messages -- which
 * message group belongs to which peer, and the per-peer local
 * record id counter the send command echoes back. The login
 * response lists groups but not their peers, so the mapping is
 * learned from message senders (and send receipts) and cached
 * here across sessions.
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
}
