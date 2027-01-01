package com.huanchengfly.tieba.post.ui.page.forum.threadlist
import com.huanchengfly.tieba.post.ui.common.stableItemKeys
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import top.yukonga.miuix.kmp.basic.PullToRefreshState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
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
import com.huanchengfly.tieba.post.ui.page.destinations.ForumRuleDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.forum.getSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsibleTopThreadSection
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.TopThreadEntry
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import androidx.compose.foundation.layout.PaddingValues
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

private fun getFirstLoadIntent(
    context: Context,
    forumName: String,
    isGood: Boolean = false,
    isHot: Boolean = false,
): ForumThreadListUiIntent {
    return if (isGood) ForumThreadListUiIntent.Refresh(forumName, -1, 0)
    else if (isHot) ForumThreadListUiIntent.FirstLoad(forumName, -1, null)
    else ForumThreadListUiIntent.FirstLoad(forumName, getSortType(context, forumName), null)
}

private fun getRefreshIntent(
    context: Context,
    forumName: String,
    isGood: Boolean = false,
    sortType: Int = getSortType(context, forumName),
    goodClassifyId: Int? = if (isGood) 0 else null,
    isHot: Boolean = false,
): ForumThreadListUiIntent {
    return if (isGood) ForumThreadListUiIntent.Refresh(forumName, -1, goodClassifyId)
    else if (isHot) ForumThreadListUiIntent.Refresh(forumName, -1, null)
    else ForumThreadListUiIntent.Refresh(forumName, sortType, null)
}

private fun getLoadMoreIntent(
    context: Context,
    forumId: Long,
    forumName: String,
    page: Int,
    threadListIds: List<Long>,
    isGood: Boolean = false,
    isHot: Boolean = false,
): ForumThreadListUiIntent {
    return if (isGood) ForumThreadListUiIntent.LoadMore(forumId, forumName, page, threadListIds, 0)
    else if (isHot) ForumThreadListUiIntent.LoadMore(forumId, forumName, page, threadListIds, -1)
    else ForumThreadListUiIntent.LoadMore(
        forumId,
        forumName,
        page,
        threadListIds,
        getSortType(context, forumName)
    )
}

private enum class ItemType {
    PlainText, SingleMedia, MultiMedia, Video
}

