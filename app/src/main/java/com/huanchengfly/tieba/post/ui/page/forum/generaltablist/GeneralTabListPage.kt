package com.huanchengfly.tieba.post.ui.page.forum.generaltablist
import com.huanchengfly.tieba.post.ui.common.stableItemKeys
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.horizontalFadingEdge
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import top.yukonga.miuix.kmp.basic.PullToRefreshState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.FrsTabInfo
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.LocalForumSeedColorArgb
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.models.ThreadItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsibleTopThreadSection
import com.huanchengfly.tieba.post.ui.widgets.compose.TopThreadEntry
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import androidx.compose.foundation.layout.PaddingValues
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

@Composable
fun GeneralTabListPage(
    forumId: Long,
    forumName: String,
    navTabInfo: FrsTabInfo,
    viewModel: GeneralTabListViewModel = pageViewModel(),
    // Phase 39: extra top inset so the first card clears the
    // floating glass tab bar on the forum page.
    topPadding: Dp = 0.dp,
    // Phase 440/448: refresh indicator offset, split from
    // topPadding; see ForumThreadListPage (both styles
    // since 454). Null keeps the topPadding offset.
    refreshTopPadding: Dp? = null,
    // Phase 443: see ForumThreadListPage.
    pullToRefreshState: PullToRefreshState? = null,
    // Phase 494: see ForumThreadListPage.
    suppressPullIndicator: Boolean = false,
    // Phase 40: hoisted so the forum page can follow this list's
    // scroll offset for the collapsing header.
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    // Phase 464: forum head-image seed for the thread page.
    val forumSeedArgb = LocalForumSeedColorArgb.current
    val coroutineScope = rememberCoroutineScope()

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(
            GeneralTabListUiIntent.FirstLoad(
                forumId = forumId,
                forumName = forumName,
                navTabInfo = navTabInfo,
                sortType = navTabInfo.sort_menu.firstOrNull()?.source_id ?: -1,
            )
        )
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::currentPage,
        initial = 1
    )
    // Phase 96: same delivery gate as ForumThreadListPage -- the
    // list must not compose until the ViewModel's retained state
    // has been delivered once, or the restored scroll position is
    // clamped to zero by an empty first layout.
    val threadListSnapshot by produceState<Pair<Boolean, ImmutableList<ThreadItemData>>>(
        initialValue = Pair(false, persistentListOf<ThreadItemData>()),
        key1 = viewModel
    ) {
        viewModel.uiState
            .map { Pair(true, it.threadList) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val dataDelivered = threadListSnapshot.first
    val threadList = threadListSnapshot.second
    val sortType by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::sortType,
        initial = -1
    )

    onGlobalEvent<GeneralTabListUiEvent.BackToTop> {
        lazyListState.animateScrollToItem(0)
    }
    onGlobalEvent<GeneralTabListUiEvent.Refresh> { event ->
        viewModel.send(
            GeneralTabListUiIntent.Refresh(
                forumId = forumId,
                forumName = forumName,
                navTabInfo = navTabInfo,
                sortType = event.sortType.takeIf { it >= 0 } ?: sortType,
            )
        )
    }
    viewModel.onEvent<GeneralTabListUiEvent.AgreeFail> {
        coroutineScope.launch {
            val snackbarResult = AppToast.showSnackbar(
                message = context.getString(
                    R.string.snackbar_agree_fail,
                    it.errorCode,
                    it.errorMsg
                ),
                actionLabel = context.getString(R.string.button_retry)
            )
            if (snackbarResult == SnackbarResult.ActionPerformed) {
                viewModel.send(
                    GeneralTabListUiIntent.Agree(
                        threadId = it.threadId,
                        postId = it.postId,
                        hasAgree = it.hasAgree,
                    )
                )
            }
        }
    }

    // Phase 261: all skeleton-backed screens use the same
    // shared reveal transition.
    var hasLoadedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(threadList.isNotEmpty()) {
        if (threadList.isNotEmpty()) hasLoadedOnce = true
    }
    val skeletonVisible = !dataDelivered || (threadList.isEmpty() && !hasLoadedOnce)
    SkeletonCrossfade(
        visible = skeletonVisible,
        modifier = Modifier.fillMaxSize(),
        skeleton = {
            ThreadListSkeleton(
                topPadding = topPadding,
                modifier = Modifier.fillMaxSize(),
            )
        },
    ) {
        HyperPullRefreshBox(
            isRefreshing = isRefreshing && threadList.isNotEmpty() &&
                !suppressPullIndicator,
            onRefresh = {
                viewModel.send(
                    GeneralTabListUiIntent.Refresh(
                        forumId = forumId,
                        forumName = forumName,
                        navTabInfo = navTabInfo,
                        sortType = sortType,
                    )
                )
            },
            modifier = Modifier
                .fillMaxSize(),
            topPadding = refreshTopPadding ?: topPadding,
            pullToRefreshState = pullToRefreshState,
        ) {
            // Phase 369: true full-height -- the sub-tab row
            // is the list's first item (below), not a pinned
            // row above it. Pinned, it ignored topPadding and
            // hid under the forum header while the list
            // repeated the full clearance underneath it.
            if (!dataDelivered) {
                // Phase 96: hold the list's slot until the retained
                // state arrives (see threadListSnapshot above).
                Box(modifier = Modifier.fillMaxSize())
            } else LoadMoreLayout(
                        isLoading = isLoadingMore,
                        onLoadMore = {
                            viewModel.send(
                                GeneralTabListUiIntent.LoadMore(
                                    forumId = forumId,
                                    forumName = forumName,
                                    navTabInfo = navTabInfo,
                                    currentPage = currentPage,
                                    lastThreadId = threadList.lastOrNull()?.thread?.get { id } ?: 0,
                                    sortType = sortType,
                                )
                            )
                        },
                        loadEnd = !hasMore,
                        lazyListState = lazyListState,
                        isEmpty = threadList.isEmpty(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ThreadList(
                            subTabList = navTabInfo.sub_tab_list,
                            topPadding = topPadding,
                            state = lazyListState,
                            items = threadList,
                            onItemClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        threadInfo = it,
                                        forumSeedColor = forumSeedArgb,
                                        expandSource = "forum-generaltab"
                                    )
                                )
                            },
                            onItemReplyClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        scrollToReply = true,
                                        forumSeedColor = forumSeedArgb
                                    )
                                )
                            },
                            onAgree = { threadInfo ->
                                viewModel.send(
                                    GeneralTabListUiIntent.Agree(
                                        threadId = threadInfo.id,
                                        postId = threadInfo.firstPostId,
                                        hasAgree = threadInfo.agree?.hasAgree ?: 0,
                                    )
                                )
                            },
                            onUserClicked = {
                                navigator.navigate(UserProfilePageDestination(it.id))
                            },
                            onPinnedItemClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        threadInfo = it,
                                        forumSeedColor = forumSeedArgb,
                                        expandSource = "generaltab-top"
                                    )
                                )
                            }
                        )
            }
        }
    }
}
private enum class ItemType { PlainText, SingleMedia, MultiMedia, Video }

