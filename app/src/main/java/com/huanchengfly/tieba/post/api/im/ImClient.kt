package com.huanchengfly.tieba.post.api.im

import com.huanchengfly.tieba.post.api.models.protos.CommitPersonalMsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.CommitPersonalMsgResIdl
import com.huanchengfly.tieba.post.api.models.protos.CommitReceivedPmsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.GetGroupMsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.GetGroupMsgResIdl
import com.huanchengfly.tieba.post.api.models.protos.UpdateClientInfoReqIdl
import com.huanchengfly.tieba.post.api.models.protos.UpdateClientInfoResIdl
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Phase 128: private messages over the tieba IM websocket
 * (ws://im.tieba.baidu.com:8000), a port of the protocol that
 * aiotieba implements in the open:
 *
 * - frames are a 9-byte header (1B flags, 4B cmd, 4B request id)
 *   plus a protobuf body; bodies are AES-ECB encrypted with a key
 *   derived (PBKDF2-HMAC-SHA1, fixed salt, 5 rounds) from a random
 *   31-byte session secret, except the login frame itself;
 * - login (CMD 1001) sends the bduss, a minimal device JSON and
 *   the session secret RSA-encrypted with the server's public key,
 *   and returns the account's message groups;
 * - CMD 205001 sends a private message, CMD 202003 pulls group
 *   messages incrementally, CMD 205006 marks a message read.
 *
 * One instance serves one chat session; [close] tears the socket
 * down. Server pushes are ignored for now -- callers poll
 * [fetchMessages] instead.
 */
class ImException(val code: Int, message: String) : Exception(message)

data class ImUser(
    val userId: Long,
    val userName: String,
    val portrait: String,
)

data class ImGroupInfo(
    val groupId: Long,
    val groupType: Int,
    val lastMsgId: Long,
)

data class ImMessage(
    val msgId: Long,
    val msgType: Int,
    val content: String,
    val createTime: Int,
    val user: ImUser,
)

data class ImGroupMessages(
    val groupId: Long,
    val groupType: Int,
    val messages: List<ImMessage>,
)

data class ImSendResult(
    val msgId: Long,
    val groupId: Long,
)

class ImClient(
    private val bduss: String,
    private val clientVersion: String,
) {
    companion object {
        const val CMD_LOGIN = 1001
        const val CMD_GET_GROUP_MSG = 202003
        const val CMD_SEND_MSG = 205001
        const val CMD_MARK_READ = 205006
        const val MSG_TYPE_TEXT = 1
        const val MSG_TYPE_READED = 22

        // The official client's built-in RSA public key for the
        // websocket session secret (from aiotieba, MIT/Apache
        // research code; the key itself is Baidu's published
        // client key).
        private const val RSA_PUBLIC_KEY_B64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwQpwBZxXJV/JVRF/uNfyMSdu7YWwRNLM8+2xbniGp2iIQHOikPpTYQjlQgMi1uvq1kZpJ32rHo3hkwjy2l0lFwr3u4Hk2Wk7vnsqYQjAlYlK0TCzjpmiI+OiPOUNVtbWHQiLiVqFtzvpvi4AU7C1iKGvc/4IS45WjHxeScHhnZZ7njS4S1UgNP/GflRIbzgbBhyZ9kEW5/OO5YfG1fy6r4KSlDJw4o/mw5XhftyIpL+5ZBVBC6E1EIiP/dd9AbK62VV1PByfPMHMixpxI3GM2qwcmFsXcCcgvUXJBa9k6zP8dDQ3csCM2QNT+CQAOxthjtp/TFWaD7MzOdsIYb3THwIDAQAB"
        private val PBKDF2_SALT = byteArrayOf(
            0xa4.toByte(), 0x0b, 0xc8.toByte(), 0x34,
            0xd6.toByte(), 0x95.toByte(), 0xf3.toByte(), 0x13,
        )
    }

    private val wsSecKey = ByteArray(31).also { SecureRandom().nextBytes(it) }
    private val aesKey = SecretKeySpec(pbkdf2Sha1(wsSecKey, PBKDF2_SALT, 5, 32), "AES")

    private val httpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    private var socket: WebSocket? = null
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<ByteArray>>()
    private val reqCounter = AtomicInteger(1)

    var self: ImUser? = null
        private set
    var groups: List<ImGroupInfo> = emptyList()
        private set

    suspend fun connect() {
        val openDeferred = CompletableDeferred<Unit>()
        val request = Request.Builder()
            .url("http://im.tieba.baidu.com:8000/")
            .header("Sec-WebSocket-Extensions", "im_version=2.3")
            .header("Accept-Encoding", "gzip")
            .header("User-Agent", "TiebaLite")
            .build()
        socket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                openDeferred.complete(Unit)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handleFrame(bytes.toByteArray())
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!openDeferred.isCompleted) openDeferred.completeExceptionally(t)
                failPending(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                failPending(ImException(-1, "私信连接已关闭"))
            }
        })
        withTimeout(20_000) { openDeferred.await() }
        login()
    }

    fun close() {
        socket?.close(1000, null)
        socket = null
        failPending(ImException(-1, "私信连接已关闭"))
    }

    private fun failPending(t: Throwable) {
        val all = pending.values.toList()
        pending.clear()
        all.forEach { if (!it.isCompleted) it.completeExceptionally(t) }
    }

    private suspend fun login() {
        val device = JSONObject()
            .put("_client_type", "2")
            .put("_client_version", clientVersion)
            .toString()
        val rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        val publicKey = KeyFactory.getInstance("RSA")
            .generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(RSA_PUBLIC_KEY_B64)))
        rsa.init(Cipher.ENCRYPT_MODE, publicKey)
        val req = UpdateClientInfoReqIdl(
            cuid = "-|com.baidu.tieba$clientVersion",
            data_ = UpdateClientInfoReqIdl.DataReq(
                bduss = bduss,
                device = device,
                secretKey = rsa.doFinal(wsSecKey).toByteString(),
            ),
        )
        val res = UpdateClientInfoResIdl.ADAPTER.decode(
            request(CMD_LOGIN, UpdateClientInfoReqIdl.ADAPTER.encode(req), encrypt = false)
        )
        res.error?.let {
            if (it.error_code != 0) throw ImException(it.error_code, it.error_msg)
        }
        val data = res.data_ ?: throw ImException(-1, "私信登录回包为空")
        val userInfo = data.userInfo ?: throw ImException(-1, "私信登录回包缺少用户信息")
        if (data.isUserAvailable != userInfo.userId) throw ImException(-1, "当前账号无法使用私信")
        self = ImUser(userInfo.userId, userInfo.userName, userInfo.portrait)
        groups = data.groupInfo.map { ImGroupInfo(it.groupId, it.groupType, it.lastMsgId) }
    }

    /** Pull messages for [cursors] (groupId -> lastMsgId), one batched request. */
    suspend fun fetchMessages(cursors: Map<Long, Long>): List<ImGroupMessages> {
        if (cursors.isEmpty()) return emptyList()
        val req = GetGroupMsgReqIdl(
            data_ = GetGroupMsgReqIdl.DataReq(
                groupMids = cursors.map { (groupId, lastMsgId) ->
                    GetGroupMsgReqIdl.DataReq.GroupLastId(
                        groupId = groupId,
                        lastMsgId = lastMsgId,
                    )
                },
                gettype = "1",
            ),
        )
        val res = GetGroupMsgResIdl.ADAPTER.decode(
            request(CMD_GET_GROUP_MSG, GetGroupMsgReqIdl.ADAPTER.encode(req))
        )
        res.error?.let {
            if (it.error_code != 0) throw ImException(it.error_code, it.error_msg)
        }
        return res.data_?.groupInfo.orEmpty().map { group ->
            ImGroupMessages(
                groupId = group.groupInfo?.groupId ?: 0,
                groupType = group.groupInfo?.groupType ?: 0,
                messages = group.msgList.map { msg ->
                    ImMessage(
                        msgId = msg.msgId,
                        msgType = msg.msgType,
                        content = msg.content,
                        createTime = msg.createTime,
                        user = ImUser(
                            userId = msg.userInfo?.userId ?: 0,
                            userName = msg.userInfo?.userName ?: "",
                            portrait = msg.userInfo?.portrait ?: "",
                        ),
                    )
                },
            )
        }
    }

    suspend fun sendMessage(toUid: Long, content: String, recordId: Long): ImSendResult {
        val req = CommitPersonalMsgReqIdl(
            data_ = CommitPersonalMsgReqIdl.DataReq(
                toUid = toUid,
                msgType = MSG_TYPE_TEXT,
                content = content,
                recordId = recordId,
            ),
        )
        val res = CommitPersonalMsgResIdl.ADAPTER.decode(
            request(CMD_SEND_MSG, CommitPersonalMsgReqIdl.ADAPTER.encode(req))
        )
        res.error?.let {
            if (it.error_code != 0) throw ImException(it.error_code, it.error_msg)
        }
        val data = res.data_ ?: throw ImException(-1, "发送回包为空")
        data.blockInfo?.let {
            if (it.blockErrno != 0) throw ImException(it.blockErrno, it.blockErrmsg)
        }
        if (data.msgId == 0L) throw ImException(-1, "发送失败")
        return ImSendResult(msgId = data.msgId, groupId = data.groupId)
    }

    suspend fun markRead(groupId: Long, toUid: Long, msgId: Long) {
        val req = CommitReceivedPmsgReqIdl(
            data_ = CommitReceivedPmsgReqIdl.DataReq(
                groupId = groupId,
                toUid = toUid,
                msgType = MSG_TYPE_READED,
                msgId = msgId,
            ),
        )
        runCatching {
            request(CMD_MARK_READ, CommitReceivedPmsgReqIdl.ADAPTER.encode(req))
        }
    }

    private suspend fun request(cmd: Int, payload: ByteArray, encrypt: Boolean = true): ByteArray {
        val ws = socket ?: throw ImException(-1, "私信未连接")
        val reqId = reqCounter.getAndIncrement()
        val deferred = CompletableDeferred<ByteArray>()
        pending[reqId] = deferred
        try {
            if (!ws.send(buildFrame(cmd, reqId, payload, encrypt).toByteString())) {
                throw ImException(-1, "私信发送失败")
            }
            return withTimeout(20_000) { deferred.await() }
        } finally {
            pending.remove(reqId)
        }
    }

    private fun handleFrame(bytes: ByteArray) {
        if (bytes.size < 9) return
        val flag = bytes[0].toInt()
        val reqId = ByteBuffer.wrap(bytes).getInt(5)
        var payload = bytes.copyOfRange(9, bytes.size)
        try {
            if (flag and 0x80 != 0) payload = aes(Cipher.DECRYPT_MODE, payload)
            if (flag and 0x40 != 0) payload = gunzip(payload)
        } catch (e: Exception) {
            return
        }
        // Frames nobody waits for are server pushes; phase 128
        // polls instead of consuming them.
        pending.remove(reqId)?.complete(payload)
    }

    private fun buildFrame(cmd: Int, reqId: Int, payload: ByteArray, encrypt: Boolean): ByteArray {
        var flag = 0x08
        var body = payload
        if (encrypt) {
            flag = flag or 0x80
            body = aes(Cipher.ENCRYPT_MODE, payload)
        }
        val out = ByteArrayOutputStream(9 + body.size)
        out.write(flag)
        out.write(ByteBuffer.allocate(4).putInt(cmd).array())
        out.write(ByteBuffer.allocate(4).putInt(reqId).array())
        out.write(body)
        return out.toByteArray()
    }

    private fun aes(mode: Int, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(mode, aesKey)
        return cipher.doFinal(data)
    }

    private fun gunzip(data: ByteArray): ByteArray =
        GZIPInputStream(ByteArrayInputStream(data)).use { it.readBytes() }

    /**
     * PBKDF2-HMAC-SHA1 over the raw password bytes (the reference
     * implementation feeds bytes, while the JCA PBKDF2 provider
     * would mangle non-ASCII password chars -- hence hand-rolled).
     */
    private fun pbkdf2Sha1(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        dkLen: Int,
    ): ByteArray {
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(password, "HmacSHA1"))
        val out = ByteArray(dkLen)
        var offset = 0
        var blockIndex = 1
        while (offset < dkLen) {
            mac.update(salt)
            mac.update(byteArrayOf(0, 0, 0, blockIndex.toByte()))
            var u = mac.doFinal()
            val t = u.copyOf()
            repeat(iterations - 1) {
                u = mac.doFinal(u)
                for (i in t.indices) {
                    t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
                }
            }
            val n = minOf(t.size, dkLen - offset)
            System.arraycopy(t, 0, out, offset, n)
            offset += n
            blockIndex++
        }
        return out
    }
}
