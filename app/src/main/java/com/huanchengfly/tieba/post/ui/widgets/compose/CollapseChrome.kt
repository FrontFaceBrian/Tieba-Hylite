/**
 * Phase 100: HyperOS-style scroll-linked top chrome, ported
 * and adapted from QxTeak/bdFun's TeakUI (GPL-3.0) --
 * TeakManualProgress, TeakPageChrome (TeakPageScrollState),
 * TeakPageScaffold (TeakTopBar / TeakLargeTitle /
 * teakProgressiveBarBlur), TeakTopOverlay and
 * TeakGlassBackButton. Simplified to this app's stack: the
 * glass comes from the phase-99 Miuix surface in
 * GlassChrome.kt, and there is no classic style, no wide
 * fold variant and no search underlay.
 *
 * One progress drives everything: a page hands its scroll
 * state to [CollapseScrollState], which derives a single
 * collapse (0 at rest, 1 once the large-title block has
 * scrolled out). That one value feeds the large title
 * (continuous), the bar blur (continuous value, timed with
 * the small title), the small title (fixed 260ms tween)
 * and the action buttons' glass bases (fixed 300ms tween,
 * broadcast through [LocalTopOverlayRevealed]).
 *
 * Layering rule (phase 89): everything in this file is
 * drawn OUTSIDE the backdrop recording layer, as siblings
 * of the recorded content. The large title is foreground
 * chrome, never list content, so the bar blur never
 * samples it a second time.
 */
package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntOffset
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.tanh
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

object CollapseChromeDefaults {
    /** Bar row height below the status bar (matches glassTopClearance). */
    val TopBarHeight: Dp = 58.dp
    val ButtonSize: Dp = 42.dp
    val ButtonSpacing: Dp = 8.dp

    val LargeTitleFontSize = 30.sp
    val SmallTitleFontSize = 16.sp
    val SubtitleFontSize = 11.5.sp

    /** Gap between the bar row and the large title. */
    val LargeTitleTopGap: Dp = 10.dp

    /** Horizontal start of the large title (screen edge). */
    val LargeTitleStartPadding: Dp = 26.dp

    /**
     * Height of the spacer a page reserves at the top of its
     * list for the large title; also the scroll range over
     * which collapse runs 0 -> 1 and the reveal threshold
     * for the buttons' glass bases.
     */
    val LargeTitleBlockHeight: Dp = 64.dp

    /** The large title is fully faded at this fraction of collapse. */
    const val CollapseFadeFraction = 0.65f
    val CollapseBlurRadius: Dp = 12.dp

    /** The small title appears once collapse passes this. */
    const val SmallTitleThreshold = 0.35f

    /** Fixed tween durations, independent of scroll speed. */
    const val SmallTitleRevealDurationMs = 260f
    const val ButtonRevealDurationMs = 300f

    val SmallTitleBlurRadius: Dp = 4.dp
    val SmallTitleRise: Dp = 7.dp

    /** Bar blur: Deadliner-style progressive top blur. */
    const val BarBlurRadius = 8f
    const val BarTintAlpha = 0.94f
    val BarProgressiveBlur: ProgressiveBlur = ProgressiveBlur.Top.copy(
        startFraction = 0.60f,
        endFraction = 1f,
        curve = 1f,
    )
}

/**
 * Manual tween (bdFun's rememberManualProgress): a
 * delay(8)-driven progress that restarts from its CURRENT
 * value whenever the target flips, so mid-flight reversals
 * stay continuous. This State variant lets callers read the
 * value in the draw phase (graphicsLayer) instead of
 * recomposing; [rememberManualProgress] is the bdFun
 * signature on top of it.
 */
@Composable
fun rememberManualProgressState(
    target: Float,
    durationMs: Float,
    easing: Easing = FastOutSlowInEasing,
): State<Float> {
    val value = remember { mutableFloatStateOf(target) }
    LaunchedEffect(target) {
        val from = value.value
        if (from == target) return@LaunchedEffect
        if (durationMs <= 0f) {
            value.value = target
            return@LaunchedEffect
        }
        val startNanos = System.nanoTime()
        while (true) {
            val p = ((System.nanoTime() - startNanos) / 1_000_000f / durationMs)
                .coerceIn(0f, 1f)
            value.value = from + (target - from) * easing.transform(p)
            if (p >= 1f) break
            delay(8)
        }
        value.value = target
    }
    return value
}

