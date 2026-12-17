package com.huanchengfly.tieba.post.api.chatroom

import android.util.Base64
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.CuidUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.SSLSocketFactory
import kotlin.random.Random

/**
 * Phase 289: BLCP long connection (common.lcs.baidu.com:443,
 * TLS) for forum chatroom send + realtime notify.
 *
 * Frame: "lcp\x01" + totalLen(4B BE) + headerLen(4B BE) +
 * RpcMeta protobuf header + body (LCM = protobuf RpcData,
 * business = JSON, optionally gzip). Login chain: LCM
 * token (pim generate_lcm_token) -> LCM login -> cloud
 * control login -> IM login-by-token (yields uk /
 * trigger_id / bd_uid for send). Hand-rolled varint
 * protobuf for the two small meta messages.
 */
class BlcpClient {
    data class Notify(val serviceId: Long, val methodId: Long, val payload: String)

    // Phase 292: per-instance flow (was a companion
    // static, so a previous room's client could refresh
    // the current room).
    private val _notifies =
        MutableSharedFlow<Notify>(extraBufferCapacity = 64)
    val notifies: SharedFlow<Notify> = _notifies

    var uk: Long = 0L
        private set
    var triggerId: Long = 0L
        private set
    var bdUid: Long = 0L
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = ConcurrentHashMap<Long, CompletableDeferred<Response>>()
    private var socket: java.net.Socket? = null
    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null
    @Volatile private var closed = false

    private data class Response(
        val serviceId: Long,
        val methodId: Long,
        val errorCode: Long,
        val errorText: String,
        val body: ByteArray,
    )

    suspend fun connectAndLogin() = withContext(Dispatchers.IO) {
        // Phase 292: allow a retry after a failed attempt
        // without the old reader/heartbeat leaking into
        // the new connection.
        closed = false
        heartbeatJob?.cancel()
        readerJob?.cancel()
        runCatching { socket?.close() }
        val token = fetchLcmToken()
        val sock = SSLSocketFactory.getDefault()
            .createSocket("common.lcs.baidu.com", 443)
        socket = sock
        readerJob = scope.launch { readLoop(sock) }
        // LCM login
        val corr = Random.nextLong(0, Long.MAX_VALUE)
        val lcmReq = protoMsg {
            fieldMsg(1) {
                fieldVarint(1, corr)
                fieldString(2, token)
                fieldMsg(3) {
                    fieldString(1, CuidUtils.getNewCuid())
                    fieldString(2, "android")
                    fieldString(6, CHAT_APPID.toString())
                    fieldString(7, CHAT_VERSION)
                    fieldString(8, BLCP_SDK_VERSION)
                    fieldString(9, "wifi")
                }
                fieldVarint(4, System.currentTimeMillis())
                fieldVarint(6, -1)
                fieldVarint(7, 1)
            }
        }
        val lcmRes = request(1, 1, lcmReq, corr)
        val interval = parseLcmNextInterval(lcmRes.body)
        startHeartbeat(if (interval > 0) interval else 60_000L)
        // Cloud control login (best effort)
        runCatching {
            val body = JSONObject()
                .put(
                    "params", JSONObject()
                        .put("appname", "tieba")
                        .put("sid", "")
                        .put("ua", "900_1600_android_${CHAT_VERSION}_240")
                        .put("uid", "")
                        .put("cfrom", "1008550l")
                        .put("from", "1008550l")
                        .put("network", "1_-1")
                        .put("p_sv", "32")
                        .put("mps", "")
                        .put("mpv", "1")
                        .put("c3_aid", "")
                        .put("type_id", "0")
                )
                .put(
                    "filter", JSONObject()
                        .put("aps", JSONObject().put("cpu_abi", "armeabi-v7a"))
                        .put("command", JSONObject().put("step", "0"))
                )
            request(4, 1, body.toString().toByteArray())
        }
        // IM login by token
        val imBody = JSONObject()
            .put("method", LOGIN_BY_TOKEN_METHOD)
            .put("appid", CHAT_APPID)
            .put("device_id", "android_" + CuidUtils.getNewCuid())
            .put("account_type", 1)
            .put("token", AccountUtil.getBduss() ?: "")
            .put("version", 4)
            .put("sdk_version", CHAT_SDK_VERSION)
            .put("app_version", CHAT_VERSION)
            .put("app_open_type", 0)
            .put("client_identifier", JSONObject().put("zid", "").put("version_code", "").toString())
            .put("tail", 0)
            .put("timeout", 10)
            .put("cookie", "")
            .put(
                "device_info", JSONObject()
                    .put("app_version", CHAT_VERSION)
                    .put("os_version", "32")
                    .put("platform", "android")
                    .put("appid", CHAT_APPID.toString())
                    .put("from", "1008550l")
                    .put("cfrom", "1008550l")
            )
            .put("rpc", JSONObject().put("rpc_retry_time", 0).toString())
            .put("user_type", 0)
            .put("client_logid", System.currentTimeMillis() * 1000)
        val imRes = request(2, LOGIN_BY_TOKEN_METHOD.toLong(), imBody.toString().toByteArray())
        val payload = JSONObject(String(imRes.body, Charsets.UTF_8))
        val err = payload.optInt("err_code", -1)
        if (err != 0) throw IllegalStateException("IM登录失败 err_code=$err")
        triggerId = payload.optJSONArray("trigger_id")?.optLong(0) ?: 0L
        uk = payload.optLong("uk")
        bdUid = payload.optLong("bd_uid")
    }

