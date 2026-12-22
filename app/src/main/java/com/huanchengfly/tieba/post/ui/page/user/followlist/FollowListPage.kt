package com.huanchengfly.tieba.post.ui.page.user.followlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.FollowListBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode

private enum class FollowListFilter { All, Mutual }

@Destination
@Composable
fun FollowListPage(
    uid: Long = 0,
    navigator: DestinationsNavigator,
    viewModel: FollowListViewModel = pageViewModel(),
) {
    val showActions = (uid == 0L || uid == AccountUtil.LocalAccount.current?.uid?.toLong())

    fun refresh() {
        if (showActions) {
            viewModel.send(FollowListUiIntent.Refresh())
        } else {
            viewModel.send(FollowListUiIntent.Refresh(uid))
        }
    }

    LazyLoad(loaded = viewModel.initialized) {
        refresh()
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::isLoadingMore,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::error,
        initial = null
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::hasMore,
        initial = false
    )
    val totalFollowNum by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::totalFollowNum,
        initial = 0
    )
    val users by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::users,
        initial = persistentListOf()
    )
    val unfollowedIds by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::unfollowedIds,
        initial = emptySet()
    )

    var filter by rememberSaveable { mutableStateOf(FollowListFilter.All) }

    val isEmpty by remember {
        derivedStateOf { users.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }

    val displayUsers = remember(users, filter) {
        when (filter) {
            FollowListFilter.All -> users
            FollowListFilter.Mutual -> users.filter { it.hasConcerned == 2 }
        }
    }

    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    // Phase 119: the list state is hoisted so the collapsing
    // bar can follow it. Phase 134: the bar's extra chrome
    // band is a fixed 48dp holding the filter tab row
    // (phase 550: stock GlassSegmentedTabRow).
    val followListState = rememberLazyListState()
    // Phase 378: stock GlassTopAppBar scroll behavior,
    // fed to the bar and the list alike.
    val followScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 550: 关闭模糊 gate for the segmented tab row,
    // same as phase 450.
    val performanceMode = rememberGlassPerformanceMode()
    val followContentTop = topClearance +
        (if (showActions) FollowTabsBandHeight else 0.dp) +
        CollapseChromeDefaults.LargeTitleBlockHeight
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { contentPaddings ->
        // Phase 134.1: full-height page, history-style --
        // the list runs beneath the floating glass chrome
        // and its top inset lives in the list's own content
        // padding, so cards scroll under the bar instead of
        // meeting a solid reserved block.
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
                    loadingScreen = { RowListSkeleton(topPadding = followContentTop) },
                ) {
                    HyperPullRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = ::refresh,
                        topPadding = followContentTop,
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        LoadMoreLayout(
                            isLoading = isLoadingMore,
                            onLoadMore = {
                                if (hasMore) {
                                    if (showActions) {
                                        viewModel.send(FollowListUiIntent.LoadMore(currentPage))
                                    } else {
                                        viewModel.send(FollowListUiIntent.LoadMore(currentPage, uid))
                                    }
                                }
                            },
                            loadEnd = !hasMore,
                            lazyListState = followListState
                        ) {
                            FollowList(
                                data = displayUsers,
                                unfollowedIds = unfollowedIds,
                                showButton = showActions,
                                onUnfollow = { item ->
                                    val portrait = item.portrait
                                    val tbs = AccountUtil.getAccountInfo { this.tbs }
                                    if (portrait != null && tbs != null) {
                                        viewModel.send(
                                            FollowListUiIntent.Unfollow(
                                                item.id,
                                                portrait,
                                                tbs
                                            )
                                        )
                                    }
                                },
                                onFollow = { item ->
                                    val portrait = item.portrait
                                    val tbs = AccountUtil.getAccountInfo { this.tbs }
                                    if (portrait != null && tbs != null) {
                                        viewModel.send(
                                            FollowListUiIntent.Follow(
                                                item.id,
                                                portrait,
                                                tbs
                                            )
                                        )
                                    }
                                },
                                onClick = { item ->
                                    navigator.navigate(UserProfilePageDestination(item.id))
                                },
                                lazyListState = followListState,
                                topPadding = followContentTop,
                                modifier = Modifier.nestedScroll(
                                    followScrollBehavior.nestedScrollConnection,
                                ),
                            )
                        }

                    }
                }
        }
    }
        // Phase 378: stock glass bar; the filter tab row
        // is pinned in bottomContent (48dp band, as before)
        // when this is the signed-in user's own list.
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_follow_list) +
                "（$totalFollowNum）",
            scrollBehavior = followScrollBehavior,
            onBack = { navigator.navigateUp() },
            isContentScrolled = followListState.canScrollBackward,
            modifier = Modifier.align(Alignment.TopCenter),
            bottomContent = {
                if (showActions) {
                    // Phase 550: stock Miuix GlassSegmentedTabRow
                    // (450/501 recipe), full width on the 12dp
                    // content margin; its default 40dp track
                    // plus 4dp above/below keeps the old 48dp
                    // band, so the list top padding is unchanged.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 12.dp,
                                vertical = 4.dp,
                            ),
                    ) {
                        val tabSwitchHaptic = rememberTabSwitchHaptic()
                        GlassSegmentedTabRow(
                            tabs = listOf(
                                stringResource(
                                    id = R.string.filter_follow_all,
                                ),
                                stringResource(
                                    id = R.string.filter_follow_mutual,
                                ),
                            ),
                            selectedIndex = filter.ordinal,
                            onSelect = { index ->
                                if (index != filter.ordinal) {
                                    tabSwitchHaptic()
                                }
                                filter = FollowListFilter.entries[index]
                            },
                            backdrop = dualBackdrops.miuix,
                            modifier = Modifier.fillMaxWidth(),
                            surfaceAlpha = if (performanceMode) 0f else 1f,
                            // Phase 459: themed indicator.
                            indicatorColor = segmentedIndicatorColor(),
                            // Phase 460: no material colour layers,
                            // only the style blur.
                            material = null,
                            shadow = if (performanceMode) {
                                null
                            } else {
                                GlassShadows.Float
                            },
                        )
                    }
                }
            },
        )
    }
}

