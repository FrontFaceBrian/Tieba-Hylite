package com.huanchengfly.tieba.post.ui.page.history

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.LIQUID_GLASS_ENABLED
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdgeKyant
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
    val historyBackdrop = rememberLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    val historyMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    ProvideTeakMorphBackdrop(historyMiuixBackdrop)
    val historyTopClearance = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding() + 104.dp
    val glassTint = glassTintColor(0.65f)
    val glassBlurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val glassLensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val glassLensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }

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
                    .layerBackdrop(historyBackdrop)
                    .miuixLayerBackdrop(historyMiuixBackdrop)
            ) {
                ProvideNavigator(navigator = navigator) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = historyTopClearance),
                        key = { it },
                        verticalAlignment = Alignment.Top,
                        userScrollEnabled = true,
                    ) {
                        if (it == 0) {
                            HistoryListPage(type = HistoryUtil.TYPE_THREAD)
                        } else {
                            HistoryListPage(type = HistoryUtil.TYPE_FORUM)
                        }
                    }
                }
            }
            // Phase 79: progressive blur edge under the
            // glass top rows. Phase 83: Kyant variant --
            // the Miuix pipeline rendered it as a solid
            // strip here, same as on the profile page.
            ProgressiveBlurEdgeKyant(
                backdrop = historyBackdrop,
                isTop = true,
                height = historyTopClearance,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HistoryGlassButton(backdrop = historyBackdrop, onClick = { navigator.navigateUp() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.button_back),
                            tint = glassContentColor(),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .shadow(6.dp, G2Capsule, clip = false)
                            .clip(G2Capsule)
                            .drawBackdrop(
                                backdrop = historyBackdrop,
                                shape = { G2Capsule },
                                effects = {
                                    blur(glassBlurPx)
                                    vibrancy()
                                    if (LIQUID_GLASS_ENABLED) {
                                        lens(glassLensHeightPx, glassLensAmountPx, depthEffect = true)
                                    }
                                },
                                onDrawSurface = { drawRect(glassTint) },
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.title_history),
                            color = glassContentColor(),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    HistoryGlassButton(
                        backdrop = historyBackdrop,
                        onClick = {
                            coroutineScope.launch {
                                HistoryUtil.deleteAll()
                                emitGlobalEvent(HistoryListUiEvent.DeleteAll)
                                launch {
                                    scaffoldState.snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.toast_clear_success
                                        )
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.title_history_delete),
                            tint = glassContentColor(),
                        )
                    }
                }
                HistoryTabsCapsule(
                    pagerState = pagerState,
                    backdrop = historyBackdrop,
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
/**
 * Phase 78: the history tabs as a floating glass capsule --
 * same recipe as the explore page's segmented capsule (glass
 * base, sliding primary selector that follows the pager).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryTabsCapsule(
    pagerState: PagerState,
    backdrop: Backdrop,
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
    Box(
        modifier = Modifier
            .height(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { G2Capsule },
                effects = {
                    blur(blurPx)
                    vibrancy()
                    if (LIQUID_GLASS_ENABLED) {
                        lens(lensHeightPx, lensAmountPx, depthEffect = true)
                    }
                },
                onDrawSurface = { drawRect(tint) },
            )
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset((fraction * segmentWidthPx).roundToInt(), 0)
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

/**
 * Phase 78: floating glass circle button (same recipe as the
 * other pages).
 */
@Composable
private fun HistoryGlassButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tint = glassTintColor(0.65f)
    val blurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { G2Capsule },
                effects = {
                    blur(blurPx)
                    vibrancy()
                    if (LIQUID_GLASS_ENABLED) {
                        lens(lensHeightPx, lensAmountPx, depthEffect = true)
                    }
                },
                onDrawSurface = { drawRect(tint) },
            )
            .debounceClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
