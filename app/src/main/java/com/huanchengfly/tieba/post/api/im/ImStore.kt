package com.huanchengfly.tieba.post.api.im

import android.content.Context
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.database.AppDatabaseEntryPoint
import com.huanchengfly.tieba.post.database.ImMessageDao
import com.huanchengfly.tieba.post.models.database.ImOwnMessage
import com.huanchengfly.tieba.post.models.database.ImPeer
import com.huanchengfly.tieba.post.models.database.ImPeerMessage
import dagger.hilt.android.EntryPointAccessors

/**
 * Local bookkeeping for private messages.
 *
 * Phase 128: originally SharedPreferences -- the user's own
 * sent messages (the stream cannot attribute self-authored
 * messages to a peer, 130.2, so they exist only on device),
 * the per-peer local record id counter, the private group
 * id learned from send receipts, and (phase 130) peer
 * name/portrait snapshots so the conversation list can show
 * peers the user wrote to but who never wrote back.
 *
 * Phase 151: Room-backed (im_own_message / im_peer in the
 * app database). The SharedPreferences copy is imported
 * once, on first use, and its keys are dropped. Own
 * messages are no longer capped at 100 per peer, and they
 * keep their type -- own image messages survive leaving
 * and re-entering a chat now (before, only text was kept
 * and own images vanished on re-entry).
 */
class ImStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("im_store", Context.MODE_PRIVATE)

    private val dao: ImMessageDao by lazy {
        EntryPointAccessors.fromApplication(
            App.INSTANCE,
            AppDatabaseEntryPoint::class.java,
        ).appDatabase().imMessageDao()
    }

    @Volatile
    private var migrated = false

    /**
     * One-time import of the phase-128 SharedPreferences
     * data. Runs inside the first call, whichever it is;
     * failures leave the prefs untouched for a later retry.
     */
    private suspend fun ensureMigrated() {
        if (migrated) return
        if (prefs.getBoolean(KEY_MIGRATED, false)) {
            migrated = true
            return
        }
        val own = mutableListOf<ImOwnMessage>()
        val peers = mutableMapOf<Long, ImPeer>()
        fun peer(id: Long): ImPeer = peers.getOrPut(id) { ImPeer(peerId = id) }
        for ((key, value) in prefs.all) {
            val userId = key.substringAfter('_').toLongOrNull() ?: continue
            when {
                key.startsWith("own_") -> {
                    val raw = value as? String ?: continue
                    for (line in raw.split("\n")) {
                        val parts = line.split("\t", limit = 3)
                        if (parts.size < 3) continue
                        val id = parts[0].toLongOrNull() ?: continue
                        val time = parts[1].toIntOrNull() ?: continue
                        own += ImOwnMessage(
                            peerId = userId,
                            msgId = id,
                            msgType = ImClient.MSG_TYPE_TEXT,
                            content = unescape(parts[2]),
                            createTime = time,
                        )
                    }
                }
                key.startsWith("peer_") -> {
                    val raw = value as? String ?: continue
                    val parts = raw.split("\t", limit = 2)
                    if (parts.size < 2) continue
                    peer(userId)
                    peers[userId] = peer(userId).copy(
                        name = unescape(parts[0]),
                        portrait = unescape(parts[1]),
                    )
                }
                key.startsWith("group_") -> {
                    val groupId = (value as? Long) ?: continue
                    peers[userId] = peer(userId).copy(groupId = groupId)
                }
                key.startsWith("local_") -> {
                    val localId = (value as? Long) ?: continue
                    peers[userId] = peer(userId).copy(lastLocalId = localId)
                }
            }
        }
        if (own.isNotEmpty()) dao.insertOwnMessages(own)
        for (row in peers.values) {
            dao.ensurePeer(ImPeer(peerId = row.peerId))
            if (row.name.isNotEmpty() || row.portrait.isNotEmpty()) {
                dao.updatePeerInfo(row.peerId, row.name, row.portrait)
            }
            if (row.groupId != 0L) dao.updatePeerGroupId(row.peerId, row.groupId)
            if (row.lastLocalId != 0L) {
                dao.updatePeerLocalId(row.peerId, row.lastLocalId)
            }
        }
        prefs.edit()
            .clear()
            .putBoolean(KEY_MIGRATED, true)
            .apply()
        migrated = true
    }

    suspend fun groupIdOf(userId: Long): Long {
        ensureMigrated()
        return dao.peer(userId)?.groupId ?: 0
    }

    suspend fun saveGroup(userId: Long, groupId: Long) {
        if (userId == 0L || groupId == 0L) return
        ensureMigrated()
        dao.ensurePeer(ImPeer(peerId = userId))
        dao.updatePeerGroupId(userId, groupId)
    }

    suspend fun savePeerInfo(userId: Long, name: String, portrait: String) {
        if (userId == 0L) return
        ensureMigrated()
        dao.ensurePeer(ImPeer(peerId = userId))
        dao.updatePeerInfo(userId, name, portrait)
    }

    /** Phase 204: reverse lookup for IM pushes, which
     * carry only the group id. */
    suspend fun peerByGroupId(groupId: Long): ImPeer? {
        ensureMigrated()
        if (groupId == 0L) return null
        return dao.allPeers().firstOrNull { it.groupId == groupId }
    }

    suspend fun peerInfo(userId: Long): Pair<String, String>? {
        ensureMigrated()
        val row = dao.peer(userId) ?: return null
        return row.name to row.portrait
    }

    /** Every peer this device has any local trace of. */
    suspend fun knownPeerIds(): Set<Long> {
        ensureMigrated()
        return dao.allPeerIds().toSet() + dao.ownMessagePeerIds()
    }

    suspend fun lastLocalId(userId: Long): Long {
        ensureMigrated()
        return dao.peer(userId)?.lastLocalId ?: 0
    }

    suspend fun saveLocalId(userId: Long, localId: Long) {
        ensureMigrated()
        dao.ensurePeer(ImPeer(peerId = userId))
        dao.updatePeerLocalId(userId, localId)
    }

    /** One own sent message, kept locally (see class doc). */
    data class OwnMessage(
        val msgId: Long,
        val msgType: Int,
        val content: String,
        val createTime: Int,
    )

    suspend fun saveOwnMessage(
        userId: Long,
        msgId: Long,
        content: String,
        createTime: Int,
        msgType: Int = ImClient.MSG_TYPE_TEXT,
    ) {
        ensureMigrated()
        dao.insertOwnMessage(
            ImOwnMessage(
                peerId = userId,
                msgId = msgId,
                msgType = msgType,
                content = content,
                createTime = createTime,
            )
        )
    }

    /** Phase 284: cache counterpart messages as they land. */
    suspend fun savePeerMessages(userId: Long, messages: List<ImMessage>) {
        if (userId == 0L || messages.isEmpty()) return
        ensureMigrated()
        dao.insertPeerMessages(
            // Phase 285: only renderable types enter the
            // cache (read receipts are state, not bubbles).
            messages.filter {
                it.msgType == ImClient.MSG_TYPE_TEXT ||
                    it.msgType == ImClient.MSG_TYPE_IMAGE ||
                    it.msgType == ImClient.MSG_TYPE_FOLLOW_NOTICE
            }.map {
                ImPeerMessage(
                    peerId = userId,
                    msgId = it.msgId,
                    msgType = it.msgType,
                    content = it.content,
                    createTime = it.createTime,
                )
            }
        )
    }

    /** Phase 284: cached counterpart messages, oldest first. */
    suspend fun peerMessages(userId: Long): List<OwnMessage> {
        ensureMigrated()
        dao.purgeNonRenderablePeerMessages()
        return dao.peerMessages(userId).map {
            OwnMessage(it.msgId, it.msgType, it.content, it.createTime)
        }
    }

    suspend fun ownMessages(userId: Long): List<OwnMessage> {
        ensureMigrated()
        return dao.ownMessages(userId).map {
            OwnMessage(it.msgId, it.msgType, it.content, it.createTime)
        }
    }

    /** Phase 157: every peer row (pin / hide flags included). */
    suspend fun peerRows(): List<ImPeer> {
        ensureMigrated()
        return dao.allPeers()
    }

    /** Phase 157: pin or unpin a conversation. */
    suspend fun setPinned(userId: Long, pinned: Boolean) {
        if (userId == 0L) return
        ensureMigrated()
        dao.ensurePeer(ImPeer(peerId = userId))
        dao.updatePeerPinned(userId, pinned)
    }

    /**
     * Phase 157: delete a conversation locally -- the
     * device's own sent copies go, and the peer stays
     * hidden until a message newer than [untilMsgId]
     * shows up in the stream (the server-side history
     * itself is untouched and still loads inside a chat).
     */
    suspend fun deleteConversation(userId: Long, untilMsgId: Long) {
        if (userId == 0L) return
        ensureMigrated()
        dao.ensurePeer(ImPeer(peerId = userId))
        dao.deleteOwnMessages(userId)
        dao.deletePeerMessages(userId)
        dao.updatePeerHiddenUntil(userId, untilMsgId)
    }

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

    private companion object {
        const val KEY_MIGRATED = "db_migrated_v151"
    }
}
