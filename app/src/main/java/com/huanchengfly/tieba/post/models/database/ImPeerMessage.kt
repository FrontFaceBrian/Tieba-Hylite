package com.huanchengfly.tieba.post.models.database

import androidx.compose.runtime.Immutable
import androidx.room.Entity

/**
 * Phase 284: one cached counterpart private message. The
 * chat page used to re-pull the whole stream on every entry
 * (weak networks waited on a blank page); counterpart
 * messages now land in Room as they arrive and render
 * instantly on re-entry, with the stream syncing on top.
 */
@Immutable
@Entity(
    tableName = "im_peer_message",
    primaryKeys = ["ownerUid", "peerId", "msgId"],
)
data class ImPeerMessage(
    // Phase 483: owning account (see ImPeer).
    val ownerUid: String = "",
    val peerId: Long = 0L,
    val msgId: Long = 0L,
    val msgType: Int = 1,
    val content: String = "",
    val createTime: Int = 0,
)
