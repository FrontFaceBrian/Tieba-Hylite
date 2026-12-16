package com.huanchengfly.tieba.post.ui.page.chatroom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.api.chatroom.ChatroomApi
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.page.destinations.ChatroomPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Phase 286: forum chatroom read-only pages. Room list
 * per forum, then a polling message view (sending and
 * realtime need the BLCP connection, a later phase).
 */
@Destination
@Composable
fun ChatroomListPage(
    forumId: Long,
    forumName: String,
    navigator: DestinationsNavigator,
) {
    var rooms by remember { mutableStateOf<List<ChatroomApi.Room>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(forumId) {
        runCatching { ChatroomApi.roomList(forumId) }
            .onSuccess { rooms = it }
            .onFailure { error = it.message ?: it.toString() }
    }
    SettingsScaffold(
        title = "群聊",
        onBack = { navigator.navigateUp() },
    ) {
        when {
            error != null -> Text(
                text = "加载失败：$error",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp,
            )
            rooms == null -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) { InfiniteProgressIndicator() }
            rooms!!.isEmpty() -> Text(
                text = "${forumName}吧暂时没有群聊",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp,
            )
            else -> SettingsGroup {
                rooms!!.forEach { room ->
                    SettingsArrowRow(
                        icon = Icons.Outlined.Forum,
                        title = room.name.ifEmpty { "群聊 ${room.roomId}" },
                        summary = when {
                            room.memberCount.isNotEmpty() ->
                                "${room.memberCount} 人"
                            room.name.isEmpty() -> room.rawKeys
                            else -> null
                        },
                        onClick = {
                            navigator.navigate(
                                ChatroomPageDestination(
                                    room.roomId,
                                    room.name.ifEmpty { "群聊" },
                                )
                            )
                        },
                    )
                }
            }
        }
    }
}

@Destination
@Composable
fun ChatroomPage(
    roomId: Long,
    roomName: String,
    navigator: DestinationsNavigator,
) {
    var messages by remember { mutableStateOf<List<ChatroomApi.ChatMsg>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(roomId) {
        while (true) {
            runCatching { ChatroomApi.messages(roomId) }
                .onSuccess {
                    messages = it
                    error = null
                }
                .onFailure {
                    if (messages == null) error = it.message ?: it.toString()
                }
            delay(10_000)
        }
    }
    LaunchedEffect(messages?.size) {
        val size = messages?.size ?: 0
        if (size > 0) listState.scrollToItem(size - 1)
    }
    // Phase 287: own full-height layout -- a LazyColumn
    // inside SettingsScaffold's scrolling Column crashed
    // on entry (infinite height constraint).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val collapseRangePx = with(LocalDensity.current) {
        CollapseChromeDefaults.LargeTitleBlockHeight.toPx()
    }
    val collapseState = remember {
        CollapseScrollState(
            offsetPxProvider = {
                listState.firstVisibleItemScrollOffset.toFloat()
            },
            pastFirstItemProvider = {
                listState.firstVisibleItemIndex > 0
            },
            collapseRangePx = collapseRangePx,
            firstIndexProvider = { listState.firstVisibleItemIndex },
            itemsCountProvider = {
                listState.layoutInfo.totalItemsCount
            },
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassRecord(dualBackdrops),
        ) {
            when {
                error != null -> Text(
                    text = "加载失败：$error",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = topClearance +
                            CollapseChromeDefaults.LargeTitleBlockHeight,
                    ),
                )
                messages == null -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = topClearance +
                                CollapseChromeDefaults.LargeTitleBlockHeight,
                        ),
                    horizontalArrangement = Arrangement.Center,
                ) { InfiniteProgressIndicator() }
                messages!!.isEmpty() -> Text(
                    text = "暂无消息",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = topClearance +
                            CollapseChromeDefaults.LargeTitleBlockHeight,
                    ),
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = topClearance +
                            CollapseChromeDefaults.LargeTitleBlockHeight,
                        bottom = 24.dp,
                    ),
                ) {
                    items(messages!!, key = { it.msgId }) { msg ->
                        ChatroomMsgCard(msg)
                    }
                }
            }
        }
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = roomName,
            scrollState = collapseState,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun ChatroomMsgCard(msg: ChatroomApi.ChatMsg) {
    Card(
        pressFeedbackType = rememberCardPressFeedbackType(),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Avatar(
                data = StringUtil.getAvatarUrl(msg.portrait),
                size = Sizes.Medium,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = msg.userName.ifEmpty { "贴吧用户_${msg.userId}" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                            .format(Date(msg.createTime * 1000)),
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = msg.text,
                    fontSize = 15.sp,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
