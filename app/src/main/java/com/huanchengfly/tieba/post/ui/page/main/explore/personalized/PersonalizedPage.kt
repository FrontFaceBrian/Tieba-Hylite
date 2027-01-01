package com.huanchengfly.tieba.post.ui.page.main.explore.personalized
import com.huanchengfly.tieba.post.ui.common.stableItemKeys
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.personalized.DislikeReason
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.models.ThreadItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

// Phase 708: process-level scroll holder, same as
// HotPage 683. rememberLazyListState's saveable slot
// inside two nested pagers is occasionally dropped
// across thread navigation, returning the feed to
// the top. Cold start still defaults to the top.
private object PersonalizedScrollState {
    var firstVisibleItemIndex = 0
    var firstVisibleItemScrollOffset = 0
}

@Composable
fun PersonalizedPage(
    topPadding: Dp = 0.dp,
    viewModel: PersonalizedViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(PersonalizedUiIntent.Refresh)
        viewModel.initialized = true
    }
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::isLoadingMore,
        initial = false
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::currentPage,
        initial = 1
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::data,
        initial = persistentListOf()
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::error,
        initial = null
    )
    val refreshPosition by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::refreshPosition,
        initial = 0
    )
    val hiddenThreadIds by viewModel.uiState.collectPartialAsState(
        prop1 = PersonalizedUiState::hiddenThreadIds,
        initial = persistentListOf()
    )
    val lazyListState = remember {
        LazyListState(
            PersonalizedScrollState.firstVisibleItemIndex,
            PersonalizedScrollState.firstVisibleItemScrollOffset,
        )
    }
    // Phase 708: record/restore gated on data present
    // so the empty/skeleton list cannot clamp the
    // seeded index and overwrite the holder.
    val feedDataReady = data.isNotEmpty()
    var feedScrollRestored by remember { mutableStateOf(false) }
    LaunchedEffect(feedDataReady) {
        if (feedDataReady && !feedScrollRestored) {
            feedScrollRestored = true
            if (lazyListState.firstVisibleItemIndex !=
                PersonalizedScrollState.firstVisibleItemIndex ||
                lazyListState.firstVisibleItemScrollOffset !=
                PersonalizedScrollState.firstVisibleItemScrollOffset
            ) {
                lazyListState.scrollToItem(
                    PersonalizedScrollState.firstVisibleItemIndex,
                    PersonalizedScrollState.firstVisibleItemScrollOffset,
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
            PersonalizedScrollState.firstVisibleItemIndex = index
            PersonalizedScrollState.firstVisibleItemScrollOffset = offset
        }
    }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)
    val isEmpty by remember {
        derivedStateOf {
            data.isEmpty()
        }
    }
    val isError by remember {
        derivedStateOf {
            error != null
        }
    }
    var refreshCount by remember {
        mutableIntStateOf(0)
    }
    var showRefreshTip by remember {
        mutableStateOf(false)
    }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "personalized" }
    ) {
        // Phase 530: scroll back to the top before
        // refreshing, as phase 529 did for 首页 --
        // refreshing in place popped the indicator up
        // truncated mid-list (the RefreshSuccess
        // requestScrollToItem below only lands after
        // the data returns). The isRefreshing guard is
        // read before the scroll, as before.
        if (!isRefreshing) {
            lazyListState.animateScrollToItem(0)
            viewModel.send(PersonalizedUiIntent.Refresh)
        }
    }
    viewModel.onEvent<PersonalizedUiEvent.RefreshSuccess> {
        refreshCount = it.count
        showRefreshTip = true
    }

    if (showRefreshTip) {
        // Phase 242/250: requestScrollToItem applies before
        // the next layout, so the refreshed list never
        // draws a frame parked on the pre-refresh anchor
        // (scrollToItem in LaunchedEffect landed a frame
        // late -- the remaining refresh flicker).
        SideEffect {
            lazyListState.requestScrollToItem(0, 0)
        }
        LaunchedEffect(data) {
            delay(2000)
            showRefreshTip = false
        }
    }
