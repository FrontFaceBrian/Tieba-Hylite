package com.huanchengfly.tieba.post.api.im

import com.huanchengfly.tieba.post.api.models.protos.CommitPersonalMsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.CommitPersonalMsgResIdl
import com.huanchengfly.tieba.post.api.models.protos.CommitReceivedPmsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.GetGroupMsgReqIdl
import com.huanchengfly.tieba.post.api.models.protos.PushNotifyResIdl
import com.huanchengfly.tieba.post.api.models.protos.GetGroupMsgResIdl
import com.huanchengfly.tieba.post.api.models.protos.UpdateClientInfoReqIdl
import com.huanchengfly.tieba.post.api.models.protos.UpdateClientInfoResIdl
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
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
 * The transport is a hand-rolled websocket client over a plain
 * socket (phase 128.3): the handshake must carry a non-standard
 * Sec-WebSocket-Extensions value (im_version=2.3), which OkHttp
 * reserves and refuses to send. The endpoint is plaintext ws, so
 * no TLS is involved.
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
    val nameShow: String = "",
) {
    /** Phase 687: nickname first -- the stream's userName
     * is the login name, which reads as the wrong sender
     * next to the nickname every other surface shows. */
    val displayName: String
        get() = nameShow.ifEmpty { userName }
}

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
    // Phase 689: the counterpart (MsgInfo fields 11/12).
    // On peer-authored messages this is the account
    // itself; on own-authored messages it is the peer
    // the message was sent to -- the only recipient
    // attribution the stream carries. Null for locally
    // constructed messages that do not set it.
    val toUser: ImUser? = null,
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

/**
 * Phase 484: one CMD 202006 server push, with the fields
 * the unread counter needs to tell a private message from
 * everything else the IM channel pushes (other groups,
 * read receipts, system notices). [type] semantics are
 * undocumented, so consumers verify against the pulled
 * message instead of trusting it.
 */
data class ImPush(
    val groupId: Long,
    val msgId: Long,
    val groupType: Int,
    val type: Int,
)

/**
 * Phase 687/689: which peer a stream message belongs
 * to. Peer-authored messages attribute by author.
 * Own-authored messages attribute by the counterpart
 * in MsgInfo fields 11/12 (phase 689, proven by the
 * 688 diagnostic: every own message in the pull had
 * peerIdOf == 0 and was filtered out, so a chat only
 * ever showed the peer's side). System notices
 * (type 11/30) can carry the account itself (or
 * nobody) as author with the real peer in field 11
 * or only inside the content JSON's eventParam.
 * Returns 0 when no peer can be determined.
 */
fun ImMessage.peerIdOf(selfIds: Set<Long>): Long {
    val author = user.userId
    if (author != 0L && author !in selfIds) return author
    val toUid = toUser?.userId ?: 0L
    if (toUid != 0L && toUid !in selfIds) return toUid
    val isSystem = msgType == ImClient.MSG_TYPE_SYSTEM_NOTICE ||
        msgType == ImClient.MSG_TYPE_FOLLOW_NOTICE
    if (isSystem) {
        return runCatching {
            val param = JSONObject(content)
                .optJSONObject("eventParam")
            listOf("fromUid", "toUid").firstNotNullOfOrNull { key ->
                val uid = param?.optLong(key, 0L) ?: 0L
                uid.takeIf { it > 0L && it !in selfIds }
            }
        }.getOrNull() ?: 0L
    }
    return 0L
}

