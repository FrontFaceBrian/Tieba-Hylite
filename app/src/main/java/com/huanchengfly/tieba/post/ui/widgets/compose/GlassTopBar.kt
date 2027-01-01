package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.expansionOccluder
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.ui.graphics.luminance
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Phase 373: stock Miuix glass top bar (GlassTopAppBar +
 * GlassIconButton), replacing the hand-rolled
 * CollapsingTopBar on standard title+back pages. The page
 * records its content backdrop (366: recording on the
 * content container), keeps the bar as a sibling / Scaffold
 * topBar outside that recording, and feeds the same
 * [ScrollBehavior] to the bar and to the scrollable's
 * nestedScroll connection. Buttons inherit the bar's
 * backdrop/material through the header context, so their
 * glass base floats in as content scrolls under the bar.
 *
 * Performance mode (关闭模糊): no backdrop sampling, no
 * progressive band, no button shadow; the button fill is
 * the house solid colour, matching the old recipe.
 */
@Composable
fun rememberGlassTopBarScrollBehavior(): ScrollBehavior = MiuixScrollBehavior()

@Composable
fun GlassCollapsingTopBar(
    backdrop: MiuixLayerBackdrop?,
    title: String,
    // Phase 379: nullable -- bars whose material is pinned
    // (alwaysShowMaterial) need no scroll driving at all.
    scrollBehavior: ScrollBehavior? = null,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    isContentScrolled: Boolean? = null,
    // Phase 379: pin the material fully shown (explore /
    // notifications tab capsules are always visible, no
    // float-in on scroll). Stock mechanism: the explicit
    // isContentScrolled overload with a constant true keeps
    // materialProgress and the progressive band at 1.
    alwaysShowMaterial: Boolean = false,
    // Phase 375: title-less bars (home tab) keep the compact
    // row only; leading replaces the back button slot.
    expandable: Boolean = true,
    // Phase 406: draw-phase title opacity. Pages that
    // drop the large title (expandable = false) can
    // still keep the compact title hidden until the
    // content scrolls, matching the old collapse
    // appearance instead of showing it from the start.
    titleAlpha: () -> Float = { 1f },
    // Phase 416: sheet-hosted bars (sub-posts / reply
    // editor) must not re-apply the status-bar inset the
    // sheet already sits below; consuming it here makes
    // the stock bar's systemBars top padding a no-op.
    consumeTopInset: Boolean = false,
    // Phase 441/442: escape hatch to turn the progressive
    // band off (scrim-only bandBrush fade, buttons keep
    // sampling the raw backdrop). The forum-rules page
    // no longer needs it -- see bandOverhang below.
    progressiveBlur: Boolean = true,
    // Phase 498: progressive band blur radius. The stock
    // band hardcodes 32dp (ProgressiveBlurRadius, no
    // parameter in rc06), which lands in the 8x downsample
    // tier on the user's phone -- dense small bare text
    // under the band (forum rules / topic detail) melts
    // into mosaic blocks instead of blurring (481). Pages
    // that pass a smaller radius get a house band
    // replicating the stock
    // recipe verbatim (geometry, alpha drive, scrim) with
    // only the radius changed; the stock band and its
    // scrim are switched off underneath it. Default keeps
    // the stock band untouched everywhere else.
    progressiveBlurRadius: Dp =
        GlassTopAppBarDefaults.ProgressiveBlurRadius,
    // Phase 526/527: progressive-band scrim override
    // (forum page). The stock band's scrim is hardcoded
    // in rc06 ProgressiveTopAppBarBand (surface.copy(
    // alpha = 0.56..0) stops, no parameter), and
    // backgroundAlpha multiplies blur and scrim
    // together, so there is no stock way to keep the
    // blur and change only the veil. A scale below 1
    // (526) or an explicit [bandScrimColor] (527: the
    // app theme's neutral background, so the seeded
    // forum page's band is not dyed by the head-image
    // seed while its buttons/capsules/tab plate keep
    // following it) therefore takes the 498 house band
    // at the stock radius, with the scrim drawn in
    // [bandScrimColor] (default: the current theme's
    // background) and every stock stop multiplied by
    // this scale. Only with a live backdrop and a
    // supported runtime shader: without either there
    // is no blur to keep, and the scrim-only bandBrush
    // fallback paints the same colour for legibility
    // (performance mode).
    bandScrimAlphaScale: Float = 1f,
    bandScrimColor: Color? = null,
    // Phase 442/481: how far the band reaches past the
    // bar. Keep the stock overhang: 442 tried 40dp on
    // the forum-rules page and it made jagged aliasing
    // worse -- the 32dp progressive radius sits in the
    // 8x downsample tier, and a longer overhang pulls
    // the visible tail back into that low-res blend
    // (stock 10dp keeps it in the saturated 2x bridge).
    bandOverhang: Dp =
        GlassTopAppBarDefaults.BandOverhang,
    // Phase 442/481: draw-phase cap on band opacity.
    // Keep 1f for progressive bands: below 1 the
    // unblurred content leaks through the band as a
    // double image (481). ReplyPage sheet mode passes
    // 0f deliberately (478, scrim off entirely).
    backgroundAlpha: () -> Float = { 1f },
    leading: (@Composable () -> Unit)? = null,
    // Phase 378: tab band pinned below the title inside
    // the bar (stock bottomContent); it rides the collapse
    // with the bar instead of a hand-rolled overlay offset.
    bottomContent: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val performanceMode = rememberGlassPerformanceMode()
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val effectiveBackdrop = if (performanceMode) null else backdrop
    val fill = if (performanceMode) {
        if (isDark) GlassDefaults.PerformanceSolidDark
        else GlassDefaults.PerformanceSolidLight
    } else {
        GlassTopAppBarDefaults.buttonFill()
    }
    // Phase 527: explicit scrim colour wins; it also
    // feeds bandBrush so the no-blur fallback veil
    // matches the house band's.
    val bandColor = bandScrimColor
        ?: MiuixTheme.colorScheme.background
    val bandBrush = remember(bandColor) {
        GlassTopAppBarDefaults.bandBrush(bandColor)
    }
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = AppIcons.ArrowBackIcon,
                    contentDescription = stringResource(
                        id = R.string.button_back,
                    ),
                    tint = glassContentColor(),
                    modifier = Modifier.size(28.dp),
                )
            }
        } else {
            leading?.invoke()
        }
    }
    val effectiveScrolled = if (alwaysShowMaterial) true else isContentScrolled
    // Phase 790: the bar (incl. bottomContent sticky tab
    // row) occludes expansion sources under it.
    val barModifier = (if (consumeTopInset) {
        modifier.consumeWindowInsets(
            WindowInsets.systemBars.only(WindowInsetsSides.Top)
        )
    } else {
        modifier
    }).expansionOccluder()
    // Phase 498/526/527: house band only when a
    // non-stock radius or a scrim override is
    // requested; every other caller keeps the stock
    // band bit for bit.
    val shaderSupported = remember {
        isRuntimeShaderSupported()
    }
    val customScrimBand =
        (bandScrimAlphaScale != 1f ||
            bandScrimColor != null) && progressiveBlur &&
            effectiveBackdrop != null && shaderSupported
    val customBand = progressiveBlur &&
        (progressiveBlurRadius !=
            GlassTopAppBarDefaults.ProgressiveBlurRadius ||
            customScrimBand)
    var bottomContentHeight by remember { mutableIntStateOf(0) }
    var progressiveStartFraction by remember {
        mutableFloatStateOf(0f)
    }
    val measuredBottomContent: @Composable () -> Unit =
        if (customBand) {
            {
                Box(
                    modifier = Modifier.onSizeChanged {
                        bottomContentHeight = it.height
                    }
                ) {
                    bottomContent()
                }
            }
        } else {
            bottomContent
        }
    val bar: @Composable (Modifier) -> Unit = { innerModifier ->
        if (effectiveScrolled != null) {
            GlassTopAppBar(
                title = title,
                isContentScrolled = effectiveScrolled,
                modifier = innerModifier,
                backdrop = effectiveBackdrop,
                subtitle = subtitle,
                scrollBehavior = scrollBehavior,
                expandable = expandable,
                titleAlpha = titleAlpha,
                bandBrush = bandBrush,
                // Phase 498: with the house band the stock
                // progressive band stays off and its scrim
                // is zeroed (478 mechanism), so only the
                // house band paints. Buttons then sample
                // the raw backdrop with the stock
                // actionBarMask underlay instead of the
                // rendered band scene.
                progressiveBlur = !customBand &&
                    progressiveBlur && effectiveBackdrop != null,
                bandOverhang = bandOverhang,
                backgroundAlpha = if (customBand) {
                    { 0f }
                } else {
                    backgroundAlpha
                },
                fill = fill,
                buttonShadow = if (performanceMode) null
                else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
                navigationIcon = navigationIcon,
                actions = trailing,
                bottomContent = measuredBottomContent,
            )
        } else {
            GlassTopAppBar(
                title = title,
                modifier = innerModifier,
                backdrop = effectiveBackdrop,
                subtitle = subtitle,
                scrollBehavior = scrollBehavior,
                expandable = expandable,
                titleAlpha = titleAlpha,
                bandBrush = bandBrush,
                progressiveBlur = !customBand &&
                    progressiveBlur && effectiveBackdrop != null,
                bandOverhang = bandOverhang,
                backgroundAlpha = if (customBand) {
                    { 0f }
                } else {
                    backgroundAlpha
                },
                fill = fill,
                buttonShadow = if (performanceMode) null
                else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
                navigationIcon = navigationIcon,
                actions = trailing,
                bottomContent = measuredBottomContent,
            )
        }
    }
    if (!customBand) {
        bar(barModifier)
        return
    }
    // Phase 498: band alpha drive replicated from rc06
    // GlassTopAppBar -- collapse fraction when expandable
    // with a scroll behavior, else the 100ms linear
    // headerBandFade mask over the scrolled state.
    val useCollapseProgress = expandable && scrollBehavior != null
    val contentScrolled by remember(
        effectiveScrolled,
        scrollBehavior,
    ) {
        derivedStateOf {
            if (effectiveScrolled != null) {
                effectiveScrolled ||
                    (scrollBehavior?.state?.overscrollOffset
                        ?: 0f) < -1f
            } else {
                scrollBehavior?.state?.let {
                    it.contentOffset < -1f ||
                        it.overscrollOffset < -1f
                } ?: true
            }
        }
    }
    val maskProgress = animateFloatAsState(
        targetValue = if (contentScrolled) 1f else 0f,
        animationSpec = tween(
            durationMillis = 100,
            easing = LinearEasing,
        ),
        label = "glassTopBarMask",
    )
    val bandProgress: () -> Float =
        remember(useCollapseProgress, scrollBehavior) {
            if (useCollapseProgress) {
                {
                    scrollBehavior.state.collapsedFraction
                        .coerceIn(0f, 1f)
                }
            } else {
                { maskProgress.value }
            }
        }
    // Phase 498: band geometry replicated from rc06
    // GlassTopAppBarLayout -- foreground measured first,
    // band height covers the (collapsing) bar plus the
    // overhang, placed at the origin overflowing below
    // the layout bounds. The caller modifier (align etc.)
    // rides this layout; consumeTopInset is not combined
    // with a custom radius anywhere yet.
    val topInsets = WindowInsets.systemBars
    Layout(
        modifier = barModifier,
        content = {
            HouseProgressiveBand(
                backdrop = effectiveBackdrop,
                blurRadius = progressiveBlurRadius,
                startFraction = progressiveStartFraction,
                bandProgress = bandProgress,
                backgroundAlpha = backgroundAlpha,
                scrimAlphaScale = bandScrimAlphaScale,
                scrimColor = bandColor,
            )
            bar(Modifier)
        },
    ) { measurables, constraints ->
        val foreground = measurables[1].measure(
            constraints.copy(minWidth = 0, minHeight = 0)
        )
        val width = constraints.constrainWidth(foreground.width)
        val height =
            constraints.constrainHeight(foreground.height)
        val coveredHeight =
            if (useCollapseProgress && scrollBehavior != null) {
                val state = scrollBehavior.state
                val limit = state.heightOffsetLimit
                if (limit <= 0f && limit >= -height.toFloat()) {
                    val offset = state.heightOffset
                    val boundedOffset =
                        if (offset.isNaN()) 0f
                        else offset.coerceIn(limit, 0f)
                    (height.toFloat() + limit - boundedOffset)
                        .coerceAtLeast(
                            TopAppBarDefaults.CollapsedHeight
                                .toPx() + bottomContentHeight,
                        )
                } else {
                    maxOf(
                        height.toFloat(),
                        topInsets.getTop(this) +
                            TopAppBarDefaults.CollapsedHeight
                                .toPx() + bottomContentHeight,
                    )
                }
            } else {
                maxOf(
                    height.toFloat(),
                    topInsets.getTop(this) +
                        TopAppBarDefaults.CollapsedHeight
                            .toPx() + bottomContentHeight,
                )
            }
        val bandHeight = (coveredHeight +
            bandOverhang.toPx().coerceAtLeast(0f)).roundToInt()
        val nextStartFraction =
            if (bandHeight > 0 && bottomContentHeight > 0) {
                (bottomContentHeight.toFloat() /
                    bandHeight.toFloat()).coerceIn(0f, 0.95f)
            } else {
                0f
            }
        if (progressiveStartFraction != nextStartFraction) {
            progressiveStartFraction = nextStartFraction
        }
        val background = measurables[0].measure(
            Constraints.fixed(width, bandHeight)
        )
        layout(width, height) {
            background.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}

/**
 * Phase 498: house copy of rc06's private
 * ProgressiveTopAppBarBand with the blur radius as a
 * parameter (stock hardcodes 32dp). Gradient (Top,
 * curve 0.6), scrim stops and alpha drive are
 * verbatim; only the radius differs. Phase 526:
 * [scrimAlphaScale] multiplies every scrim stop for a
 * lighter veil than stock; phase 527: [scrimColor]
 * overrides the veil colour (the forum page passes
 * the app theme's neutral background so its band is
 * not dyed by the head-image seed). The stock band
 * has neither switch.
 * Phase 507: rc06
 * tiers progressive blur by sigma = 0.45 * radiusPx
 * (BackdropEffects.progressiveBlur: sigma < 12 -> 2x,
 * < 32 -> 4x, < 115 -> 8x), so the 498 choice of 12dp
 * (sigma ~15 at this density) was still 4x and still
 * mosaicked; callers pass 6dp (sigma ~8, 2x tier).
 * Oolong's 12dp is a different blur pipeline and does
 * not transfer. Without a usable backdrop (performance mode /
 * no runtime shader) only the scrim paints, matching
 * ProgressiveBlurEdge's solid fallback. The band is a
 * sibling of the recorded content, never inside it
 * (366 self-sampling rule).
 */
@Composable
private fun HouseProgressiveBand(
    backdrop: MiuixLayerBackdrop?,
    blurRadius: Dp,
    startFraction: Float,
    bandProgress: () -> Float,
    backgroundAlpha: () -> Float,
    scrimAlphaScale: Float,
    scrimColor: Color,
) {
    // Phase 526/527: caller-resolved veil colour
    // (current theme background by default; the forum
    // page passes the pre-seed app background).
    val progressiveGradient = remember(startFraction) {
        ProgressiveBlur.Top.copy(
            startFraction = startFraction,
            curve = 0.6f,
        )
    }
    val scrimBrush = remember(scrimColor, scrimAlphaScale) {
        val scale = scrimAlphaScale.coerceIn(0f, 1f)
        Brush.verticalGradient(
            0f to scrimColor.copy(alpha = 0.56f * scale),
            0.25f to scrimColor.copy(alpha = 0.48f * scale),
            0.5f to scrimColor.copy(alpha = 0.34f * scale),
            0.75f to scrimColor.copy(alpha = 0.16f * scale),
            0.9f to scrimColor.copy(alpha = 0.05f * scale),
            1f to Color.Transparent,
        )
    }
    val bandActive by remember(bandProgress, backgroundAlpha) {
        derivedStateOf {
            bandProgress() *
                backgroundAlpha().coerceIn(0f, 1f) > 0.001f
        }
    }
    val shaderSupported = remember { isRuntimeShaderSupported() }
    Box(
        modifier = Modifier
            .graphicsLayer {
                this.alpha = bandProgress() *
                    backgroundAlpha().coerceIn(0f, 1f)
            }
            .then(
                if (backdrop != null && shaderSupported) {
                    Modifier.progressiveTextureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        gradient = progressiveGradient,
                        blurRadius = blurRadius.value,
                        enabled = bandActive,
                    )
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                if (bandActive) {
                    drawRect(brush = scrimBrush)
                }
            },
    )
}

/** Stock glass icon button for top-bar actions. */
@Composable
fun GlassTopBarIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = glassContentColor(),
) {
    GlassIconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}
