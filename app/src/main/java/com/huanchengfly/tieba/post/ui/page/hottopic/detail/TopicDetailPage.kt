package com.huanchengfly.tieba.post.ui.page.hottopic.detail

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.TopicInfoBean
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageGradientBanner
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberImageGradientColors
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType


@Destination
@Composable
fun TopicDetailPage(
    topicId: Long,
    topicName: String,
    navigator: DestinationsNavigator,
    viewModel: TopicDetailViewModel = pageViewModel()
) {
    val pageSize = 10
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize))
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isRefreshing,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isError,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isLoadingMore,
        initial = false
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::hasMore,
        initial = true
    )
    val topicInfo by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::topicInfo,
        initial = null
    )
    val relateForum by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::relateForum,
        initial = persistentListOf()
    )
    val relateThread by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::relateThread,
        initial = persistentListOf()
    )
    val scaffoldState = rememberScaffoldState()
    val lazyListState = rememberLazyListState()
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)
    val density = LocalDensity.current
    // Phase 489: flat header like the forum page -- the
    // colour banner extends under the top bar and the
    // info block overlaps its faded bottom edge, so the
    // centred title (485) fades in once the topic name
    // scrolls up to the bar: banner 150dp + clearance,
    // info overlap 28dp, name centre ~18dp into the info
    // block, bar bottom at the clearance -- the name
    // reaches the bar at ~140dp of scroll; start the
    // fade a little before that.
    val titleThresholdPx = with(density) { 120.dp.toPx() }
    val isShowTopBarArea by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 &&
                lazyListState.firstVisibleItemScrollOffset < titleThresholdPx
        }
    }

    val loadMoreEnd by remember {
        derivedStateOf {
            !hasMore
        }
    }

    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = topicInfo == null,
            isLoading = isRefreshing,
            isError = isError,
            onReload = {
                viewModel.send(
                    TopicDetailUiIntent.Refresh(
                        topicId,
                        topicName,
                        pageSize
                    )
                )
            },
            loadingScreen = { ThreadListSkeleton(topPadding = topClearance) }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
            MyScaffold(
                scaffoldState = scaffoldState,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
            ) { contentPadding ->
                var isFakeLoading by remember { mutableStateOf(false) }
                LaunchedEffect(isFakeLoading) {
                    if (isFakeLoading) {
                        delay(1000)
                        isFakeLoading = false
                    }
                }

                // Phase 115: Miuix pull-to-refresh, like the
                // rest of the app (was PullToRefreshLayout).
                // Phase 366: record the refresh/list container,
                // not the scaffold (popup host outside, audit 8).
                HyperPullRefreshBox(
                    isRefreshing = isFakeLoading,
                    modifier = Modifier.fillMaxSize().glassRecord(dualBackdrops),
                    topPadding = topClearance,
                    onRefresh = {
                        viewModel.send(
                            TopicDetailUiIntent.Refresh(
                                topicId,
                                topicName,
                                pageSize
                            )
                        )
                        isFakeLoading = true
                    }
                ) {
                    // Phase 185: full-height page, like the
                    // rest of the app -- the topic header is
                    // the list's first item and scrolls under
                    // the floating glass chrome and its
                    // progressive blur edge, instead of the
                    // old padded Column whose hand-rolled
                    // collapsing header box clipped the
                    // first card under the title capsule.
                    LoadMoreLayout(
                                isLoading = isLoadingMore,
                                onLoadMore = {
                                    if (hasMore) viewModel.send(
                                        TopicDetailUiIntent.LoadMore(
                                            topicId,
                                            topicName,
                                            currentPage + 1,
                                            pageSize,
                                            relateThread.last().feedId
                                        )
                                    )
                                },
                                indicator = { isLoading, loadMoreEnd, willLoad ->
                                    TopicLoadMoreIndicator(
                                        isLoading,
                                        !hasMore,
                                        willLoad,
                                        hasMore
                                    )
                                },
                                lazyListState = lazyListState,
                                loadEnd = loadMoreEnd,
                            ) {
                        MyLazyColumn(
                            state = lazyListState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(contentPadding),
                            // Phase 489: no top padding --
                            // the header banner extends
                            // under the top bar, like the
                            // forum page (422).
                            contentPadding = PaddingValues(
                                bottom = 16.dp
                            ),
                        ) {
                            item(key = "topic_header") {
                                topicInfo?.let {
                                    TopicHeader(
                                        it,
                                        bannerTopExtension = topClearance,
                                    )
                                }
                            }
                                    itemsIndexed(
                                        items = relateThread,
                                        key = { _, item -> "${item.feedId}" },
                                    ) { index, item ->
                                        Container {
                                            MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(), 
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                insideMargin = PaddingValues(0.dp),
                                                colors = hyperCardColors(),
                                            ) {
                                                FeedCard(
                                                    item = wrapImmutable(item),
                                                    onClick = {
                                                        navigator.navigate(
                                                            ThreadPageDestination(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId
                                                            )
                                                        )
                                                    },
                                                    onClickReply = {
                                                        navigator.navigate(
                                                            ThreadPageDestination(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId,
                                                                scrollToReply = true
                                                            )
                                                        )
                                                    },
                                                    onAgree = {
                                                        viewModel.send(
                                                            TopicDetailUiIntent.Agree(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId,
                                                                item.threadInfo.userAgree
                                                            )
                                                        )
                                                    },
                                                    onClickForum = {
                                                        navigator.navigate(
                                                            ForumPageDestination(item.threadInfo.forumName)
                                                        )
                                                    },
                                                    onClickUser = {
                                                        navigator.navigate(
                                                            UserProfilePageDestination(item.threadInfo.userId)
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                }
            }
                // Phase 485: stock GlassTopAppBar (373
                // wrapper). The scrolled-up topic name is
                // the stock centred title (no capsule),
                // faded in via titleAlpha once the header
                // scrolls away; material/band follow the
                // same scroll state. The stock
                // progressive band replaces
                // ProgressiveBlurEdge.
                // Phase 489: before the material floats
                // in, the back button sits bare over the
                // colour banner, so tint it (and the
                // status-bar icons) black or white by the
                // banner start colour's luminance, like
                // the forum page (430/486); once scrolled
                // they return to the theme colour/style.
                val topicTitleAlpha by animateFloatAsState(
                    targetValue = if (isShowTopBarArea) 0f else 1f,
                    label = "topicTitleAlpha"
                )
                val topicGradient =
                    rememberImageGradientColors(topicInfo?.topicImage)
                val bannerTopLuminance =
                    topicGradient?.first?.let {
                        lerp(
                            it,
                            MiuixTheme.colorScheme.background,
                            if (ExtendedTheme.colors.isNightMode) {
                                0.25f
                            } else {
                                // Phase 488 light blend.
                                0.4f
                            },
                        ).luminance()
                    } ?: MiuixTheme.colorScheme
                        .surfaceContainer.luminance()
                val bannerIsLight = bannerTopLuminance > 0.22f
                val topBarIconTint by animateColorAsState(
                    targetValue = if (isShowTopBarArea) {
                        if (bannerIsLight) Color.Black
                        else Color.White
                    } else {
                        glassContentColor()
                    },
                    animationSpec = tween(300),
                    label = "topicTopBarIconTint",
                )
                val systemUIBarsTweaker =
                    rememberSystemUIBarsTweaker()
                SideEffect {
                    systemUIBarsTweaker.tweakStatusBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = if (isShowTopBarArea) {
                                bannerIsLight
                            } else {
                                ThemeUtil.isStatusBarFontDark()
                            },
                        )
                    )
                }
                DisposableEffect(systemUIBarsTweaker) {
                    onDispose {
                        systemUIBarsTweaker.tweakStatusBarStyle(
                            SystemBarStyle(
                                color = Color.Transparent,
                                darkIcons =
                                    ThemeUtil.isStatusBarFontDark(),
                            )
                        )
                    }
                }
                GlassCollapsingTopBar(
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(
                        id = R.string.title_topic,
                        topicName,
                    ),
                    onBack = null,
                    expandable = false,
                    isContentScrolled = !isShowTopBarArea,
                    titleAlpha = { topicTitleAlpha },
                    modifier = Modifier.align(Alignment.TopCenter),
                    leading = {
                        GlassTopBarIconButton(
                            onClick = { navigator.navigateUp() },
                            icon = AppIcons.ArrowBackIcon,
                            tint = topBarIconTint,
                            contentDescription = stringResource(
                                id = R.string.button_back
                            ),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun TopicToolbar(
    topicName: String,
    showTitle: Boolean,
    topicId: Long? = null,
) {
    val navigator = LocalNavigator.current
    Toolbar(
        title = {
            if (showTitle) Text(
                text = stringResource(
                    id = R.string.title_topic,
                    topicName
                ),
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            BackNavigationIcon(onBackPressed = {
                val navigateUp =
                    navigator.navigateUp()
            })
        }
    )
}

@Composable
private fun TopicLoadMoreIndicator(
    isLoading: Boolean,
    loadMoreEnd: Boolean,
    willLoad: Boolean,
    hasMore: Boolean,
) {
    Surface(
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(100),
        color = ExtendedTheme.colors.loadMoreIndicator,
        contentColor = ExtendedTheme.colors.text
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(10.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProvideTextStyle(value = MiuixTheme.textStyles.footnote1) {
                when {
                    isLoading -> {
                        InfiniteProgressIndicator(
                            color = ExtendedTheme.colors.primary,
                            size = 24.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.text_loading),
                            style = MiuixTheme.textStyles.footnote1,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    loadMoreEnd -> {
                        Text(
                            text = stringResource(id = R.string.no_more),
                            style = MiuixTheme.textStyles.footnote1,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    hasMore -> {
                        Text(
                            text = if (willLoad) stringResource(id = R.string.release_to_load) else stringResource(
                                id = R.string.pull_to_load
                            ),
                            style = MiuixTheme.textStyles.footnote1,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    else -> {
                        Text(
                            text = if (willLoad) stringResource(id = R.string.release_to_load_latest_posts) else stringResource(
                                id = R.string.pull_to_load_latest_posts
                            ),
                            style = MiuixTheme.textStyles.footnote1,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Phase 489: flat header in the forum page's style
 * (423/426) at the user's word -- topic-image colour
 * banner (shared ImageGradientBanner, 421/486-488
 * recipe) extending under the top bar, info block
 * overlapping its faded bottom edge by 28dp: big round
 * avatar + topic name + description, then the stats
 * row (heat / topic-rank) as big numbers like the
 * forum's follow/thread counts.
 */
@Composable
private fun TopicHeader(
    topicInfo: TopicInfoBean,
    bannerTopExtension: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        val bannerHeight = 150.dp + bannerTopExtension
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
        ) {
            ImageGradientBanner(
                imageUrl = topicInfo.topicImage,
                bannerHeight = bannerHeight,
            )
        }
        val infoOverlap = 28.dp
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .offset(y = -infoOverlap)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val overlapPx = infoOverlap.roundToPx()
                    layout(
                        placeable.width,
                        (placeable.height - overlapPx).coerceAtLeast(0),
                    ) {
                        placeable.placeRelative(0, 0)
                    }
                },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    data = topicInfo.topicImage,
                    size = 72.dp,
                    contentDescription = topicInfo.topicDesc,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.title_topic,
                            topicInfo.topicName
                        ),
                        style = MiuixTheme.textStyles.title2
                            .copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (topicInfo.topicDesc.isNotBlank()) {
                        Text(
                            text = topicInfo.topicDesc,
                            style = MiuixTheme.textStyles.body2,
                            color = ExtendedTheme.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = topicInfo.discussNum.getShortNumString(),
                        style = MiuixTheme.textStyles.title3
                            .copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = stringResource(id = R.string.text_stat_hot),
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "No.${topicInfo.idxNum}",
                        style = MiuixTheme.textStyles.title3
                            .copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = stringResource(id = R.string.hot_topic_rank),
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
