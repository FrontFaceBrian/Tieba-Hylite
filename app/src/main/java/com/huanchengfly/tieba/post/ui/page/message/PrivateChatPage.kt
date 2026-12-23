package com.huanchengfly.tieba.post.ui.page.message

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.content.ClipData
import android.net.Uri
import com.huanchengfly.tieba.post.toastShort
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.im.ImClient
import com.huanchengfly.tieba.post.api.im.ImException
import com.huanchengfly.tieba.post.api.im.ImGroupMessages
import com.huanchengfly.tieba.post.api.im.ImMessage
import com.huanchengfly.tieba.post.api.im.ImSession
import com.huanchengfly.tieba.post.api.im.ImStore
import com.huanchengfly.tieba.post.api.im.diagContentTag
import com.huanchengfly.tieba.post.api.im.diagIdTag
import com.huanchengfly.tieba.post.api.im.peerIdOf
import com.huanchengfly.tieba.post.api.im.ImUser
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.clipBoardManager
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed interface ImStatus {
    data object Connecting : ImStatus
    data object Ready : ImStatus
    data class Failed(val message: String) : ImStatus
}

/**
 * Phase 128: one-to-one private chat. Opens the IM websocket,
 * resolves this peer's message group from the batched pull the
 * login makes possible, then polls the group every few seconds
 * while the page is open (server pushes are not consumed yet).
 */
