package com.huanchengfly.tieba.post.ui.page.history.list

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.fromJson
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryListPage(
    type: Int,
    // Phase 103: the shell hoists both tabs' list states
    // to drive its collapsing bar; the top inset lets items
    // scroll under the bar like the other collapse pages.
    listState: LazyListState = rememberLazyListState(),
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    viewModel: HistoryListViewModel = if (type == HistoryUtil.TYPE_THREAD) pageViewModel<ThreadHistoryListViewModel>() else pageViewModel<ForumHistoryListViewModel>()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(HistoryListUiIntent.Refresh)
        viewModel.initialized = true
    }
    onGlobalEvent<HistoryListUiEvent.DeleteAll> {
        viewModel.send(HistoryListUiIntent.DeleteAll)
    }
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::isLoadingMore,
        initial = false
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::isRefreshing,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::currentPage,
        initial = 0
    )
    val todayHistoryData by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::todayHistoryData,
        initial = emptyList()
    )
    // Phase 557: yesterday-and-earlier rows again. Phase
    // 103 dropped this section from the UI only ("only
    // today"), so records silently vanished from view
    // at midnight while staying in the database -- the
    // user read that as daily auto-deletion. The rows
    // were never deleted; collecting and rendering
    // beforeHistoryData brings them back.
    val beforeHistoryData by viewModel.uiState.collectPartialAsState(
        prop1 = HistoryListUiState::beforeHistoryData,
        initial = emptyList()
    )
    val isHistoryEmpty = todayHistoryData.isEmpty() &&
        beforeHistoryData.isEmpty()
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    viewModel.onEvent<HistoryListUiEvent.Delete.Failure> {
        AppToast.showSnackbar(
            context.getString(
                R.string.delete_history_failure,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<HistoryListUiEvent.Delete.Success> {
        AppToast.showSnackbar(context.getString(R.string.delete_history_success))
    }
    SkeletonCrossfade(
        visible = isHistoryEmpty && isRefreshing,
        modifier = Modifier.fillMaxSize(),
        skeleton = { RowListSkeleton(topPadding = topPadding) },
    ) {
        LoadMoreLayout(
            isLoading = isLoadingMore,
            onLoadMore = { viewModel.send(HistoryListUiIntent.LoadMore(currentPage + 1)) },
            loadEnd = !hasMore,
            lazyListState = listState,
            isEmpty = isHistoryEmpty
        ) {
            val historyBottomPadding = rememberLazyBottomPadding(listState)
            MyLazyColumn(
                modifier = Modifier.fillMaxSize().then(modifier),
                state = listState,
                contentPadding = PaddingValues(top = topPadding, bottom = historyBottomPadding)
            ) {
                if (todayHistoryData.isNotEmpty()) {
                    items(
                        items = todayHistoryData,
                        key = { it.id }
                    ) { info ->
                        HistoryItem(
                            info,
                            onDelete = {
                                viewModel.send(HistoryListUiIntent.Delete(it.id))
                            },
                            onClick = { openHistory(navigator, it) }
                        )
                    }
                }
                if (beforeHistoryData.isNotEmpty()) {
                    item(key = "history_before_header") {
                        SmallTitle(
                            text = stringResource(
                                id = R.string.title_history_before
                            ),
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 4.dp,
                            ),
                            // Phase 629: SmallTitle's default
                            // insideMargin is 28dp horizontal,
                            // stacking on the 12dp modifier put
                            // the title at 40dp while card text
                            // sits at 12+16=28dp. 16dp here
                            // aligns the two.
                            insideMargin = PaddingValues(
                                horizontal = 16.dp,
                                vertical = 4.dp,
                            ),
                        )
                    }
                    items(
                        items = beforeHistoryData,
                        key = { it.id }
                    ) { info ->
                        HistoryItem(
                            info,
                            onDelete = {
                                viewModel.send(HistoryListUiIntent.Delete(it.id))
                            },
                            onClick = { openHistory(navigator, it) }
                        )
                    }
                }
            }
        }
    }
}

private fun openHistory(
    navigator: DestinationsNavigator,
    info: History,
) {
    when (info.type) {
        HistoryUtil.TYPE_FORUM -> {
            navigator.navigate(ForumPageDestination(info.data))
        }

        HistoryUtil.TYPE_THREAD -> {
            val extra =
                if (info.extras != null) info.extras.fromJson<ThreadHistoryInfoBean>() else null
            navigator.navigate(
                ThreadPageDestination(
                    info.data.toLong(),
                    postId = extra?.pid?.toLongOrNull() ?: 0L,
                    seeLz = extra?.isSeeLz ?: false,
                    from = ThreadPageFrom.FROM_HISTORY
                )
            )
        }
    }
}

@Composable
private fun HistoryItem(
    info: History,
    modifier: Modifier = Modifier,
    onClick: (History) -> Unit = {},
    onDelete: (History) -> Unit = {},
) {
    val menuState = rememberMenuState()
    // Phase 78: same real Miuix card as the thread floors.
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
    LongClickMenu(
        menuContent = {
            // Glass menu: transparent row background, same as HomePage.
            MorphMenuItem(
                text = stringResource(id = R.string.title_delete),
                onClick = {
                    onDelete(info)
                    menuState.expanded = false
                },
            )
        },
        menuState = menuState,
        onClick = { onClick(info) }
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UserHeader(
                avatar = {
                    Avatar(
                        data = info.avatar,
                        size = Sizes.Small,
                        contentDescription = null
                    )
                },
                name = {
                    Text(
                        text = (if (info.type == HistoryUtil.TYPE_THREAD) info.username else info.title)
                            ?: "",
                        style = LocalTextStyle.current,
                    )
                },
            ) {
                Text(
                    text = DateTimeUtils.getRelativeTimeString(
                        LocalContext.current,
                        info.timestamp
                    ),
                    style = MiuixTheme.textStyles.footnote2,
                    color = ExtendedTheme.colors.text,
                )
            }
            if (info.type == HistoryUtil.TYPE_THREAD) {
                Text(
                    text = info.title,
                    style = MiuixTheme.textStyles.headline2,
                    color = ExtendedTheme.colors.text,
                )
            }
        }
    }
    }
}
