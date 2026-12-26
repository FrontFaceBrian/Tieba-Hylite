package com.huanchengfly.tieba.post.ui.page.history

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListPage
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://history")
    ]
)
@Composable
fun HistoryPage(
    navigator: DestinationsNavigator
) {
    val pagerState = rememberPagerState { 2 }
    val coroutineScope = rememberCoroutineScope()
    val scaffoldState = rememberScaffoldState()

    val context = LocalContext.current

    // Phase 78: HyperOS pass -- floating glass top row and a
    // glass segmented capsule for the two tabs; the pager
    // records the backdrops they sample. Phase 450: the
    // hand-rolled capsule is the stock Miuix
    // GlassSegmentedTabRow now (same joined track with a
    // sliding indicator, drag-to-switch built in).
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val historyMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(historyMiuixBackdrop)
    // Phase 378: stock GlassTopAppBar (batch 2). Each tab
    // keeps its own scroll behavior so the bar's collapse
    // follows whichever tab is in front, like the old
    // provider-driven CollapseScrollState did; the tab row
    // is pinned in the bar's bottomContent.
    // Phase 553: the collapse is driven by the current
    // list's own geometry (forum plate arrangement,
    // 40/447), not by the bar's nested-scroll connection.
    // The stock connection pre-consumes the scroll delta
    // to collapse first -- tab row moving over stationary
    // content, then content sliding under the pinned row
    // -- two stages. Reading item 0's layout offset and
    // writing heightOffset instead glues the large title
    // and the tab row to the content: all three move
    // 1:1 until the bar is collapsed and the row pins
    // under the compact row, and pulling back down
    // expands in the same motion. No snap: stopping
    // mid-collapse stays there, like the forum plate
    // (425). Item offsets start at the content-padding
    // edge (427) and the top padding is taller than the
    // collapse range, so item 0 stays laid out across
    // the whole range; past it the list counts as far.
    // An empty / not-yet-laid-out list reports nothing
    // and the held collapse stands (forum held value).
    val threadListState = rememberLazyListState()
    val forumListState = rememberLazyListState()
    val threadScrollBehavior = rememberGlassTopBarScrollBehavior()
    val forumScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 715: systemBars, not statusBars (701/713
    // missed this page) -- see UserProfilePage.
    val statusBarTop = WindowInsets.systemBars
        .asPaddingValues()
        .calculateTopPadding()
    InsertionSnapEffect(threadListState)
    InsertionSnapEffect(forumListState)
    val currentListState = if (pagerState.currentPage == 0) {
        threadListState
    } else {
        forumListState
    }
    val currentScrollBehavior = if (pagerState.currentPage == 0) {
        threadScrollBehavior
    } else {
        forumScrollBehavior
    }
    // Phase 553: fallback collapse cap until the bar's
    // first layout writes the real heightOffsetLimit
    // (-large-title height); the state setter coerces
    // to the limit once it exists.
    val collapseCapFallbackPx = with(LocalDensity.current) {
        CollapseChromeDefaults.LargeTitleBlockHeight.toPx()
    }
    LaunchedEffect(currentListState, currentScrollBehavior) {
        snapshotFlow {
            val info = currentListState.layoutInfo
            Triple(
                info.totalItemsCount,
                currentListState.firstVisibleItemIndex,
                info.visibleItemsInfo
                    .firstOrNull { it.index == 0 }?.offset,
            )
        }.collect { (itemCount, firstIndex, item0Offset) ->
            if (itemCount == 0) return@collect
            val scrolledPx = when {
                item0Offset != null -> -item0Offset.toFloat()
                firstIndex > 0 -> Float.MAX_VALUE
                else -> return@collect
            }
            val state = currentScrollBehavior.state
            val limitPx = -state.heightOffsetLimit
            val capPx = if (limitPx > 0f && limitPx < 10_000f) {
                limitPx
            } else {
                collapseCapFallbackPx
            }
            val offset = -scrolledPx.coerceIn(0f, capPx)
            if (state.heightOffset != offset) {
                state.heightOffset = offset
            }
            if (state.contentOffset != offset) {
                state.contentOffset = offset
            }
        }
    }
    // Phase 553: vertical drags on the tab band scroll
    // the current list (473 forum / 501 profile
    // forwarding); the target is read per dispatch so
    // tab switches retarget the drag. The row's own
    // horizontal drag and taps keep their axes.
    val historyTabScrollable = remember {
        HistoryListForwardingScrollable {
            if (pagerState.currentPage == 0) {
                threadListState
            } else {
                forumListState
            }
        }
    }
    val historyContentTop = statusBarTop + CollapseChromeDefaults.TopBarHeight +
        HistoryTabsBandHeight + CollapseChromeDefaults.LargeTitleBlockHeight
    // Phase 450: 关闭模糊 -- the stock tab row takes a
    // non-null backdrop and, inside the bar, falls back to
    // it when the bar's own backdrop is null (performance
    // mode), so gate the material here: surfaceAlpha 0
    // keeps the resting track fill and disables the glass
    // layer, and the shadow goes with it, matching the
    // bar's own performance treatment.
    val performanceMode = rememberGlassPerformanceMode()
    val onDeleteAll: () -> Unit = {
        coroutineScope.launch {
            HistoryUtil.deleteAll()
            emitGlobalEvent(HistoryListUiEvent.DeleteAll)
            launch {
                AppToast.showSnackbar(
                    context.getString(R.string.toast_clear_success)
                )
            }
        }
    }

    MyScaffold(
        backgroundColor = Color.Transparent,
        scaffoldState = scaffoldState,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(historyMiuixBackdrop)
            ) {
                ProvideNavigator(navigator = navigator) {
                    // Phase 450: the pager stays swipeable;
                    // the tab row reads currentPage, so a
                    // swipe flips the selection (and the
                    // stock indicator springs over) as the
                    // page settles past halfway, and tapping
                    // or dragging a tab animates the pager.
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize(),
                        key = { it },
                        verticalAlignment = Alignment.Top,
                        userScrollEnabled = true,
                    ) {
                        if (it == 0) {
                            HistoryListPage(
                                type = HistoryUtil.TYPE_THREAD,
                                listState = threadListState,
                                topPadding = historyContentTop,
                            )
                        } else {
                            HistoryListPage(
                                type = HistoryUtil.TYPE_FORUM,
                                listState = forumListState,
                                topPadding = historyContentTop,
                            )
                        }
                    }
                }
            }
            // Phase 378: stock glass bar; delete action in
            // the trailing slot. Phase 450: the category
            // strip is the stock Miuix GlassSegmentedTabRow
            // pinned in bottomContent, full width on the
            // 12dp content margin; its default 40dp track
            // plus 4dp above/below keeps the old 48dp band,
            // so the lists' top padding is unchanged.
            GlassCollapsingTopBar(
                backdrop = historyMiuixBackdrop,
                title = stringResource(id = R.string.title_history),
                scrollBehavior = currentScrollBehavior,
                onBack = { navigator.navigateUp() },
                isContentScrolled =
                    currentListState.canScrollBackward,
                modifier = Modifier.align(Alignment.TopCenter),
                bottomContent = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Phase 553: band drags scroll
                            // the list (see above).
                            .scrollable(
                                historyTabScrollable,
                                Orientation.Vertical,
                                reverseDirection = true,
                            )
                            .padding(
                                horizontal = 12.dp,
                                vertical = 4.dp,
                            ),
                    ) {
                        val tabSwitchHaptic = rememberTabSwitchHaptic()
                        GlassSegmentedTabRow(
                            tabs = listOf(
                                stringResource(
                                    id = R.string.title_history_thread,
                                ),
                                stringResource(
                                    id = R.string.title_history_forum,
                                ),
                            ),
                            selectedIndex = pagerState.currentPage,
                            onSelect = { page ->
                                if (page != pagerState.currentPage) {
                                    tabSwitchHaptic()
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(page)
                                    }
                                }
                            },
                            backdrop = historyMiuixBackdrop,
                            modifier = Modifier.fillMaxWidth(),
                            surfaceAlpha = if (performanceMode) 0f else 1f,
                            // Phase 459: themed indicator (stock default is a
                            // near-grey 13%/6% tint); selected label unchanged.
                            indicatorColor = segmentedIndicatorColor(),
                            // Phase 460: no material colour layers --
                            // the stock puredThinGlass layers (plus the
                            // top bar's actionBarMask underlay inside
                            // bottomContent) flattened the sampled
                            // content into a solid-looking track; null
                            // keeps only the style blur so content
                            // scrolling under the track stays visible.
                            material = null,
                            shadow = if (performanceMode) {
                                null
                            } else {
                                GlassShadows.Float
                            },
                        )
                    }
                },
                trailing = {
                    GlassTopBarIconButton(
                        onClick = onDeleteAll,
                        icon = AppIcons.DeleteIcon,
                        contentDescription = stringResource(
                            id = R.string.title_history_delete,
                        ),
                    )
                },
            )
        }
    }

}

/** Height of the pinned tab-row band under the bar (phase 103). */
private val HistoryTabsBandHeight = 48.dp

/**
 * Phase 553: passes scrolling on to whichever tab list
 * is in view, so dragging the tab band scrolls it like
 * dragging the list itself would (473 forum / 501
 * profile arrangement). The target is a lambda read
 * per dispatch, so tab switches retarget without
 * recreating the gesture. There is no pull-refresh on
 * this page, so unlike the forum plate there is no
 * refresh push for the row to mirror; pulling down at
 * the top expands the bar in sync with the content
 * through the geometry drive above.
 */
private class HistoryListForwardingScrollable(
    private val target: () -> LazyListState,
) : ScrollableState {
    override suspend fun scroll(
        scrollPriority: MutatePriority,
        block: suspend ScrollScope.() -> Unit,
    ) {
        target().scroll(scrollPriority, block)
    }

    override fun dispatchRawDelta(delta: Float): Float =
        target().dispatchRawDelta(delta)

    override val isScrollInProgress: Boolean
        get() = target().isScrollInProgress
}
