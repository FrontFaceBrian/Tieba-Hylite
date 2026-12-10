package com.huanchengfly.tieba.post.ui.page.forum.threadlist

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import top.yukonga.miuix.kmp.basic.SnackbarResult
import androidx.compose.material.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.api.models.protos.frsPage.Classify
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.ImmutableHolder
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
import com.huanchengfly.tieba.post.ui.page.destinations.ForumRuleDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.forum.getSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.huanchengfly.tieba.post.ui.common.hyperCardColors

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
    Top, PlainText, SingleMedia, MultiMedia, Video
}

@Composable
private fun GoodClassifyTabs(
    goodClassifyHolders: ImmutableList<ImmutableHolder<Classify>>,
    selectedItem: Int?,
    onSelected: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = goodClassifyHolders,
            key = { it.get { "${class_id}_$class_name" } }
        ) { holder ->
            Chip(
                text = holder.get { class_name },
                invertColor = selectedItem == holder.get { class_id },
                onClick = { onSelected(holder.get { class_id }) }
            )
        }
    }
}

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
            style = MaterialTheme.typography.subtitle2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp
        )
    }
}

@Composable
private fun ThreadList(
    state: LazyListState,
    topPadding: Dp = 0.dp,
    items: ImmutableList<ThreadItemData>,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    forumRuleTitle: String? = null,
    onOpenForumRule: (() -> Unit)? = null,
    onOriginThreadClicked: (OriginThreadInfo) -> Unit = {},
    onUserClicked: (User) -> Unit = {},
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val itemFraction = when (windowSizeClass.widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 0.5f
        else -> 1f
    }
    MyLazyColumn(
        state = state,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            top = topPadding,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
    ) {
        if (!forumRuleTitle.isNullOrEmpty()) {
            item(key = "ForumRule") {
                // Phase 36: the forum-rule row gets the same card as
                // the top threads below it.
                MiuixCard(pressFeedbackType = PressFeedbackType.Tilt,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    insideMargin = PaddingValues(0.dp),
                    colors = hyperCardColors(),
                ) {
                    TopThreadItem(
                        title = forumRuleTitle,
                        onClick = {
                            onOpenForumRule?.invoke()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        type = stringResource(id = R.string.desc_forum_rule)
                    )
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
                    else if (item.videoInfo != null)
                        ItemType.Video
                    else ItemType.PlainText
                }
            }
        ) { index, (holder, blocked) ->
            BlockableContent(
                blocked = blocked,
                blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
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
                        MiuixCard(pressFeedbackType = PressFeedbackType.Tilt, 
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
                        MiuixCard(pressFeedbackType = PressFeedbackType.Tilt, 
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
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
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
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
    topPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(getFirstLoadIntent(context, forumName, isGood, isHot))
        viewModel.initialized = true
    }
    onGlobalEvent<ForumThreadListUiEvent.Refresh>(
        filter = { it.isGood == isGood && it.isHot == isHot },
    ) {
        viewModel.send(getRefreshIntent(context, forumName, isGood, it.sortType, isHot = isHot))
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
    val goodClassifies by viewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::goodClassifies,
        initial = persistentListOf()
    )
    HyperPullRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.send(getRefreshIntent(context, forumName, isGood, isHot = isHot)) },
        modifier = Modifier.fillMaxSize(),
        topPadding = topPadding
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (isGood) {
                // Phase 216: the classify row is the
                // Column's first child, outside the list,
                // so the list's topPadding never applied
                // to it and the chips rendered right under
                // the status bar. Give the row the same
                // clearance as a spacer and let the list
                // start directly below it.
                androidx.compose.foundation.layout.Spacer(
                    modifier = Modifier.height(topPadding)
                )
                GoodClassifyTabs(
                    goodClassifyHolders = goodClassifies,
                    selectedItem = goodClassifyId,
                    onSelected = {
                        viewModel.send(
                            getRefreshIntent(
                                context,
                                forumName,
                                true,
                                goodClassifyId = it
                            )
                        )
                    }
                )
            }

            if (!dataDelivered) {
                // Phase 96: hold the list's slot until the retained
                // state arrives (see threadListSnapshot above).
                Box(modifier = Modifier.weight(1f))
            } else LoadMoreLayout(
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
                modifier = Modifier.weight(1f)
            ) {
                ThreadList(
                    // Phase 216: on the essence tab the
                    // spacer above the classify row already
                    // provides the clearance.
                    topPadding = if (isGood) 0.dp else topPadding,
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
                    onAgree = {
                        viewModel.send(
                            ForumThreadListUiIntent.Agree(
                                it.threadId,
                                it.firstPostId,
                                it.agree?.hasAgree ?: 0
                            )
                        )
                    },
                    forumRuleTitle = forumRuleTitle,
                    onOpenForumRule = {
                        navigator.navigate(ForumRuleDetailPageDestination(forumId))
                    },
                    onOriginThreadClicked = {
                        navigator.navigate(
                            ThreadPageDestination(
                                threadId = it.tid.toLong(),
                                forumId = it.fid,
                            )
                        )
                    }
                ) { navigator.navigate(UserProfilePageDestination(it.id)) }
            }
        }

    }
}