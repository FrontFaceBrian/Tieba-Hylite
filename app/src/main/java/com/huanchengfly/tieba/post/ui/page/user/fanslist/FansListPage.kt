package com.huanchengfly.tieba.post.ui.page.user.fanslist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.FansListBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultEmptyScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

/**
 * Phase 198: the fans list page. The profile header's
 * fans stat used to be dead text (the follow stat next
 * to it navigated, this one never did); it now opens
 * this page, backed by POST /c/u/fans/page -- the
 * sibling of the follow list's endpoint, probed live
 * before implementation.
 *
 * Chrome mirrors the follow list page (full height,
 * collapsing glass bar) minus its filter capsule and
 * follow/unfollow buttons: fans rows are read-only and
 * tap through to the fan's profile.
 */
@Destination
@Composable
fun FansListPage(
    uid: Long = 0,
    navigator: DestinationsNavigator,
    viewModel: FansListViewModel = pageViewModel(),
) {
    fun refresh() {
        viewModel.send(FansListUiIntent.Refresh(uid.takeIf { it != 0L }))
    }

    LazyLoad(loaded = viewModel.initialized) {
        refresh()
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::isLoadingMore,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::error,
        initial = null
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::hasMore,
        initial = false
    )
    val totalFansNum by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::totalFansNum,
        initial = 0
    )
    val tipsText by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::tipsText,
        initial = null
    )
    val users by viewModel.uiState.collectPartialAsState(
        prop1 = FansListUiState::users,
        initial = persistentListOf()
    )

    val isEmpty by remember {
        derivedStateOf { users.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }

    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val fansListState = rememberLazyListState()
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    val fansContentTop = topClearance +
        com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults.LargeTitleBlockHeight
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) { contentPaddings ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPaddings)
                    .glassRecord(dualBackdrops)
            ) {
                StateScreen(
                    modifier = Modifier.fillMaxSize(),
                    isEmpty = isEmpty,
                    isError = isError,
                    isLoading = isRefreshing,
                    onReload = ::refresh,
                    errorScreen = { ErrorScreen(error = error.getOrNull()) },
                    emptyScreen = {
                        // The server explains a restricted
                        // fans list itself (e.g. only
                        // logged-in fans are shown); surface
                        // its words instead of the generic
                        // empty art when it sent any.
                        val tips = tipsText
                        if (!tips.isNullOrBlank()) {
                            TipScreen(
                                title = {
                                    Text(
                                        text = tips,
                                        style = MiuixTheme.textStyles.title3.copy(
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            DefaultEmptyScreen()
                        }
                    },
                    loadingScreen = { RowListSkeleton(topPadding = fansContentTop) },
                ) {
                    HyperPullRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = ::refresh,
                        topPadding = fansContentTop,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LoadMoreLayout(
                            isLoading = isLoadingMore,
                            onLoadMore = {
                                if (hasMore) {
                                    viewModel.send(
                                        FansListUiIntent.LoadMore(
                                            currentPage,
                                            uid.takeIf { it != 0L }
                                        )
                                    )
                                }
                            },
                            loadEnd = !hasMore,
                            lazyListState = fansListState
                        ) {
                            FansList(
                                modifier = Modifier.nestedScroll(
                                    topBarScrollBehavior
                                        .nestedScrollConnection,
                                ),
                                data = users,
                                onClick = { item ->
                                    navigator.navigate(
                                        UserProfilePageDestination(item.id)
                                    )
                                },
                                lazyListState = fansListState,
                                topPadding = fansContentTop,
                            )
                        }
                    }
                }
            }
        }
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_fans_list) +
                "（$totalFansNum）",
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = fansListState.canScrollBackward,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun FansList(
    modifier: Modifier = Modifier,
    data: List<FansListBean.FanUserBean>,
    onClick: (FansListBean.FanUserBean) -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
    topPadding: Dp = 0.dp,
) {
    val fansBottomPadding = rememberLazyBottomPadding(lazyListState)
    MyLazyColumn(
        modifier = modifier,
        state = lazyListState,
        contentPadding = PaddingValues(top = topPadding, bottom = fansBottomPadding)
    ) {
        items(
            items = data,
            key = { it.id }
        ) {
            FansListItem(
                item = it,
                onClick = { onClick(it) }
            )
        }
    }
}

@Composable
private fun FansListItem(
    item: FansListBean.FanUserBean,
    onClick: () -> Unit,
) {
    // Same HyperOS card recipe as the follow list rows.
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(
                data = StringUtil.getAvatarUrl(item.portrait),
                size = Sizes.Small,
                contentDescription = item.name
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = StringUtil.getUsernameAnnotatedString(
                        LocalContext.current,
                        item.name.orEmpty(),
                        item.nameShow
                    ),
                    style = MiuixTheme.textStyles.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = item.intro
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        style = MiuixTheme.textStyles.body2,
                        color = ExtendedTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