@Composable
fun rememberManualProgress(
    target: Float,
    durationMs: Float = 160f,
    easing: Easing = FastOutSlowInEasing,
): Float = rememberManualProgressState(target, durationMs, easing).value

/**
 * The single scroll driver for a page's top chrome.
 *
 * The offset providers read the list's own snapshot state,
 * so [currentScrollOffsetPx], [collapse] and [revealed]
 * can be read synchronously in the draw phase (inside
 * graphicsLayer) with no snapshotFlow write-back in
 * between -- a fast fling cannot leave the large title one
 * frame behind its content.
 */
@Stable
class CollapseScrollState internal constructor(
    private val offsetPxProvider: () -> Float,
    private val pastFirstItemProvider: () -> Boolean,
    val collapseRangePx: Float,
) {
    /** Synchronous scroll offset; a large sentinel once the first item is out. */
    fun currentScrollOffsetPx(): Float =
        if (pastFirstItemProvider()) OFFSET_BEYOND else offsetPxProvider()

    /** 0 at rest, 1 once the large-title block has scrolled out. */
    val collapse: Float
        get() = (currentScrollOffsetPx() / collapseRangePx).coerceIn(0f, 1f)

    /** True once scrolled past the large-title block height. */
    val revealed: Boolean
        get() = pastFirstItemProvider() || offsetPxProvider() > collapseRangePx

    private companion object {
        const val OFFSET_BEYOND = 100_000f
    }
}

@Composable
fun rememberCollapseScrollState(
    listState: LazyListState,
    collapseRange: Dp = CollapseChromeDefaults.LargeTitleBlockHeight,
): CollapseScrollState {
    val rangePx = with(LocalDensity.current) { collapseRange.toPx() }
    return remember(listState, rangePx) {
        CollapseScrollState(
            offsetPxProvider = { listState.firstVisibleItemScrollOffset.toFloat() },
            pastFirstItemProvider = { listState.firstVisibleItemIndex > 0 },
            collapseRangePx = rangePx,
        )
    }
}

@Composable
fun rememberCollapseScrollState(
    scrollState: ScrollState,
    collapseRange: Dp = CollapseChromeDefaults.LargeTitleBlockHeight,
): CollapseScrollState {
    val rangePx = with(LocalDensity.current) { collapseRange.toPx() }
    return remember(scrollState, rangePx) {
        CollapseScrollState(
            offsetPxProvider = { scrollState.value.toFloat() },
            pastFirstItemProvider = { false },
            collapseRangePx = rangePx,
        )
    }
}


/**
 * Phase 121: elastic overscroll for the collapsing bar.
 * The user's model: a page whose content is too short to
 * scroll must still follow the finger -- the drag feeds a
 * virtual scroll offset (capped at the collapse range) that
 * drives the bar exactly like real scrolling, and on release
 * everything springs back to rest. No dummy blank content is
 * added anywhere; the motion is pure overscroll. The
 * connection only ever consumes deltas the child could not
 * (plus unwinding its own offset on the way back), so real
 * scrolling and pull-to-refresh keep their behaviour.
 */
class ElasticCollapseState internal constructor(
    val connection: NestedScrollConnection,
    val collapseState: CollapseScrollState,
    internal val elasticState: MutableFloatState,
    internal val topElasticState: MutableFloatState,
) {
    val elasticPx: Float get() = elasticState.floatValue
    val topElasticPx: Float get() = topElasticState.floatValue
}

private class ElasticJobRef {
    var job: Job? = null
}

/** Phase 124: smoothed displayed-stretch velocity (px/s)
 *  per edge, so the spring-back can start with the fling's
 *  own momentum. Goes stale (reads 0) 120ms after the last
 *  sample, e.g. when the user was just holding still. */
private class ElasticVelocityTracker {
    private var lastTimeMs = 0L
    private var lastValue = 0f
    private var velocity = 0f