    suspend fun joinRoom(roomId: Long) {
        check(uk != 0L) { "实时连接未就绪" }
        val body = JSONObject()
            .put("method", 201)
            .put("mcast_id", roomId)
            .put("appid", CHAT_APPID)
            .put("uk", uk)
        val res = request(3, 201, body.toString().toByteArray())
        val payload = JSONObject(String(res.body, Charsets.UTF_8))
        val err = payload.optInt("err_code", 0)
        if (err != 0) throw IllegalStateException("加入群聊失败 err_code=$err")
    }

    suspend fun sendText(
        roomId: Long,
        fid: Long,
        text: String,
        userName: String,
        portrait: String,
    ) = sendContent(
        roomId, fid, "0",
        JSONObject().put("text", text).toString(),
        userName, portrait,
    )

    // Phase 295: image messages are content_type "1" with
    // content_body {"url": ...} (confirmed from a real
    // official-client message, 2026-12-16).
    suspend fun sendImage(
        roomId: Long,
        fid: Long,
        url: String,
        userName: String,
        portrait: String,
    ) = sendContent(
        roomId, fid, "1",
        JSONObject().put("url", url).toString(),
        userName, portrait,
    )

    private suspend fun sendContent(
        roomId: Long,
        fid: Long,
        contentType: String,
        contentBody: String,
        userName: String,
        portrait: String,
    ) {
        check(uk != 0L && bdUid != 0L) { "实时连接未就绪" }
        val bduk = userId2Bduk(bdUid)
        val nowSec = System.currentTimeMillis() / 1000
        val ext = JSONObject()
            .put(
                "main_data", JSONArray().put(
                    JSONObject()
                        .put(
                            "text", JSONObject()
                                .put("short_enable", 1)
                                .put("short_length", 5)
                                .put("short_priority", 1)
                                .put("priority", 1)
                                .put("str", userName)
                                .put("suffix", "...")
                                .put("type", "1")
                        )
                        .put("type", 1)
                )
            )
            .put("is_sys_msg", 0)
            .put("version", "")
            .put("portrait", "$portrait?t=$nowSec")
            .put("robot_role", 0)
            .put("role", 0)
            .put("send_status", 0)
            .put("from", "android")
            .put("session_id", roomId)
            .put("type", 1)
            .put("user_name", userName)
            .put("content", JSONObject())
            .put("level", 1)
            .put("forum_id", fid)
        val textObj = JSONObject()
            .put("room_id", roomId.toString())
            .put("type", "0")
            .put("to_uid", "0")
            .put("vip", "0")
            .put("name", userName)
            .put("portrait", "$portrait?t=$nowSec")
            .put("content_type", contentType)
            .put("content_body", contentBody)
            .put("src", "")
            .put("baidu_uk", bduk)
            .put("ext", ext.toString())
        val content = JSONObject().put("text", textObj.toString()).toString()
        val body = JSONObject()
            .put("method", 185)
            .put("mcast_id", roomId)
            .put("role", 3)
            .put("token", AccountUtil.getBduss() ?: "")
            .put("appid", CHAT_APPID)
            .put("uk", uk)
            .put("origin_id", triggerId)
            .put("type", 81)
            .put(
                "app_safe_ext",
                JSONObject().put("haotianjing", JSONObject().put("zid", "")).toString()
            )
            .put("content", content)
            .put("msg_key", computeMsgKey(bduk))
            .put("account_type", 1)
            .put("sdk_version", CHAT_SDK_VERSION)
            .put("client_logid", System.currentTimeMillis() * 1000)
            .put("rpc", JSONObject().put("rpc_retry_time", 0).toString())
        val res = request(3, 185, body.toString().toByteArray())
        val payload = JSONObject(String(res.body, Charsets.UTF_8))
        val err = payload.optInt("err_code", -1)
        if (err != 0) {
            throw IllegalStateException(
                "发送失败 err_code=$err ${payload.optString("msg")}"
            )
        }
    }

