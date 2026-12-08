package com.huanchengfly.tieba.post.ui.page.message

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.im.ImClient
import com.huanchengfly.tieba.post.api.im.ImException
import com.huanchengfly.tieba.post.api.im.ImMessage
import com.huanchengfly.tieba.post.api.im.ImSession
import com.huanchengfly.tieba.post.api.im.ImStore
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.window.WindowListPopup

private data class ImConversation(
    val peerId: Long,
    val name: String,
    val portrait: String,
    val preview: String,
    val createTime: Int,
    val latestMsgId: Long,
    // Phase 157: pinned conversations sort to the top.
    val pinned: Boolean = false,
)

/**
 * Phase 131: process-lifetime cache for the conversation
 * list. Re-entering the messages tab used to re-login and
 * re-pull every time; now the first successful load is kept
 * and pull-to-refresh is the explicit way to update it.
 */
private object ImConversationCache {
    var accountUid: String? = null
    var conversations: List<ImConversation> = emptyList()
    var loaded: Boolean = false
}

/**
 * Phase 130: the private-message conversation list, shown as
 * the third tab of the notifications (messages) page. One IM
 * login + full-history pull of the type-6 private group,
 * grouped by counterparty: peer-authored messages attribute
 * directly; peers the user wrote to who never wrote back
 * cannot be attributed from the stream, so they are merged
 * in from the local store's peer snapshots instead.
 */
