package com.huanchengfly.tieba.post.ui.page.history

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme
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
    val threadListState = rememberLazyListState()
    val forumListState = rememberLazyListState()
    val threadScrollBehavior = rememberGlassTopBarScrollBehavior()
    val forumScrollBehavior = rememberGlassTopBarScrollBehavior()
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    InsertionSnapEffect(threadListState)
    InsertionSnapEffect(forumListState)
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
                                modifier = Modifier.nestedScroll(
                                    threadScrollBehavior.nestedScrollConnection,
                                ),
                            )
                        } else {
                            HistoryListPage(
                                type = HistoryUtil.TYPE_FORUM,
                                listState = forumListState,
                                topPadding = historyContentTop,
                                modifier = Modifier.nestedScroll(
                                    forumScrollBehavior.nestedScrollConnection,
                                ),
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
                scrollBehavior = if (pagerState.currentPage == 0) {
                    threadScrollBehavior
                } else {
                    forumScrollBehavior
                },
                onBack = { navigator.navigateUp() },
                isContentScrolled = if (pagerState.currentPage == 0) {
                    threadListState.canScrollBackward
                } else {
                    forumListState.canScrollBackward
                },
                modifier = Modifier.align(Alignment.TopCenter),
                bottomContent = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 12.dp,
                                vertical = 4.dp,
                            ),
                    ) {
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
                            indicatorColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.22f),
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