    fun close() {
        closed = true
        heartbeatJob?.cancel()
        readerJob?.cancel()
        runCatching { socket?.close() }
        pending.values.forEach {
            it.completeExceptionally(IllegalStateException("连接已关闭"))
        }
        pending.clear()
        socket = null
    }

    private suspend fun fetchLcmToken(): String = withContext(Dispatchers.IO) {
        val cuid = CuidUtils.getNewCuid()
        val ts = System.currentTimeMillis()
        val sign = MessageDigest.getInstance("MD5")
            .digest("$CHAT_APPID${cuid}android$ts".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val body = JSONObject()
            .put("app_id", CHAT_APPID.toString())
            .put("app_version", CHAT_VERSION)
            .put("cuid", cuid)
            .put("device_type", "android")
            .put("manufacture", "")
            .put("model_type", "")
            .put("request_id", ts.toString())
            .put("sdk_version", BLCP_SDK_VERSION)
            .put("sign", sign)
            .put("ts", ts)
            .put("user_key", "")
        val request = Request.Builder()
            .url("https://pim.baidu.com/rest/5.0/generate_lcm_token")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val text = com.huanchengfly.tieba.post.utils.HttpClients.shared.newCall(request).execute()
            .use { it.body?.string() ?: "" }
        val json = JSONObject(text)
        json.optString("token").ifEmpty {
            json.optJSONObject("data")?.optString("token") ?: ""
        }.ifEmpty {
            throw IllegalStateException(
                "LCM token 获取失败 keys=${json.keys().asSequence().joinToString(",")}"
            )
        }
    }

    private fun startHeartbeat(intervalMs: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (!closed) {
                delay(intervalMs)
                runCatching {
                    val corr = Random.nextLong(0, Long.MAX_VALUE)
                    val body = protoMsg {
                        fieldMsg(1) {
                            fieldVarint(1, corr)
                            fieldVarint(4, System.currentTimeMillis())
                        }
                    }
                    writeFrame(1, 3, body, corr)
                }
            }
        }
    }

    private suspend fun request(
        serviceId: Long,
        methodId: Long,
        body: ByteArray,
        correlationId: Long = Random.nextLong(0, Long.MAX_VALUE),
    ): Response {
        check(!closed) { "连接已关闭" }
        val deferred = CompletableDeferred<Response>()
        pending[correlationId] = deferred
        try {
            // Phase 290: socket writes off the main thread
            // (join/send are called from composition scope).
            withContext(Dispatchers.IO) {
                writeFrame(serviceId, methodId, body, correlationId)
            }
            return withTimeout(20_000) { deferred.await() }
        } finally {
            pending.remove(correlationId)
        }
    }

