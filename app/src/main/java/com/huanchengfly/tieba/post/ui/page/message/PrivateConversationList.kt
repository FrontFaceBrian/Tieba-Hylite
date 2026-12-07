package com.huanchengfly.tieba.post.ui.page.message

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.api.im.ImClient
import com.huanchengfly.tieba.post.api.im.ImMessage
import com.huanchengfly.tieba.post.api.im.ImStore
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.coroutines.CancellationException
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class ImConversation(
    val peerId: Long,
    val name: String,
    val portrait: String,
    val preview: String,
    val createTime: Int,
    val latestMsgId: Long,
)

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
    var conversations by remember { mutableStateOf<List<ImConversation>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(account?.uid) {
        loading = true
        failed = null
        val bduss = AccountUtil.getBduss()
        if (account == null || bduss.isNullOrEmpty()) {
            failed = context.getString(R.string.tip_im_not_login)
            loading = false
            return@LaunchedEffect
        }
        val im = ImClient(bduss, ClientVersion.TIEBA_V12.version)
        try {
            im.connect()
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
            conversations = byPeer.values.sortedByDescending { it.latestMsgId }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = e.message
                ?: context.getString(R.string.tip_im_connect_failed)
        } finally {
            im.close()
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            failed != null -> CenterHint(text = failed!!)
            loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 120.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = MiuixTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                )
            }
            conversations.isEmpty() -> CenterHint(
                text = stringResource(id = R.string.tip_im_empty),
            )
            else -> LazyColumn(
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .debounceClickable(onClick = {
                                navigator.navigate(
                                    PrivateChatPageDestination(
                                        userId = conv.peerId,
                                        userName = conv.name,
                                        portrait = conv.portrait,
                                    )
                                )
                            })
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(
                            data = StringUtil.getAvatarUrl(conv.portrait),
                            size = 44.dp,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = conv.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (conv.createTime > 0) {
                                    Text(
                                        text = formatMsgTime(conv.createTime),
                                        fontSize = 11.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                            if (conv.preview.isNotEmpty()) {
                                Text(
                                    text = conv.preview,
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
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

private fun previewOf(context: android.content.Context, msg: ImMessage): String =
    when (msg.msgType) {
        ImClient.MSG_TYPE_IMAGE -> context.getString(R.string.tip_im_image)
        else -> msg.content.replace('\n', ' ')
    }