/** Height of the pinned filter tab-row band under the bar (phase 134). */
private val FollowTabsBandHeight = 48.dp

@Composable
private fun FollowList(
    data: List<FollowListBean.FollowUserBean>,
    unfollowedIds: Set<Long>,
    showButton: Boolean = true,
    onUnfollow: (FollowListBean.FollowUserBean) -> Unit,
    onFollow: (FollowListBean.FollowUserBean) -> Unit,
    onClick: (FollowListBean.FollowUserBean) -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val followBottomPadding = rememberLazyBottomPadding(lazyListState)
    MyLazyColumn(
        modifier = modifier,
        state = lazyListState,
        contentPadding = PaddingValues(top = topPadding, bottom = followBottomPadding),
    ) {
        items(
            items = data,
            key = { it.id }
        ) {
            val unfollowed = it.id in unfollowedIds
            FollowListItem(
                item = it,
                unfollowed = unfollowed,
                showButton = showButton,
                onButtonClick = {
                    if (unfollowed) {
                        onFollow(it)
                    } else {
                        onUnfollow(it)
                    }
                },
                onClick = { onClick(it) }
            )
        }
    }
}

@Composable
private fun FollowListItem(
    item: FollowListBean.FollowUserBean,
    unfollowed: Boolean,
    showButton: Boolean = true,
    onButtonClick: () -> Unit,
    onClick: () -> Unit,
) {
    // Phase 97: follow rows become HyperOS cards, same recipe
    // as the other list pages.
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
        if (showButton) {
            FollowListFollowButton(
                text = when {
                    unfollowed -> stringResource(id = R.string.button_follow)
                    item.hasConcerned == 2 -> stringResource(id = R.string.filter_follow_mutual)
                    else -> stringResource(id = R.string.text_followed)
                },
                followed = !unfollowed,
                onClick = onButtonClick,
            )
        }
    }
    }
}

@Composable
private fun FollowListFollowButton(
    text: String,
    followed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background =
        if (followed) ExtendedTheme.colors.primary.copy(alpha = 0.15f) else ExtendedTheme.colors.primary
    val contentColor =
        if (followed) ExtendedTheme.colors.primary else ExtendedTheme.colors.onPrimary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color = background)
            .clickable(onClick = onClick)
            .widthIn(min = 72.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
