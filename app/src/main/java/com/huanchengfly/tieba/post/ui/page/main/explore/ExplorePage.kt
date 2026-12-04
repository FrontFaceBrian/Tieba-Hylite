package com.huanchengfly.tieba.post.ui.page.main.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Column
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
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
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.widgets.compose.ActionItem
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.accountNavIconIfCompact
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.effects.lens
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import com.huanchengfly.tieba.post.ui.common.advancedGlassTint
import com.huanchengfly.tieba.post.ui.common.teakGlassBase
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.LIQUID_GLASS_ENABLED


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
                text = { item.name(pagerState.currentPage == index) },
                selected = pagerState.currentPage == index,
                onClick = {
                    coroutineScope.launch {
                        if (pagerState.currentPage == index) {
                            emitGlobalEvent(GlobalEvent.Refresh(item.id))
                        } else {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun TabText(
    text: String,
    selected: Boolean
) {
    val style = MaterialTheme.typography.button.copy(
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
 * Phase 56: same liquid glass as the bottom bar -- Miuix backdrop
 * pipeline + bdFun AGSL (TeakGlass.kt), advanced-material tint, a
 * translucent slider instead of the solid primary one, and the pill
 * itself can be dragged to switch tabs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingExploreTabs(
    pagerState: PagerState,
    pages: ImmutableList<ExplorePageItem>,
    backdrop: MiuixBackdrop?,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val segmentWidth = 76.dp
    val segmentHeight = 40.dp
    val glassTint = advancedGlassTint(0.4f)
    val blurRadiusPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(LocalDensity.current) { 14.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 20.dp.toPx() }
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
                if (backdrop != null && LIQUID_GLASS_ENABLED) {
                    Modifier.teakGlassBase(
                        backdrop = backdrop,
                        shape = G2Capsule,
                        tint = glassTint,
                        blurRadiusPx = blurRadiusPx,
                        refractionHeightPx = lensHeightPx,
                        refractionAmountPx = lensAmountPx,
                        cornerRadiusPx = lensCornerPx,
                        chromaticAberrationPx = lensChromaPx,
                        noiseCoefficient = 0.012f,
                        highlightWidthPx = lensHighlightWidthPx,
                        highlightAlpha = 0.45f,
                    )
                } else {
                    Modifier.background(glassTintColor(0.78f))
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
    val topClearance = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding() + 64.dp
    val pages = remember {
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
    val pagerState = rememberPagerState(initialPage = if (account != null) 1 else 0) { pages.size }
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
    val exploreBackdrop = rememberLayerBackdrop {
        drawRect(exploreBackground)
        drawContent()
    }
    // Phase 56: the tabs pill runs on Miuix's backdrop pipeline like
    // the bottom bar, so the pager is recorded a second time into a
    // Miuix LayerBackdrop (the Kyant one still feeds the blur edge).
    val exploreMiuixBackdrop = rememberMiuixLayerBackdrop(backgroundColor = exploreBackground)
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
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
                    .layerBackdrop(exploreBackdrop)
                    .miuixLayerBackdrop(exploreMiuixBackdrop),
                verticalAlignment = Alignment.Top,
                userScrollEnabled = true,
            ) {
                pages[it].content()
            }
        }
        // Phase 37: progressive blur edge under the floating tabs.
        ProgressiveBlurEdge(
            backdrop = exploreBackdrop,
            isTop = true,
            height = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        FloatingExploreTabs(
            pagerState = pagerState,
            pages = pages,
            backdrop = exploreMiuixBackdrop,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 8.dp)
        )
    }
}