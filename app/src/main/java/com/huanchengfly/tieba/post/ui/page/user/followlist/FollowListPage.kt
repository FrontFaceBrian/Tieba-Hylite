package com.huanchengfly.tieba.post.ui.page.user.followlist

import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.api.models.FollowListBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.HyperGlassTitleBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberElasticCollapseState
import com.huanchengfly.tieba.post.ui.widgets.compose.elasticCollapse
import com.huanchengfly.tieba.post.ui.widgets.compose.ElasticCollapseState
import androidx.compose.ui.platform.LocalDensity
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

private enum class FollowListFilter { All, Mutual }

@Destination
@OptIn(ExperimentalMaterialApi::class)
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
    // band is now a fixed 48dp holding the history-style
    // glass filter capsule.
    val followListState = rememberLazyListState()
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    val collapseState = rememberCollapseScrollState(followListState)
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
                            )
                        }

                    }
                }
        }
    }
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_follow_list) +
                "（$totalFollowNum）",
            scrollState = collapseState,
            extraChromeHeight = if (showActions) FollowTabsBandHeight else 0.dp,
            extraChromeBelowTitle = true,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        if (showActions) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        // Phase 138: the capsule rests below the
                        // large title and rides the collapse up
                        // until it pins under the bar.
                        translationY = -collapseState.collapse *
                            collapseState.collapseRangePx
                    }
                    .padding(
                        start = 12.dp,
                        top = statusBarTop +
                            CollapseChromeDefaults.TopBarHeight +
                            CollapseChromeDefaults.LargeTitleBlockHeight + 4.dp,
                    ),
            ) {
                FollowFilterCapsule(
                    selected = filter,
                    backdrop = dualBackdrops.miuix,
                    onSelect = { filter = it },
                )
            }
        }
    }
}

/** Height of the pinned filter-capsule band under the bar (phase 134). */
private val FollowTabsBandHeight = 48.dp

/**
 * Phase 134: the follow filter as a floating glass segmented
 * capsule -- same recipe as the history page's tab capsule
 * (glass base, sliding primary selector), state-driven
 * instead of pager-driven.
 */
@Composable
private fun FollowFilterCapsule(
    selected: FollowListFilter,
    backdrop: MiuixLayerBackdrop,
    onSelect: (FollowListFilter) -> Unit,
) {
    val segmentWidth = 76.dp
    val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
    val fraction by animateFloatAsState(
        targetValue = if (selected == FollowListFilter.All) 0f else 1f,
        label = "followFilterCapsule",
    )
    // Phase 191: the capsule can be dragged to switch the
    // filter, like the explore and history capsules. The
    // selector follows the drag on top of the animated
    // fraction and settles on release.
    val coroutineScope = rememberCoroutineScope()
    val dragFraction = remember { Animatable(0f) }
    val fractionState = rememberUpdatedState(fraction)
    val effectiveFraction = (fraction + dragFraction.value).coerceIn(0f, 1f)
    val entries = listOf(
        FollowListFilter.All to stringResource(id = R.string.filter_follow_all),
        FollowListFilter.Mutual to stringResource(id = R.string.filter_follow_mutual),
    )
    Box(
        modifier = Modifier
            .height(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .pointerInput(entries.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = fractionState.value
                        val target = (current + dragFraction.value)
                            .roundToInt()
                            .coerceIn(0, entries.size - 1)
                        coroutineScope.launch {
                            launch {
                                dragFraction.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                            val targetFilter = entries[target].first
                            if (targetFilter != selected) {
                                onSelect(targetFilter)
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch { dragFraction.animateTo(0f) }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    val current = fractionState.value
                    val next = (dragFraction.value + dragAmount / segmentWidthPx)
                        .coerceIn(-current, (entries.size - 1) - current)
                    coroutineScope.launch { dragFraction.snapTo(next) }
                }
            }
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset((effectiveFraction * segmentWidthPx).roundToInt(), 0)
                }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(G2Capsule)
                .background(ExtendedTheme.colors.primary),
        )
        Row {
            entries.forEach { (entryFilter, label) ->
                val isSelected = entryFilter == selected
                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .debounceClickable(onClick = { onSelect(entryFilter) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colors.onPrimary
                        } else {
                            glassContentColor().copy(alpha = 0.6f)
                        },
                    )
                }
            }
        }
    }
}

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
) {
    val followBottomPadding = rememberLazyBottomPadding(lazyListState)
    MyLazyColumn(state = lazyListState, contentPadding = PaddingValues(top = topPadding, bottom = followBottomPadding)) {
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
                style = MaterialTheme.typography.subtitle1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subText = item.intro
            if (!subText.isNullOrBlank()) {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.body2,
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
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