@OptIn(ExperimentalFoundationApi::class)
@Destination
@Composable
fun PrivateChatPage(
    userId: Long,
    userName: String,
    portrait: String,
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    val scope = rememberCoroutineScope()
    val store = remember { ImStore(context) }
    // Phase 687: keyed by peer -- the destination slot
    // can be reused with new arguments, and unkeyed
    // state kept the previous peer's messages (and the
    // seen-id set that then swallowed this peer's).
    val messages = remember(userId) { mutableStateListOf<ImMessage>() }
    val seenIds = remember(userId) { mutableSetOf<Long>() }
    // Phase 688 (temporary diagnostic): raw stream
    // attribution lines + cache snapshot, exported by
    // long-pressing the header. Remove with the phase.
    val diagLines = remember(userId) { mutableStateListOf<String>() }
    val diagSeen = remember(userId) { mutableSetOf<String>() }
    var diagCacheInfo by remember(userId) { mutableStateOf("cache: not loaded") }
    var diagStreamSummary by remember(userId) { mutableStateOf("stream: none yet") }
    var client by remember { mutableStateOf<ImClient?>(null) }
    var selfUser by remember { mutableStateOf<ImUser?>(null) }
    // Phase 151: the store is Room-backed now (async);
    // the session loop below fills this from the login /
    // store before anything reads it.
    var groupId by remember { mutableStateOf(0L) }
    // Phase 204: while this chat is on screen its pushes
    // are not unread, and entering it clears the counter
    // the bottom-bar dot feeds on. Phase 484: keyed by
    // peer, not group (every private message shares one
    // group, so the group key suppressed other peers'
    // unreads while a chat was open and could stay set
    // when the group never resolved, leaving the counter
    // unclearable).
    androidx.compose.runtime.DisposableEffect(userId) {
        com.huanchengfly.tieba.post.services.MessageBadgeStore
            .activeChatPeerId = userId
        com.huanchengfly.tieba.post.services.MessageBadgeStore
            .clearPmUnread(userId)
        onDispose {
            if (com.huanchengfly.tieba.post.services.MessageBadgeStore
                    .activeChatPeerId == userId
            ) {
                com.huanchengfly.tieba.post.services.MessageBadgeStore
                    .activeChatPeerId = 0L
            }
        }
    }
    var currId by remember { mutableStateOf(0L) }
    var lastId by remember { mutableStateOf(0L) }
    var debugText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<ImStatus>(ImStatus.Connecting) }
    var sessionKey by remember { mutableIntStateOf(0) }
    var sending by remember { mutableStateOf(false) }
    var sendingImage by remember { mutableStateOf(false) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    val inputState = rememberTextFieldState()
    val listState = remember(userId) { androidx.compose.foundation.lazy.LazyListState() }
    // Phase 499: same follow rule as the chatroom --
    // new messages only push the list to the bottom
    // when already at the latest (or sending our own);
    // reading history is not yanked. The decision is
    // captured BEFORE appending (afterwards the last
    // visible index no longer matches the old end) and
    // consumed by the size effect below. Starts true so
    // entry lands at the bottom through the initial
    // cache/history merges.
    var followPending by remember { mutableStateOf(true) }
    var followingToBottom by remember { mutableStateOf(false) }
    val followToken = remember { intArrayOf(0) }
    fun captureFollowBeforeAppend(force: Boolean = false) {
        val lastVisible = listState.layoutInfo
            .visibleItemsInfo.lastOrNull()?.index
        followPending = force || followPending ||
            followingToBottom || messages.isEmpty() ||
            lastVisible == null ||
            lastVisible >= messages.lastIndex - 1
    }

    // Phase 687: both id spellings count as self.
    fun selfIds(): Set<Long> = setOfNotNull(
        selfUser?.userId?.takeIf { it != 0L },
        AccountUtil.getUid()?.toLongOrNull(),
    )

    // Phase 688 diagnostic: record every raw stream
    // message's attribution before any filtering, so the
    // export shows what the server actually sent versus
    // what peerIdOf decided. Accepted-for-this-peer lines
    // are kept in full; rejected ones are counted by
    // author relation/type with a few samples.
    fun recordDiag(source: String, all: List<ImMessage>) {
        val self = selfIds()
        fun relation(id: Long): String = when {
            id == 0L -> "zero"
            id == userId -> "peer"
            id in self -> "self"
            else -> "other" + diagIdTag(id)
        }
        val counts = all.groupingBy {
            "author=" + relation(it.user.userId) +
                " type=" + it.msgType +
                " peerOf=" + relation(it.peerIdOf(self))
        }.eachCount()
        diagStreamSummary = "stream[$source] total=${all.size} " +
            counts.entries.sortedBy { it.key }
                .joinToString("; ") { "${it.key} x${it.value}" }
        var rejectedSamples = 0
        for (msg in all.sortedBy { it.msgId }) {
            val accepted = msg.peerIdOf(self) == userId
            if (!accepted && rejectedSamples >= 15) continue
            if (!diagSeen.add(source + ":" + msg.msgId)) continue
            if (!accepted) rejectedSamples++
            if (diagLines.size >= 120) break
            diagLines += "[$source] msg=${diagIdTag(msg.msgId)}" +
                " type=${msg.msgType} time=${msg.createTime}" +
                " authorRel=${relation(msg.user.userId)}" +
                " peerOfRel=${relation(msg.peerIdOf(self))}" +
                " accepted=$accepted ${msg.diag}"
        }
    }

    // Phase 688 diagnostic export: header relations,
    // cache snapshot, stream summary and raw lines.
    // Ids are tags, names/text never included.
    fun exportDiag() {
        val self = selfIds()
        val left = messages.count {
            !(it.user.userId != 0L && it.user.userId in self)
        }
        val text = buildString {
            appendLine("phase688 im-diag")
            appendLine(
                "peer=" + diagIdTag(userId) +
                    " peerIsSelf=" + (userId in self) +
                    " selfTags=" + self.joinToString(",") { diagIdTag(it) } +
                    " accountUidTag=" +
                    diagIdTag(AccountUtil.getUid()?.toLongOrNull() ?: 0) +
                    " group=" + diagIdTag(groupId)
            )
            appendLine(
                "displayed=${messages.size} left=$left " +
                    "right=${messages.size - left}"
            )
            appendLine(diagCacheInfo)
            appendLine(diagStreamSummary)
            diagLines.forEach { appendLine(it) }
        }
        context.clipBoardManager.setPrimaryClip(
            ClipData.newPlainText("im-diag-688", text)
        )
        context.toastShort("688 诊断已复制，粘贴发我")
    }

    fun appendMessages(incoming: List<ImMessage>) {
        // Phase 284: persist counterpart arrivals so the
        // next entry renders from Room instantly.
        // Phase 687: attribute via peerIdOf so system
        // notices land under their real peer.
        val peerIncoming = incoming.filter {
            it.peerIdOf(selfIds()) == userId
        }
        if (peerIncoming.isNotEmpty()) {
            scope.launch { runCatching { store.savePeerMessages(userId, peerIncoming) } }
        }
        // Only text and the plain-text follow notice render as
        // bubbles. The stream also carries type-22 read receipts
        // and type-11 system notices whose content is raw JSON --
        // TiebaFrosted consumes those as state, never as bubbles.
        // Phase 688 review: enforce attribution here too,
        // not only at call sites -- appendMessages used to
        // render whatever it was handed.
        val fresh = incoming
            .filter { it.peerIdOf(selfIds()) == userId }
            .filter {
                (it.msgType == ImClient.MSG_TYPE_TEXT ||
                    it.msgType == ImClient.MSG_TYPE_IMAGE ||
                    it.msgType == ImClient.MSG_TYPE_FOLLOW_NOTICE) &&
                    it.content.isNotEmpty() && seenIds.add(it.msgId)
            }
            .sortedBy { it.msgId }
        if (fresh.isNotEmpty()) {
            captureFollowBeforeAppend()
            messages.addAll(fresh)
            messages.sortBy { it.msgId }
        }
    }

    // aiotieba cursor discipline over the whole private-group
    // stream: keep the last two msg ids and poll with the older
    // one, so the newest message is always re-fetched once
    // (dedupe happens via seenIds).
    fun noteIds(incoming: List<ImMessage>) {
        for (msg in incoming.sortedBy { it.msgId }) {
            if (msg.msgId > currId) {
                lastId = currId
                currId = msg.msgId
            }
        }
    }

    // Phase 483: keyed by account too -- switching while
    // this chat sits in the back stack must not keep the
    // old account's messages/session on return.
    LaunchedEffect(sessionKey, account?.uid, userId) {
        messages.clear()
        seenIds.clear()
        // Phase 499: fresh session lands at the bottom.
        followPending = true
        groupId = 0L
        currId = 0L
        lastId = 0L
        client = null
        selfUser = null
        val bduss = AccountUtil.getBduss()
        if (account == null || bduss.isNullOrEmpty()) {
            status = ImStatus.Failed(context.getString(R.string.tip_im_not_login))
            return@LaunchedEffect
        }
        // Phase 284: cached counterpart messages first --
        // the page is readable before the socket syncs.
        runCatching {
            val peerUser = ImUser(userId, userName, portrait)
            val cachedMessages = store.peerMessages(userId)
                .filter { seenIds.add(it.msgId) }
                .map { cached ->
                    ImMessage(
                        msgId = cached.msgId,
                        msgType = cached.msgType,
                        content = cached.content,
                        createTime = cached.createTime,
                        user = peerUser,
                    )
                }
            if (cachedMessages.isNotEmpty()) {
                captureFollowBeforeAppend()
                messages.addAll(cachedMessages)
                messages.sortBy { it.msgId }
            }
            // Phase 688 diagnostic: cache rows carry no
            // author column and render as the peer
            // unconditionally; their msgIds also occupy
            // seenIds before the stream pull, so a wrongly
            // cached row blocks the stream's own copy.
            // Export the row shapes to compare with the
            // stream lines below.
            diagCacheInfo = "cache peerRows=${cachedMessages.size} " +
                cachedMessages.take(30).joinToString("; ") {
                    "msg=" + diagIdTag(it.msgId) +
                        " type=" + it.msgType +
                        " time=" + it.createTime +
                        " content[" + diagContentTag(it.content) + "]"
                }
        }
        // Session loop: take the shared ImSession connection
        // (phase 132 -- it logs in once for the whole app),
        // pull this peer's history, then live on pushes; when
        // the shared socket dies, invalidate it and re-acquire.
        while (true) {
            try {
                status = ImStatus.Connecting
                val im = ImSession.acquire(bduss)
                client = im
                selfUser = im.self
                status = ImStatus.Ready
                // All private messages flow through ONE type-6
                // group (the model TiebaFrosted uses): pull it,
                // keep only this peer's messages, and merge the
                // locally stored own messages for this peer.
                val privGid = im.privateGroup?.groupId?.takeIf { it != 0L }
                    ?: store.groupIdOf(userId)
                if (privGid != 0L) groupId = privGid
                val privTop = im.groups
                    .firstOrNull { it.groupId == privGid }
                    ?.lastMsgId ?: 0L
                val selfNow = im.self
                if (selfNow != null) {
                    val ownMessages = store.ownMessages(userId)
                        .filter { seenIds.add(it.msgId) }
                        .map { own ->
                            ImMessage(
                                msgId = own.msgId,
                                // Phase 151: rows keep
                                // their type -- own image
                                // messages merge back too.
                                msgType = own.msgType,
                                content = own.content,
                                createTime = own.createTime,
                                user = selfNow,
                            )
                        }
                    if (ownMessages.isNotEmpty()) {
                        captureFollowBeforeAppend()
                        messages.addAll(ownMessages)
                        messages.sortBy { it.msgId }
                    }
                    diagCacheInfo += " ownRows=${ownMessages.size}" 
                }
                // ---- 128.13 pull model, settled by the
                // 128.9-128.12 device experiments: the private
                // group's GetGroupMsg is a FORWARD incremental
                // sync -- it returns messages with id greater
                // than the cursor, treats cursor 0 as "no sync
                // state" (returns nothing) and cursor == the
                // newest id as "nothing new". History therefore
                // starts from the smallest positive cursor (1);
                // if that ever returns nothing, fall back to
                // top-1, which at least anchors the newest
                // message so the lagging cursor can take over.
                // ----
                fun ingest(groups: List<ImGroupMessages>): Int {
                    val all = groups.flatMap { it.messages }
                    recordDiag("hist", all)
                    noteIds(all)
                    // Only this peer's messages may land here.
                    // The stream is ONE group for EVERY
                    // conversation, and self-authored messages
                    // carry no recipient -- accepting them (the
                    // 128.15 widening) sprayed the user's own
                    // messages into every chat. Own messages
                    // come from the per-peer local store and
                    // from in-session sends instead.
                    appendMessages(
                        all.filter { it.peerIdOf(selfIds()) == userId }
                    )
                    return groups
                        .firstOrNull { it.groupId == privGid }
                        ?.messages?.size ?: -1
                }
                var histAtOne = -1
                var histAtTopMinus = -1
                if (privGid != 0L) {
                    histAtOne = runCatching {
                        ingest(im.fetchMessages(mapOf(privGid to 1L)))
                    }.getOrDefault(-9)
                    if (histAtOne <= 0 && privTop > 1L) {
                        histAtTopMinus = runCatching {
                            ingest(
                                im.fetchMessages(
                                    mapOf(privGid to privTop - 1)
                                )
                            )
                        }.getOrDefault(-9)
                    }
                    messages.filter { it.peerIdOf(selfIds()) == userId }
                        .maxByOrNull { it.msgId }?.let {
                            runCatching {
                                im.markRead(privGid, userId, it.msgId)
                            }
                        }
                }
                debugText = ""
                // Phase 131/132: sleep until ImSession reports
                // a CMD 202006 push or a 20s safety timeout
                // fires; the timeout path doubles as the
                // keepalive ping. New messages land within
                // about a second instead of up to four.
                while (true) {
                    val pushed = withTimeoutOrNull(20_000) {
                        ImSession.pushes.first()
                    } != null
                    if (!im.isConnected) throw ImException(-1, "连接已断开")
                    if (!pushed) im.ping()
                    val gid = groupId
                    if (gid != 0L) {
                        val cursor = if (lastId > 0L) lastId else 1L
                        val groups = im.fetchMessages(mapOf(gid to cursor))
                        val all = groups.firstOrNull { it.groupId == gid }
                            ?.messages.orEmpty()
                        recordDiag("poll", all)
                        noteIds(all)
                        appendMessages(
                            all.filter {
                                it.peerIdOf(selfIds()) == userId
                            }
                        )
                        all.filter { it.peerIdOf(selfIds()) == userId }
                            .maxByOrNull { it.msgId }
                            ?.let { im.markRead(gid, userId, it.msgId) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ImSession.invalidate()
                if (status == ImStatus.Ready) {
                    // Was connected: quietly reconnect instead of
                    // dropping into an error state.
                    debugText = "连接中断，正在重连…（${e.message}）"
                    delay(3_000)
                } else {
                    status = ImStatus.Failed(
                        e.message ?: context.getString(R.string.tip_im_connect_failed)
                    )
                    return@LaunchedEffect
                }
            }
        }
    }
    // Phase 132: no dispose-close -- the connection belongs
    // to the app-wide ImSession and outlives this page.
    // Phase 130: snapshot this peer for the conversation list.
    LaunchedEffect(userId) {
        store.savePeerInfo(userId, userName, portrait)
    }
    // Phase 499: only scroll when the pre-append capture
    // said we were at the latest (or entry / own send);
    // the old unconditional scroll yanked history
    // readers to the bottom on every arrival.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && followPending) {
            followPending = false
            val token = ++followToken[0]
            followingToBottom = true
            try {
                listState.animateScrollToItem(messages.lastIndex)
            } finally {
                if (followToken[0] == token) {
                    followingToBottom = false
                }
            }
        }
    }

    fun send() {
        val im = client ?: return
        val self = selfUser ?: return
        val text = inputState.text.toString().trim()
        if (text.isEmpty() || sending || status != ImStatus.Ready) return
        if (!im.isConnected) {
            context.toastShort("连接已断开，正在重连，请稍后再发")
            return
        }
        sending = true
        scope.launch {
            try {
                val recordId = maxOf(store.lastLocalId(userId), currId * 100) + 1
                val result = im.sendMessage(userId, text, recordId)
                store.saveLocalId(userId, recordId)
                store.saveOwnMessage(
                    userId,
                    result.msgId,
                    text,
                    (System.currentTimeMillis() / 1000).toInt(),
                )
                if (result.groupId != 0L) {
                    groupId = result.groupId
                    store.saveGroup(userId, result.groupId)
                }
                val mine = ImMessage(
                    msgId = result.msgId,
                    msgType = ImClient.MSG_TYPE_TEXT,
                    content = text,
                    createTime = (System.currentTimeMillis() / 1000).toInt(),
                    user = self,
                )
                debugText = "发送回包 msgId=${result.msgId} 组=${result.groupId}"
                if (seenIds.add(result.msgId)) {
                    // Phase 499: own message always
                    // lands in view.
                    captureFollowBeforeAppend(force = true)
                    messages.add(mine)
                }
                inputState.edit { replace(0, length, "") }
            } catch (e: Exception) {
                context.toastShort(e.message ?: context.getString(R.string.tip_im_send_failed))
            } finally {
                sending = false
            }
        }
    }

    // Phase 129: image messages go through the app's existing
    // chunked uploadPicture pipeline (forumName empty, the
    // same call TiebaFrosted makes for IM), then travel as a
    // msgType-2 CommitPersonalMsg whose content is the official
    // JSON array.
    // Phase 151: own images are kept in the local store too,
    // with their type -- the pull filters self-authored
    // messages out (130.2), so without this they vanished
    // when the chat was re-entered.
    fun sendImage(uri: Uri) {
        val im = client ?: return
        val self = selfUser ?: return
        if (sendingImage || sending || status != ImStatus.Ready) return
        if (!im.isConnected) {
            context.toastShort("连接已断开，正在重连，请稍后再发")
            return
        }
        sendingImage = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val tmp = File.createTempFile("im_img_", ".jpg", context.cacheDir)
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw ImException(-1, "无法读取所选图片")
                    input.use { ins -> tmp.outputStream().use { ins.copyTo(it) } }
                    tmp
                }
                val bean = ImageUploader("")
                    .uploadImages(listOf(file.absolutePath))
                    .last()
                    .firstOrNull()
                    ?: throw ImException(-1, "图片上传失败")
                val info = bean.picInfo ?: throw ImException(-1, "图片上传失败")
                val content = buildImImageContent(
                    smallUrl = info.smallPic.picUrl,
                    bigUrl = info.bigPic.picUrl
                        .ifEmpty { info.originPic.picUrl },
                    smallSize = "${info.smallPic.width},${info.smallPic.height}",
                    bigSize = "${info.bigPic.width},${info.bigPic.height}",
                    picId = bean.picId,
                )
                val recordId = maxOf(store.lastLocalId(userId), currId * 100) + 1
                val result = im.sendMessage(
                    userId, content, recordId, ImClient.MSG_TYPE_IMAGE,
                )
                store.saveLocalId(userId, recordId)
                store.saveOwnMessage(
                    userId,
                    result.msgId,
                    content,
                    (System.currentTimeMillis() / 1000).toInt(),
                    ImClient.MSG_TYPE_IMAGE,
                )
                if (result.groupId != 0L) {
                    groupId = result.groupId
                    store.saveGroup(userId, result.groupId)
                }
                val mine = ImMessage(
                    msgId = result.msgId,
                    msgType = ImClient.MSG_TYPE_IMAGE,
                    content = content,
                    createTime = (System.currentTimeMillis() / 1000).toInt(),
                    user = self,
                )
                if (seenIds.add(result.msgId)) {
                    // Phase 499: own message always
                    // lands in view.
                    captureFollowBeforeAppend(force = true)
                    messages.add(mine)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.toastShort(e.message ?: context.getString(R.string.tip_im_send_failed))
            } finally {
                sendingImage = false
            }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        // Phase 130.1: stage the pick above the input row;
        // it only goes out when the user taps send.
        if (uri != null) pendingImageUri = uri
    }

    // Phase 129: the header floats over the message list with
    // a progressive blur edge (the house ProgressiveBlurEdge
    // sampling the Miuix recording of the list), HyperOS
    // style. The list extends under the header; its top
    // content padding keeps the first message clear of it.
    var inputHeightPx by remember { mutableIntStateOf(0) }
    val chatDensity = LocalDensity.current
    val chatBackdrops = rememberDualGlassBackdrops()
    val chatTopClearance = glassTopClearance()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .glassRecord(chatBackdrops),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = chatTopClearance + 8.dp,
                        bottom = with(chatDensity) { inputHeightPx.toDp() } + 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(messages, key = { it.msgId }) { msg ->
                        MessageBubble(
                            msg = msg,
                            mine = msg.user.userId != 0L &&
                                msg.user.userId in selfIds(),
                        )
                    }
                }
                // Phase 485: stock GlassTopAppBar (373
                // wrapper); material pinned shown so the
                // back button is always visible (no
                // float-in), avatar + name ride the
                // leading slot (ThreadPage pattern). The
                // stock progressive band replaces the
                // top ProgressiveBlurEdge.
                GlassCollapsingTopBar(
                    backdrop = chatBackdrops.miuix,
                    title = "",
                    onBack = null,
                    expandable = false,
                    alwaysShowMaterial = true,
                    modifier = Modifier.align(Alignment.TopCenter),
                    leading = {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                            // Phase 688 diagnostic trigger.
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = { exportDiag() },
                            ),
                        ) {
                            GlassTopBarIconButton(
                                onClick = {
                                    navigator.navigateUp()
                                },
                                icon = AppIcons.ArrowBackIcon,
                                contentDescription =
                                    stringResource(
                                        id = R.string.button_back,
                                    ),
                            )
                            Spacer(
                                modifier = Modifier.width(6.dp)
                            )
                            Avatar(
                                data = StringUtil
                                    .getAvatarUrl(portrait),
                                size = 32.dp,
                                contentDescription = null,
                            )
                            Spacer(
                                modifier = Modifier.width(8.dp)
                            )
                            Text(
                                text = userName,
                                style = MiuixTheme.textStyles
                                    .headline2,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme
                                    .onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = chatTopClearance),
                ) {
            when (val s = status) {
                ImStatus.Connecting -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                            size = 22.dp,
                        )
                    }
                }
                is ImStatus.Failed -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .debounceClickable(onClick = { sessionKey++ })
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${s.message} · ${stringResource(id = R.string.tip_im_retry)}",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }
                ImStatus.Ready -> Unit
            }
            if (debugText.isNotEmpty()) {
                Text(
                    text = debugText,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            // Phase 688 temporary diagnostic hint.
            Text(
                text = "688 诊断：长按顶栏头像/名字复制归属诊断",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .debounceClickable(onClick = { exportDiag() }),
            )
            if (status == ImStatus.Ready && messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.tip_im_empty),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                    )
                }
            }
                }
            }
            ProgressiveBlurEdge(
                backdrop = chatBackdrops.miuix,
                isTop = false,
                height = 96.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding(),
            )
            Column(
                modifier = Modifier
                    .onSizeChanged { inputHeightPx = it.height }
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                pendingImageUri?.let { staged ->
                    Row(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            imageUri = staged.toString(),
                            contentDescription = stringResource(id = R.string.desc_image),
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { pendingImageUri = null },
                            minWidth = 48.dp,
                            minHeight = 48.dp,
                        ) {
                            Icon(
                                imageVector = AppIcons.CloseIcon,
                                contentDescription = stringResource(id = R.string.button_cancel),
                                tint = MiuixTheme.colorScheme.onBackgroundVariant,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                IconButton(
                    onClick = {
                        if (status == ImStatus.Ready && !sendingImage) {
                            pickImageLauncher.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }
                    },
                    minWidth = 48.dp,
                    minHeight = 48.dp,
                ) {
                    Icon(
                        imageVector = AppIcons.ImageIcon,
                        contentDescription = stringResource(id = R.string.desc_image),
                        tint = if (sendingImage) {
                            MiuixTheme.colorScheme.onBackgroundVariant
                        } else {
                            MiuixTheme.colorScheme.onBackground
                        },
                    )
                }
                // Phase 294: Miuix glass capsule input,
                // same as the chatroom page.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = chatBackdrops.miuix,
                            shape = G2Capsule,
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputState.text.isEmpty()) {
                        Text(
                            text = stringResource(
                                id = R.string.hint_im_input
                            ),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme
                                .onSurfaceVariantSummary,
                        )
                    }
                    BasicTextField(
                        state = inputState,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MiuixTheme.textStyles.body2.copy(
                            color = MiuixTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(
                            MiuixTheme.colorScheme.primary
                        ),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val canSend = status == ImStatus.Ready && !sending &&
                    !sendingImage &&
                    (inputState.text.isNotBlank() || pendingImageUri != null)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (canSend) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.surfaceContainer
                        )
                        .debounceClickable(onClick = {
                            if (canSend) {
                                // A staged image takes the send
                                // tap on its own (any typed text
                                // stays for the next tap), so the
                                // two send paths never race for
                                // record ids.
                                val staged = pendingImageUri
                                if (staged != null) {
                                    pendingImageUri = null
                                    sendImage(staged)
                                } else {
                                    send()
                                }
                            }
                        })
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.button_send),
                        color = if (canSend) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceContainer,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ImMessage, mine: Boolean) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            val image = if (msg.msgType == ImClient.MSG_TYPE_IMAGE) {
                parseImImage(msg.content)
            } else {
                null
            }
            if (image != null) {
                AsyncImage(
                    imageUri = image.src.ifEmpty { image.bigSrc },
                    contentDescription = stringResource(id = R.string.desc_image),
                    modifier = Modifier
                        .debounceClickable(onClick = {
                            openImImageViewer(context, image)
                        })
                        .width(200.dp)
                        .aspectRatio(
                            if (image.width > 0 && image.height > 0) {
                                image.width.toFloat() / image.height
                            } else {
                                4f / 3f
                            }
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (mine) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.surfaceContainer
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (msg.msgType == ImClient.MSG_TYPE_IMAGE) {
                            stringResource(id = R.string.tip_im_image)
                        } else {
                            msg.content
                        },
                        color = if (mine) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body2,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatMsgTime(msg.createTime),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

private data class ImImageItem(
    val src: String,
    val bigSrc: String,
    val width: Int,
    val height: Int,
)

/**
 * Phase 129: msgType-2 image payloads are a JSON array whose
 * first item carries src (small) / big_src (large) / bsize /
 * big_size / picId -- the official client's shape, mirrored
 * from TiebaFrosted's ImImagePayload.
 */
private fun parseImImage(content: String): ImImageItem? = runCatching {
    val item = JSONArray(content).optJSONObject(0) ?: return null
    val src = item.optString("src")
    val bigSrc = item.optString("big_src")
    if (src.isEmpty() && bigSrc.isEmpty()) return null
    val size = item.optString("bsize").split(",")
    ImImageItem(
        src = src,
        bigSrc = bigSrc,
        width = size.getOrNull(0)?.trim()?.toIntOrNull() ?: 0,
        height = size.getOrNull(1)?.trim()?.toIntOrNull() ?: 0,
    )
}.getOrNull()

/** Phase 130.1: tap an image bubble to view it in the app's
 * shared photo viewer (the same one feed pictures open). */
private fun openImImageViewer(context: android.content.Context, image: ImImageItem) {
    val url = image.bigSrc.ifEmpty { image.src }
    context.goToActivity<PhotoViewActivity> {
        putExtra(
            PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA,
            PhotoViewData(
                picItems = listOf(
                    PicItem(
                        picId = "",
                        picIndex = 0,
                        url = url,
                        originUrl = url,
                        showOriginBtn = false,
                        originSize = 0,
                    )
                ),
                index = 0,
            ),
        )
    }
}

private fun buildImImageContent(
    smallUrl: String,
    bigUrl: String,
    smallSize: String,
    bigSize: String,
    picId: String?,
): String {
    val item = JSONObject()
    item.put("bsize", smallSize)
    item.put("big_src", bigUrl)
    item.put("type", "3")
    item.put("src", smallUrl)
    picId?.toLongOrNull()?.let { item.put("picId", it) }
    item.put("big_size", bigSize)
    return JSONArray().put(item).toString()
}

fun formatMsgTime(createTime: Int): String {
    val millis = createTime * 1000L
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    val sameDay = then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "MM-dd HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}
