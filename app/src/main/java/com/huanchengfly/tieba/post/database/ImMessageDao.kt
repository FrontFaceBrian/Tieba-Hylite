package com.huanchengfly.tieba.post.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.huanchengfly.tieba.post.models.database.ImOwnMessage
import com.huanchengfly.tieba.post.models.database.ImPeer
import com.huanchengfly.tieba.post.models.database.ImPeerMessage

@Dao
interface ImMessageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnMessage(message: ImOwnMessage)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOwnMessages(messages: List<ImOwnMessage>)

    @Query("SELECT * FROM im_own_message WHERE peerId = :peerId ORDER BY msgId ASC")
    suspend fun ownMessages(peerId: Long): List<ImOwnMessage>

    @Query("SELECT DISTINCT peerId FROM im_own_message")
    suspend fun ownMessagePeerIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensurePeer(peer: ImPeer)

    @Query("SELECT * FROM im_peer WHERE peerId = :peerId LIMIT 1")
    suspend fun peer(peerId: Long): ImPeer?

    @Query("SELECT peerId FROM im_peer")
    suspend fun allPeerIds(): List<Long>

    @Query("UPDATE im_peer SET name = :name, portrait = :portrait WHERE peerId = :peerId")
    suspend fun updatePeerInfo(peerId: Long, name: String, portrait: String)

    @Query("UPDATE im_peer SET groupId = :groupId WHERE peerId = :peerId")
    suspend fun updatePeerGroupId(peerId: Long, groupId: Long)

    @Query("UPDATE im_peer SET lastLocalId = :localId WHERE peerId = :peerId")
    suspend fun updatePeerLocalId(peerId: Long, localId: Long)

    @Query("SELECT * FROM im_peer")
    suspend fun allPeers(): List<ImPeer>

    @Query("UPDATE im_peer SET pinned = :pinned WHERE peerId = :peerId")
    suspend fun updatePeerPinned(peerId: Long, pinned: Boolean)

    @Query("UPDATE im_peer SET hiddenUntilMsgId = :msgId WHERE peerId = :peerId")
    suspend fun updatePeerHiddenUntil(peerId: Long, msgId: Long)

    @Query("DELETE FROM im_own_message WHERE peerId = :peerId")
    suspend fun deleteOwnMessages(peerId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPeerMessages(messages: List<ImPeerMessage>)

    @Query("SELECT * FROM im_peer_message WHERE peerId = :peerId ORDER BY msgId ASC")
    suspend fun peerMessages(peerId: Long): List<ImPeerMessage>

    @Query("DELETE FROM im_peer_message WHERE peerId = :peerId")
    suspend fun deletePeerMessages(peerId: Long)

    // Phase 285: phase 284 cached every counterpart row,
    // including type-22 read receipts whose JSON then
    // rendered as bubbles. Purge anything not renderable.
    @Query("DELETE FROM im_peer_message WHERE msgType NOT IN (1, 2, 30)")
    suspend fun purgeNonRenderablePeerMessages()
}