class ImClient(
    private val bduss: String,
    private val clientVersion: String,
) {
    companion object {
        const val CMD_LOGIN = 1001
        const val CMD_GET_GROUP_MSG = 202003
        const val CMD_SEND_MSG = 205001
        const val CMD_MARK_READ = 205006
        const val CMD_PUSH_NOTIFY = 202006
        const val MSG_TYPE_TEXT = 1
        const val MSG_TYPE_IMAGE = 2
        const val MSG_TYPE_FOLLOW_NOTICE = 30
        const val MSG_TYPE_SYSTEM_NOTICE = 11
        const val MSG_TYPE_READED = 22
        const val GROUP_TYPE_PRIVATE = 6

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

    private val random = SecureRandom()
    private val wsSecKey = ByteArray(31).also { random.nextBytes(it) }
    private val aesKey = SecretKeySpec(pbkdf2Sha1(wsSecKey, PBKDF2_SALT, 5, 32), "AES")

    private var tcp: Socket? = null
    private var tcpIn: DataInputStream? = null
    private var tcpOut: DataOutputStream? = null
    private val writeLock = Any()

    @Volatile
    private var closedFlag = true
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<ByteArray>>()

    // Both reference implementations seed request ids from the
    // epoch second so they can never collide with the small
    // req ids the server itself puts on push frames.
    private val reqCounter = AtomicInteger(
        (System.currentTimeMillis() / 1000).toInt() and 0x7fffffff
    )

    var self: ImUser? = null
        private set

    /**
     * Phase 131: invoked from the reader thread for every
     * CMD 202006 push. Keep the handler trivial (signal a
     * channel); the payload carries no message content,
     * only that something new exists.
     */
    @Volatile
    var onPushNotify: ((ImPush) -> Unit)? = null

    var groups: List<ImGroupInfo> = emptyList()
        private set

    /** The one type-6 group every private message flows through. */
    var privateGroup: ImGroupInfo? = null
        private set

    suspend fun connect() {
        close()
        withContext(Dispatchers.IO) {
            val socket = Socket()
            socket.connect(InetSocketAddress("im.tieba.baidu.com", 8000), 15_000)
            socket.tcpNoDelay = true
            tcp = socket
            tcpOut = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            tcpIn = DataInputStream(BufferedInputStream(socket.getInputStream()))
            closedFlag = false
            try {
                handshake()
            } catch (e: Exception) {
                closedFlag = true
                runCatching { socket.close() }
                throw e
            }
            Thread({ readLoop() }, "im-reader").apply { isDaemon = true }.start()
        }
        login()
    }

    val isConnected: Boolean
        get() = !closedFlag && tcp != null

    /** Websocket-level heartbeat (aiotieba pings every 180s). */
    fun ping() {
        if (closedFlag) return
        runCatching { writeWsFrame(0x9, ByteArray(0)) }
    }

    fun close() {
        closedFlag = true
        val socket = tcp
        tcp = null
        tcpIn = null
        tcpOut = null
        runCatching { socket?.close() }
        failPending(ImException(-1, "私信连接已关闭"))
    }

    private fun failPending(t: Throwable) {
        val all = pending.values.toList()
        pending.clear()
        all.forEach { if (!it.isCompleted) it.completeExceptionally(t) }
    }

    // --- websocket transport (RFC 6455, client-masked frames) ---

    private fun handshake() {
        val out = tcpOut ?: throw ImException(-1, "私信未连接")
        val input = tcpIn ?: throw ImException(-1, "私信未连接")
        val key = Base64.getEncoder().encodeToString(ByteArray(16).also { random.nextBytes(it) })
        val request = buildString {
            append("GET / HTTP/1.1\r\n")
            append("Host: im.tieba.baidu.com:8000\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Key: ").append(key).append("\r\n")
            append("Sec-WebSocket-Version: 13\r\n")
            append("Sec-WebSocket-Extensions: im_version=2.3\r\n")
            append("\r\n")
        }
        out.write(request.toByteArray(Charsets.US_ASCII))
        out.flush()
        // Read the response headers byte by byte; any frame bytes
        // the buffer over-reads stay in tcpIn for the read loop.
        val head = ByteArrayOutputStream()
        val end = byteArrayOf(13, 10, 13, 10)
        var matched = 0
        while (true) {
            val b = input.read()
            if (b < 0) throw ImException(-1, "私信握手被断开")
            head.write(b)
            matched = when {
                b == end[matched].toInt() -> matched + 1
                b == 13 -> 1
                else -> 0
            }
            if (matched == 4) break
        }
        val statusLine = head.toByteArray().toString(Charsets.US_ASCII)
            .lineSequence().firstOrNull().orEmpty()
        if (!statusLine.contains("101")) {
            throw ImException(-1, "私信握手失败：$statusLine")
        }
    }

    private fun writeWsFrame(opcode: Int, payload: ByteArray) {
        val out = tcpOut ?: throw ImException(-1, "私信未连接")
        synchronized(writeLock) {
            val mask = ByteArray(4).also { random.nextBytes(it) }
            out.write(0x80 or opcode)
            val len = payload.size
            when {
                len < 126 -> out.write(0x80 or len)
                len <= 0xFFFF -> {
                    out.write(0x80 or 126)
                    out.write(len ushr 8)
                    out.write(len)
                }
                else -> {
                    out.write(0x80 or 127)
                    for (i in 7 downTo 0) out.write((len.toLong() ushr (8 * i)).toInt())
                }
            }
            out.write(mask)
            val masked = ByteArray(len) { i ->
                (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
            out.write(masked)
            out.flush()
        }
    }

    private fun readLoop() {
        val input = tcpIn ?: return
        val fragments = ByteArrayOutputStream()
        try {
            while (!closedFlag) {
                val b0 = input.read()
                if (b0 < 0) break
                val b1 = input.read()
                if (b1 < 0) break
                val fin = b0 and 0x80 != 0
                val opcode = b0 and 0x0F
                val masked = b1 and 0x80 != 0
                var len = (b1 and 0x7F).toLong()
                if (len == 126L) {
                    len = ((input.readUnsignedByte() shl 8) or input.readUnsignedByte()).toLong()
                } else if (len == 127L) {
                    len = 0
                    repeat(8) { len = (len shl 8) or input.readUnsignedByte().toLong() }
                }
                val maskKey = if (masked) ByteArray(4).also { input.readFully(it) } else null
                val payload = ByteArray(len.toInt())
                input.readFully(payload)
                if (maskKey != null) {
                    for (i in payload.indices) {
                        payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                    }
                }
                when (opcode) {
                    0x0, 0x1, 0x2 -> {
                        fragments.write(payload)
                        if (fin) {
                            val message = fragments.toByteArray()
                            fragments.reset()
                            handleFrame(message)
                        }
                    }
                    0x9 -> runCatching { writeWsFrame(0xA, payload) }
                    0x8 -> break
                    else -> Unit
                }
            }
        } catch (e: Exception) {
            // fall through to the disconnect handling below
        }
        if (!closedFlag) {
            closedFlag = true
            failPending(ImException(-1, "私信连接已断开"))
        }
    }

    // --- tieba IM protocol ---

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
        self = ImUser(
            userInfo.userId,
            userInfo.userName,
            userInfo.portrait,
            userInfo.userNameShow,
        )
        groups = data.groupInfo.map { ImGroupInfo(it.groupId, it.groupType, it.lastMsgId) }
        privateGroup = groups.firstOrNull { it.groupType == GROUP_TYPE_PRIVATE }
    }

    /** Pull messages for [cursors] (groupId -> lastMsgId), one batched request. */
    suspend fun fetchMessages(
        cursors: Map<Long, Long>,
        getType: String = "1",
    ): List<ImGroupMessages> {
        if (cursors.isEmpty()) return emptyList()
        val req = GetGroupMsgReqIdl(
            data_ = GetGroupMsgReqIdl.DataReq(
                groupMids = cursors.map { (groupId, lastMsgId) ->
                    GetGroupMsgReqIdl.DataReq.GroupLastId(
                        groupId = groupId,
                        lastMsgId = lastMsgId,
                    )
                },
                gettype = getType,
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
                            nameShow = msg.userInfo?.userNameShow ?: "",
                        ),
                        toUser = msg.toUserInfo?.let { to ->
                            ImUser(
                                userId = if (to.userId != 0L) {
                                    to.userId
                                } else {
                                    msg.toUid
                                },
                                userName = to.userName,
                                portrait = to.portrait,
                                nameShow = to.userNameShow,
                            )
                        } ?: msg.toUid.takeIf { it != 0L }?.let {
                            ImUser(it, "", "")
                        },
                    )
                },
            )
        }
    }

    suspend fun sendMessage(
        toUid: Long,
        content: String,
        recordId: Long,
        msgType: Int = MSG_TYPE_TEXT,
    ): ImSendResult {
        val req = CommitPersonalMsgReqIdl(
            data_ = CommitPersonalMsgReqIdl.DataReq(
                toUid = toUid,
                msgType = msgType,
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
        val data = res.data_
            ?: throw ImException(-1, "发送回包为空（error=${res.error?.error_code}）")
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
        if (closedFlag) throw ImException(-1, "私信未连接")
        val reqId = reqCounter.getAndIncrement()
        val deferred = CompletableDeferred<ByteArray>()
        pending[reqId] = deferred
        try {
            withContext(Dispatchers.IO) {
                writeWsFrame(0x2, buildFrame(cmd, reqId, payload, encrypt))
            }
            return withTimeout(20_000) { deferred.await() }
        } finally {
            pending.remove(reqId)
        }
    }

    private fun handleFrame(bytes: ByteArray) {
        if (bytes.size < 9) return
        val flag = bytes[0].toInt()
        val buffer = ByteBuffer.wrap(bytes)
        val cmd = buffer.getInt(1)
        val reqId = buffer.getInt(5)
        var payload = bytes.copyOfRange(9, bytes.size)
        try {
            if (flag and 0x80 != 0) payload = aes(Cipher.DECRYPT_MODE, payload)
            if (flag and 0x40 != 0) payload = gunzip(payload)
        } catch (e: Exception) {
            return
        }
        // Server pushes (CMD 202006) carry server-chosen req ids
        // that can collide with a pending request's id; aiotieba
        // and TiebaFrosted both dispatch by cmd first and never
        // let a push complete a request. Phase 131 consumes
        // them: decode and hand (groupId, msgId) to the page,
        // which pulls immediately instead of waiting to poll.
        if (cmd == CMD_PUSH_NOTIFY) {
            runCatching {
                val res = PushNotifyResIdl.ADAPTER.decode(payload)
                for (pusher in res.multiMsg) {
                    val info = pusher.data_ ?: continue
                    onPushNotify?.invoke(
                        ImPush(
                            groupId = info.groupId,
                            msgId = info.msgId,
                            groupType = info.groupType,
                            type = info.type,
                        )
                    )
                }
            }
            return
        }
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
