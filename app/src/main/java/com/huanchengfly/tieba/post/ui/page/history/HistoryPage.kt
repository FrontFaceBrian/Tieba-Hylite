package com.huanchengfly.tieba.post.ui.page.history

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.LIQUID_GLASS_ENABLED
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListPage
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TopGlassButton
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberElasticCollapseState
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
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
    // records the backdrops they sample.
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val historyMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    ProvideTeakMorphBackdrop(historyMiuixBackdrop)
    // Phase 103: collapsing bar like the store page. Both
    // tabs' list states are hoisted; the collapse follows
    // whichever tab is in front. The tab capsule stays
    // pinned in an extra chrome band under the bar.
    val threadListState = rememberLazyListState()
    val forumListState = rememberLazyListState()
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    val collapseRangePx = with(LocalDensity.current) {
        CollapseChromeDefaults.LargeTitleBlockHeight.toPx()
    }
    // Phase 125: back to a plain provider-driven collapse
    // state; short/empty lists get their travel from the
    // measured bottom padding inside HistoryListPage.
    val collapseState = remember {
        CollapseScrollState(
            offsetPxProvider = {
                val state = if (pagerState.currentPage == 0) threadListState else forumListState
                state.firstVisibleItemScrollOffset.toFloat()
            },
            pastFirstItemProvider = {
                val state = if (pagerState.currentPage == 0) threadListState else forumListState
                state.firstVisibleItemIndex > 0
            },
            collapseRangePx = collapseRangePx,
            firstIndexProvider = {
                val state = if (pagerState.currentPage == 0) threadListState else forumListState
                state.firstVisibleItemIndex
            },
            itemsCountProvider = {
                val state = if (pagerState.currentPage == 0) threadListState else forumListState
                state.layoutInfo.totalItemsCount
            },
        )
    }
    InsertionSnapEffect(threadListState)
    InsertionSnapEffect(forumListState)
    val historyContentTop = statusBarTop + CollapseChromeDefaults.TopBarHeight +
        HistoryTabsBandHeight + CollapseChromeDefaults.LargeTitleBlockHeight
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
            // Phase 103: collapsing bar (glass delete
            // action in the trailing slot) with the tab
            // capsule pinned in the extra chrome band.
            CollapsingTopBar(
                backdrop = historyMiuixBackdrop,
                title = stringResource(id = R.string.title_history),
                scrollState = collapseState,
                onBack = { navigator.navigateUp() },
                extraChromeHeight = HistoryTabsBandHeight,
                extraChromeBelowTitle = true,
                trailing = {
                    TopGlassButton(
                        backdrop = historyMiuixBackdrop,
                        onClick = onDeleteAll,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.title_history_delete),
                            tint = glassContentColor(),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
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
                        top = statusBarTop + CollapseChromeDefaults.TopBarHeight +
                            CollapseChromeDefaults.LargeTitleBlockHeight + 4.dp,
                    ),
            ) {
                HistoryTabsCapsule(
                    pagerState = pagerState,
                    backdrop = historyMiuixBackdrop,
                    onSelect = { page ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(page)
                        }
                    },
                )
            }
        }
    }

}
/** Height of the pinned tab-capsule band under the bar (phase 103). */
private val HistoryTabsBandHeight = 48.dp

/**
 * Phase 78: the history tabs as a floating glass capsule --
 * same recipe as the explore page's segmented capsule (glass
 * base, sliding primary selector that follows the pager).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryTabsCapsule(
    pagerState: PagerState,
    backdrop: MiuixLayerBackdrop,
    onSelect: (Int) -> Unit,
) {
    val tint = glassTintColor(0.65f)
    val blurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    val segmentWidth = 76.dp
    val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
    val fraction = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val labels = listOf(
        stringResource(id = R.string.title_history_thread),
        stringResource(id = R.string.title_history_forum),
    )
    // Phase 187: the pill itself can be dragged to switch
    // tabs, like the explore page's floating capsule
    // (phase 56 there). The selector follows the drag and
    // settles on the nearest tab when released.
    val coroutineScope = rememberCoroutineScope()
    val dragFraction = remember { Animatable(0f) }
    val effectiveFraction = (fraction + dragFraction.value)
        .coerceIn(0f, (labels.size - 1).toFloat())
    Box(
        modifier = Modifier
            .height(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .pointerInput(labels.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = pagerState.currentPage +
                            pagerState.currentPageOffsetFraction
                        val target = (current + dragFraction.value)
                            .roundToInt()
                            .coerceIn(0, labels.size - 1)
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
                            if (target != pagerState.currentPage) {
                                onSelect(target)
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch { dragFraction.animateTo(0f) }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    val current = pagerState.currentPage +
                        pagerState.currentPageOffsetFraction
                    val next = (dragFraction.value + dragAmount / segmentWidthPx)
                        .coerceIn(-current, (labels.size - 1) - current)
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
            labels.forEachIndexed { index, label ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .debounceClickable(onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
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