    fun onValue(value: Float) {
        val now = System.nanoTime() / 1_000_000L
        val dt = now - lastTimeMs
        if (lastTimeMs != 0L && dt in 1..200) {
            val instant = (value - lastValue) * 1000f / dt.toFloat()
            velocity = velocity * 0.6f + instant * 0.4f
        }
        lastTimeMs = now
        lastValue = value
    }

    fun currentVelocity(): Float {
        val now = System.nanoTime() / 1_000_000L
        if (now - lastTimeMs > 120L) return 0f
        return velocity.coerceIn(-4000f, 4000f)
    }
}

/** The connection + the content translation, for a scroll container. */
fun Modifier.elasticCollapse(state: ElasticCollapseState): Modifier =
    this
        .nestedScroll(state.connection)
        .offset {
            IntOffset(
                0,
                (state.topElasticState.floatValue - state.elasticState.floatValue).roundToInt(),
            )
        }

@Composable
fun rememberElasticCollapseState(
    offsetPxProvider: () -> Float,
    pastFirstItemProvider: () -> Boolean,
    scrollingProvider: () -> Boolean,
    collapseRange: Dp = CollapseChromeDefaults.LargeTitleBlockHeight,
): ElasticCollapseState {
    val rangePx = with(LocalDensity.current) { collapseRange.toPx() }
    // Phase 122: the value lives in a plain snapshot state
    // written SYNCHRONOUSLY from the connection callbacks.
    // The 121 version funnelled every delta through
    // Animatable.snapTo in launched coroutines: each new
    // delta cancelled the previous job before it ran, so the
    // value went stale mid-drag -- unwinding ate downward
    // drags forever (the page "could not scroll down") and
    // the offset lagged. Only the spring-back animates, via
    // an AnimationState writing the same state per frame.
    val elasticState = remember { mutableFloatStateOf(0f) }
    // Phase 123: the mirror image at the top edge -- a
    // pull-down while already at the very top stretches the
    // content down by this amount and springs back.
    val topElasticState = remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val jobRef = remember { ElasticJobRef() }
    // Phase 124 (feel): the states hold the DISPLAYED
    // stretch. Finger travel maps through a tanh rubber
    // curve -- 1:1 right at the edge, progressively more
    // resistant, asymptote 1.15x the range so a long pull
    // can still reach full collapse -- instead of 121's
    // linear run into a hard clamp; and the spring-back
    // starts from the stretch's own tracked velocity
    // instead of from a dead stop, so a fling into the
    // edge is absorbed and rebounds instead of slamming.
    val bottomVelocity = remember { ElasticVelocityTracker() }
    val topVelocity = remember { ElasticVelocityTracker() }
    fun rubber(raw: Float): Float {
        val a = rangePx * 1.15f
        return a * tanh(raw / a)
    }
    fun rawOf(displayed: Float): Float {
        val a = rangePx * 1.15f
        val x = (displayed / a).coerceIn(-0.999f, 0.999f)
        return a * 0.5f * ln((1f + x) / (1f - x))
    }
    // amount > 0 pushes further into the edge, < 0
    // releases; returns the consumed amount (a release is
    // limited by the travel actually banked).
    fun pushBottom(amount: Float): Float {
        jobRef.job?.cancel()
        jobRef.job = null
        val raw = rawOf(elasticState.floatValue)
        val consumed = if (amount >= 0f) amount else -min(raw, -amount)
        val displayed = rubber((raw + consumed).coerceAtLeast(0f))
        elasticState.floatValue = displayed
        bottomVelocity.onValue(displayed)
        return consumed
    }
    fun pushTop(amount: Float): Float {
        jobRef.job?.cancel()
        jobRef.job = null
        val raw = rawOf(topElasticState.floatValue)
        val consumed = if (amount >= 0f) amount else -min(raw, -amount)
        val displayed = rubber((raw + consumed).coerceAtLeast(0f))
        topElasticState.floatValue = displayed
        topVelocity.onValue(displayed)
        return consumed
    }
    fun springBack() {
        val startBottom = elasticState.floatValue
        val startTop = topElasticState.floatValue
        if (startBottom <= 0f && startTop <= 0f) return
        jobRef.job?.cancel()
        val spec = spring<Float>(dampingRatio = 0.70f, stiffness = 210f)
        val velBottom = bottomVelocity.currentVelocity()
        val velTop = topVelocity.currentVelocity()
        jobRef.job = scope.launch {
            if (startBottom > 0f) {
                launch {
                    animate(startBottom, 0f, velBottom, spec) { v, _ ->
                        elasticState.floatValue = v
                    }
                }
            }
            if (startTop > 0f) {
                launch {
                    animate(startTop, 0f, velTop, spec) { v, _ ->
                        topElasticState.floatValue = v
                    }
                }
            }
        }
    }
    val connection = remember(rangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && elasticState.floatValue > 0f) {
                    // A down-drag first releases the bottom
                    // stretch before the child scrolls.
                    val consumed = -pushBottom(-available.y)
                    if (consumed > 0f) return Offset(0f, consumed)
                } else if (available.y < 0f && topElasticState.floatValue > 0f) {
                    // An up-drag first releases the top
                    // pull-down before the child scrolls.
                    val consumed = pushTop(available.y)
                    if (consumed < 0f) return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y < 0f) {
                    // Upward leftovers: the child is pinned
                    // at its end -- bank them as stretch.
                    pushBottom(-available.y)
                    return Offset(0f, available.y)
                }
                if (available.y > 0f) {
                    // Downward leftovers: the child is
                    // pinned at its very top -- stretch.
                    pushTop(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { scrollingProvider() }.collect { scrolling ->
            if (!scrolling) springBack()
        }
    }
    val collapseState = remember(rangePx) {
        CollapseScrollState(
            offsetPxProvider = { offsetPxProvider() + elasticState.floatValue },
            pastFirstItemProvider = { pastFirstItemProvider() || elasticState.floatValue >= rangePx },
            collapseRangePx = rangePx,
        )
    }
    return remember(connection, collapseState) {
        ElasticCollapseState(connection, collapseState, elasticState, topElasticState)
    }
}

@Composable
fun rememberElasticCollapseState(
    listState: LazyListState,
    collapseRange: Dp = CollapseChromeDefaults.LargeTitleBlockHeight,
): ElasticCollapseState = rememberElasticCollapseState(
    offsetPxProvider = { listState.firstVisibleItemScrollOffset.toFloat() },
    pastFirstItemProvider = { listState.firstVisibleItemIndex > 0 },
    scrollingProvider = { listState.isScrollInProgress },
    collapseRange = collapseRange,
)

@Composable
fun rememberElasticCollapseState(
    scrollState: ScrollState,
    collapseRange: Dp = CollapseChromeDefaults.LargeTitleBlockHeight,
): ElasticCollapseState = rememberElasticCollapseState(
    offsetPxProvider = { scrollState.value.toFloat() },
    pastFirstItemProvider = { false },
    scrollingProvider = { scrollState.isScrollInProgress },
    collapseRange = collapseRange,
)

/** Whether the top bar's action buttons show their glass bases. */
val LocalTopOverlayRevealed = compositionLocalOf { true }

/**
 * The one top-bar action button (bdFun's TeakTopGlassButton
 * + TeakGlassBackButton share this shape): the icon is
 * always drawn; the circular glass base fades in over a
 * fixed 300ms once [LocalTopOverlayRevealed] turns true,
 * driven by a manual tween whose alpha is read in the draw
 * phase. Without the base, a transparent circular hot zone
 * still takes the click.
 *
 * Pass onClick = null when an ancestor owns the click --
 * e.g. inside ClickMenu, whose morph anchor wraps this
 * button and registers its bounds as the menu's morph
 * source; the glass base is drawn once, here, never twice.
 */
@Composable
fun TopGlassButton(
    backdrop: MiuixLayerBackdrop?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val revealed = LocalTopOverlayRevealed.current
    val revealState = rememberManualProgressState(
        target = if (revealed) 1f else 0f,
        durationMs = CollapseChromeDefaults.ButtonRevealDurationMs,
    )
    val revealVisible by remember {
        derivedStateOf { revealState.value > 0.01f }
    }
    // Phase 101: the bdFun recipe (GlassRecipe.kt). The
    // reveal alpha wraps ONLY this material layer -- glass,
    // shadow and rim -- and is read in the draw phase; the
    // icon below is a sibling and stays fully opaque.
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val userBlurMultiplier = rememberGlassUserBlurMultiplier()
    val optical = glassOpticalSupported()
    Box(modifier = modifier.size(CollapseChromeDefaults.ButtonSize)) {
        if (revealVisible && backdrop != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = revealState.value }
                    .topGlassShadow(isDark)
                    .clip(CircleShape)
                    .topGlassBackdrop(
                        backdrop = backdrop,
                        isDark = isDark,
                        userBlurMultiplier = userBlurMultiplier,
                    )
                    .border(
                        width = GlassDefaults.edgeStrokeWidth(isDark),
                        brush = GlassDefaults.edgeBrush(isDark, optical),
                        shape = CircleShape,
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(onClick = onClick)
                        } else {
                            Modifier
                        }
                    ),
            )
        } else if (revealVisible && backdrop == null) {
            // No backdrop to sample: flat neutral tint with
            // the fallback rim (bdFun's no-material path).
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = revealState.value }
                    .background(
                        color = GlassDefaults.topBarTint(isDark),
                        shape = CircleShape,
                    )
                    .border(
                        width = GlassDefaults.edgeStrokeWidth(isDark),
                        brush = GlassDefaults.edgeBrush(isDark, optical = false),
                        shape = CircleShape,
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(onClick = onClick)
                        } else {
                            Modifier
                        }
                    ),
            )
        } else if (onClick != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onClick),
            )
        }
        Box(
            modifier = Modifier.align(Alignment.Center),
            content = content,
        )
    }
}