@Composable
fun PrivateConversationList(topPadding: Dp) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val store = remember { ImStore(context) }
    val scope = rememberCoroutineScope()
    val cacheHit = ImConversationCache.loaded &&
        ImConversationCache.accountUid == account?.uid
    var conversations by remember {
        mutableStateOf(
            if (cacheHit) ImConversationCache.conversations else emptyList()
        )
    }
    var loading by remember { mutableStateOf(!cacheHit) }
    var refreshing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<String?>(null) }
    // Phase 157: the long-press menu's target conversation.
    var menuPeerId by remember { mutableStateOf<Long?>(null) }

    fun togglePin(conv: ImConversation) {
        menuPeerId = null
        val updated = conversations
            .map {
                if (it.peerId == conv.peerId) {
                    it.copy(pinned = !conv.pinned)
                } else {
                    it
                }
            }
            .sortedWith(
                compareByDescending<ImConversation> { it.pinned }
                    .thenByDescending { it.latestMsgId }
            )
        conversations = updated
        ImConversationCache.conversations = updated
        scope.launch { store.setPinned(conv.peerId, !conv.pinned) }
    }

    fun deleteConversation(conv: ImConversation) {
        menuPeerId = null
        val updated = conversations.filterNot { it.peerId == conv.peerId }
        conversations = updated
        ImConversationCache.conversations = updated
        scope.launch {
            store.deleteConversation(conv.peerId, conv.latestMsgId)
        }
    }

    suspend fun refresh() {
        try {
            val list = loadImConversations(context, store)
            conversations = list
            ImConversationCache.accountUid = account?.uid
            ImConversationCache.conversations = list
            ImConversationCache.loaded = true
            failed = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = e.message
                ?: context.getString(R.string.tip_im_connect_failed)
        }
    }

    LaunchedEffect(account?.uid) {
        if (cacheHit) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        refresh()
        loading = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            failed != null && conversations.isEmpty() ->
                CenterHint(text = failed!!)
            loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 120.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                InfiniteProgressIndicator(
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    size = 36.dp,
                )
            }
            conversations.isEmpty() -> CenterHint(
                text = stringResource(id = R.string.tip_im_empty),
            )
            else -> HyperPullRefreshBox(
                isRefreshing = refreshing,
                onRefresh = {
                    scope.launch {
                        refreshing = true
                        refresh()
                        refreshing = false
                    }
                },
                topPadding = topPadding,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = topPadding + 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(conversations, key = { it.peerId }) { conv ->
                        Box {
                        MiuixCard(
                            onClick = {
                                navigator.navigate(
                                    PrivateChatPageDestination(
                                        userId = conv.peerId,
                                        userName = conv.name,
                                        portrait = conv.portrait,
                                    )
                                )
                            },
                            // Phase 157: long-press opens the
                            // pin / delete menu (popup below).
                            onLongPress = { menuPeerId = conv.peerId },
                            cornerRadius = 20.dp,
                            insideMargin = PaddingValues(12.dp),
                            colors = hyperCardColors(),
                            pressFeedbackType = PressFeedbackType.Tilt,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(conv.portrait),
                                    size = 44.dp,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = conv.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (conv.pinned) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MiuixTheme.colorScheme
                                                    .onSurfaceVariantSummary,
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        if (conv.createTime > 0) {
                                            Text(
                                                text = formatMsgTime(conv.createTime),
                                                fontSize = 11.sp,
                                                color = MiuixTheme.colorScheme
                                                    .onSurfaceVariantSummary,
                                            )
                                        }
                                    }
                                    if (conv.preview.isNotEmpty()) {
                                        Text(
                                            text = conv.preview,
                                            fontSize = 13.sp,
                                            color = MiuixTheme.colorScheme
                                                .onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        // Phase 157: the long-press menu,
                        // anchored at the card (the phase-34
                        // WindowListPopup pattern).
                        WindowListPopup(
                            show = menuPeerId == conv.peerId,
                            onDismissRequest = { menuPeerId = null },
                        ) {
                            ListPopupColumn {
                                Column {
                                    ConversationMenuRow(
                                        text = stringResource(
                                            id = if (conv.pinned) {
                                                R.string.menu_top_del
                                            } else {
                                                R.string.menu_top
                                            }
                                        ),
                                        onClick = { togglePin(conv) },
                                    )
                                    ConversationMenuRow(
                                        text = stringResource(
                                            id = R.string.title_delete
                                        ),
                                        onClick = { deleteConversation(conv) },
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun loadImConversations(
    context: Context,
    store: ImStore,
): List<ImConversation> {
    val bduss = AccountUtil.getBduss()
    if (bduss.isNullOrEmpty()) {
        throw ImException(-1, context.getString(R.string.tip_im_not_login))
    }
    // Phase 132: the app-wide ImSession connection -- no
    // per-load login, and never closed here.
    val im = ImSession.acquire(bduss)
    try {
        val selfId = im.self?.userId ?: 0L
        val byPeer = mutableMapOf<Long, ImConversation>()
        val privGid = im.privateGroup?.groupId?.takeIf { it != 0L }
        if (privGid != null) {
            val groups = im.fetchMessages(mapOf(privGid to 1L))
            for (group in groups) {
                for (msg in group.messages) {
                    if (msg.msgType != ImClient.MSG_TYPE_TEXT &&
                        msg.msgType != ImClient.MSG_TYPE_IMAGE &&
                        msg.msgType != ImClient.MSG_TYPE_FOLLOW_NOTICE
                    ) {
                        continue
                    }
                    val author = msg.user
                    if (author.userId == 0L || author.userId == selfId) continue
                    val prev = byPeer[author.userId]
                    if (prev == null || msg.msgId > prev.latestMsgId) {
                        byPeer[author.userId] = ImConversation(
                            peerId = author.userId,
                            name = author.userName,
                            portrait = author.portrait,
                            preview = previewOf(context, msg),
                            createTime = msg.createTime,
                            latestMsgId = msg.msgId,
                        )
                    }
                }
            }
        }
        for (peerId in store.knownPeerIds()) {
            if (peerId == selfId || byPeer.containsKey(peerId)) continue
            val info = store.peerInfo(peerId)
            val own = store.ownMessages(peerId).lastOrNull()
            byPeer[peerId] = ImConversation(
                peerId = peerId,
                name = info?.first?.takeIf { it.isNotEmpty() }
                    ?: peerId.toString(),
                portrait = info?.second ?: "",
                preview = own?.content ?: "",
                createTime = own?.createTime ?: 0,
                latestMsgId = own?.msgId ?: 0,
            )
        }
        // Phase 157: apply the local pin / hide flags. A
        // deleted conversation stays out while its latest
        // message is at or below the delete watermark; a
        // newer message revives it. Pinned first, then by
        // recency within each group.
        val rows = store.peerRows().associateBy { it.peerId }
        return byPeer.values
            .filter { conv ->
                val hiddenUntil = rows[conv.peerId]?.hiddenUntilMsgId ?: 0L
                hiddenUntil == 0L || conv.latestMsgId > hiddenUntil
            }
            .map { conv ->
                conv.copy(pinned = rows[conv.peerId]?.pinned == true)
            }
            .sortedWith(
                compareByDescending<ImConversation> { it.pinned }
                    .thenByDescending { it.latestMsgId }
            )
    } finally {
        // Shared ImSession connection: left open on purpose.
    }
}

@Composable
private fun CenterHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 120.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
        )
    }
}

private fun previewOf(context: Context, msg: ImMessage): String =
    when (msg.msgType) {
        ImClient.MSG_TYPE_IMAGE -> context.getString(R.string.tip_im_image)
        else -> msg.content.replace('\n', ' ')
    }

/** Phase 157: one row of the conversation long-press menu. */
@Composable
private fun ConversationMenuRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
}
