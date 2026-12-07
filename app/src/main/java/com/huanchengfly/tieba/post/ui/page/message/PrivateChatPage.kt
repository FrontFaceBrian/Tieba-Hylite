package com.huanchengfly.tieba.post.ui.page.message

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.api.im.ImClient
import com.huanchengfly.tieba.post.api.im.ImException
import com.huanchengfly.tieba.post.api.im.ImGroupMessages
import com.huanchengfly.tieba.post.api.im.ImMessage
import com.huanchengfly.tieba.post.api.im.ImStore
import com.huanchengfly.tieba.post.api.im.ImUser
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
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
    val messages = remember { mutableStateListOf<ImMessage>() }
    val seenIds = remember { mutableSetOf<Long>() }
    var client by remember { mutableStateOf<ImClient?>(null) }
    var selfUser by remember { mutableStateOf<ImUser?>(null) }
    var groupId by remember { mutableStateOf(store.groupIdOf(userId)) }
    var currId by remember { mutableStateOf(0L) }
    var lastId by remember { mutableStateOf(0L) }
    var debugText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<ImStatus>(ImStatus.Connecting) }
    var sessionKey by remember { mutableIntStateOf(0) }
    var sending by remember { mutableStateOf(false) }
    val inputState = rememberTextFieldState()
    val listState = rememberLazyListState()

    fun appendMessages(incoming: List<ImMessage>) {
        // Only text and the plain-text follow notice render as
        // bubbles. The stream also carries type-22 read receipts
        // and type-11 system notices whose content is raw JSON --
        // TiebaFrosted consumes those as state, never as bubbles.
        val fresh = incoming
            .filter {
                (it.msgType == ImClient.MSG_TYPE_TEXT ||
                    it.msgType == ImClient.MSG_TYPE_FOLLOW_NOTICE) &&
                    it.content.isNotEmpty() && seenIds.add(it.msgId)
            }
            .sortedBy { it.msgId }
        if (fresh.isNotEmpty()) {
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

    LaunchedEffect(sessionKey) {
        val bduss = AccountUtil.getBduss()
        if (account == null || bduss.isNullOrEmpty()) {
            status = ImStatus.Failed(context.getString(R.string.tip_im_not_login))
            return@LaunchedEffect
        }
        // Session loop: connect, discover this peer's group,
        // poll -- and reconnect when the socket dies (the server
        // drops quiet connections; the 128.5 test hit "not
        // connected" on send after about a minute on the page).
        while (true) {
            val im = ImClient(bduss, ClientVersion.TIEBA_V12.version)
            client = im
            try {
                status = ImStatus.Connecting
                im.connect()
                selfUser = im.self
                status = ImStatus.Ready
                // All private messages flow through ONE type-6
                // group (the model TiebaFrosted uses): pull it,
                // keep only this peer's messages, and merge the
                // locally stored own messages -- the pull stream
                // never returns self-authored messages.
                val privGid = im.privateGroup?.groupId?.takeIf { it != 0L }
                    ?: store.groupIdOf(userId)
                if (privGid != 0L) groupId = privGid
                val privTop = im.groups
                    .firstOrNull { it.groupId == privGid }
                    ?.lastMsgId ?: 0L
                val selfNow = im.self
                if (selfNow != null) {
                    for (own in store.ownMessages(userId)) {
                        if (seenIds.add(own.msgId)) {
                            messages.add(
                                ImMessage(
                                    msgId = own.msgId,
                                    msgType = ImClient.MSG_TYPE_TEXT,
                                    content = own.content,
                                    createTime = own.createTime,
                                    user = selfNow,
                                )
                            )
                        }
                    }
                    messages.sortBy { it.msgId }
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
                    noteIds(all)
                    // The full-history pull returns BOTH sides'
                    // messages -- the user's own included, authored
                    // by the self uid; the bubble side is chosen
                    // by author at render time. Filtering to the
                    // peer only (the pre-128.15 code) silently
                    // dropped the user's own history.
                    appendMessages(
                        all.filter {
                            it.user.userId == userId ||
                                it.user.userId == im.self?.userId
                        }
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
                    messages.filter { it.user.userId == userId }
                        .maxByOrNull { it.msgId }?.let {
                            runCatching {
                                im.markRead(privGid, userId, it.msgId)
                            }
                        }
                }
                debugText = ""
                var ticks = 0
                while (true) {
                    delay(4_000)
                    if (!im.isConnected) throw ImException(-1, "连接已断开")
                    if (++ticks % 8 == 0) im.ping()
                    val gid = groupId
                    if (gid != 0L) {
                        val cursor = if (lastId > 0L) lastId else 1L
                        val groups = im.fetchMessages(mapOf(gid to cursor))
                        val all = groups.firstOrNull { it.groupId == gid }
                            ?.messages.orEmpty()
                        noteIds(all)
                        val fresh = all.filter {
                            it.user.userId == userId ||
                                it.user.userId == im.self?.userId
                        }
                        appendMessages(fresh)
                        all.filter { it.user.userId == userId }
                            .maxByOrNull { it.msgId }
                            ?.let { im.markRead(gid, userId, it.msgId) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                im.close()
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
    DisposableEffect(sessionKey) {
        onDispose { client?.close() }
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun send() {
        val im = client ?: return
        val self = selfUser ?: return
        val text = inputState.text.toString().trim()
        if (text.isEmpty() || sending || status != ImStatus.Ready) return
        if (!im.isConnected) {
            Toast.makeText(context, "连接已断开，正在重连，请稍后再发", Toast.LENGTH_SHORT).show()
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
                    messages.add(mine)
                }
                inputState.edit { replace(0, length, "") }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.message ?: context.getString(R.string.tip_im_send_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            } finally {
                sending = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navigator.navigateUp() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.button_back),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
                Avatar(
                    data = StringUtil.getAvatarUrl(portrait),
                    size = 32.dp,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = userName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onBackground,
                )
            }
            when (val s = status) {
                ImStatus.Connecting -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.tip_im_connecting),
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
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
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }
                ImStatus.Ready -> Unit
            }
            if (debugText.isNotEmpty()) {
                Text(
                    text = debugText,
                    fontSize = 10.sp,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
            if (status == ImStatus.Ready && messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.tip_im_empty),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(messages, key = { it.msgId }) { msg ->
                    MessageBubble(
                        msg = msg,
                        mine = msg.user.userId == selfUser?.userId,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    state = inputState,
                    label = stringResource(id = R.string.hint_im_input),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                val canSend = status == ImStatus.Ready && !sending &&
                    inputState.text.isNotBlank()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (canSend) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.surfaceContainer
                        )
                        .debounceClickable(onClick = { if (canSend) send() })
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.button_send),
                        color = if (canSend) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceContainer,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ImMessage, mine: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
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
                    text = msg.content,
                    color = if (mine) MiuixTheme.colorScheme.onPrimary
                    else MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatMsgTime(msg.createTime),
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

private fun formatMsgTime(createTime: Int): String {
    val millis = createTime * 1000L
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    val sameDay = then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "MM-dd HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}