/** The back button: TopGlassButton with the default arrow. */
@Composable
fun TopBackButton(
    backdrop: MiuixLayerBackdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopGlassButton(backdrop = backdrop, onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(id = R.string.button_back),
            tint = glassContentColor(),
        )
    }
}

/**
 * A "..." button that opens a morph menu: ClickMenu's
 * anchor wraps the TopGlassButton visual and registers
 * the same bounds as the morph source, so the menu grows
 * out of the glass base instead of a second drawn anchor.
 */
@Composable
fun TopGlassMenuButton(
    backdrop: MiuixLayerBackdrop?,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MoreVert,
    contentDescription: String? = null,
    menuContent: @Composable MenuScope.() -> Unit,
) {
    val menuState = rememberMenuState()
    ClickMenu(
        menuContent = menuContent,
        menuState = menuState,
        triggerShape = CircleShape,
        modifier = modifier,
    ) {
        TopGlassButton(backdrop = backdrop, onClick = null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = glassContentColor(),
            )
        }
    }
}

/**
 * The scroll-linked top bar. Draw it as a sibling OUTSIDE
 * the page's backdrop recording layer. The page reserves
 * [CollapseChromeDefaults.LargeTitleBlockHeight] at the
 * top of its list (a spacer / top content padding beyond
 * the usual clearance) and shares its [CollapseScrollState]
 * with this bar.
 *
 * - Large title: foreground, translates with the scroll
 *   offset read synchronously in the draw phase, fades and
 *   blurs out over CollapseFadeFraction of the collapse.
 * - Bar blur: Miuix progressiveTextureBlur over the bar
 *   zone, alpha following the small title's progress.
 * - Small title: fixed 260ms tween (fade + de-blur + 7dp
 *   rise) once collapse passes the threshold; suppressed
 *   when the caller fills the center slot instead.
 * - Buttons: leading at CenterStart, trailing at
 *   CenterEnd, all sharing the one revealed broadcast.
 */