//    if (lazyListState.isScrollInProgress) {
//        DisposableEffect(Unit) {
//            PauseLoadWhenScrollingDrawableDecodeInterceptor.scrolling = true
//            onDispose {
//                PauseLoadWhenScrollingDrawableDecodeInterceptor.scrolling = false
//            }
//        }
//    }
    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = isEmpty,
        isError = isError,
        isLoading = isRefreshing,
        onReload = { viewModel.send(PersonalizedUiIntent.Refresh) },
        loadingScreen = {
            ThreadListSkeleton(topPadding = topPadding)
        },
        errorScreen = {
            error?.let {
                ErrorScreen(
                    error = it.get()
                )
            }
        }
    ) {
        Box {
            HyperPullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.send(PersonalizedUiIntent.Refresh) },
                topPadding = topPadding
            ) {
                LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = { viewModel.send(PersonalizedUiIntent.LoadMore(currentPage + 1)) },
                loadEnd = false,
                lazyListState = lazyListState,
                isEmpty = data.isEmpty()
            ) {
                FeedList(
                    topPadding = topPadding,
                    state = lazyListState,
                    dataProvider = { data },
                    refreshPositionProvider = { refreshPosition },
                    hiddenThreadIdsProvider = { hiddenThreadIds },
                    onItemClick = {
                        navigator.navigate(
                            ThreadPageDestination(
                                it.id,
                                it.forumId,
                                threadInfo = it,
                                expandSource = "personalized"
                            )
                        )
                    },
                    onItemReplyClick = {
                        navigator.navigate(
                            ThreadPageDestination(
                                it.id,
                                it.forumId,
                                scrollToReply = true
                            )
                        )
                    },
                    onAgree = {
                        viewModel.send(
                            PersonalizedUiIntent.Agree(
                                it.threadId,
                                it.firstPostId,
                                it.agree?.hasAgree ?: 0
                            )
                        )
                    },
                    onDislike = { item, clickTime, reasons ->
                        viewModel.send(
                            PersonalizedUiIntent.Dislike(
                                item.forumInfo?.id ?: 0,
                                item.threadId,
                                reasons,
                                clickTime
                            )
                        )
                    },
                    onRefresh = { viewModel.send(PersonalizedUiIntent.Refresh) },
                    onOpenForum = { navigator.navigate(ForumPageDestination(it)) },
                    onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) }
                )
            }
            }

            AnimatedVisibility(
                visible = showRefreshTip,
                enter = fadeIn() + slideInVertically(),
                exit = slideOutVertically() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding + 8.dp)
            ) {
                RefreshTip(refreshCount = refreshCount)
            }
        }
    }
}