@Composable
private fun ThreadList(
    state: LazyListState,
    topPadding: Dp = 0.dp,
    items: ImmutableList<ThreadItemData>,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    // Phase 784: pinned rows push their own expandSource
    // marker, distinct from regular cards, so the bound
    // source never collides with a regular card of the
    // same thread.
    onPinnedItemClicked: (ThreadInfo) -> Unit = onItemClicked,
    forumId: Long = 0L,
    forumRuleTitle: String? = null,
    onOpenForumRule: (() -> Unit)? = null,
    onOriginThreadClicked: (OriginThreadInfo) -> Unit = {},
    onUserClicked: (User) -> Unit = {},
) {
    val windowSizeClass = LocalWindowSizeClass.current
    // Phase 695: Expanded windows lay regular threads
    // out two per row at full width instead of the old
    // centred half-width single column; the pinned /
    // forum-rule section stays one full-width row and
    // narrower windows are unchanged.
    val twoColumn = windowSizeClass.widthSizeClass ==
        WindowWidthSizeClass.Expanded
    // Phase 463: forum-rule and pinned entries fold into
    // one collapsed-by-default section above the regular
    // threads; regular order is unchanged.
    val forumSeedArgb = LocalForumSeedColorArgb.current
    val topEntries = buildList {
        if (!forumRuleTitle.isNullOrEmpty()) {
            add(
                TopThreadEntry(
                    title = forumRuleTitle,
                    type = stringResource(id = R.string.desc_forum_rule),
                    onClick = { onOpenForumRule?.invoke() },
                    // Phase 784: rule row expands into the
                    // rule page (a real route, not an
                    // in-page fold).
                    sourceRoute = ForumRuleDetailPageDestination(
                        forumId,
                        expandSource = "forum-rule",
                    ),
                    sourceKey = "forum-rule-$forumId",
                )
            )
        }
        items.filter { it.thread.get { isTop } == 1 }.forEach { data ->
            val item = data.thread.get()
            add(
                TopThreadEntry(
                    title = item.title.takeUnless { it.isBlank() } ?: item.abstractText,
                    type = stringResource(id = R.string.content_top),
                    blocked = data.blocked,
                    onClick = { onPinnedItemClicked(item) },
                    sourceRoute = ThreadPageDestination(
                        threadId = item.threadId,
                        forumId = item.forumId,
                        forumSeedColor = forumSeedArgb,
                        expandSource = "forum-top",
                    ),
                    sourceKey = "thread-forum-top-${item.threadId}",
                    onPressPrefetch = {
                        PbPageRepository.prefetch(item.threadId, item.forumId)
                    },
                )
            )
        }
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
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            // Phase 447: the shared overlay header (both
            // styles) sits above this padding; topPadding
            // leaves its room plus the tab plate gap.
            top = topPadding,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
    ) {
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
                                onOriginThreadClicked = onOriginThreadClicked,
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
                        onOriginThreadClicked = onOriginThreadClicked,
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
 * so both keep the exact BlockableContent + card
 * structure and callbacks.
 */
@Composable
private fun ThreadCardItem(
    data: ThreadItemData,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onOriginThreadClicked: (OriginThreadInfo) -> Unit,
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
            // Phase 761: component-expansion source; the
            // bound route must equal the pushed route
            // (threadInfo is transient, not part of equals).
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
                        expandSource = "forum-threadlist",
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
                onClickOriginThread = onOriginThreadClicked,
                onClickUser = onUserClicked
            )
        }
    }
}

