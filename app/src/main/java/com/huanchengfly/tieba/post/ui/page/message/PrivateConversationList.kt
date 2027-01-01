package com.huanchengfly.tieba.post.ui.page.message

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.im.ImClient
import com.huanchengfly.tieba.post.api.im.ImException
import com.huanchengfly.tieba.post.api.im.ImMessage
import com.huanchengfly.tieba.post.api.im.ImSession
import com.huanchengfly.tieba.post.api.im.ImStore
import com.huanchengfly.tieba.post.api.im.peerIdOf
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalPaneEmbedded
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource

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
    // Phase 483: keyed by account -- this tab stays
    // composed across an account switch (pager), and
    // unkeyed remember kept rendering the previous
    // account's list until the reload landed.
    var conversations by remember(account?.uid) {
        mutableStateOf(
            if (cacheHit) ImConversationCache.conversations else emptyList()
        )
    }
    var loading by remember(account?.uid) { mutableStateOf(!cacheHit) }
    var refreshing by remember(account?.uid) { mutableStateOf(false) }
    var failed by remember(account?.uid) {
        mutableStateOf<String?>(null)
    }
    // Phase 687: first load and push-triggered reloads
    // race on a fresh login; only the newest refresh may
    // land, or a stale pull overwrites the correct list.
    val refreshGeneration = remember(account?.uid) { intArrayOf(0) }
    // Phase 694: tablet two-pane. On Expanded windows the
    // list becomes the list pane and the tapped
    // conversation renders embedded beside it instead of
    // being pushed; narrower windows keep push navigation.
    // Selection is keyed by account like the list itself.
    val expanded = LocalWindowSizeClass.current
        .widthSizeClass == WindowWidthSizeClass.Expanded
    var selected by remember(account?.uid) {
        mutableStateOf<ImConversation?>(null)
    }
    fun togglePin(conv: ImConversation) {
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
        val updated = conversations.filterNot { it.peerId == conv.peerId }
        conversations = updated
        ImConversationCache.conversations = updated
        scope.launch {
            store.deleteConversation(conv.peerId, conv.latestMsgId)
        }
    }

    suspend fun refresh() {
        // Phase 483: a reload that started under one
        // account must not land in another's list/cache
        // if the user switches mid-flight.
        val refreshUid = account?.uid
        val generation = ++refreshGeneration[0]
        try {
            val list = loadImConversations(context, store)
            if (AccountUtil.getUid() != refreshUid) return
            if (generation != refreshGeneration[0]) return
            // Phase 484: self-heal the unread dot against
            // what is actually openable -- pre-484
            // group-keyed counters and counters for
            // gone/hidden conversations are pruned here.
            com.huanchengfly.tieba.post.services.MessageBadgeStore
                .reconcilePmUnread(list.map { it.peerId }.toSet())
            conversations = list
            ImConversationCache.accountUid = refreshUid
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
            // Phase 484: reconcile against the cached list
            // too, so a stuck counter heals on opening the
            // tab even when no reload happens.
            com.huanchengfly.tieba.post.services.MessageBadgeStore
                .reconcilePmUnread(
                    ImConversationCache.conversations
                        .map { it.peerId }.toSet()
                )
            loading = false
            return@LaunchedEffect
        }
        loading = true
        refresh()
        loading = false
    }

    // Phase 484: a push while the list is on screen used
    // to bump the dot without the list ever showing the
    // new message (cache-first, no reload) -- another
    // "dot but no message" shape. Reload on private-group
    // pushes; refresh() reconciles the counter after.
    LaunchedEffect(account?.uid) {
        ImSession.pushes.collect { push ->
            if (push.groupType == 0 ||
                push.groupType == ImClient.GROUP_TYPE_PRIVATE
            ) {
                refresh()
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
    Box(
        modifier = if (expanded) {
            Modifier.width(340.dp).fillMaxHeight()
        } else {
            Modifier.fillMaxSize()
        }
    ) {
    SkeletonCrossfade(
        visible = loading,
        modifier = Modifier.fillMaxSize(),
        skeleton = { RowListSkeleton(topPadding = topPadding + 8.dp) },
    ) {
        when {
            failed != null && conversations.isEmpty() ->
                failed?.let { CenterHint(text = it) }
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
                        ConversationItem(
                            conv = conv,
                            // Phase 785: two-pane renders the
                            // chat embedded, so only the
                            // push layout binds a source.
                            expandable = !expanded,
                            onClick = {
                                if (expanded) {
                                    selected = conv
                                } else {
                                    navigator.navigate(
                                        PrivateChatPageDestination(
                                            userId = conv.peerId,
                                            userName = conv.name,
                                            portrait = conv.portrait,
                                            expandSource = "msg-private",
                                        )
                                    )
                                }
                            },
                            onTogglePin = { togglePin(conv) },
                            onDelete = { deleteConversation(conv) },
                        )
                    }
                }
            }
        }
    }
    }
    if (expanded) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val conv = selected
            if (conv == null) {
                CenterHint(
                    text = stringResource(
                        id = R.string.title_private_messages
                    ),
                )
            } else {
                CompositionLocalProvider(
                    LocalPaneEmbedded provides true
                ) {
                    // Keyed by peer inside (687), so
                    // switching conversations swaps state
                    // cleanly without a navigation push.
                    PrivateChatPage(
                        userId = conv.peerId,
                        userName = conv.name,
                        portrait = conv.portrait,
                        navigator = navigator,
                    )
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
        // Phase 687: own-echo detection must recognise
        // both id spellings -- the IM login's userId and
        // the account uid -- or own messages surface as a
        // conversation with oneself after a fresh login.
        val selfIds = setOfNotNull(
            im.self?.userId?.takeIf { it != 0L },
            AccountUtil.getUid()?.toLongOrNull(),
        )
        val selfId = im.self?.userId ?: 0L
        val byPeer = mutableMapOf<Long, ImConversation>()
        val privGid = im.privateGroup?.groupId?.takeIf { it != 0L }
        if (privGid != null) {
            val groups = im.fetchMessages(mapOf(privGid to 1L))
            val cacheByPeer = mutableMapOf<Long, MutableList<ImMessage>>()
            // Phase 689: own messages now attribute to
            // their recipient peer; they backfill the own
            // store, never the peer cache (which renders
            // as the peer's side).
            val ownByPeer = mutableMapOf<Long, MutableList<ImMessage>>()
            for (group in groups) {
                for (msg in group.messages) {
                    if (msg.msgType != ImClient.MSG_TYPE_TEXT &&
                        msg.msgType != ImClient.MSG_TYPE_IMAGE &&
                        msg.msgType != ImClient.MSG_TYPE_FOLLOW_NOTICE
                    ) {
                        continue
                    }
                    // Phase 687: attribute by peerIdOf, not
                    // raw author -- system notices can carry
                    // self/no author with the real peer in
                    // the content JSON.
                    val peerId = msg.peerIdOf(selfIds)
                    if (peerId == 0L) continue
                    if (msg.user.userId == peerId) {
                        cacheByPeer.getOrPut(peerId) { mutableListOf() } += msg
                    } else if (msg.user.userId in selfIds) {
                        ownByPeer.getOrPut(peerId) { mutableListOf() } += msg
                    }
                    val isNotice =
                        msg.msgType == ImClient.MSG_TYPE_FOLLOW_NOTICE
                    val prev = byPeer[peerId]
                    // A notice never overwrites a real
                    // message's preview/sender snapshot; it
                    // only seeds a conversation that has
                    // nothing else yet.
                    if (prev != null && isNotice &&
                        prev.preview.isNotEmpty()
                    ) {
                        continue
                    }
                    if (prev == null || msg.msgId > prev.latestMsgId) {
                        // Phase 689: the peer's identity is
                        // the author on peer messages and
                        // the field-12 counterpart on own
                        // messages, so a conversation whose
                        // latest (or only) message is ours
                        // still shows the peer's name/avatar.
                        val peerUser = when {
                            msg.user.userId == peerId -> msg.user
                            msg.toUser?.userId == peerId -> msg.toUser
                            else -> null
                        }
                        byPeer[peerId] = ImConversation(
                            peerId = peerId,
                            name = peerUser?.displayName
                                ?.takeIf { it.isNotEmpty() }
                                ?: prev?.name
                                ?: peerId.toString(),
                            portrait = peerUser?.portrait
                                ?.takeIf { it.isNotEmpty() }
                                ?: prev?.portrait ?: "",
                            preview = previewOf(context, msg),
                            createTime = msg.createTime,
                            latestMsgId = msg.msgId,
                        )
                    }
                }
            }
            // Phase 687: backfill the per-peer cache and
            // snapshots from this first full pull, so
            // opening a chat after a data reset renders
            // the right sender's history immediately
            // instead of depending on the chat's own pull
            // racing the list's.
            for ((peerId, ownMessages) in ownByPeer) {
                runCatching {
                    ownMessages.forEach { own ->
                        store.saveOwnMessage(
                            peerId, own.msgId, own.content,
                            own.createTime, own.msgType,
                        )
                    }
                }
            }
            for ((peerId, peerMessages) in cacheByPeer) {
                runCatching {
                    store.savePeerMessages(peerId, peerMessages)
                }
                val conv = byPeer[peerId]
                if (conv != null && conv.name.isNotEmpty()) {
                    runCatching {
                        store.savePeerInfo(
                            peerId, conv.name, conv.portrait,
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
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
        )
    }
}

private fun previewOf(context: Context, msg: ImMessage): String =
    when (msg.msgType) {
        ImClient.MSG_TYPE_IMAGE -> context.getString(R.string.tip_im_image)
        else -> msg.content.replace('\n', ' ')
    }

/**
 * Phase 158: one conversation row. The long-press menu is the
 * home page's forum-item pattern -- a LongClickMenu (the morph
 * glass menu when the activity host is present) wrapping a
 * plain Tilt card; menu rows are DropdownImpl rows (transparent
 * background on the glass menu) that close via menuState.
 */
@Composable
private fun ConversationItem(
    conv: ImConversation,
    expandable: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val menuState = rememberMenuState()
    LongClickMenu(
        // No rectangular ripple under the card -- the press
        // feedback is the card's own Tilt (home page pattern).
        indication = null,
        shape = RoundedCornerShape(20.dp),
        menuContent = {
            MorphMenuItem(
                text = stringResource(
                    id = if (conv.pinned) {
                        R.string.menu_top_del
                    } else {
                        R.string.menu_top
                    }
                ),
                onClick = {
                    onTogglePin()
                    menuState.expanded = false
                },
            )
            MorphMenuItem(
                text = stringResource(id = R.string.title_delete),
                onClick = {
                    onDelete()
                    menuState.expanded = false
                },
            )
        },
        menuState = menuState,
        onClick = onClick,
    ) {
        MiuixCard(
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(12.dp),
            colors = hyperCardColors(),
            pressFeedbackType = rememberCardPressFeedbackType(),
            modifier = Modifier.fillMaxWidth()
                // Phase 785: card is the expansion source
                // for the pushed chat page; bound value is
                // field-for-field the pushed route (766).
                // No press-prefetch: chat history loads
                // over the shared ImSession/local store,
                // there is no request to warm.
                .then(
                    if (expandable) {
                        Modifier.tiebaNavTransitionSource(
                            route = PrivateChatPageDestination(
                                userId = conv.peerId,
                                userName = conv.name,
                                portrait = conv.portrait,
                                expandSource = "msg-private",
                            ),
                            cornerRadius = 20.dp,
                            containerColor = MiuixTheme
                                .colorScheme.surfaceContainer,
                            sourceKey = "private-${conv.peerId}",
                        )
                    } else {
                        Modifier
                    }
                ),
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
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (conv.pinned) {
                            Icon(
                                imageVector = AppIcons.PushPinIcon,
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
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme
                                    .onSurfaceVariantSummary,
                            )
                        }
                    }
                    if (conv.preview.isNotEmpty()) {
                        Text(
                            text = conv.preview,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme
                                .onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
