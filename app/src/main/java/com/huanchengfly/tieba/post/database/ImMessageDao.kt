package com.huanchengfly.tieba.post.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.huanchengfly.tieba.post.models.database.ImOwnMessage
import com.huanchengfly.tieba.post.models.database.ImPeer
import com.huanchengfly.tieba.post.models.database.ImPeerMessage

/**
 * Phase 483: every query is scoped by ownerUid -- the
 * private-message store used to be global, so switching
 * accounts merged the previous account's peers, own
 * messages and pin/hide flags into the new account's
 * conversation list and chats.
 */
@Dao
interface ImMessageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnMessage(message: ImOwnMessage)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnMessages(messages: List<ImOwnMessage>)

    @Query(
        "SELECT * FROM im_own_message " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId " +
            "ORDER BY msgId ASC"
    )
    suspend fun ownMessages(ownerUid: String, peerId: Long): List<ImOwnMessage>

    @Query(
        "SELECT DISTINCT peerId FROM im_own_message " +
            "WHERE ownerUid = :ownerUid"
    )
    suspend fun ownMessagePeerIds(ownerUid: String): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensurePeer(peer: ImPeer)

    @Query(
        "SELECT * FROM im_peer " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId LIMIT 1"
    )
    suspend fun peer(ownerUid: String, peerId: Long): ImPeer?

    @Query("SELECT peerId FROM im_peer WHERE ownerUid = :ownerUid")
    suspend fun allPeerIds(ownerUid: String): List<Long>

    @Query(
        "UPDATE im_peer SET name = :name, portrait = :portrait " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun updatePeerInfo(
        ownerUid: String,
        peerId: Long,
        name: String,
        portrait: String,
    )

    @Query(
        "UPDATE im_peer SET groupId = :groupId " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun updatePeerGroupId(ownerUid: String, peerId: Long, groupId: Long)

    @Query(
        "UPDATE im_peer SET lastLocalId = :localId " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun updatePeerLocalId(ownerUid: String, peerId: Long, localId: Long)

    @Query("SELECT * FROM im_peer WHERE ownerUid = :ownerUid")
    suspend fun allPeers(ownerUid: String): List<ImPeer>

    @Query(
        "UPDATE im_peer SET pinned = :pinned " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun updatePeerPinned(ownerUid: String, peerId: Long, pinned: Boolean)

    @Query(
        "UPDATE im_peer SET hiddenUntilMsgId = :msgId " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun updatePeerHiddenUntil(ownerUid: String, peerId: Long, msgId: Long)

    @Query(
        "DELETE FROM im_own_message " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun deleteOwnMessages(ownerUid: String, peerId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPeerMessages(messages: List<ImPeerMessage>)

    @Query(
        "SELECT * FROM im_peer_message " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId " +
            "ORDER BY msgId ASC"
    )
    suspend fun peerMessages(ownerUid: String, peerId: Long): List<ImPeerMessage>

    @Query(
        "DELETE FROM im_peer_message " +
            "WHERE ownerUid = :ownerUid AND peerId = :peerId"
    )
    suspend fun deletePeerMessages(ownerUid: String, peerId: Long)

    // Phase 285: phase 284 cached every counterpart row,
    // including type-22 read receipts whose JSON then
    // rendered as bubbles. Purge anything not renderable.
    @Query("DELETE FROM im_peer_message WHERE msgType NOT IN (1, 2, 30)")
    suspend fun purgeNonRenderablePeerMessages()

    // Phase 483: pre-483 rows carry ownerUid = '' (the
    // store was global). The account active at first use
    // after the upgrade claims them, so locally kept own
    // messages -- which exist nowhere else -- survive;
    // OR IGNORE leaves any row that would collide with an
    // already-scoped row unclaimed and invisible.
    @Query(
        "UPDATE OR IGNORE im_peer SET ownerUid = :ownerUid " +
            "WHERE ownerUid = ''"
    )
    suspend fun claimLegacyPeers(ownerUid: String)

    @Query(
        "UPDATE OR IGNORE im_own_message SET ownerUid = :ownerUid " +
            "WHERE ownerUid = ''"
    )
    suspend fun claimLegacyOwnMessages(ownerUid: String)

    @Query(
        "UPDATE OR IGNORE im_peer_message SET ownerUid = :ownerUid " +
            "WHERE ownerUid = ''"
    )
    suspend fun claimLegacyPeerMessages(ownerUid: String)
}