@Composable
fun ForumThreadListPage(
    forumId: Long,
    forumName: String,
    isGood: Boolean = false,
    isHot: Boolean = false,
    viewModel: ForumThreadListViewModel = if (isGood) pageViewModel<GoodThreadListViewModel>() else if (isHot) pageViewModel<HotThreadListViewModel>() else pageViewModel<LatestThreadListViewModel>(),
    lazyListState: LazyListState = rememberLazyListState(),
    // Phase 39: extra top inset so the first card clears the
    // floating glass tab bar on the forum page.
    topPadding: Dp = 0.dp,
    // Phase 440/448: refresh indicator offset, split from
    // topPadding (skeleton / first-card clearance). Flat
    // style passes the header's rest top inset so the
    // indicator fills the blank that opens above the
    // header while pulling (its height tracks the pull
    // push), instead of landing on the banner under the
    // overlay header or down by the first card (both
    // styles since 454). Null keeps topPadding offset.
    refreshTopPadding: Dp? = null,
    // Phase 443/446: hoisted pull state so the forum
    // page's tab plate can follow the stock pull push
    // (the 443 reserve was removed in 446).
    pullToRefreshState: PullToRefreshState? = null,
    // Phase 494: a pull that starts on the forum header /
    // tab plate refreshes through the outer box; suppress
    // this box's programmatic indicator while that runs,
    // or both headers push the content twice.
    suppressPullIndicator: Boolean = false,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    // Phase 464: forum head-image seed for the thread page.
    val forumSeedArgb = LocalForumSeedColorArgb.current

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(getFirstLoadIntent(context, forumName, isGood, isHot))
        viewModel.initialized = true
    }
    onGlobalEvent<ForumThreadListUiEvent.Refresh>(
        filter = { it.isGood == isGood && it.isHot == isHot },
    ) {
        // Phase 218: the essence classify picker lives in
        // the forum page's tab strip now and arrives via
        // this event; an event without a classify (the
        // latest tab's sort picker) keeps the current one.
        viewModel.send(
            getRefreshIntent(
                context,
                forumName,
                isGood,
                it.sortType,
                goodClassifyId = if (isGood) it.goodClassifyId ?: viewModel.uiState.value.goodClassifyId else null,
                isHot = isHot
            )
        )
    }
    onGlobalEvent<ForumThreadListUiEvent.BackToTop>(
        filter = { it.isGood == isGood && it.isHot == isHot },
    ) {
        lazyListState.animateScrollToItem(0)
    }
    viewModel.onEvent<ForumThreadListUiEvent.AgreeFail> {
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
                ForumThreadListUiIntent.Agree(
                    it.threadId,
                    it.postId,
                    it.hasAgree
                )
            )
        }
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::currentPage,
        initial = 1
    )
    val forumRuleTitle by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::forumRuleTitle,
        initial = null
    )
    // Phase 96: the list data is read through a single produceState
    // that also reports whether the ViewModel's retained state has
    // been delivered at least once. The list below must not compose
    // before that delivery: on returning from a thread page, the
    // restored LazyListState would otherwise be laid out against
    // the initial empty list for a frame or two, and the layout
    // clamps its scroll position to zero -- the original app's
    // occasional "back to the top of the forum" bug.
    val threadListSnapshot by produceState<Triple<Boolean, ImmutableList<ThreadItemData>, ImmutableList<Long>>>(
        initialValue = Triple(
            false,
            persistentListOf<ThreadItemData>(),
            persistentListOf<Long>()
        ),
        key1 = viewModel
    ) {
        viewModel.uiState
            .map { Triple(true, it.threadList, it.threadListIds) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val dataDelivered = threadListSnapshot.first
    val threadList = threadListSnapshot.second
    val threadListIds = threadListSnapshot.third
    val goodClassifyId by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::goodClassifyId,
        initial = null
    )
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
            onRefresh = { viewModel.send(getRefreshIntent(context, forumName, isGood, isHot = isHot)) },
            modifier = Modifier.fillMaxSize(),
            topPadding = refreshTopPadding ?: topPadding,
            pullToRefreshState = pullToRefreshState,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (dataDelivered && !(threadList.isEmpty() && isRefreshing)) {
                    LoadMoreLayout(
                        isLoading = isLoadingMore,
                        onLoadMore = {
                            viewModel.send(
                                getLoadMoreIntent(
                                    context,
                                    forumId,
                                    forumName,
                                    currentPage,
                                    threadListIds,
                                    isGood,
                                    isHot
                                )
                            )
                        },
                        loadEnd = !hasMore,
                        lazyListState = lazyListState,
                        isEmpty = threadList.isEmpty(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ThreadList(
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
                                        expandSource = "forum-threadlist"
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
                            onAgree = {
                                viewModel.send(
                                    ForumThreadListUiIntent.Agree(
                                        it.threadId,
                                        it.firstPostId,
                                        it.agree?.hasAgree ?: 0
                                    )
                                )
                            },
                            onPinnedItemClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        threadInfo = it,
                                        forumSeedColor = forumSeedArgb,
                                        expandSource = "forum-top"
                                    )
                                )
                            },
                            forumId = forumId,
                            forumRuleTitle = forumRuleTitle,
                            onOpenForumRule = {
                                navigator.navigate(
                                    ForumRuleDetailPageDestination(
                                        forumId,
                                        expandSource = "forum-rule"
                                    )
                                )
                            },
                            onOriginThreadClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        threadId = it.tid.toLong(),
                                        forumId = it.fid,
                                        // Origin thread may belong
                                        // to another forum.
                                        forumSeedColor = if (it.fid == forumId) {
                                            forumSeedArgb
                                        } else {
                                            0L
                                        },
                                    )
                                )
                            },
                            onUserClicked = {
                                navigator.navigate(UserProfilePageDestination(it.id))
                            }
                        )
                    }
                }
            }
        }
    }
}
