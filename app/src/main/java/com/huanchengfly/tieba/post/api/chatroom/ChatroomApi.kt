package com.huanchengfly.tieba.post.api.chatroom

import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.CuidUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Phase 286: forum chatroom (吧群聊) read-only access.
 *
 * Two official channels, both plain HTTP:
 * - room list: POST /c/f/chat/getRoomListByFid on
 *   c.tieba.baidu.com, web-signed form (PC salt);
 * - history: POST pim.baidu.com/rest/3.0/im/
 *   fetch_mcast_msg_client, JSON body signed with an
 *   empty salt, BDUSS cookie.
 * Sending / joining / realtime need the BLCP long
 * connection -- a later phase.
 */
object ChatroomApi {
    private const val PC_SALT = "36770b1f34c9bbf2e7d1a99d2b82fa9e"
    private const val CHAT_APPID = 10773430L
    private const val CHAT_SDK_VERSION = 11250036L
    private const val CHAT_VERSION = "22.15.1.0"

    private val client =
        com.huanchengfly.tieba.post.utils.HttpClients.shared

    data class Room(
        val roomId: Long,
        val name: String,
        val memberCount: String,
        val rawKeys: String,
    )

    data class ChatMsg(
        val msgId: Long,
        val userId: Long,
        val userName: String,
        val portrait: String,
        val text: String,
        val createTime: Long,
        // Phase 294: raw content for non-text messages
        // (image/emoji structure not yet modelled).
        val rawContent: String = "",
        val imageUrl: String = "",
        val voiceUrl: String = "",
        val voiceDuration: Int = 0,
        val forwardedText: String = "",
        val forwardedTid: Long = 0L,
        val forwardedForum: String = "",
        val forwardedAuthor: String = "",
    )

    private fun sign(params: List<Pair<String, String>>, salt: String): String {
        val md5 = MessageDigest.getInstance("MD5")
        for ((k, v) in params.sortedBy { it.first }) {
            md5.update("$k=$v".toByteArray(Charsets.UTF_8))
        }
        md5.update(salt.toByteArray(Charsets.UTF_8))
        return md5.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun roomList(fid: Long): List<Room> = withContext(Dispatchers.IO) {
        val params = listOf(
            "fid" to fid.toString(),
            "_client_type" to "20",
        )
        val body = FormBody.Builder().apply {
            params.forEach { (k, v) -> add(k, v) }
            add("sign", sign(params, PC_SALT))
        }.build()
        val request = Request.Builder()
            .url("https://c.tieba.baidu.com/c/f/chat/getRoomListByFid")
            .header("Cookie", AccountUtil.getBdussCookie() ?: "")
            .post(body)
            .build()
        val text = client.newCall(request).execute().use { it.body?.string() ?: "" }
        val json = JSONObject(text)
        val code = json.optInt("error_code", -1)
        if (code != 0) {
            throw IllegalStateException(
                "error_code=$code ${json.optString("error_msg")}"
            )
        }
        val rooms = mutableListOf<Room>()
        val list = json.optJSONObject("data")?.optJSONArray("list") ?: JSONArray()
        for (i in 0 until list.length()) {
            val roomList = list.optJSONObject(i)?.optJSONArray("room_list") ?: continue
            for (j in 0 until roomList.length()) {
                val room = roomList.optJSONObject(j) ?: continue
                // Phase 287: name/member live inside
                // room_info (device-verified field layout).
                val info = room.optJSONObject("room_info")
                rooms += Room(
                    roomId = room.optLong("room_id", room.optLong("id", 0L)),
                    name = info?.optString("room_name", "")
                        ?.ifEmpty { info.optString("name", "") }
                        ?: room.optString("room_name", ""),
                    memberCount = info?.optString("member_num", "")
                        ?.ifEmpty { info.optString("member_count", "") }
                        ?: "",
                    rawKeys = info?.keys()?.asSequence()?.joinToString(",")
                        ?: room.keys().asSequence().joinToString(","),
                )
            }
        }
        rooms
    }

    private fun findNested(obj: JSONObject, key: String): String {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            if (k == key && v is String && v.isNotEmpty() &&
                !v.startsWith("{")
            ) {
                return v
            }
            val nested = when (v) {
                is JSONObject -> v
                is String -> runCatching { JSONObject(v) }.getOrNull()
                else -> null
            }
            if (nested != null) {
                val found = findNested(nested, key)
                if (found.isNotEmpty()) return found
            }
        }
        return ""
    }

