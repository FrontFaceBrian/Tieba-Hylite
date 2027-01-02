package com.huanchengfly.tieba.post.ui.page.main.notifications

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.ui.common.advancedGlassTint
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.ui.page.message.PrivateConversationList
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsType
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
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

/**
 * Phase 663: notification taps no longer push a separate
 * notifications destination. MainActivityV2 parks the
 * requested sub-tab here; MainPage switches the bottom
 * bar to the messages tab and the tab variant below
 * scrolls its pager to the sub-tab, then clears it.
 * Process-level so cold start (request parked before
 * composition) and warm taps both land.
 */
object NotificationDeepLinkState {
    val pendingTab = androidx.compose.runtime.mutableStateOf<Int?>(null)

    fun request(tab: Int) {
        pendingTab.value = tab.coerceIn(0, 3)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationsPage(
    initialTab: Int = 0,
) {
    val navigator = LocalNavigator.current
    // Phase 19: clearance threaded into each list page so items
    // scroll under the floating pill instead of clipping at a band.
    val topClearance = WindowInsets.systemBars.asPaddingValues()
        .calculateTopPadding() + 64.dp
    val pages = listOf<Pair<String, (@Composable () -> Unit)>>(
        stringResource(id = R.string.title_reply_me) to @Composable {
            NotificationsListPage(type = NotificationsType.ReplyMe, topPadding = topClearance)
        },
        stringResource(id = R.string.title_at_me) to @Composable {
            NotificationsListPage(type = NotificationsType.AtMe, topPadding = topClearance)
        },
        // Phase 137: received likes as the third tab.
        stringResource(id = R.string.title_agree_me) to @Composable {
            NotificationsListPage(type = NotificationsType.AgreeMe, topPadding = topClearance)
        },
        // Phase 130: private-message conversations as a tab
        // of the messages page (fourth since phase 137).
        stringResource(id = R.string.title_private_messages) to @Composable {
            PrivateConversationList(topPadding = topClearance)
        }
    )
    val pendingTab by NotificationDeepLinkState.pendingTab
    val pagerState = rememberPagerState(
        initialPage = (pendingTab ?: initialTab).coerceIn(0, pages.lastIndex),
    ) { pages.size }
    // Phase 733/735: a true sideways sub-page switch
    // recalls the shell chrome (top pill + bottom
    // bar); a small drag that rebounds does not.
    RecallLocalChromeOnPagerScroll(pagerState)
    val coroutineScope = rememberCoroutineScope()
    // Phase 663: a notification tap while this tab already
    // exists scrolls the pager to the requested sub-tab.
    androidx.compose.runtime.LaunchedEffect(pendingTab) {
        val tab = pendingTab ?: return@LaunchedEffect
        if (pagerState.currentPage != tab) {
            pagerState.scrollToPage(tab.coerceIn(0, pages.lastIndex))
        }
        NotificationDeepLinkState.pendingTab.value = null
    }
    // Phase 19: no top bar, no search button — the tabs float as a
    // glass pill over the pager, same as explore.
    val notificationsBackground = MiuixTheme.colorScheme.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 80: Miuix twin recording for the migrated
    // progressive blur edge.
    val notificationsMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(notificationsBackground, wallpaperSource)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
            modifier = Modifier.fillMaxSize(),
        ) { paddingValues ->
            LazyLoadHorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(
                    bottom = paddingValues.calculateBottomPadding()
                ),
                key = { pages[it].first },
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(notificationsMiuixBackdrop),
                verticalAlignment = Alignment.Top,
                userScrollEnabled = true,
            ) {
                pages[it].second()
            }
        }
        // Phase 379: stock GlassTopAppBar (title-less compact
        // row) as overlay sibling of the recorded pager; the
        // tab capsule (badges included) sits centred in the
        // row and the bar material is pinned fully shown --
        // always visible, no float-in on scroll. The stock
        // progressiveBlur band replaces ProgressiveBlurEdge.
        // The end padding cancels the bar's 12dp navigation
        // inset so the capsule stays truly centred.
        GlassCollapsingTopBar(
            backdrop = notificationsMiuixBackdrop,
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
                    FloatingNotificationsTabs(
                        pagerState = pagerState,
                        pages = pages,
                        backdrop = notificationsMiuixBackdrop,
                    )
                }
            },
        )
    }
}
/**
 * HyperOS 4 shell (phase 19): the reply/@ tabs as a floating glass
 * pill, same recipe as the explore pill — the selected tab is a
 * primary capsule that slides with the pager.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingNotificationsTabs(
    pagerState: PagerState,
    pages: List<Pair<String, @Composable () -> Unit>>,
    backdrop: MiuixLayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    // Phase 692: four fixed 76dp segments = 312dp pill, wider
    // than a freeform small window; shrink to fit, full-width
    // windows unchanged.
    val windowWidthDp = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val segmentWidth = minOf(
        76.dp,
        ((windowWidthDp - 32.dp) / pages.size).coerceAtLeast(52.dp),
    )
    val segmentHeight = 40.dp
    // Phase 83: rebuilt with the explore page's recipe --
    // advanced-material tint, vibrancy + blur only (no lens),
    // a translucent slider and capsule dragging.
    val glassTint = advancedGlassTint(GlassDefaults.AdvancedTintAlpha)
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
        // Phase 234: per-category unread badges on the tabs.
        val counts by com.huanchengfly.tieba.post.services
            .MessageBadgeStore.countsFlow.collectAsStateWithLifecycle()
        val tabCounts = listOf(counts.reply, counts.at, counts.like, counts.pm)
        Row {
            pages.forEachIndexed { index, pair ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(width = segmentWidth, height = segmentHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pair.first,
                        style = MiuixTheme.textStyles.body2.copy(
                            letterSpacing = 0.15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (selected) {
                            glassContentColor()
                        } else {
                            glassContentColor().copy(alpha = 0.55f)
                        }
                    )
                    val tabCount = tabCounts.getOrElse(index) { 0 }
                    if (tabCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 1.dp, end = 1.dp)
                                // Phase 235: a true circle like
                                // bdFun's badge -- fixed height,
                                // width grows only past two digits.
                                .height(16.dp)
                                .widthIn(min = 16.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MiuixTheme.colorScheme.primary)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (tabCount > 99) "99+"
                                else tabCount.toString(),
                                color = MiuixTheme.colorScheme.onPrimary,
                                style = MiuixTheme.textStyles.footnote1.copy(
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
