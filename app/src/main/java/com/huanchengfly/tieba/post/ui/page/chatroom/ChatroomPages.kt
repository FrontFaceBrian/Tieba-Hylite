package com.huanchengfly.tieba.post.ui.page.chatroom

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.media.MediaPlayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.components.ImageUploader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import com.huanchengfly.tieba.post.utils.EmoticonManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.huanchengfly.tieba.post.api.chatroom.BlcpClient
import com.huanchengfly.tieba.post.api.chatroom.ChatroomApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextField
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.page.destinations.ChatroomPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.ChatroomListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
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
// Phase 308: in-memory cache so re-entering the channel
// list shows instantly and refreshes silently.
private object ChatroomListCache {
    val rooms = mutableMapOf<Long, List<ChatroomApi.Room>>()
    val previews = mutableMapOf<Long, Map<Long, String>>()
    val fetchedAt = mutableMapOf<Long, Long>()
}

@Destination
@Composable
fun ChatroomListPage(
    forumId: Long,
    forumName: String,
    navigator: DestinationsNavigator,
) {
    var rooms by remember {
        mutableStateOf(ChatroomListCache.rooms[forumId])
    }
    var error by remember { mutableStateOf<String?>(null) }
    // Phase 294: latest-message preview per channel.
    var previews by remember {
        mutableStateOf(
            ChatroomListCache.previews[forumId] ?: emptyMap()
        )
    }
    LaunchedEffect(forumId) {
        // Fresh cache (<30s): skip the network entirely so
        // bouncing in and out does not refetch every preview.
        val cachedAt = ChatroomListCache.fetchedAt[forumId] ?: 0L
        if (rooms != null &&
            System.currentTimeMillis() - cachedAt < 30_000L
        ) {
            return@LaunchedEffect
        }
        runCatching { ChatroomApi.roomList(forumId) }
            .onSuccess { list ->
                rooms = list
                error = null
                ChatroomListCache.rooms[forumId] = list
                ChatroomListCache.fetchedAt[forumId] =
                    System.currentTimeMillis()
                // Drop previews of channels that no longer exist.
                val roomIds = list.map { it.roomId }.toSet()
                previews = previews.filterKeys { it in roomIds }
                ChatroomListCache.previews[forumId] = previews
                list.forEach { room ->
                    launch {
                        runCatching {
                            ChatroomApi.messages(room.roomId)
                                .lastOrNull()
                        }.getOrNull()?.let { last ->
                            val preview = buildString {
                                if (last.userName.isNotEmpty()) {
                                    append(last.userName)
                                    append(": ")
                                }
                                append(
                                    last.text.ifEmpty {
                                        if (last.imageUrl.isNotEmpty()) {
                                            "[图片]"
                                        } else if (
                                            last.voiceUrl.isNotEmpty()
                                        ) {
                                            "[语音]"
                                        } else {
                                            "[表情]"
                                        }
                                    }
                                )
                            }
                            previews = previews + (room.roomId to preview)
                            ChatroomListCache.previews[forumId] =
                                previews
                        }
                    }
                }
            }
            .onFailure {
                if (rooms == null) {
                    error = it.message ?: it.toString()
                }
            }
    }
    SettingsScaffold(
        title = "聊天频道",
        onBack = { navigator.navigateUp() },
    ) {
        // Phase 491: skeleton -> list through the shared
        // condense crossfade (490) instead of a direct
        // when-switch; fill = false, the host is
        // SettingsScaffold's scrolling column.
        SkeletonCrossfade(
            visible = rooms == null && error == null,
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-20).dp),
            fill = false,
            skeleton = { ChatroomListSkeleton() },
        ) {
        when {
            error != null -> Text(
                text = "加载失败：$error",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
            )
            rooms == null -> Spacer(modifier = Modifier.height(1.dp))
            rooms!!.isEmpty() -> Text(
                text = "${forumName}吧暂时没有聊天频道",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
            )
            else -> Column {
                rooms!!.forEach { room ->
                    Card(
                        cornerRadius = 20.dp,
                        colors = hyperCardColors(),
                        pressFeedbackType =
                            rememberCardPressFeedbackType(),
                        insideMargin = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = remember {
                                    MutableInteractionSource()
                                },
                                indication = null,
                            ) {
                                navigator.navigate(
                                    ChatroomPageDestination(
                                        room.roomId,
                                        room.name.ifEmpty { "聊天频道" },
                                        forumId,
                                    )
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        MiuixTheme.colorScheme
                                            .surfaceContainer,
                                        RoundedCornerShape(50),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                top.yukonga.miuix.kmp.basic.Icon(
                                    imageVector = AppIcons.ChatBubbleIcon,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.name.ifEmpty {
                                        "聊天频道 ${room.roomId}"
                                    },
                                    style = MiuixTheme.textStyles.headline2,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = previews[room.roomId]
                                        ?: if (room.memberCount.isNotEmpty()) {
                                            "${room.memberCount} 人"
                                        } else {
                                            " "
                                        },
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
        }
    }
}

@Destination
@Composable
fun ChatroomPage(
    roomId: Long,
    roomName: String,
    forumId: Long,
    navigator: DestinationsNavigator,
) {
    var messages by remember { mutableStateOf<List<ChatroomApi.ChatMsg>?>(null) }
    var resolvedNames by remember {
        mutableStateOf<Map<Long, Pair<String, String>>>(emptyMap())
    }
    LaunchedEffect(messages) {
        val missing = messages.orEmpty()
            .filter { it.portrait.isEmpty() && it.userId > 0 }
            .map { it.userId }.distinct()
            .filter { it !in resolvedNames }
        missing.forEach { uid ->
            runCatching {
                com.huanchengfly.tieba.post.api.TiebaApi
                    .getInstance()
                    .getUserInfoFlow(uid, null, null)
                    .collect { resp ->
                        val user = resp.data_?.user
                        if (user != null) {
                            resolvedNames = resolvedNames + (uid to
                                (user.nameShow to user.portrait))
                        }
                    }
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    // Phase 499: follow-to-bottom state. followPending is
    // captured in refresh() BEFORE the new list replaces
    // the old one (afterwards the anchored item's index
    // has already shifted), and consumed by the effect
    // keyed on the newest msgId below.
    var followPending by remember { mutableStateOf(false) }
    var followingToBottom by remember { mutableStateOf(false) }
    val followToken = remember { intArrayOf(0) }
    val scope = rememberCoroutineScope()
    val account = LocalAccount.current
    val inputState = rememberTextFieldState()
    var sending by remember { mutableStateOf(false) }
    var blcpError by remember { mutableStateOf<String?>(null) }
    // Phase 292: sending before login+join finished used
    // uk/bdUid = 0 and failed; gate the button on ready.
    var blcpReady by remember { mutableStateOf(false) }
    var sheetShow by remember { mutableStateOf(false) }
    // Phase 299: only messages arriving after first load
    // animate in; history renders plain.
    val seenMsgIds = remember { mutableSetOf<Long>() }
    var firstLoadDone by remember { mutableStateOf(false) }
    var sheetEmoticons by remember { mutableStateOf(false) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) pendingImageUri = uri }
    val blcp = remember { BlcpClient() }
    val refreshMutex = remember { Mutex() }
    suspend fun refresh(forceFollow: Boolean = false) {
        // Serialize poll / push / post-send refreshes so a
        // slow older fetch cannot overwrite a newer list.
        refreshMutex.withLock {
            runCatching { ChatroomApi.messages(roomId) }
                .onSuccess {
                    if (!firstLoadDone) {
                        seenMsgIds += it.map { m -> m.msgId }
                        firstLoadDone = true
                    }
                    // Phase 499: decide follow BEFORE
                    // replacing the list. The fetch is
                    // capped at the latest 60 (count=-60),
                    // so once the room is full the list
                    // size never changes and the old
                    // size-keyed effect (292) never ran
                    // again -- new messages landed below
                    // the fold. reverseLayout puts the
                    // newest at index 0, so "at the
                    // latest" is the bottom-most visible
                    // item being index 0 (tolerate 1: the
                    // newest just slipped below the fold).
                    // Own sends force the follow.
                    val prevNewestId =
                        messages?.lastOrNull()?.msgId
                    val newNewestId = it.lastOrNull()?.msgId
                    if (forceFollow) {
                        followPending = true
                    } else if (newNewestId != null &&
                        newNewestId != prevNewestId
                    ) {
                        val firstVisible = listState.layoutInfo
                            .visibleItemsInfo.firstOrNull()?.index
                        followPending = followPending ||
                            followingToBottom ||
                            firstVisible == null ||
                            firstVisible <= 1
                    }
                    messages = it
                    error = null
                }
                .onFailure {
                    if (messages == null) {
                        error = it.message ?: it.toString()
                    }
                }
        }
    }
    suspend fun connectBlcp() {
        blcpReady = false
        var lastError: Exception? = null
        repeat(2) { attempt ->
            try {
                blcp.connectAndLogin()
                blcp.joinRoom(roomId)
                blcpReady = true
                blcpError = null
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt == 0) delay(1_500)
            }
        }
        blcpError = lastError?.message ?: lastError.toString()
    }
    fun sendCurrent(onDone: () -> Unit = {}) {
        val text = inputState.text.toString().trim()
        val staged = pendingImageUri
        if (text.isEmpty() && staged == null) return
        if (!blcpReady || sending) return
        sending = true
        scope.launch {
            runCatching {
                if (staged != null) {
                    val file = withContext(Dispatchers.IO) {
                        val tmp = File.createTempFile(
                            "chat_img_", ".jpg", context.cacheDir,
                        )
                        val input = context.contentResolver
                            .openInputStream(staged)
                            ?: throw IllegalStateException(
                                "无法读取所选图片"
                            )
                        input.use { ins ->
                            tmp.outputStream().use { ins.copyTo(it) }
                        }
                        tmp
                    }
                    val bean = ImageUploader("")
                        .uploadImages(listOf(file.absolutePath))
                        .last()
                        .firstOrNull()
                        ?: throw IllegalStateException("图片上传失败")
                    val info = bean.picInfo
                        ?: throw IllegalStateException("图片上传失败")
                    blcp.sendImage(
                        roomId = roomId,
                        fid = forumId,
                        url = info.originPic.picUrl
                            .ifEmpty { info.bigPic.picUrl },
                        userName = account?.nameShow
                            ?: account?.name ?: "",
                        portrait = account?.portrait ?: "",
                    )
                    pendingImageUri = null
                }
                if (text.isNotEmpty()) blcp.sendText(
                    roomId = roomId,
                    fid = forumId,
                    text = text,
                    userName = account?.nameShow
                        ?: account?.name ?: "",
                    portrait = account?.portrait ?: "",
                )
            }.onSuccess {
                inputState.edit { replace(0, length, "") }
                // Phase 499: own message always lands in
                // view, even if reading history.
                refresh(forceFollow = true)
                onDone()
            }.onFailure {
                blcpError = it.message ?: it.toString()
            }
            sending = false
        }
    }
    LaunchedEffect(roomId) {
        refresh()
        // Phase 289: BLCP realtime -- join the room and
        // refetch on any push; slow poll stays as backup.
        scope.launch { connectBlcp() }
        scope.launch {
            blcp.notifies.collect { refresh() }
        }
        while (true) {
            delay(30_000)
            refresh()
        }
    }
    DisposableEffect(roomId) {
        onDispose { blcp.close() }
    }
    // Phase 499: keyed on the newest msgId, not the list
    // size (capped at 60, see refresh). The follow
    // decision was captured before the list was replaced;
    // reading history leaves followPending false and the
    // list is not yanked. Animating to index 0 pushes
    // the old messages up and reveals the new one.
    LaunchedEffect(messages?.lastOrNull()?.msgId) {
        if (followPending && !messages.isNullOrEmpty()) {
            followPending = false
            val token = ++followToken[0]
            followingToBottom = true
            try {
                listState.animateScrollToItem(0)
            } finally {
                if (followToken[0] == token) {
                    followingToBottom = false
                }
            }
        }
    }
    // Phase 287: own full-height layout -- a LazyColumn
    // inside SettingsScaffold's scrolling Column crashed
    // on entry (infinite height constraint).
    val dualBackdrops = rememberDualGlassBackdrops()
    val voicePlayer = remember { MediaPlayer() }
    var playingVoiceId by remember { mutableStateOf(0L) }
    var pausedVoiceId by remember { mutableStateOf(0L) }
    DisposableEffect(Unit) {
        onDispose { voicePlayer.release() }
    }
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassRecord(dualBackdrops),
        ) {
            // Phase 491: first load (spinner) -> messages
            // through the shared condense crossfade (490)
            // instead of a direct when-switch.
            SkeletonCrossfade(
                visible = messages == null && error == null,
                modifier = Modifier.fillMaxSize(),
                skeleton = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = topClearance + 8.dp,
                            ),
                        horizontalArrangement = Arrangement.Center,
                    ) { InfiniteProgressIndicator() }
                },
            ) {
            when {
                error != null -> Text(
                    text = "加载失败：$error",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = topClearance + 8.dp,
                    ),
                )
                messages == null -> Spacer(
                    modifier = Modifier.height(1.dp)
                )
                messages!!.isEmpty() -> Text(
                    text = "暂无消息",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = topClearance + 8.dp,
                    ),
                )
                else -> LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 96.dp,
                        bottom = topClearance + 8.dp,
                    ),
                ) {
                    items(
                        messages!!.asReversed(),
                        key = { it.msgId },
                    ) { msg ->
                        val animateIn = firstLoadDone &&
                            msg.msgId !in seenMsgIds
                        var shown by remember(msg.msgId) {
                            mutableStateOf(!animateIn)
                        }
                        LaunchedEffect(msg.msgId) {
                            shown = true
                            seenMsgIds += msg.msgId
                        }
                        AnimatedVisibility(
                            visible = shown,
                            enter = fadeIn() + slideInVertically {
                                it / 2
                            },
                        ) {
                        ChatroomMsgCard(
                            voicePlayer = voicePlayer,
                            playingVoiceId = playingVoiceId,
                            onPlayingVoiceChange = {
                                playingVoiceId = it
                            },
                            pausedVoiceId = pausedVoiceId,
                            onPausedVoiceChange = {
                                pausedVoiceId = it
                            },
                            msg = if (resolvedNames
                                    .containsKey(msg.userId)
                            ) {
                                msg.copy(
                                    userName = msg.userName.ifEmpty {
                                        resolvedNames
                                            .getValue(msg.userId).first
                                    },
                                    portrait = msg.portrait.ifEmpty {
                                        resolvedNames
                                            .getValue(msg.userId).second
                                    },
                                )
                            } else {
                                msg
                            },
                            isSelf = msg.userId.toString() ==
                                LocalAccount.current?.uid,
                            onThreadClick = {
                                if (msg.forwardedTid > 0) {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            msg.forwardedTid,
                                        )
                                    )
                                }
                            },
                        )
                        }
                    }
                }
            }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (blcpError != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "实时连接失败：$blcpError",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme
                            .onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "重试",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            scope.launch { connectBlcp() }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            pendingImageUri?.let { staged ->
                Row(
                    modifier = Modifier.padding(
                        start = 12.dp, end = 12.dp, bottom = 8.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        imageUri = staged.toString(),
                        contentDescription = "待发送图片",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MiuixTheme.colorScheme.surfaceContainer
                            ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "取消",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            pendingImageUri = null
                        },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(
                    horizontal = 12.dp, vertical = 10.dp,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = dualBackdrops.miuix,
                            shape = G2Capsule,
                        )
                        .clickable {
                            sheetEmoticons = true
                            sheetShow = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    top.yukonga.miuix.kmp.basic.Icon(
                        imageVector = AppIcons.SentimentSatisfiedAltIcon,
                        contentDescription = "表情",
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
                // Phase 293: Miuix glass capsule input.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = dualBackdrops.miuix,
                            shape = G2Capsule,
                        )
                        .clickable {
                            sheetEmoticons = false
                            sheetShow = true
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputState.text.isEmpty()) {
                        Text(
                            text = "输入消息…",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme
                                .onSurfaceVariantSummary,
                        )
                    }
                    if (inputState.text.isNotEmpty()) {
                        Text(
                            text = inputState.text.toString(),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = dualBackdrops.miuix,
                            shape = G2Capsule,
                        )
                        .clickable {
                            if (blcpReady && !sending) {
                                pickImageLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts
                                            .PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    top.yukonga.miuix.kmp.basic.Icon(
                        imageVector = AppIcons.ImageIcon,
                        contentDescription = "图片",
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
                Button(
                    cornerRadius = 100.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(
                        horizontal = 18.dp,
                        vertical = 10.dp,
                    ),
                    enabled = blcpReady && !sending &&
                        (inputState.text.isNotBlank() ||
                            pendingImageUri != null),
                    onClick = { sendCurrent() },
                ) {
                    Text(
                        text = when {
                            sending -> "发送中"
                            !blcpReady -> "发送"
                            else -> "发送"
                        },
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
        // Phase 485: stock GlassTopAppBar (373 wrapper),
        // progressive-blur band, no solid bar and no
        // large title (293/322 rules kept); material
        // pinned shown so the back button is always
        // visible, room name rides the leading slot.
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = "",
            onBack = null,
            expandable = false,
            alwaysShowMaterial = true,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassTopBarIconButton(
                        onClick = { navigator.navigateUp() },
                        icon = AppIcons.ArrowBackIcon,
                        contentDescription = "返回",
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = roomName,
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme
                            .onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        )
        // Phase 297: tapping the capsule or the emoticon
        // button opens a Miuix GlassBottomSheet for text /
        // emoticon input (replaces the inline panel).
        if (sheetShow) {
            MiuixScaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { _ ->
                GlassBottomSheet(
                    show = sheetShow,
                    renderInRootScaffold = false,
                    onDismissRequest = { sheetShow = false },
                    // Phase 572: 关闭模糊 -- opaque sheet.
                    backdrop = rememberBlurGatedBackdrop(dualBackdrops.miuix),
                    insideMargin = DpSize(16.dp, 12.dp),
                ) { _ ->
                    LaunchedEffect(sheetEmoticons) {
                        if (!sheetEmoticons) {
                            delay(120)
                            runCatching { sheetFocus.requestFocus() }
                            keyboardController?.show()
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(bottom = 12.dp),
                    ) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(G2Capsule)
                                    .background(
                                        MiuixTheme.colorScheme
                                            .surfaceContainer
                                    )
                                    .clickable {
                                        sheetEmoticons =
                                            !sheetEmoticons
                                        if (sheetEmoticons) {
                                            keyboardController?.hide()
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                top.yukonga.miuix.kmp.basic.Icon(
                                    imageVector = AppIcons.SentimentSatisfiedAltIcon,
                                    contentDescription = "表情",
                                    tint = MiuixTheme.colorScheme
                                        .onSurface,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(G2Capsule)
                                    .background(
                                        MiuixTheme.colorScheme
                                            .surfaceContainer
                                    )
                                    .padding(
                                        horizontal = 18.dp,
                                        vertical = 14.dp,
                                    ),
                                contentAlignment =
                                    Alignment.CenterStart,
                            ) {
                                if (inputState.text.isEmpty()) {
                                    Text(
                                        text = "输入消息…",
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme
                                            .onSurfaceVariantSummary,
                                    )
                                }
                                BasicTextField(
                                    state = inputState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(sheetFocus),
                                    textStyle = MiuixTheme.textStyles.body2.copy(
                                        color = MiuixTheme.colorScheme
                                            .onSurface,
                                    ),
                                    cursorBrush = SolidColor(
                                        MiuixTheme.colorScheme.primary
                                    ),
                                )
                            }
                            Button(
                                cornerRadius = 100.dp,
                                colors = ButtonDefaults
                                    .buttonColorsPrimary(),
                                insideMargin = PaddingValues(
                                    horizontal = 18.dp,
                                    vertical = 10.dp,
                                ),
                                enabled = blcpReady && !sending &&
                                    (inputState.text.isNotBlank() ||
                                        pendingImageUri != null),
                                onClick = {
                                    sendCurrent {
                                        sheetShow = false
                                    }
                                },
                            ) {
                                Text(
                                    text = when {
                                        sending -> "发送中"
                                        !blcpReady -> "发送"
                                        else -> "发送"
                                    },
                                    style = MiuixTheme.textStyles.button,
                                )
                            }
                        }
                        if (sheetEmoticons) {
                            val emoticons = remember {
                                EmoticonManager.getAllEmoticon()
                                    .filter { it.name.isNotEmpty() }
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(44.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(272.dp)
                                    .padding(top = 12.dp),
                            ) {
                                gridItems(emoticons) { emoticon ->
                                    Image(
                                        painter =
                                            rememberDrawablePainter(
                                                drawable =
                                                    EmoticonManager
                                                        .getEmoticonDrawable(
                                                            LocalContext
                                                                .current,
                                                            emoticon.id,
                                                        )
                                            ),
                                        contentDescription =
                                            emoticon.name,
                                        contentScale =
                                            ContentScale.Fit,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .padding(6.dp)
                                            .clickable {
                                                inputState.edit {
                                                    replace(
                                                        selection.start,
                                                        selection.end,
                                                        "#(${emoticon.name})",
                                                    )
                                                }
                                            },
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

@Composable
private fun ChatroomMsgCard(
    voicePlayer: MediaPlayer,
    playingVoiceId: Long,
    onPlayingVoiceChange: (Long) -> Unit,
    pausedVoiceId: Long,
    onPausedVoiceChange: (Long) -> Unit,
    msg: ChatroomApi.ChatMsg,
    isSelf: Boolean,
    onThreadClick: () -> Unit = {},
) {
    // Phase 288: avatar + bubble, own messages mirrored
    // to the right in the primary colour (private-chat
    // style).
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSelf) {
            Arrangement.End
        } else {
            Arrangement.Start
        },
        verticalAlignment = Alignment.Top,
    ) {
        if (!isSelf) {
            Box {
                Avatar(
                    data = StringUtil.getAvatarUrl(msg.portrait),
                    size = Sizes.Small,
                    contentDescription = null,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (isSelf) {
                Alignment.End
            } else {
                Alignment.Start
            },
        ) {
            if (!isSelf) {
                Text(
                    text = msg.userName.ifEmpty { "贴吧用户_${msg.userId}" },
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .then(
                        if (msg.imageUrl.isNotEmpty() &&
                            msg.voiceUrl.isEmpty()
                        ) {
                            Modifier
                        } else {
                            Modifier.background(
                        color = if (isSelf) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.surfaceContainer
                        },
                        shape = RoundedCornerShape(
                            topStart = if (isSelf) 18.dp else 4.dp,
                            topEnd = if (isSelf) 4.dp else 18.dp,
                            bottomStart = 18.dp,
                            bottomEnd = 18.dp,
                            ),
                            )
                        }
                    )
                    .then(
                        if (msg.imageUrl.isNotEmpty() &&
                            msg.voiceUrl.isEmpty()
                        ) {
                            Modifier
                        } else {
                            Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 10.dp,
                            )
                        }
                    ),
            ) {
                if (msg.forwardedText.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 200.dp)
                            .clickable { onThreadClick() },
                    ) {
                        Text(
                            text = msg.forwardedText
                                .substringAfter("[贴子]"),
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelf) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                        )
                    }
                } else if (msg.voiceUrl.isNotEmpty()) {
                    val playing = playingVoiceId == msg.msgId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .widthIn(min = 110.dp)
                            .clickable {
                                if (playing) {
                                    runCatching { voicePlayer.pause() }
                                    onPlayingVoiceChange(0L)
                                    onPausedVoiceChange(msg.msgId)
                                } else if (pausedVoiceId == msg.msgId) {
                                    // Resume instead of restarting.
                                    runCatching { voicePlayer.start() }
                                        .onSuccess {
                                            onPausedVoiceChange(0L)
                                            onPlayingVoiceChange(msg.msgId)
                                        }
                                } else {
                                    onPausedVoiceChange(0L)
                                    runCatching {
                                        voicePlayer.reset()
                                        voicePlayer.setDataSource(
                                            msg.voiceUrl
                                        )
                                        voicePlayer.setOnPreparedListener {
                                            it.start()
                                            onPlayingVoiceChange(msg.msgId)
                                        }
                                        voicePlayer.setOnCompletionListener {
                                            onPlayingVoiceChange(0L)
                                            onPausedVoiceChange(0L)
                                        }
                                        voicePlayer.setOnErrorListener { _, _, _ ->
                                            onPlayingVoiceChange(0L)
                                            onPausedVoiceChange(0L)
                                            true
                                        }
                                        voicePlayer.prepareAsync()
                                    }.onFailure {
                                        onPlayingVoiceChange(0L)
                                    }
                                }
                            },
                    ) {
                        top.yukonga.miuix.kmp.basic.Icon(
                            imageVector = if (playing) {
                                AppIcons.PauseIcon
                            } else {
                                AppIcons.PlayArrowIcon
                            },
                            contentDescription = "播放语音",
                            tint = if (isSelf) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.primary
                            },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (msg.voiceDuration > 0) {
                                "${msg.voiceDuration}″"
                            } else {
                                "--"
                            },
                            style = MiuixTheme.textStyles.body2,
                            color = if (isSelf) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                        )
                    }
                } else if (msg.imageUrl.isNotEmpty()) {
                    AsyncImage(
                        imageUri = msg.imageUrl,
                        contentDescription = "图片",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else EmoticonText(
                    text = msg.text.ifEmpty {
                        "[非文本消息] " + msg.rawContent.take(300)
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = if (isSelf) {
                        MiuixTheme.colorScheme.onPrimary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    },
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                    .format(Date(msg.createTime * 1000)),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (isSelf) {
            Spacer(modifier = Modifier.width(8.dp))
            Box {
                Avatar(
                    data = StringUtil.getAvatarUrl(msg.portrait),
                    size = Sizes.Small,
                    contentDescription = null,
                )
            }
        }
    }
}
