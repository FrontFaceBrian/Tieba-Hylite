package com.huanchengfly.tieba.post.ui.page.main.explore.concern
import com.huanchengfly.tieba.post.ui.common.stableItemKeys
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.api.models.protos.userLike.ConcernData
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

// Phase 708: process-level scroll holder, same as
// HotPage 683 / PersonalizedPage. The saveable slot
// inside two nested pagers is occasionally dropped
// across thread navigation, returning to the top.
private object ConcernScrollState {
    var firstVisibleItemIndex = 0
    var firstVisibleItemScrollOffset = 0
}

@Composable
fun ConcernPage(
    topPadding: Dp = 0.dp,
    viewModel: ConcernViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ConcernUiIntent.Refresh)
        viewModel.initialized = true
    }
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isLoadingMore,
        initial = false
    )
    val nextPageTag by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::nextPageTag,
        initial = ""
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::data,
        initial = persistentListOf()
    )

    val lazyListState = remember {
        LazyListState(
            ConcernScrollState.firstVisibleItemIndex,
            ConcernScrollState.firstVisibleItemScrollOffset,
        )
    }
    val feedDataReady = data.isNotEmpty()
    var feedScrollRestored by remember { mutableStateOf(false) }
    LaunchedEffect(feedDataReady) {
        if (feedDataReady && !feedScrollRestored) {
            feedScrollRestored = true
            if (lazyListState.firstVisibleItemIndex !=
                ConcernScrollState.firstVisibleItemIndex ||
                lazyListState.firstVisibleItemScrollOffset !=
                ConcernScrollState.firstVisibleItemScrollOffset
            ) {
                lazyListState.scrollToItem(
                    ConcernScrollState.firstVisibleItemIndex,
                    ConcernScrollState.firstVisibleItemScrollOffset,
                )
            }
        }
    }
    LaunchedEffect(lazyListState, feedDataReady) {
        if (!feedDataReady) return@LaunchedEffect
        snapshotFlow {
            lazyListState.firstVisibleItemIndex to
                lazyListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            ConcernScrollState.firstVisibleItemIndex = index
            ConcernScrollState.firstVisibleItemScrollOffset = offset
        }
    }
    // Phase 695: two-column feed on very wide windows,
    // same gate as PersonalizedPage (window >= 1000dp,
    // roughly 738dp of capped content). Non-thread
    // entries render empty in single-column mode; they
    // are paired out here so they leave no half-row
    // holes.
    val twoColumn = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    } >= 1000.dp
    // Phase 781: stable keys (no index prefix).
    val dataKeys = remember(data) {
        stableItemKeys(data.map { "${it.recommendType}_${it.threadList?.id}" })
    }
    val visibleRows = if (twoColumn) {
        data.filter {
            it.recommendType == 1 && it.threadList != null
        }.chunked(2)
    } else {
        emptyList()
    }
    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "concern" }
    ) {
        // Phase 530: re-tapping 动态 (or this tab) scrolls
        // back to the top first, then refreshes, as phase
        // 529 did for 首页. Refreshing in place flipped
        // isRefreshing mid-list and the pull-refresh
        // indicator popped up truncated at the current
        // position. The listener is a suspend collect, so
        // the refresh only starts once the scroll settles.
        lazyListState.animateScrollToItem(0)
        viewModel.send(ConcernUiIntent.Refresh)
    }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)

    // Phase 183: pass topPadding like the personalized
    // (recommended) tab does -- without it the refresh
    // indicator sat at the very top of the screen instead
    // of below the tab chrome.
    SkeletonCrossfade(
        visible = data.isEmpty() && isRefreshing,
        modifier = Modifier.fillMaxSize(),
        skeleton = { ThreadListSkeleton(topPadding = topPadding) },
    ) {
        HyperPullRefreshBox(
            // Phase 252: first load shows the skeleton, not
            // the pull-refresh spinner.
            isRefreshing = isRefreshing && data.isNotEmpty(),
            onRefresh = { viewModel.send(ConcernUiIntent.Refresh) },
            topPadding = topPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = { viewModel.send(ConcernUiIntent.LoadMore(nextPageTag)) },
                lazyListState = lazyListState,
            ) {
                MyLazyColumn(
                    state = lazyListState,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(top = topPadding, bottom = FloatingBarClearance),
                ) {
                    if (twoColumn) {
                        itemsIndexed(
                            items = visibleRows,
                            key = { _, row ->
                                "${row[0].threadList?.id}_" +
                                    "${row.getOrNull(1)?.threadList?.id}"
                            },
                            contentType = { _, _ -> "FeedRowPair" }
                        ) { _, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                row.forEach { item ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        ConcernCardItem(
                                            item = item,
                                            navigator = navigator,
                                            viewModel = viewModel,
                                        )
                                    }
                                }
                                if (row.size == 1) {
                                    Spacer(
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = data,
                            key = { index, _ -> dataKeys[index] },
                            contentType = { _, item -> item.recommendType }
                        ) { _, item ->
                            Container {
                                if (item.recommendType == 1 &&
                                    item.threadList != null
                                ) {
                                    ConcernCardItem(
                                        item = item,
                                        navigator = navigator,
                                        viewModel = viewModel,
                                    )
                                } else {
                                    Box {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 695: one concern feed card, shared by the
 * single-column list and the wide two-column rows.
 * Callers guarantee a thread entry
 * (recommendType == 1 with a threadList).
 */
@Composable
private fun ConcernCardItem(
    item: ConcernData,
    navigator: DestinationsNavigator,
    viewModel: ConcernViewModel,
) {
    val threadList = item.threadList ?: return
    MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
            // Phase 778: press-prefetch the thread page.
            .onPressPrefetch {
                PbPageRepository.prefetch(threadList.threadId, threadList.forumId)
            }
            .tiebaNavTransitionSource(
                route = ThreadPageDestination(
                    threadId = threadList.threadId,
                    forumId = threadList.forumId,
                    expandSource = "concern",
                ),
                cornerRadius = 16.dp,
                containerColor = MiuixTheme.colorScheme.surfaceContainer,
                sourceKey = "thread-${threadList.threadId}",
            ),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        FeedCard(
            item = wrapImmutable(threadList),
            onClick = {
                navigator.navigate(
                    ThreadPageDestination(
                        it.threadId,
                        it.forumId,
                        threadInfo = it,
                        expandSource = "concern"
                    )
                )
            },
            onClickReply = {
                navigator.navigate(
                    ThreadPageDestination(
                        it.threadId,
                        it.forumId,
                        scrollToReply = true
                    )
                )
            },
            onAgree = {
                viewModel.send(
                    ConcernUiIntent.Agree(
                        it.threadId,
                        it.firstPostId,
                        it.hasAgree
                    )
                )
            },
            onClickForum = { navigator.navigate(ForumPageDestination(it.name)) },
            onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) },
        )
    }
}
