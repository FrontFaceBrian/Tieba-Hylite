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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.TopicInfoBean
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
import androidx.compose.animation.core.animateFloatAsState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import androidx.compose.foundation.layout.PaddingValues
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource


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
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }
    // Phase 185: the header is now the list's first item
    // (full-height page), so the title capsule follows the
    // list's own scroll position instead of the removed
    // nested-scroll collapse bookkeeping.
    val isShowTopBarArea by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 &&
                lazyListState.firstVisibleItemScrollOffset < headerHeight / 2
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
                            contentPadding = PaddingValues(
                                top = topClearance,
                                bottom = 16.dp
                            ),
                        ) {
                            item(key = "topic_header") {
                                Box(
                                    modifier = Modifier.onSizeChanged {
                                        headerHeight = it.height.toFloat()
                                    }
                                ) {
                                    topicInfo?.let {
                                        TopicHeader(
                                            it,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = 12.dp,
                                                    vertical = 5.dp
                                                )
                                        )
                                    }
                                }
                            }
                                    itemsIndexed(
                                        items = relateThread,
                                        key = { _, item -> "${item.feedId}" },
                                    ) { index, item ->
                                        Container {
                                            MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                    // Phase 802: press-prefetch +
                                                    // expansion source (766/778
                                                    // recipe); reply/forum/user
                                                    // inner clicks stay unmarked.
                                                    .onPressPrefetch {
                                                        PbPageRepository.prefetch(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                        )
                                                    }
                                                    .navTransitionSource(
                                                        route = ThreadPageDestination(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                            expandSource = "topic-thread",
                                                        ),
                                                        cornerRadius = 16.dp,
                                                        containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                                        sourceKey = "topic-thread-${item.feedId}-${item.threadInfo.threadId}",
                                                    ),
                                                insideMargin = PaddingValues(0.dp),
                                                colors = hyperCardColors(),
                                            ) {
                                                FeedCard(
                                                    item = wrapImmutable(item),
                                                    onClick = {
                                                        navigator.navigate(
                                                            ThreadPageDestination(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId,
                                                                expandSource = "topic-thread",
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
                // ProgressiveBlurEdge. Phase 513: the
                // topic header sits on a visible card
                // fill (508 forum-rules route), so the
                // band samples card surface instead of
                // bare dense text and the 498/507 6dp
                // house band is dropped -- stock 32dp
                // default again. Phase 489's flat
                // banner header reverted at the user's
                // word, the 485 centred title stays.
                val topicTitleAlpha by animateFloatAsState(
                    targetValue = if (isShowTopBarArea) 0f else 1f,
                    label = "topicTitleAlpha"
                )
                GlassCollapsingTopBar(
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(
                        id = R.string.title_topic,
                        topicName,
                    ),
                    onBack = { navigator.navigateUp() },
                    expandable = false,
                    isContentScrolled = !isShowTopBarArea,
                    titleAlpha = { topicTitleAlpha },
                    modifier = Modifier.align(Alignment.TopCenter),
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

@Composable
private fun TopicHeader(
    topicInfo: TopicInfoBean,
    modifier: Modifier = Modifier,
) {
    // Phase 513: visible card fill under the header
    // (508 forum-rules route: hyperCardColors, 16dp
    // inside margin, non-clickable overload so no
    // press feedback). The fill is what the stock
    // progressive band samples, so dense header text
    // no longer mosaics under it.
    MiuixCard(
        // Phase 628: same card press as every other card.
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        colors = hyperCardColors(),
    ) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                data = topicInfo.topicImage,
                size = Sizes.Large,
                contentDescription = topicInfo.topicDesc,
                shape = RoundedCornerShape(4.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.title_topic, topicInfo.topicName),
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(id = R.string.topic_index, topicInfo.idxNum),
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        id = R.string.hot_num, topicInfo.discussNum.getShortNumString()
                    ),
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

        }
    }
}
}