@Composable
private fun ThreadList(
    state: androidx.compose.foundation.lazy.LazyListState,
    subTabList: List<com.huanchengfly.tieba.post.api.models.protos.TabMenu> = emptyList(),
    topPadding: Dp = 0.dp,
    items: ImmutableList<ThreadItemData>,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onUserClicked: (User) -> Unit,
    // Phase 784: see ForumThreadListPage pinned rows.
    onPinnedItemClicked: (ThreadInfo) -> Unit = onItemClicked,
) {
    val windowSizeClass = LocalWindowSizeClass.current
    // Phase 695: Expanded two-column rows, same as
    // ForumThreadListPage; narrower windows unchanged.
    val twoColumn = windowSizeClass.widthSizeClass ==
        WindowWidthSizeClass.Expanded
    // Phase 463: pinned entries fold into one
    // collapsed-by-default section (see
    // ForumThreadListPage); regular order is unchanged.
    val forumSeedArgb = LocalForumSeedColorArgb.current
    val topEntries = items.filter { it.thread.get { isTop } == 1 }.map { data ->
        val item = data.thread.get()
        TopThreadEntry(
            title = item.title.takeUnless { it.isBlank() } ?: item.abstractText,
            type = stringResource(id = R.string.content_top),
            blocked = data.blocked,
            onClick = { onPinnedItemClicked(item) },
            sourceRoute = ThreadPageDestination(
                threadId = item.threadId,
                forumId = item.forumId,
                forumSeedColor = forumSeedArgb,
                expandSource = "generaltab-top",
            ),
            sourceKey = "thread-generaltab-top-${item.threadId}",
            onPressPrefetch = {
                PbPageRepository.prefetch(item.threadId, item.forumId)
            },
        )
    }
    val regularItems = items.filter { it.thread.get { isTop } != 1 }
    val regularRows = if (twoColumn) regularItems.chunked(2) else emptyList()
    // Phase 781: stable keys (no index prefix).
    val regularKeys = remember(regularItems) {
        stableItemKeys(regularItems.map { it.thread.get { id } })
    }
    val rowKeys = remember(regularRows) {
        stableItemKeys(regularRows.map { row ->
            "${row[0].thread.get { id }}_" +
                "${row.getOrNull(1)?.thread?.get { id } ?: 0}"
        })
    }
    MyLazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            // Phase 447: shared overlay header room (see
            // ForumThreadListPage).
            top = topPadding,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (subTabList.isNotEmpty()) {
            item(key = "sub_tabs", contentType = "sub_tabs") {
                val subTabRowState = rememberLazyListState()
                LazyRow(
                    state = subTabRowState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                        .horizontalFadingEdge(
                            fadeStart = subTabRowState.canScrollBackward,
                            fadeEnd = subTabRowState.canScrollForward,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = subTabList,
                        key = { it.class_id },
                        contentType = { "SubTabChip" }
                    ) { menu ->
                        Chip(
                            text = menu.class_name,
                            invertColor = false,
                            neutral = true,
                            onClick = { }
                        )
                    }
                }
            }
        }
        if (topEntries.isNotEmpty()) {
            item(key = "TopSection", contentType = "TopSection") {
                CollapsibleTopThreadSection(
                    entries = topEntries,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (twoColumn) {
            itemsIndexed(
                items = regularRows,
                key = { index, _ -> rowKeys[index] },
                contentType = { _, _ -> "ThreadRowPair" }
            ) { _, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    row.forEach { data ->
                        Box(modifier = Modifier.weight(1f)) {
                            ThreadCardItem(
                                data = data,
                                onItemClicked = onItemClicked,
                                onItemReplyClicked = onItemReplyClicked,
                                onAgree = onAgree,
                                onUserClicked = onUserClicked,
                            )
                        }
                    }
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(
                items = regularItems,
                key = { index, _ -> regularKeys[index] },
                contentType = { _, (holder) ->
                    val (item) = holder
                    if (item.media.isNotEmpty())
                        if (item.media.size == 1) ItemType.SingleMedia else ItemType.MultiMedia
                    else if (item.videoInfo != null)
                        ItemType.Video
                    else ItemType.PlainText
                }
            ) { _, data ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    ThreadCardItem(
                        data = data,
                        onItemClicked = onItemClicked,
                        onItemReplyClicked = onItemReplyClicked,
                        onAgree = onAgree,
                        onUserClicked = onUserClicked,
                    )
                }
            }
        }
    }
}

/**
 * Phase 695: one regular thread card, shared by the
 * single-column list and the Expanded two-column rows
 * (see ForumThreadListPage).
 */
@Composable
private fun ThreadCardItem(
    data: ThreadItemData,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onUserClicked: (User) -> Unit,
) {
    val (holder, blocked) = data
    BlockableContent(
        blocked = blocked,
        blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread), style = MiuixTheme.textStyles.footnote1) }) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp),
    ) {
        MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
                // Phase 778: press-prefetch the thread page.
                .onPressPrefetch {
                    PbPageRepository.prefetch(
                        holder.get { threadId },
                        holder.get { forumId },
                    )
                }
                .tiebaNavTransitionSource(
                    route = ThreadPageDestination(
                        threadId = holder.get { threadId },
                        forumId = holder.get { forumId },
                        forumSeedColor = LocalForumSeedColorArgb.current,
                        expandSource = "forum-generaltab",
                    ),
                    cornerRadius = 16.dp,
                    containerColor = MiuixTheme.colorScheme.surfaceContainer,
                    sourceKey = "thread-${holder.get { threadId }}",
                ),
            insideMargin = PaddingValues(0.dp),
            colors = hyperCardColors(),
        ) {
            FeedCard(
                item = holder,
                onClick = onItemClicked,
                onClickReply = onItemReplyClicked,
                onAgree = onAgree,
                onClickUser = onUserClicked,
            )
        }
    }
}
