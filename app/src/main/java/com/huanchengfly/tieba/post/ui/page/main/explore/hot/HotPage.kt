package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import com.huanchengfly.tieba.post.ui.common.theme.compose.OrangeA700
import com.huanchengfly.tieba.post.ui.common.theme.compose.RedA700
import com.huanchengfly.tieba.post.ui.common.theme.compose.White
import com.huanchengfly.tieba.post.ui.common.theme.compose.Yellow
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.items
import com.huanchengfly.tieba.post.ui.widgets.compose.itemsIndexed
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.ramcosta.composedestinations.annotation.Destination
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows

@Destination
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
    val lazyListState = rememberLazyListState()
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
    val threadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadList,
        initial = emptyList()
    )
    val tabList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::tabList,
        initial = emptyList()
    )
    val currentTabCode by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::currentTabCode,
        initial = "all"
    )
    val isLoadingThreadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isLoadingThreadList,
        initial = false
    )
    SkeletonCrossfade(
        visible = topicList.isEmpty() && threadList.isEmpty() && isLoading,
        modifier = Modifier.fillMaxSize(),
        skeleton = { ThreadListSkeleton(topPadding = topPadding) },
    ) {
    HyperPullRefreshBox(
        // Phase 252: first load shows the skeleton, not
        // the pull-refresh spinner.
        isRefreshing = isLoading && (topicList.isNotEmpty() || threadList.isNotEmpty()),
        onRefresh = { viewModel.send(HotUiIntent.Load) },
        topPadding = topPadding
    ) {
        MyLazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = topPadding, bottom = FloatingBarClearance),
        ) {
            if (topicList.isNotEmpty()) {
                item(key = "TopicHeader") {
                    Container {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .padding(horizontal = 16.dp)
                        ) { ChipHeader(text = stringResource(id = R.string.hot_topic_rank)) }
                    }
                }
                item(key = "TopicList") {
                    Container {
                        VerticalGrid(
                            column = 2,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                items = topicList,
                            ) { index, item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                        .debounceClickable(onClick =  {
                                            navigator.navigate(TopicDetailPageDestination(item.get { topicId }, item.get { topicName }))
                                        })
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
                            item {
                                ProvideContentColor(color = ExtendedTheme.colors.primary) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .debounceClickable( onClick =  {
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
                item(key = "TopicDivider") {
                    Container {
                        VerticalDivider(
                            modifier = Modifier
                                .padding(top = 16.dp, bottom = 8.dp)
                                .padding(horizontal = 16.dp),
                            thickness = 2.dp
                        )
                    }
                }
            }
            if (threadList.isNotEmpty()) {
                if (tabList.isNotEmpty()) {
                    item(key = "ThreadTabs") {
                        // Phase 569: stock Miuix
                        // GlassSegmentedTabRow (450/550 recipe)
                        // in place of the 5-column pill grid.
                        // Tap or drag the indicator to switch;
                        // the content itself does not swipe.
                        val tabCodes = listOf("all") +
                            tabList.map { it.get { tabCode } }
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
                                tabs = listOf(
                                    stringResource(
                                        id = R.string.tab_all_hot_thread,
                                    ),
                                ) + tabList.map { it.get { tabName } },
                                selectedIndex = tabCodes
                                    .indexOf(currentTabCode)
                                    .coerceAtLeast(0),
                                onSelect = { index ->
                                    val tabCode = tabCodes[index]
                                    if (tabCode != currentTabCode) {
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
                                surfaceAlpha = if (performanceMode) {
                                    0f
                                } else {
                                    1f
                                },
                                // Phase 459: themed indicator.
                                indicatorColor = segmentedIndicatorColor(),
                                // Phase 460: no material colour
                                // layers, only the style blur.
                                material = null,
                                shadow = if (performanceMode) {
                                    null
                                } else {
                                    GlassShadows.Float
                                },
                            )
                        }
                    }
                }
                item(key = "ThreadListTip") {
                    Container(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.hot_thread_rank_rule),
                            color = ExtendedTheme.colors.textSecondary,
                            style = MiuixTheme.textStyles.footnote2,
                            fontWeight = FontWeight.Normal,
                        )
                    }
                }
                val threadSlotCount =
                    if (isLoadingThreadList) 10 else threadList.size
                items(
                    count = threadSlotCount,
                    key = { index -> "ThreadSlot_$index" },
                ) { index ->
                    SkeletonCrossfade(
                        visible = isLoadingThreadList,
                        modifier = Modifier.fillMaxWidth(),
                        skeleton = { ThreadListItemPlaceholder() },
                    ) {
                        val item = threadList.getOrNull(index) ?: return@SkeletonCrossfade
                        Container {
                            MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(), 
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                insideMargin = PaddingValues(0.dp),
                                colors = hyperCardColors(),
                            ) {
                            FeedCard(
                                item = item,
                                onClick = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            threadId = it.id,
                                            threadInfo = it
                                        )
                                    )
                                },
                                onClickReply = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            threadId = it.id,
                                            scrollToReply = true
                                        )
                                    )
                                },
                                onAgree = {
                                    viewModel.send(
                                        HotUiIntent.Agree(
                                            threadId = it.threadId,
                                            postId = it.firstPostId,
                                            hasAgree = it.hasAgree
                                        )
                                    )
                                },
                                onClickForum = { navigator.navigate(ForumPageDestination(it.name)) },
                                onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val color = when (index) {
                                        0 -> RedA700
                                        1 -> OrangeA700
                                        2 -> Yellow
                                        else -> ExtendedTheme.colors.text.copy(
                                            alpha = 0.6f
                                        )
                                    }
                                    Text(
                                        text = "${index + 1}",
                                        color = color,
                                        fontWeight = FontWeight.Bold,
                                        style = MiuixTheme.textStyles.headline2
                                    )
                                    Text(
                                        text = stringResource(
                                            id = R.string.hot_num,
                                            item.get { hotNum }.getShortNumString()
                                        ),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = color
                                    )
                                }
                            }
                            }
                        }
//                        ThreadListItem(
//                            index = index,
//                            itemHolder = item,
//                            onClick = {
//                                navigator.navigate(
//                                    ThreadPageDestination(
//                                        threadId = it.id,
//                                        threadInfo = it
//                                    )
//                                )
//                            }
//                        )
                    }
                }
            }
        }

    }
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

@Composable
private fun ChipHeader(
    text: String,
    invert: Boolean = false,
    modifier: Modifier = Modifier
) {
    Text(
        color = if (invert) ExtendedTheme.colors.onPrimary else MiuixTheme.colorScheme.onSecondaryContainer,
        style = MiuixTheme.textStyles.footnote1,
        fontWeight = FontWeight.Bold,
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .then(modifier)
            .background(color = if (invert) ExtendedTheme.colors.primary else MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    )
}
