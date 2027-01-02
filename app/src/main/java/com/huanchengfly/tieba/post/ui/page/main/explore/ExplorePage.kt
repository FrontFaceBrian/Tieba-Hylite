package com.huanchengfly.tieba.post.ui.page.main.explore

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import androidx.compose.foundation.layout.fillMaxWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.Tab
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import top.yukonga.miuix.kmp.theme.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import com.huanchengfly.tieba.post.ui.common.advancedGlassTint
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.draw.shadow
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.RecallLocalChromeOnPagerScroll
import com.huanchengfly.tieba.post.ui.common.localChromeFadeModifier
import com.huanchengfly.tieba.post.ui.common.localChromeTopOffset
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource


private object ExploreTabState {
    val selectedTabId = mutableStateOf("personalized")
}

@Immutable
data class ExplorePageItem(
    val id: String,
    val name: @Composable (selected: Boolean) -> Unit,
    val content: @Composable () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColumnScope.ExplorePageTab(
    pagerState: PagerState,
    pages: ImmutableList<ExplorePageItem>
) {
    val coroutineScope = rememberCoroutineScope()
    val tabSwitchHaptic = rememberTabSwitchHaptic()

    TabRow(
        selectedTabIndex = pagerState.currentPage,
        indicator = { tabPositions ->
            PagerTabIndicator(
                pagerState = pagerState,
                tabPositions = tabPositions
            )
        },
        divider = {},
        backgroundColor = Color.Transparent,
        contentColor = ExtendedTheme.colors.onTopBar,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .width(76.dp * pages.size),
    ) {
        pages.fastForEachIndexed { index, item ->
            Tab(
                selected = pagerState.currentPage == index,
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    if (pagerState.currentPage != index) {
                        tabSwitchHaptic()
                    }
                    // Phase 684: record the intent synchronously,
                    // before the animation starts, so rapid taps
                    // cannot be overwritten by a stale correction.
                    ExploreTabState.selectedTabId.value = item.id
                    coroutineScope.launch {
                        if (pagerState.currentPage == index) {
                            emitGlobalEvent(GlobalEvent.Refresh(item.id))
                        } else {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                },
            ) {
                item.name(pagerState.currentPage == index)
            }
        }
    }
}

@Composable
private fun TabText(
    text: String,
    selected: Boolean
) {
    val style = MiuixTheme.textStyles.body2.copy(
        letterSpacing = 0.75.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center
    )
    Text(text = text, style = style)
}


/**
 * HyperOS 4 shell (phase 18): the section tabs as a floating glass
 * pill; the selected tab is a capsule that slides with the pager.
 * Tapping the current tab refreshes it, as the old TabRow did.
 * Phase 56: advanced-material tint, a translucent slider instead
 * of the solid primary one, and the pill itself can be dragged to
 * switch tabs. Phase 57: glass base back on Kyant Backdrop (the
 * Miuix pipeline rendered fixed dusty gray on the user's GPU, same
 * as the bottom bar). Phase 58 (user call): refraction removed --
 * its band edge read as a visible seam; plain frosted glass only.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingExploreTabs(
    pagerState: PagerState,
    pages: ImmutableList<ExplorePageItem>,
    backdrop: MiuixLayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    // Phase 692: shrink segments in a narrow (freeform small)
    // window instead of letting the fixed 76dp x N pill
    // overflow/clip off-centre; full-width windows unchanged.
    val windowWidthDp = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val segmentWidth = minOf(
        76.dp,
        ((windowWidthDp - 32.dp) / pages.size).coerceAtLeast(52.dp),
    )
    val segmentHeight = 40.dp
    val glassTint = advancedGlassTint(GlassDefaults.AdvancedTintAlpha)
    val lensHeightPx = with(LocalDensity.current) { 14.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 24.dp.toPx() }
    val lensCornerPx = with(LocalDensity.current) { (segmentHeight / 2).toPx() }
    val lensChromaPx = with(LocalDensity.current) { 1.dp.toPx() }
    val lensHighlightWidthPx = with(LocalDensity.current) { 1.5.dp.toPx() }
    val isDarkTheme = ExtendedTheme.colors.text.luminance() > 0.5f
    val sliderColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.13f)
    } else {
        Color.Black.copy(alpha = 0.075f)
    }
    val dragFraction = remember { Animatable(0f) }
    val fraction = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, (pages.size - 1).toFloat())
    val effectiveFraction = (fraction + dragFraction.value)
        .coerceIn(0f, (pages.size - 1).toFloat())
    val capsuleOffset = with(LocalDensity.current) {
        (effectiveFraction * segmentWidth.toPx()).toDp()
    }
    Box(
        modifier = modifier
            .shadow(8.dp, G2Capsule)
            .clip(G2Capsule)
            .then(
                if (backdrop != null) {
                    // Phase 116: the recipe (was Kyant).
                    Modifier.miuixRecipeGlass(
                        backdrop = backdrop,
                        shape = G2Capsule,
                    )
                } else {
                    Modifier.background(glassTintColor(GlassDefaults.GlassTintAlphaStrong))
                }
            )
            .pointerInput(pages.size) {
                val segmentPx = segmentWidth.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = pagerState.currentPage +
                            pagerState.currentPageOffsetFraction
                        val target = (current + dragFraction.value)
                            .roundToInt()
                            .coerceIn(0, pages.size - 1)
                        // Phase 684: same synchronous intent record
                        // as taps (see FloatingExploreTabs click).
                        ExploreTabState.selectedTabId.value = pages[target].id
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
                                pagerState.animateScrollToPage(target)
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
                    val next = (dragFraction.value + dragAmount / segmentPx)
                        .coerceIn(-current, (pages.size - 1) - current)
                    coroutineScope.launch { dragFraction.snapTo(next) }
                }
            }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = capsuleOffset)
                .size(width = segmentWidth, height = segmentHeight)
                .clip(G2Capsule)
                .background(sliderColor)
        )
        Row {
            pages.fastForEachIndexed { index, item ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(width = segmentWidth, height = segmentHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            // Phase 684: record intent synchronously
                            // so the last tap always wins, even when
                            // taps land faster than the pager settles.
                            ExploreTabState.selectedTabId.value = item.id
                            coroutineScope.launch {
                                if (pagerState.currentPage == index) {
                                    emitGlobalEvent(GlobalEvent.Refresh(item.id))
                                } else {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides if (selected) {
                            glassContentColor()
                        } else {
                            glassContentColor().copy(alpha = 0.55f)
                        }
                    ) {
                        item.name(selected)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExplorePage() {
    val account = LocalAccount.current
    val navigator = LocalNavigator.current

    val loggedIn = remember(account) { account != null }

    // Phase 19: the clearance is threaded into each sub-page's own
    // list instead of padding the pager, so items scroll all the way
    // under the floating pill (pager padding would clip them at the
    // page edge and leave a solid band).
    // Phase 701: systemBars, not statusBars -- in a freeform
    // small window the caption-bar (handle) inset pushes the
    // stock GlassTopAppBar capsule down, but statusBars alone
    // reported no top inset, so the first card slid under the
    // capsule (user screenshots). systemBars top includes the
    // caption inset; fullscreen it equals the status bar.
    val topClearance = WindowInsets.systemBars.asPaddingValues()
        .calculateTopPadding() + 64.dp
    // Phase 641: keyed on loggedIn so a late account state
    // cannot freeze the tab list without 关注 (which would
    // shift every index and strand the pager on 推荐).
    // Phase 665: also keyed on topClearance. Cold-starting
    // straight into 动态 (首选启动页) composes this page
    // before the status-bar inset is dispatched, so
    // topClearance starts short by the status-bar height;
    // the content lambdas captured that first value and the
    // cards stayed shifted up. Rebuild the page list when
    // the real inset arrives (once, at startup).
    val pages = remember(loggedIn, topClearance) {
        listOfNotNull(
            if (loggedIn) ExplorePageItem(
                "concern",
                { TabText(text = stringResource(id = R.string.title_concern), selected = it) },
                { ConcernPage(topPadding = topClearance) }
            ) else null,
            ExplorePageItem(
                "personalized",
                { TabText(text = stringResource(id = R.string.title_personalized), selected = it) },
                { PersonalizedPage(topPadding = topClearance) }
            ),
            ExplorePageItem(
                "hot",
                { TabText(text = stringResource(id = R.string.title_hot), selected = it) },
                { HotPage(topPadding = topClearance) }
            ),
        ).toImmutableList()
    }
    // Phase 641: returning from a thread occasionally landed
    // on 推荐 instead of 热榜. The pager state alone relies on
    // rememberPagerState's position-keyed saveable slot inside
    // the main pager; when that slot is not restored (main
    // pager pages dispose/recompose around navigation), the
    // fresh state starts at initialPage = 推荐. Keep the
    // selected tab id in an explicitly keyed saveable and
    // seed/correct the pager from it, so the tab survives
    // regardless of which saveable slots the nav host kept.
    // Phase 662: process-level holder, not rememberSaveable.
    // The saveable slot lives inside the main pager page and
    // is occasionally dropped across navigation, resetting
    // the tab to 推荐 on return. Cold start still defaults
    // to 推荐; within a process the tab now always survives.
    var selectedTabId by ExploreTabState.selectedTabId
    val selectedIndex = pages.indexOfFirst { it.id == selectedTabId }
        .takeIf { it >= 0 }
        ?: pages.indexOfFirst { it.id == "personalized" }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = selectedIndex) { pages.size }
    // Phase 733/735: a true sideways sub-page switch
    // recalls the shell chrome (top pill + bottom
    // bar); a small drag that rebounds does not.
    RecallLocalChromeOnPagerScroll(pagerState)
    // Phase 662: correction must not be one-shot. On return
    // the pager can still report a scroll in progress (nav
    // transition / state restore); the old LaunchedEffect
    // skipped correction then and never re-ran, and the
    // settled recorder overwrote the saved tab with 推荐.
    // Phase 684: but keying correction on selectedIndex made
    // every user switch re-arm it: the recorder updated
    // selectedTabId, correctionPending went true again, and
    // a fast follow-up tap/swipe was neither recorded (the
    // guard blocked it) nor honoured -- once scrolling
    // stopped, correction snapped the pager back to the
    // previous tab, so the final tab disagreed with where
    // the user landed. Correction now runs only when the
    // page list itself changes (entry / login / inset),
    // captures the tab to restore, and aborts if a newer
    // user intent has superseded it while waiting.
    LaunchedEffect(pages) {
        val restoreTabId = selectedTabId
        val restoreIndex = selectedIndex
        snapshotFlow { pagerState.isScrollInProgress }
            .first { !it }
        if (selectedTabId == restoreTabId &&
            pagerState.currentPage != restoreIndex
        ) {
            pagerState.scrollToPage(restoreIndex)
        }
    }
    LaunchedEffect(pagerState) {
        // Record the target page, not only settled: tapping
        // 热榜 then a forum before the pager settles used to
        // leave 推荐 saved. Phase 684: drop the initial
        // emission instead of guarding with correctionPending
        // -- that first value is whatever page the pager was
        // (possibly wrongly) restored to and must not clobber
        // the saved tab; every later change is a real switch
        // (tap, drag, swipe, or the correction itself) and is
        // recorded immediately, so rapid switching always
        // ends on the last landing page.
        snapshotFlow { pagerState.targetPage }
            .drop(1)
            .collect { page ->
                pages.getOrNull(page)?.let { selectedTabId = it.id }
            }
    }
    val coroutineScope = rememberCoroutineScope()

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "explore" }
    ) {
        coroutineScope.emitGlobalEvent(GlobalEvent.Refresh(pages[pagerState.currentPage].id))
    }

    // Phase 18: no top bar and no search button — the section tabs
    // float as a glass pill over the pager (search lives in the
    // floating button beside the main bottom bar).
    val exploreBackground = MiuixTheme.colorScheme.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 80: Miuix twin recording for the migrated
    // progressive blur edge.
    val exploreMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(exploreBackground, wallpaperSource)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
            modifier = Modifier.fillMaxSize(),
        ) { paddingValues ->
            LazyLoadHorizontalPager(
                contentPadding = PaddingValues(
                    bottom = paddingValues.calculateBottomPadding()
                ),
                state = pagerState,
                key = { pages[it].id },
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(exploreMiuixBackdrop),
                verticalAlignment = Alignment.Top,
                userScrollEnabled = true,
            ) {
                pages[it].content()
            }
        }
        // Phase 379: stock GlassTopAppBar (title-less compact
        // row) as overlay sibling of the recorded pager; the
        // tab capsule sits centred in the row and the bar
        // material is pinned fully shown -- the capsule is
        // always visible, no float-in on scroll. The stock
        // progressiveBlur band replaces ProgressiveBlurEdge.
        // The end padding cancels the bar's 12dp navigation
        // inset so the capsule stays truly centred.
        GlassCollapsingTopBar(
            backdrop = exploreMiuixBackdrop,
            title = "",
            onBack = null,
            expandable = false,
            alwaysShowMaterial = true,
            // Phase 727: retract with the shell chrome
            // (top bar + progressive band together).
            modifier = Modifier.align(Alignment.TopCenter)
                .offset(y = localChromeTopOffset())
                    .then(localChromeFadeModifier()),
            leading = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingExploreTabs(
                        pagerState = pagerState,
                        pages = pages,
                        backdrop = exploreMiuixBackdrop,
                    )
                }
            },
        )
    }
}