package com.huanchengfly.tieba.post.models.database

import androidx.compose.runtime.Immutable
import androidx.room.Entity

/**
 * Phase 151: per-peer private-message bookkeeping -- the
 * name/portrait snapshot (so the conversation list can show
 * peers who never wrote back), the private group id learned
 * from send receipts, and the local record id counter.
 * SharedPreferences keys before phase 151.
 */
@Immutable
@Entity(tableName = "im_peer", primaryKeys = ["ownerUid", "peerId"])
data class ImPeer(
    // Phase 483: rows are scoped to the account that
    // created them; switching accounts used to surface the
    // previous account's peers in the conversation list.
    val ownerUid: String = "",
    val peerId: Long = 0L,
    val name: String = "",
    val portrait: String = "",
    val groupId: Long = 0L,
    val lastLocalId: Long = 0L,
    // Phase 157: conversation-list pinning, and the
    // delete watermark -- a conversation stays hidden
    // while its latest message id is at or below this.
    val pinned: Boolean = false,
    val hiddenUntilMsgId: Long = 0L,
)