@Composable
fun CollapsingTopBar(
    backdrop: MiuixLayerBackdrop?,
    title: String,
    scrollState: CollapseScrollState,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleAlwaysVisible: Boolean = false,
    showSmallTitle: Boolean = true,
    // Phase 103: extra pinned chrome band under the bar
    // (e.g. the history page's tab capsule). The bar blur
    // extends over it and the large title starts below it.
    extraChromeHeight: Dp = 0.dp,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
    center: @Composable BoxScope.() -> Unit = {},
) {
    val collapseState = remember(scrollState) {
        derivedStateOf { scrollState.collapse }
    }
    val shownState = rememberManualProgressState(
        target = if (collapseState.value > CollapseChromeDefaults.SmallTitleThreshold) 1f else 0f,
        durationMs = CollapseChromeDefaults.SmallTitleRevealDurationMs,
    )
    val shown = if (titleAlwaysVisible) 1f else shownState.value
    val revealedState = remember(scrollState) {
        derivedStateOf { scrollState.revealed }
    }
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    val barZoneHeight = statusBarTop + CollapseChromeDefaults.TopBarHeight
    val barTint = MiuixTheme.colorScheme.background
    // BlurDefaults.blurColors is itself @Composable in
    // Miuix rc02, so it cannot sit inside remember {}.
    val blurColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(color = barTint.copy(alpha = CollapseChromeDefaults.BarTintAlpha)),
        ),
    )
    val collapseBlurRadiusPx = with(LocalDensity.current) {
        CollapseChromeDefaults.CollapseBlurRadius.toPx()
    }
    val smallTitleRisePx = with(LocalDensity.current) {
        CollapseChromeDefaults.SmallTitleRise.toPx()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barZoneHeight + extraChromeHeight + CollapseChromeDefaults.LargeTitleBlockHeight),
    ) {
        // Bar blur: only the bar zone, alpha timed with the
        // small title. The large title below is foreground
        // and is NOT part of what this samples (it lives
        // outside the recorded layer entirely).
        if (backdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barZoneHeight + extraChromeHeight)
                    .graphicsLayer {
                        alpha = if (titleAlwaysVisible) 1f else shownState.value
                    }
                    .progressiveTextureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        blurRadius = CollapseChromeDefaults.BarBlurRadius,
                        gradient = CollapseChromeDefaults.BarProgressiveBlur,
                        noiseCoefficient = 0f,
                        colors = blurColors,
                    ),
            )
        }
        // Large title: foreground, glued to the scroll
        // offset in the draw phase.
        Box(
            modifier = Modifier
                .padding(
                    top = barZoneHeight + extraChromeHeight + CollapseChromeDefaults.LargeTitleTopGap,
                    start = CollapseChromeDefaults.LargeTitleStartPadding,
                    end = 16.dp,
                )
                .graphicsLayer {
                    translationY = -scrollState.currentScrollOffsetPx()
                    val p = (scrollState.collapse / CollapseChromeDefaults.CollapseFadeFraction)
                        .coerceIn(0f, 1f)
                    alpha = 1f - p
                    renderEffect = if (p > 0.001f) {
                        val radius = collapseBlurRadiusPx * p
                        BlurEffect(radius, radius, TileMode.Clamp)
                    } else {
                        null
                    }
                },
        ) {
            Column {
                Text(
                    text = title,
                    color = MiuixTheme.colorScheme.onBackground,
                    fontSize = CollapseChromeDefaults.LargeTitleFontSize,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                        fontSize = CollapseChromeDefaults.SubtitleFontSize,
                    )
                }
            }
        }
        // Small title: centered in the bar zone, fixed tween.
        if (showSmallTitle && shown > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barZoneHeight),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    color = glassContentColor(),
                    fontSize = CollapseChromeDefaults.SmallTitleFontSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(top = statusBarTop)
                        .graphicsLayer {
                            alpha = shown
                            translationY = (1f - shown) * smallTitleRisePx
                        }
                        .blur(CollapseChromeDefaults.SmallTitleBlurRadius * (1f - shown)),
                )
            }
        }
        // Button row: one revealed broadcast for the group.
        CompositionLocalProvider(
            LocalTopOverlayRevealed provides revealedState.value,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(CollapseChromeDefaults.TopBarHeight)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    horizontalArrangement = Arrangement.spacedBy(CollapseChromeDefaults.ButtonSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        TopBackButton(backdrop = backdrop, onClick = onBack)
                    }
                    leading()
                }
                Box(modifier = Modifier.align(Alignment.Center)) {
                    center()
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(CollapseChromeDefaults.ButtonSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    trailing()
                }
            }
        }
    }
}

/**
 * The spacer a page puts at the top of its list (below the
 * usual top clearance) so the first content starts under
 * the large title and scrolls it away over exactly the
 * collapse range.
 */
@Composable
fun LargeTitleSpacer(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(CollapseChromeDefaults.LargeTitleBlockHeight),
    )
}