    private fun findNestedObj(obj: JSONObject, key: String): JSONObject? {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            if (k == key) {
                when (v) {
                    is JSONObject -> return v
                    is String -> runCatching { JSONObject(v) }
                        .getOrNull()?.let { return it }
                }
            }
            val nested = when (v) {
                is JSONObject -> v
                is String -> runCatching { JSONObject(v) }.getOrNull()
                else -> null
            }
            if (nested != null) {
                findNestedObj(nested, key)?.let { return it }
            }
        }
        return null
    }

    suspend fun messages(roomId: Long): List<ChatMsg> = withContext(Dispatchers.IO) {
        val params = listOf(
            "appid" to CHAT_APPID.toString(),
            "mcast_id" to roomId.toString(),
            "msgid_end" to Long.MAX_VALUE.toString(),
            "count" to "-60",
            "category" to "4",
            "app_version" to CHAT_VERSION,
            "sdk_version" to CHAT_SDK_VERSION.toString(),
            "device_id" to CuidUtils.getNewCuid(),
            "timestamp" to (System.currentTimeMillis() / 1000).toString(),
        )
        val jsonBody = JSONObject().apply {
            params.forEach { (k, v) ->
                val num = v.toLongOrNull()
                if (num != null && k != "app_version" && k != "device_id") {
                    put(k, num)
                } else {
                    put(k, v)
                }
            }
            put("sign", sign(params, ""))
        }
        val request = Request.Builder()
            .url("https://pim.baidu.com/rest/3.0/im/fetch_mcast_msg_client")
            .header("Cookie", "BDUSS=${AccountUtil.getBduss() ?: ""}")
            .post(
                jsonBody.toString()
                    .toRequestBody("application/json".toMediaType())
            )
            .build()
        val text = client.newCall(request).execute().use { it.body?.string() ?: "" }
        val json = JSONObject(text)
        val code = json.optInt("err_code", -1)
        if (code != 0) {
            throw IllegalStateException(
                "err_code=$code ${json.optString("err_msg")}"
            )
        }
        val out = mutableListOf<ChatMsg>()
        val arr = json.optJSONArray("messages") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val msg = arr.optJSONObject(i) ?: continue
            var name = ""
            var portrait = ""
            var body = ""
            var imageUrl = ""
            var voiceUrl = ""
            var voiceDuration = 0
            var isSystem = false
            var forwardedText = ""
            var forwardedTid = 0L
            var forwardedForum = ""
            var forwardedAuthor = ""
            runCatching {
                val content = JSONObject(msg.optString("content", "{}"))
                val textObj = JSONObject(content.optString("text", "{}"))
                // Phase 311: type 106 is a recall/delete
                // system notice (data.msgids), not a message.
                if (textObj.optString("type") == "106") {
                    isSystem = true
                }
                name = textObj.optString("name", "")
                portrait = textObj.optString("portrait", "")
                val ext = runCatching {
                    JSONObject(textObj.optString("ext", "{}"))
                }.getOrNull()
                if (name.isEmpty()) name = ext?.optString("user_name", "") ?: ""
                if (portrait.isEmpty()) portrait = ext?.optString("portrait", "") ?: ""
                val bodyObj = runCatching {
                    JSONObject(textObj.optString("content_body", "{}"))
                }.getOrNull()
                body = bodyObj?.optString("text", "") ?: ""
                if (textObj.optString("content_type") == "1") {
                    imageUrl = bodyObj?.optString("url", "") ?: ""
                }
                // Phase 299: iOS senders nest fields
                // differently; fall back to a recursive
                // search for text/url in nested JSON.
                val ctype = textObj.optString("content_type")
                // Phase 301: voice is content_type "2",
                // body {url (mp3), format, duration (s)}
                // (confirmed from a real message).
                if (ctype == "2") {
                    voiceUrl = bodyObj?.optString("url", "") ?: ""
                    voiceDuration = bodyObj?.optInt("duration", 0) ?: 0
                } else if (ctype.isNotEmpty() && ctype != "0" &&
                    ctype != "1" && body.isEmpty()
                ) {
                    body = "[content_type=$ctype] " +
                        textObj.optString("content_body")
                }
                if (body.isEmpty() && imageUrl.isEmpty()) {
                    val showContent =
                        findNested(content, "show_content")
                    if (showContent.contains("[贴子]")) {
                        forwardedText = showContent
                        // show_content prefix is the sender name.
                        if (name.isEmpty()) {
                            name = showContent
                                .substringBefore("[贴子]")
                                .trimEnd(':', '：', ' ')
                        }
                        val info = findNestedObj(content, "thread_info")
                        if (info != null) {
                            forwardedForum = info
                                .optJSONObject("forumInfo")
                                ?.optString("name", "") ?: ""
                            forwardedAuthor = info
                                .optJSONObject("author")
                                ?.optString("nameShow", "") ?: ""
                            forwardedTid = listOf(
                                "tid", "thread_id", "id", "threadId",
                            ).firstNotNullOfOrNull { k ->
                                info.optString(k).toLongOrNull()
                                    ?.takeIf { it > 0 }
                            } ?: 0L
                        }
                    }
                    body = showContent
                    if (body.isEmpty()) {
                        body = findNested(content, "text")
                    }
                    if (body == textObj.toString()) body = ""
                    imageUrl = findNested(content, "url")
                }
                if (name.isEmpty()) {
                    name = findNested(content, "user_name")
                }
                if (name.isEmpty()) {
                    name = findNested(content, "name_show")
                }
                // Phase 316: recall notices also arrive as
                // show_content text; hide them entirely.
                if (body.contains("撤回了") &&
                    body.contains("消息")
                ) {
                    isSystem = true
                }
            }
            if (isSystem) continue
            out += ChatMsg(
                msgId = msg.optLong("msgid"),
                userId = msg.optLong("from_user"),
                userName = name,
                portrait = portrait.substringBefore("?"),
                text = body,
                imageUrl = imageUrl,
                voiceUrl = voiceUrl,
                voiceDuration = voiceDuration,
                forwardedText = forwardedText,
                forwardedTid = forwardedTid,
                forwardedForum = forwardedForum,
                forwardedAuthor = forwardedAuthor,
                rawContent = if (forwardedText.isNotEmpty() ||
                    (body.isEmpty() && imageUrl.isEmpty() &&
                        voiceUrl.isEmpty())
                ) {
                    msg.optString("content", "")
                } else {
                    ""
                },
                createTime = msg.optLong("create_time"),
            )
        }
        // Phase 292: duplicate msgids would crash the
        // LazyColumn key check; keep the first copy.
        out.distinctBy {
            if (it.msgId != 0L) it.msgId else it.hashCode()
        }.sortedBy { it.msgId }
    }
}