@Composable
private fun BoxScope.RefreshTip(refreshCount: Int) {
    Box(
        modifier = Modifier
            .padding(top = 72.dp)
            .clip(RoundedCornerShape(100))
            .background(
                color = ExtendedTheme.colors.primary,
                shape = RoundedCornerShape(100)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .align(Alignment.TopCenter)
    ) {
        Text(
            text = stringResource(id = R.string.toast_feed_refresh, refreshCount),
            color = ExtendedTheme.colors.onAccent,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Composable
private fun FeedList(
    topPadding: Dp = 0.dp,
    state: LazyListState,
    dataProvider: () -> ImmutableList<ThreadItemData>,
    refreshPositionProvider: () -> Int,
    hiddenThreadIdsProvider: () -> ImmutableList<Long>,
    onItemClick: (ThreadInfo) -> Unit,
    onItemReplyClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onDislike: (ThreadInfo, Long, ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit,
    onRefresh: () -> Unit,
    onOpenForum: (forumName: String) -> Unit = {},
    onClickUser: (User) -> Unit = {},
) {
    val data = dataProvider()
    val refreshPosition = refreshPositionProvider()
    val hiddenThreadIds = hiddenThreadIdsProvider()
    // Phase 695: two-column feed on very wide windows.
    // The main content is capped at 760dp beside the
    // 262dp rail, so gate on the window width itself:
    // >= 1000dp leaves roughly 738dp of content, enough
    // for two cards. Hidden (disliked / blocked-hidden)
    // items are paired out in this mode only -- an
    // empty half-row per hidden item would scatter
    // holes through the feed; single-column mode keeps
    // the shrink-out animation exactly as before.
    val twoColumn = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    } >= 1000.dp
    // Phase 781: stable keys (no index prefix).
    val dataKeys = remember(data) {
        stableItemKeys(data.map { it.thread.get { id } })
    }
    val visibleRows = if (twoColumn) {
        data.withIndex()
            .filterNot { (_, itemData) ->
                hiddenThreadIds.contains(
                    itemData.thread.get { threadId }
                ) || itemData.hidden
            }
            .chunked(2)
    } else {
        emptyList()
    }

    MyLazyColumn(
        state = state,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = topPadding, bottom = FloatingBarClearance),
    ) {
        if (twoColumn) {
            itemsIndexed(
                items = visibleRows,
                key = { _, row ->
                    "${row[0].value.thread.get { id }}_" +
                        "${row.getOrNull(1)?.value?.thread?.get { id } ?: 0}"
                },
                contentType = { _, _ -> "FeedRowPair" }
            ) { _, row ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        row.forEach { (_, itemData) ->
                            Box(modifier = Modifier.weight(1f)) {
                                FeedCardItem(
                                    data = itemData,
                                    fluidContainer = true,
                                    isHidden = false,
                                    showRefreshTip = false,
                                    onItemClick = onItemClick,
                                    onItemReplyClick = onItemReplyClick,
                                    onAgree = onAgree,
                                    onDislike = onDislike,
                                    onRefresh = onRefresh,
                                    onOpenForum = onOpenForum,
                                    onClickUser = onClickUser,
                                )
                            }
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    // The "last seen here" tip stays a
                    // full-width row under the pair that
                    // contains the refresh position.
                    if (row.any { it.index + 1 == refreshPosition }) {
                        RefreshTip(onRefresh)
                    }
                }
            }
        } else {
            itemsIndexed(
                items = data,
                key = { index, _ -> dataKeys[index] },
                contentType = { _, (item) ->
                    when {
                        item.get { videoInfo } != null -> "Video"
                        item.get { media }.size == 1 -> "SingleMedia"
                        item.get { media }.size > 1 -> "MultiMedia"
                        else -> "PlainText"
                    }
                }
            ) { index, itemData ->
                val (item, _, _, hidden) = itemData
                val isHidden =
                    remember(
                        hiddenThreadIds,
                        item,
                        hidden
                    ) { hiddenThreadIds.contains(item.get { threadId }) || hidden }
                val isRefreshPosition =
                    remember(index, refreshPosition) { index + 1 == refreshPosition }
                FeedCardItem(
                    data = itemData,
                    isHidden = isHidden,
                    showRefreshTip = isRefreshPosition,
                    onItemClick = onItemClick,
                    onItemReplyClick = onItemReplyClick,
                    onAgree = onAgree,
                    onDislike = onDislike,
                    onRefresh = onRefresh,
                    onOpenForum = onOpenForum,
                    onClickUser = onClickUser,
                )
            }
        }
    }
}

/**
 * Phase 695: one feed card, shared by the
 * single-column list and the wide two-column rows so
 * both keep the exact Container / hide-animation /
 * BlockableContent structure and callbacks.
 */
@Composable
private fun FeedCardItem(
    data: ThreadItemData,
    // Phase 695: two-column slots pass fluid so the
    // Container's Expanded 0.75 fraction does not
    // shrink each card inside its half-width slot.
    fluidContainer: Boolean = false,
    isHidden: Boolean,
    showRefreshTip: Boolean,
    onItemClick: (ThreadInfo) -> Unit,
    onItemReplyClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onDislike: (ThreadInfo, Long, ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit,
    onRefresh: () -> Unit,
    onOpenForum: (forumName: String) -> Unit,
    onClickUser: (User) -> Unit,
) {
    val (item, blocked, personalized, _) = data
    Container(fluid = fluidContainer) {
        AnimatedVisibility(
            visible = !isHidden,
            enter = EnterTransition.None,
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                BlockableContent(
                    blocked = blocked,
                    blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread), style = LocalTextStyle.current) }) },
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
                            // Phase 778: press-prefetch the thread page.
                            .onPressPrefetch {
                                PbPageRepository.prefetch(
                                    item.get { id },
                                    item.get { forumId },
                                )
                            }
                            .tiebaNavTransitionSource(
                                route = ThreadPageDestination(
                                    threadId = item.get { id },
                                    forumId = item.get { forumId },
                                    expandSource = "personalized",
                                ),
                                cornerRadius = 16.dp,
                                containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                sourceKey = "thread-${item.get { id }}",
                            ),
                        insideMargin = PaddingValues(0.dp),
                        colors = hyperCardColors(),
                    ) {
                    Column {
                        FeedCard(
                            item = item,
                            onClick = onItemClick,
                            onClickReply = onItemReplyClick,
                            onAgree = onAgree,
                            onClickForum = remember {
                                {
                                    onOpenForum(it.name)
                                }
                            },
                            onClickUser = onClickUser,
                        ) {
                            if (personalized != null) {
                                Dislike(
                                    personalized = personalized,
                                    onDislike = { clickTime, reasons ->
                                        onDislike(item.get(), clickTime, reasons)
                                    }
                                )
                            }
                        }
                    }
                    }
                }
                if (showRefreshTip) {
                    RefreshTip(onRefresh)
                }
            }
        }
    }
}

@Composable
private fun RefreshTip(
    onRefresh: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRefresh)
            .padding(8.dp),
    ) {
        Icon(
            imageVector = AppIcons.RefreshIcon,
            contentDescription = null
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(id = R.string.tip_refresh),
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Bold,
        )
    }
}