    private fun writeFrame(
        serviceId: Long,
        methodId: Long,
        body: ByteArray,
        correlationId: Long,
    ) {
        val header = protoMsg {
            fieldMsg(1) {
                fieldVarint(1, serviceId)
                fieldVarint(2, methodId)
                fieldVarint(3, correlationId)
                fieldVarint(4, 1)
                fieldMsg(5) {
                    fieldString(1, "CLCPReqBegin")
                    fieldVarint(2, System.currentTimeMillis())
                }
            }
            fieldVarint(4, correlationId)
            fieldVarint(9, 1)
        }
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('l'.code.toByte(), 'c'.code.toByte(), 'p'.code.toByte(), 1))
        out.write(intBE(header.size + body.size))
        out.write(intBE(header.size))
        out.write(header)
        out.write(body)
        val sock = socket ?: throw IllegalStateException("未连接")
        synchronized(sock) {
            sock.getOutputStream().write(out.toByteArray())
            sock.getOutputStream().flush()
        }
    }

    private suspend fun readLoop(sock: java.net.Socket) {
        val input = sock.getInputStream()
        try {
            val prefix = ByteArray(4)
            while (!closed && socket === sock) {
                readFully(input, prefix)
                if (prefix[0] != 'l'.code.toByte()) {
                    throw IllegalStateException("BLCP 帧头异常")
                }
                val lens = ByteArray(8)
                readFully(input, lens)
                val total = intFromBE(lens, 0)
                val headerLen = intFromBE(lens, 4)
                // Phase 292: never trust wire lengths --
                // a bad frame used to allocate a negative /
                // huge array and kill the reader silently.
                if (headerLen < 0 || total < headerLen ||
                    total > MAX_FRAME_BYTES
                ) {
                    throw IllegalStateException(
                        "BLCP 帧长度异常 total=$total header=$headerLen"
                    )
                }
                val header = ByteArray(headerLen)
                readFully(input, header)
                val body = ByteArray(total - headerLen)
                readFully(input, body)
                // One malformed frame must not kill realtime.
                runCatching { handleFrame(header, body) }
            }
        } catch (e: Exception) {
            if (!closed && socket === sock) {
                closed = true
                heartbeatJob?.cancel()
                pending.values.forEach { it.completeExceptionally(e) }
            }
        }
    }

    private fun handleFrame(header: ByteArray, rawBody: ByteArray) {
        val fields = parseProto(header)
        val compress = fields[3]?.varint ?: 0L
        val correlationId = fields[4]?.varint ?: 0L
        val body = if (compress == 1L) {
            GZIPInputStream(rawBody.inputStream()).readBytes()
        } else {
            rawBody
        }
        fields[8]?.bytes?.let { notifyBytes ->
            val meta = parseProto(notifyBytes)
            _notifies.tryEmit(
                Notify(
                    serviceId = meta[1]?.varint ?: 0L,
                    methodId = meta[2]?.varint ?: 0L,
                    payload = String(body, Charsets.UTF_8),
                )
            )
            return
        }
        val responseMeta = fields[2]?.bytes?.let { parseProto(it) }
        val response = Response(
            serviceId = responseMeta?.get(1)?.varint ?: 0L,
            methodId = responseMeta?.get(2)?.varint ?: 0L,
            errorCode = responseMeta?.get(4)?.varint ?: 0L,
            errorText = responseMeta?.get(5)?.bytes
                ?.let { String(it, Charsets.UTF_8) } ?: "",
            body = body,
        )
        pending[correlationId]?.complete(response)
    }

    private fun parseLcmNextInterval(body: ByteArray): Long {
        val rpc = parseProto(body)
        val lcmResponse = rpc[2]?.bytes?.let { parseProto(it) } ?: return 0L
        val err = lcmResponse[2]?.varint ?: 0L
        if (err != 0L) {
            val msg = lcmResponse[3]?.bytes?.let { String(it, Charsets.UTF_8) } ?: ""
            throw IllegalStateException("LCM登录失败 error_code=$err $msg")
        }
        return lcmResponse[4]?.varint ?: 0L
    }

    private fun readFully(input: InputStream, buf: ByteArray) {
        var read = 0
        while (read < buf.size) {
            val n = input.read(buf, read, buf.size - read)
            if (n < 0) throw IllegalStateException("连接断开")
            read += n
        }
    }

    private fun intBE(value: Int): ByteArray = byteArrayOf(
        (value ushr 24).toByte(),
        (value ushr 16).toByte(),
        (value ushr 8).toByte(),
        value.toByte(),
    )

    private fun intFromBE(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 24) or
            ((buf[offset + 1].toInt() and 0xFF) shl 16) or
            ((buf[offset + 2].toInt() and 0xFF) shl 8) or
            (buf[offset + 3].toInt() and 0xFF)

    private fun userId2Bduk(userId: Long): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec("AFD311832EDEEAEF".toByteArray(), "AES"),
            IvParameterSpec("2011121211143000".toByteArray()),
        )
        val encrypted = cipher.doFinal(userId.toString().toByteArray())
        return Base64.encodeToString(
            encrypted,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
    }

    private fun computeMsgKey(bduk: String): String =
        bduk + (System.currentTimeMillis() * 1000).toString() +
            Random.nextLong(Long.MIN_VALUE, Long.MAX_VALUE).toString()

    // ---- minimal protobuf ----
    private class ProtoField(val varint: Long = 0L, val bytes: ByteArray? = null)

    private fun parseProto(data: ByteArray): Map<Int, ProtoField> {
        val out = mutableMapOf<Int, ProtoField>()
        var pos = 0
        fun readVarint(): Long {
            var result = 0L
            var shift = 0
            while (pos < data.size) {
                val b = data[pos++].toInt() and 0xFF
                result = result or ((b and 0x7F).toLong() shl shift)
                if (b and 0x80 == 0) break
                shift += 7
            }
            return result
        }
        while (pos < data.size) {
            val tag = readVarint()
            val field = (tag ushr 3).toInt()
            when ((tag and 7).toInt()) {
                0 -> out[field] = ProtoField(varint = readVarint())
                2 -> {
                    val len = readVarint().toInt()
                    if (len < 0 || pos + len > data.size) return out
                    out[field] = ProtoField(
                        bytes = data.copyOfRange(pos, pos + len)
                    )
                    pos += len
                }
                5 -> if (pos + 4 > data.size) return out else pos += 4
                1 -> if (pos + 8 > data.size) return out else pos += 8
                else -> return out
            }
        }
        return out
    }

    private class ProtoBuilder {
        val out = ByteArrayOutputStream()
        fun fieldVarint(field: Int, value: Long) {
            writeVarint((field.toLong() shl 3) or 0)
            writeVarint(value)
        }
        fun fieldString(field: Int, value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            writeVarint((field.toLong() shl 3) or 2)
            writeVarint(bytes.size.toLong())
            out.write(bytes)
        }
        fun fieldMsg(field: Int, block: ProtoBuilder.() -> Unit) {
            val inner = ProtoBuilder().apply(block).out.toByteArray()
            writeVarint((field.toLong() shl 3) or 2)
            writeVarint(inner.size.toLong())
            out.write(inner)
        }
        private fun writeVarint(value: Long) {
            var v = value
            while (true) {
                val b = (v and 0x7F).toInt()
                v = v ushr 7
                if (v == 0L) {
                    out.write(b)
                    break
                }
                out.write(b or 0x80)
            }
        }
    }

    private fun protoMsg(block: ProtoBuilder.() -> Unit): ByteArray =
        ProtoBuilder().apply(block).out.toByteArray()

    companion object {
        private const val CHAT_APPID = 10773430L
        private const val CHAT_SDK_VERSION = 11250036L
        private const val CHAT_VERSION = "22.15.1.0"
        private const val BLCP_SDK_VERSION = "3460016"
        // aiotieba BlcpMethodID.LOGIN_BY_TOKEN.
        private const val LOGIN_BY_TOKEN_METHOD = 50
        private const val MAX_FRAME_BYTES = 10 * 1024 * 1024
    }
}
