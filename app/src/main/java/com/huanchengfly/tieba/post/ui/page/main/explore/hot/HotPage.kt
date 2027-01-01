package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.repository.FrsPageRepository
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.page.forum.getSortType
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eygraber.compose.placeholder.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.OrangeA700
import com.huanchengfly.tieba.post.ui.common.theme.compose.RedA700
import com.huanchengfly.tieba.post.ui.common.theme.compose.White
import com.huanchengfly.tieba.post.ui.common.theme.compose.Yellow
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.items
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassPillTabRow
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows

// Phase 683: process-level scroll holder, same lesson
// as 662's tab holder. rememberLazyListState's saveable
// slot sits inside two nested pagers (main + explore);
// navigating into a forum/thread and back drops it, so
// the list always reopened at the top. Cold start still
// defaults to the top; within a process the position
// now survives navigation.
private object HotScrollState {
    var firstVisibleItemIndex = 0
    var firstVisibleItemScrollOffset = 0
}

@Composable
fun HotPage(
    topPadding: Dp = 0.dp,
    viewModel: HotViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(HotUiIntent.Load)
        viewModel.initialized = true
    }
    // Phase 530: hoisted so the re-tap handler below can
    // scroll the list (MyLazyColumn's default state was
    // unreachable from here).
    // Phase 683: seeded from the process-level holder
    // instead of rememberLazyListState's saveable slot
    // (dropped across navigation, see HotScrollState).
    val lazyListState = remember {
        LazyListState(
            firstVisibleItemIndex =
                HotScrollState.firstVisibleItemIndex,
            firstVisibleItemScrollOffset =
                HotScrollState.firstVisibleItemScrollOffset,
        )
    }
    // Phase 569: 关闭模糊 gate for the segmented tab row,
    // same as phase 450.
    val performanceMode = rememberGlassPerformanceMode()
    // Phase 569: the category strip lives inside the list,
    // which is itself recorded into the explore/main
    // backdrops -- sampling either would be self-sampling
    // (rc06 skips it). A dedicated unrecorded backdrop
    // keeps the stock component without that: the track
    // wears its resting colour over the page background,
    // as the old pills did.
    val hotTabBackdrop = rememberDualGlassBackdrops().miuix
    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "hot" }
    ) {
        // Phase 530: scroll back to the top before
        // refreshing, as phase 529 did for 首页 --
        // refreshing in place popped the indicator up
        // truncated mid-list. The listener is a suspend
        // collect, so the load only starts once the
        // scroll settles.
        lazyListState.animateScrollToItem(0)
        viewModel.send(HotUiIntent.Load)
    }
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isRefreshing,
        // Phase 244: match the VM's initial true, else the
        // skeleton gate never opens on first entry.
        initial = true
    )
    val topicList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::topicList,
        initial = emptyList()
    )
    val forumList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::forumList,
        initial = emptyList()
    )
    val forumTabs by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::forumTabs,
        initial = ForumRankingFallbackTabs.wrapImmutable()
    )
    val currentTabCode by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::currentTabCode,
        initial = ForumRankingFallbackTabs.first().tabCode
    )
    val isLoadingForumList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isLoadingForumList,
        initial = false
    )
    val forumSortRule by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::forumSortRule,
        initial = ""
    )
    val threadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadList,
        initial = emptyList()
    )
    val threadLabels by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadLabels,
        initial = emptyList()
    )
    val threadTabs by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadTabs,
        initial = ThreadRankingFallbackTabs.wrapImmutable()
    )
    val currentThreadTabCode by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::currentThreadTabCode,
        initial = ThreadRankingFallbackTabs.first().tabCode
    )
    val isLoadingThreadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isLoadingThreadList,
        initial = false
    )
    // Phase 668: per-section failure flags.
    val topicFailed by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::topicFailed,
        initial = false
    )
    val forumFailed by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::forumFailed,
        initial = false
    )
    val threadFailed by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadFailed,
        initial = false
    )
    // Phase 667: threadbang has no pagination fields
    // (no pn/rn in the signed query, no has_more in
    // the bean -- checked, not guessed), so the full
    // ranking arrives at once; show the first ten
    // with a local expand row for the rest. Keyed by
    // tab so switching measures collapses again.
    var threadExpanded by remember(currentThreadTabCode) {
        mutableStateOf(false)
    }
    // Phase 683: record/restore the scroll position.
    // Recording is gated on data being present: before
    // the lists land the column has only the section
    // headers/tabs, and the seeded index would clamp
    // to near the top and overwrite the holder with
    // that clamped value. Restore runs once data is
    // present, covering the same clamp on the way in.
    val hotDataReady = topicList.isNotEmpty() ||
        forumList.isNotEmpty() || threadList.isNotEmpty()
    var hotScrollRestored by remember { mutableStateOf(false) }
    LaunchedEffect(hotDataReady) {
        if (hotDataReady && !hotScrollRestored) {
            hotScrollRestored = true
            if (lazyListState.firstVisibleItemIndex !=
                HotScrollState.firstVisibleItemIndex ||
                lazyListState.firstVisibleItemScrollOffset !=
                HotScrollState.firstVisibleItemScrollOffset
            ) {
                lazyListState.scrollToItem(
                    HotScrollState.firstVisibleItemIndex,
                    HotScrollState.firstVisibleItemScrollOffset,
                )
            }
        }
    }
    LaunchedEffect(lazyListState, hotDataReady) {
        if (!hotDataReady) return@LaunchedEffect
        snapshotFlow {
            lazyListState.firstVisibleItemIndex to
                lazyListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            HotScrollState.firstVisibleItemIndex = index
            HotScrollState.firstVisibleItemScrollOffset = offset
        }
    }
    SkeletonCrossfade(
        visible = topicList.isEmpty() && forumList.isEmpty() &&
            threadList.isEmpty() && isLoading,
        modifier = Modifier.fillMaxSize(),
        skeleton = { ThreadListSkeleton(topPadding = topPadding) },
    ) {
    HyperPullRefreshBox(
        // Phase 252: first load shows the skeleton, not
        // the pull-refresh spinner.
        isRefreshing = isLoading && (topicList.isNotEmpty() ||
            forumList.isNotEmpty() || threadList.isNotEmpty()),
        onRefresh = { viewModel.send(HotUiIntent.Load) },
        topPadding = topPadding
    ) {
        MyLazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = topPadding, bottom = FloatingBarClearance),
        ) {
            // Phase 661: reserve the 热点 section while
            // loading. It used to appear only once topics
            // arrived, inserted above 热吧; the lazy list
            // anchors on the first visible key, so the
            // viewport stayed on 热吧 and every entry
            // opened mid-page instead of at the top.
            if (topicList.isNotEmpty() || isLoading || topicFailed) {
                // Phase 654: the topic ranking moves into a
                // single stock MiuixCard (same geometry and
                // colours as the forum ranking cards below),
                // one column: seven topics, then the
                // more-topics row. Row taps are unchanged;
                // the card itself is not clickable.
                // Phase 656: the in-card 话题榜 chip becomes
                // a section big title above the card
                // (最有料热点), matching the 最有料吧 title
                // above the forum tabs below; no divider
                // between the two sections (654 removed it).
                item(key = "TopicTitle") {
                    SectionTitle(
                        text = stringResource(
                            id = R.string.hot_topic_rank
                        )
                    )
                }
                item(key = "TopicList") {
                    Container {
                        MiuixCard(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp,
                            ),
                            insideMargin = PaddingValues(
                                horizontal = 16.dp,
                                vertical = 12.dp,
                            ),
                            colors = hyperCardColors(),
                        ) {
                            if (topicList.isEmpty() && topicFailed && !isLoading) {
                                SectionFailureRow {
                                    viewModel.send(HotUiIntent.Load)
                                }
                            } else if (topicList.isEmpty()) {
                                // Phase 661: same-height
                                // placeholder rows (7 topics
                                // + more row) so the card
                                // does not grow when topics
                                // land.
                                repeat(8) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(36.dp)
                                    )
                                }
                            }
                            topicList.take(7).forEachIndexed { index, item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        // Phase 783: each topic row is
                                        // the expansion source (the
                                        // section is one card of rows;
                                        // binding the whole card once
                                        // per topic would record it
                                        // seven times).
                                        .tiebaNavTransitionSource(
                                            route = TopicDetailPageDestination(
                                                item.get { topicId },
                                                item.get { topicName },
                                                expandSource = "hot-topic",
                                            ),
                                            cornerRadius = 12.dp,
                                            containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                            sourceKey = "topic-hot-${item.get { topicId }}",
                                        )
                                        .debounceClickable(onClick = {
                                            navigator.navigate(
                                                TopicDetailPageDestination(
                                                    item.get { topicId },
                                                    item.get { topicName },
                                                    expandSource = "hot-topic",
                                                )
                                            )
                                        })
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.Bold,
                                        color = when (index) {
                                            0 -> RedA700
                                            1 -> OrangeA700
                                            2 -> Yellow
                                            else -> ExtendedTheme.colors.text.copy(
                                                alpha = 0.6f
                                            )
                                        },
                                        fontFamily = FontFamily(
                                            Typeface.createFromAsset(
                                                LocalContext.current.assets,
                                                "bebas.ttf"
                                            )
                                        ),
                                        modifier = Modifier
                                            .padding(bottom = 2.dp)
                                    )
                                    Text(
                                        text = item.get { topicName },
                                        style = MiuixTheme.textStyles.body2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    when (item.get { tag }) {
                                        2 -> Text(
                                            text = stringResource(id = R.string.topic_tag_hot),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(RedA700)
                                                .padding(vertical = 2.dp, horizontal = 4.dp)
                                        )

                                        1 -> Text(
                                            text = stringResource(id = R.string.topic_tag_new),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(OrangeA700)
                                                .padding(vertical = 2.dp, horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (topicList.isNotEmpty()) ProvideContentColor(color = ExtendedTheme.colors.primary) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .debounceClickable(onClick = {
                                            navigator.navigate(HotTopicListPageDestination)
                                        })
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.tip_more_topic),
                                        style = MiuixTheme.textStyles.body2,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = AppIcons.KeyboardArrowRightIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Phase 645/646: below the topic ranking, the old
            // category thread list is replaced by the forum
            // ranking (最有料吧): the official measures,
            // forums below. Tabs self-discover from the
            // server (name/tab_code, server order); until
            // then the known four show with official labels.
            // Phase 649: six official labels in the stock
            // GlassSegmentedTabRow divided the row equally
            // and every label ellipsised to "...". The strip
            // is now GlassPillTabRow (the forum plate's
            // GlassScrollableTabRow fork, 402/616): pills
            // size to their text, the row scrolls sideways,
            // and the selected pill is followed into view.
            // Tap to switch; the content itself does not
            // swipe.
            // Phase 656: section big title above the forum
            // ranking tabs, same style as 最有料热点 above.
            item(key = "ForumTitle") {
                SectionTitle(
                    text = stringResource(
                        id = R.string.hot_forum_rank_title
                    )
                )
            }
            item(key = "ForumTabs") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = 4.dp,
                        ),
                ) {
                    val tabSwitchHaptic =
                        rememberTabSwitchHaptic()
                    GlassPillTabRow(
                        tabs = forumTabs.map { it.get { name } },
                        selectedIndex = forumTabs
                            .indexOfFirst { it.get { tabCode } == currentTabCode }
                            .coerceAtLeast(0),
                        onSelect = { index ->
                            val tabCode = forumTabs[index].get { tabCode }
                            if (tabCode != currentTabCode) {
                                tabSwitchHaptic()
                                viewModel.send(
                                    HotUiIntent.RefreshForumList(
                                        tabCode
                                    )
                                )
                            }
                        },
                        // Phase 569: dedicated unrecorded
                        // backdrop (see above); performance
                        // mode drops glass and shadow, as
                        // the segmented row did.
                        backdrop = if (performanceMode) {
                            null
                        } else {
                            hotTabBackdrop
                        },
                        shadowEnabled = !performanceMode,
                        // Phase 657: smaller pills on
                        // the hot page only.
                        compact = true,
                    )
                }
            }
            item(key = "ForumListTip") {
                Container(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = forumSortRule.ifEmpty {
                            stringResource(id = R.string.hot_forum_rank_rule)
                        },
                        color = ExtendedTheme.colors.textSecondary,
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }
            if (forumFailed && forumList.isEmpty() && !isLoadingForumList) {
                item(key = "ForumFailure") {
                    Container {
                        MiuixCard(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp,
                            ),
                            insideMargin = PaddingValues(16.dp),
                            colors = hyperCardColors(),
                        ) {
                            SectionFailureRow {
                                viewModel.send(
                                    HotUiIntent.RefreshForumList(
                                        currentTabCode
                                    )
                                )
                            }
                        }
                    }
                }
            }
            val forumSlotCount =
                if (isLoadingForumList) 10 else forumList.size
            items(
                count = forumSlotCount,
                key = { index -> "ForumSlot_$index" },
            ) { index ->
                SkeletonCrossfade(
                    visible = isLoadingForumList,
                    modifier = Modifier.fillMaxWidth(),
                    skeleton = { ThreadListItemPlaceholder() },
                ) {
                    val item = forumList.getOrNull(index) ?: return@SkeletonCrossfade
                    val forumName = item.get { forumName }.orEmpty()
                    Container {
                        MiuixCard(
                            pressFeedbackType = rememberCardPressFeedbackType(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                // Phase 783: press-prefetch +
                                // expansion source, same recipe
                                // as the home forum cards (766/778).
                                .onPressPrefetch {
                                    if (forumName.isNotEmpty()) {
                                        FrsPageRepository.prefetch(
                                            forumName,
                                            getSortType(context, forumName),
                                        )
                                    }
                                }
                                .tiebaNavTransitionSource(
                                    route = ForumPageDestination(
                                        forumName,
                                        expandSource = "hot-forum",
                                    ),
                                    cornerRadius = 16.dp,
                                    containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                    sourceKey = "forum-hot-${item.get { forumId } ?: forumName}",
                                ),
                            insideMargin = PaddingValues(16.dp),
                            colors = hyperCardColors(),
                            onClick = {
                                if (forumName.isNotEmpty()) {
                                    navigator.navigate(
                                        ForumPageDestination(
                                            forumName,
                                            expandSource = "hot-forum",
                                        )
                                    )
                                }
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val rankColor = when (index) {
                                    0 -> RedA700
                                    1 -> OrangeA700
                                    2 -> Yellow
                                    else -> ExtendedTheme.colors.text.copy(
                                        alpha = 0.6f
                                    )
                                }
                                Text(
                                    text = "${index + 1}",
                                    color = rankColor,
                                    fontWeight = FontWeight.Bold,
                                    style = MiuixTheme.textStyles.headline2,
                                )
                                Avatar(
                                    data = item.get { avatar },
                                    size = 44.dp,
                                    contentDescription = null,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = forumName,
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val memberCount = item.get { memberCount }
                                        ?.toLongOrNull()
                                    if (memberCount != null) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.forum_rank_members,
                                                memberCount.getShortNumString(),
                                            ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = ExtendedTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                val scoreDesc = item.get { scoreDesc }.orEmpty()
                                if (scoreDesc.isNotEmpty()) {
                                    Text(
                                        text = scoreDesc,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = rankColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Phase 658: 热贴 below all of 最有料吧 --
            // section big title, stock GlassSegmentedTabRow
            // (equal shares fit three short labels) with
            // 浏览最多贴/点赞最多/盖楼最多, thread cards
            // below. Same 569 recipe as the old category
            // strip: dedicated unrecorded backdrop, themed
            // indicator, material=null, switch haptic.
            item(key = "ThreadTitle") {
                SectionTitle(
                    text = stringResource(
                        id = R.string.hot_thread_rank_title
                    )
                )
            }
            item(key = "ThreadTabs") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = 4.dp,
                        ),
                ) {
                    val tabSwitchHaptic =
                        rememberTabSwitchHaptic()
                    GlassSegmentedTabRow(
                        tabs = threadTabs.map { it.get { name } },
                        selectedIndex = threadTabs
                            .indexOfFirst {
                                it.get { tabCode } == currentThreadTabCode
                            }
                            .coerceAtLeast(0),
                        onSelect = { index ->
                            val tabCode = threadTabs[index].get { tabCode }
                            if (tabCode != currentThreadTabCode) {
                                tabSwitchHaptic()
                                viewModel.send(
                                    HotUiIntent.RefreshThreadList(
                                        tabCode
                                    )
                                )
                            }
                        },
                        backdrop = hotTabBackdrop,
                        modifier = Modifier.fillMaxWidth(),
                        surfaceAlpha = if (performanceMode) 0f else 1f,
                        indicatorColor = segmentedIndicatorColor(),
                        material = null,
                        shadow = if (performanceMode) {
                            null
                        } else {
                            GlassShadows.Float
                        },
                    )
                }
            }
            if (threadFailed && threadList.isEmpty() && !isLoadingThreadList) {
                item(key = "ThreadFailure") {
                    Container {
                        MiuixCard(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp,
                            ),
                            insideMargin = PaddingValues(16.dp),
                            colors = hyperCardColors(),
                        ) {
                            SectionFailureRow {
                                viewModel.send(
                                    HotUiIntent.RefreshThreadList(
                                        currentThreadTabCode
                                    )
                                )
                            }
                        }
                    }
                }
            }
            val threadSlotCount = when {
                isLoadingThreadList -> 10
                threadExpanded -> threadList.size
                else -> minOf(10, threadList.size)
            }
            items(
                count = threadSlotCount,
                key = { index -> "ThreadSlot_$index" },
            ) { index ->
                SkeletonCrossfade(
                    visible = isLoadingThreadList,
                    modifier = Modifier.fillMaxWidth(),
                    skeleton = { ThreadListItemPlaceholder() },
                ) {
                    val item = threadList.getOrNull(index)
                        ?: return@SkeletonCrossfade
                    val threadId = item.get { threadId() }
                    Container {
                        MiuixCard(
                            pressFeedbackType = rememberCardPressFeedbackType(),
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp,
                            )
                                // Phase 783: press-prefetch +
                                // expansion source, same recipe
                                // as the feed thread cards (766/778).
                                // Binding route only exists when
                                // the thread id parsed; otherwise
                                // the card is inert as before.
                                .onPressPrefetch {
                                    if (threadId != null) {
                                        PbPageRepository.prefetch(
                                            threadId,
                                            item.get { fid }?.toLongOrNull(),
                                        )
                                    }
                                }
                                .then(
                                    if (threadId != null) {
                                        Modifier.tiebaNavTransitionSource(
                                            route = ThreadPageDestination(
                                                threadId = threadId,
                                                forumId = item.get { fid }
                                                    ?.toLongOrNull(),
                                                expandSource = "hot-thread",
                                            ),
                                            cornerRadius = 16.dp,
                                            containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                            sourceKey = "thread-hot-$threadId",
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            insideMargin = PaddingValues(16.dp),
                            colors = hyperCardColors(),
                            onClick = {
                                if (threadId != null) {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            threadId = threadId,
                                            forumId = item.get { fid }
                                                ?.toLongOrNull(),
                                            expandSource = "hot-thread",
                                        )
                                    )
                                }
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val rankColor = when (index) {
                                    0 -> RedA700
                                    1 -> OrangeA700
                                    2 -> Yellow
                                    else -> ExtendedTheme.colors.text.copy(
                                        alpha = 0.6f
                                    )
                                }
                                Text(
                                    text = "${index + 1}",
                                    color = rankColor,
                                    fontWeight = FontWeight.Bold,
                                    style = MiuixTheme.textStyles.headline2,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = item.get { title }.orEmpty(),
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val authorName = item.get { author }
                                        ?.displayName().orEmpty()
                                    val forumName = item.get { forumName() }
                                    val meta = listOf(authorName, forumName)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(
                                            text = meta,
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = ExtendedTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                val label = threadLabels
                                    .getOrNull(index)?.get().orEmpty()
                                if (label.isNotEmpty()) {
                                    Text(
                                        text = label,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = rankColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Phase 667: local expand/collapse for the
            // rest of the ranking (no server paging).
            if (!isLoadingThreadList && threadList.size > 10) {
                item(key = "ThreadExpand") {
                    Container {
                        MiuixCard(
                            pressFeedbackType = rememberCardPressFeedbackType(),
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 5.dp,
                            ),
                            insideMargin = PaddingValues(16.dp),
                            colors = hyperCardColors(),
                            onClick = {
                                threadExpanded = !threadExpanded
                            },
                        ) {
                            Text(
                                text = if (threadExpanded) {
                                    stringResource(
                                        id = R.string.hot_thread_collapse
                                    )
                                } else {
                                    stringResource(
                                        id = R.string.hot_thread_expand,
                                        threadList.size,
                                    )
                                },
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.Bold,
                                color = ExtendedTheme.colors.primary,
                            )
                        }
                    }
                }
            }
        }

    }
    }
}

/**
 * Phase 668: visible per-section failure state with
 * retry, replacing the old silent-empty degrade.
 */
@Composable
private fun SectionFailureRow(onRetry: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(id = R.string.hot_section_failed),
            style = MiuixTheme.textStyles.body2,
            color = ExtendedTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(id = R.string.button_retry),
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Bold,
            color = ExtendedTheme.colors.primary,
            modifier = Modifier
                .debounceClickable(onClick = onRetry)
                .padding(vertical = 8.dp, horizontal = 4.dp),
        )
    }
}

@Composable
private fun ThreadListItemPlaceholder() {
    Row(modifier = Modifier.padding(all = 16.dp)) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "1",
                fontWeight = FontWeight.Bold,
                style = MiuixTheme.textStyles.footnote2,
                color = ExtendedTheme.colors.background,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .wrapContentSize()
                    .placeholder(visible = true, color = ExtendedTheme.colors.card)
                    .padding(vertical = 1.dp, horizontal = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "",
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(visible = true, color = ExtendedTheme.colors.card)
                )
                Text(
                    text = stringResource(id = R.string.hot_num, "666"),
                    style = MiuixTheme.textStyles.footnote1,
                    color = ExtendedTheme.colors.textSecondary,
                    modifier = Modifier.placeholder(visible = true, color = ExtendedTheme.colors.card)
                )
            }
        }

    }
}

// Phase 656: section big title (最有料热点 / 最有料吧),
// title3 bold -- the same size as the page big title.
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.title3,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = 4.dp,
        ),
    )
}
