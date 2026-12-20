package com.huanchengfly.tieba.post.ui.page.forum.generaltablist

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.models.ThreadItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.CardDefaults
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
    // Phase 440: refresh indicator offset, split from
    // topPadding; see ForumThreadListPage. Null keeps
    // the old topPadding offset (card style).
    refreshTopPadding: Dp? = null,
    // Phase 443: see ForumThreadListPage.
    pullToRefreshState: PullToRefreshState? = null,
    refreshContentReserve: Dp = 0.dp,
    // Phase 40: hoisted so the forum page can follow this list's
    // scroll offset for the collapsing header.
    lazyListState: LazyListState = rememberLazyListState(),
    // Phase 428: flat forum header, first list item.
    headerContent: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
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
            isRefreshing = isRefreshing && threadList.isNotEmpty(),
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
            contentTopReserve = refreshContentReserve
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
                            headerContent = headerContent,
                            subTabList = navTabInfo.sub_tab_list,
                            topPadding = topPadding,
                            state = lazyListState,
                            items = threadList,
                            onItemClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        threadInfo = it
                                    )
                                )
                            },
                            onItemReplyClicked = {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        it.threadId,
                                        forumId = it.forumId,
                                        scrollToReply = true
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
                            }
                        )
            }
        }
    }
}
private enum class ItemType { Top, PlainText, SingleMedia, MultiMedia, Video }

@Composable
private fun TopThreadItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: String = stringResource(id = R.string.content_top),
) {
    Row(
        modifier = modifier
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Chip(
            text = type,
            shape = RoundedCornerShape(3.dp)
        )
        Text(
            text = title,
            style = MiuixTheme.textStyles.headline2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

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
    // Phase 428: flat forum header as the list's first item.
    headerContent: (@Composable () -> Unit)? = null,
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val itemFraction = when (windowSizeClass.widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 0.5f
        else -> 1f
    }
    MyLazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            // Phase 428: in-list header carries top clearance.
            top = if (headerContent == null) topPadding else 0.dp,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (headerContent != null) {
            item(key = "ForumHeader", contentType = "ForumHeader") {
                headerContent()
            }
            // Gap the floating tab plate rests in at the top
            // (439: plate is a separate overlay container
            // following this list's geometry).
            item(key = "ForumHeaderGap", contentType = "ForumHeaderGap") {
                Spacer(modifier = Modifier.height(78.dp))
            }
        }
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
                        key = { it.class_id }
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
        itemsIndexed(
            items = items,
            key = { index, (holder) ->
                val (item) = holder
                "${index}_${item.id}"
            },
            contentType = { _, (holder) ->
                val (item) = holder
                if (item.isTop == 1) ItemType.Top
                else {
                    if (item.media.isNotEmpty())
                        if (item.media.size == 1) ItemType.SingleMedia else ItemType.MultiMedia
                    else if (item.videoInfo != null) ItemType.Video
                    else ItemType.PlainText
                }
            }
        ) { index, (holder, blocked) ->
            BlockableContent(
                blocked = blocked,
                blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread), style = MiuixTheme.textStyles.footnote1) }) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 16.dp),
            ) {
                val (item) = holder
                Column(
                    modifier = Modifier.fillMaxWidth(itemFraction)
                ) {
                    if (item.isTop == 1) {
                        val title = item.title.takeUnless { it.isBlank() } ?: item.abstractText
                        MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(), 
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            insideMargin = PaddingValues(0.dp),
                            colors = hyperCardColors(),
                        ) {
                            TopThreadItem(
                                title = title,
                                onClick = { onItemClicked(item) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(), 
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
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
            }
        }
    }
}
