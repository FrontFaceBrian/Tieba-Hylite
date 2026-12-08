package com.huanchengfly.tieba.post.models.database

import androidx.compose.runtime.Immutable
import androidx.room.Entity

/**
 * Phase 151: one locally kept own sent private message.
 * The IM stream cannot attribute self-authored messages to
 * a peer (130.2), so own messages live on device only; they
 * used to be capped, hand-escaped strings in
 * SharedPreferences and are Room rows now.
 */
@Immutable
@Entity(tableName = "im_own_message", primaryKeys = ["peerId", "msgId"])
data class ImOwnMessage(
    val peerId: Long = 0L,
    val msgId: Long = 0L,
    val msgType: Int = 1,
    val content: String = "",
    val createTime: Int = 0,
)
