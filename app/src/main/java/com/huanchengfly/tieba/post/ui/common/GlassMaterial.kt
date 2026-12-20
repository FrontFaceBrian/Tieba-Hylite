package com.huanchengfly.tieba.post.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import com.bumptech.glide.Glide
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.PullToRefreshState
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.kyant.shapes.Capsule
import android.graphics.RenderEffect
import android.os.Build
import com.kyant.shapes.RoundedRectangle

/**
 * Phase 52: G2 corners (Kyant Shapes) for the glass shapes.
 * The old LIQUID_GLASS_ENABLED kill switch is gone: the Kyant
 * lens pipeline it gated was removed in phase 127 and its one
 * remaining read was a constant-true branch.
 */
/** G2 continuous capsule for pills and circles. */
val G2Capsule = Capsule()

/** G2 continuous rounded rectangle for fixed-radius glass surfaces. */
fun g2Rounded(radius: Dp): RoundedRectangle = RoundedRectangle(radius)

/**
 * HyperOS 4 shell (phase 28): "advanced material" colors for the floating
 * glass controls and the Miuix cards.
 *
 * The translucent themes are the problem case: their design pairs a
 * near-clear card color (#10FFFFFF / #20000000) with a solid text color
 * (white / black), so any flat, opaque surface ends up white-on-white or
 * black-on-black. On those themes the material therefore becomes a frosted
 * glass tint that contrasts with the theme's own text color (dark glass
 * under white text, light glass under black text), while the blur and
 * vibrancy underneath do the rest. Other themes keep the regular Miuix
 * surfaceContainer tint.
 */
/**
 * Phase 85: the translucent theme's wallpaper, made available
 * to backdrop recordings. TranslucentThemeBackground paints
 * the image at the activity root -- OUTSIDE every page
 * recording -- so glass used to blur a flat-color fake of the
 * scene. This source loads the same file once (shared cache)
 * and [drawBackdropBase] stamps it into a recording's
 * underlay with the same Crop math, so every blur in the app
 * finally samples the real scene: wallpaper + content.
 */
class WallpaperBackdropSource {
    var bitmap: ImageBitmap? by mutableStateOf(null)
        internal set
}

private object WallpaperBitmapCache {
    var path: String? = null
    var bitmap: ImageBitmap? = null
}

@Composable
fun rememberWallpaperBackdropSource(): WallpaperBackdropSource {
    val source = remember { WallpaperBackdropSource() }
    val translucent = isTranslucentTheme()
    val context = LocalContext.current
    val path by rememberPreferenceAsMutableState(
        key = stringPreferencesKey("translucent_theme_background_path"),
        defaultValue = ""
    )
    LaunchedEffect(translucent, path) {
        source.bitmap = if (translucent && path.isNotEmpty()) {
            if (WallpaperBitmapCache.path == path) {
                WallpaperBitmapCache.bitmap
            } else {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        Glide.with(context.applicationContext)
                            .asBitmap()
                            .load(File(path))
                            .submit()
                            .get()
                            .asImageBitmap()
                    }.getOrNull()
                }
                WallpaperBitmapCache.path = path
                WallpaperBitmapCache.bitmap = loaded
                loaded
            }
        } else {
            null
        }
    }
    return source
}

/**
 * Phase 85: a recording's underlay -- the theme background,
 * then the wallpaper (Crop, centered, against this layer's
 * size; recorded layers fill the window, which is exactly
 * the box TranslucentThemeBackground crops against). The
 * caller draws its content right after.
 */
fun DrawScope.drawBackdropBase(baseColor: Color, wallpaper: WallpaperBackdropSource) {
    drawRect(baseColor)
    val bmp = wallpaper.bitmap ?: return
    if (bmp.width <= 0 || bmp.height <= 0) return
    val scale = max(size.width / bmp.width, size.height / bmp.height)
    val dstW = (bmp.width * scale).roundToInt()
    val dstH = (bmp.height * scale).roundToInt()
    drawImage(
        image = bmp,
        dstOffset = IntOffset(
            ((size.width - dstW) / 2f).roundToInt(),
            ((size.height - dstH) / 2f).roundToInt()
        ),
        dstSize = IntSize(dstW, dstH)
    )
}

@Composable
fun isTranslucentTheme(): Boolean =
    ExtendedTheme.colors.theme.contains("translucent")

@Composable
fun glassTintColor(alpha: Float): Color {
    val ext = ExtendedTheme.colors
    return if (ext.theme.contains("translucent")) {
        // Phase 84: under a photo background the tint has to
        // work harder to stay readable -- boost the requested
        // alpha by a quarter (capped) on translucent themes.
        val boosted = (alpha * GlassDefaults.TranslucentTintBoost).coerceAtMost(1f)
        if (ext.text.luminance() > 0.5f) {
            Color.Black.copy(alpha = boosted * GlassDefaults.TranslucentDarkTintFactor)
        } else {
            Color.White.copy(alpha = boosted)
        }
    } else {
        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
    }
}

/**
 * Phase 56: tint in the spirit of HyperOS's advanced material --
 * bright white frost in light themes, smoky black in dark ones,
 * instead of the gray surfaceContainer wash that made the liquid
 * glass bars look dusty. [alpha] is the white/black opacity.
 */
@Composable
fun advancedGlassTint(alpha: Float = GlassDefaults.AdvancedTintAlpha): Color {
    val ext = ExtendedTheme.colors
    // Phase 84: same readability boost on translucent themes.
    val effective = if (ext.theme.contains("translucent")) {
        (alpha * GlassDefaults.AdvancedTranslucentTintBoost).coerceAtMost(1f)
    } else {
        alpha
    }
    return if (ext.text.luminance() > 0.5f) {
        Color.Black.copy(alpha = effective * GlassDefaults.AdvancedDarkTintFactor)
    } else {
        Color.White.copy(alpha = effective)
    }
}

@Composable
fun glassContentColor(): Color = ExtendedTheme.colors.text

@Composable
fun hyperCardColors(): CardColors {
    val ext = ExtendedTheme.colors
    val base = MiuixTheme.colorScheme.surfaceContainer
    val color = if (ext.theme.contains("translucent")) {
        if (ext.text.luminance() > 0.5f) {
            Color.Black.copy(alpha = GlassDefaults.CardTintAlphaDarkTranslucent)
        } else {
            Color.White.copy(alpha = GlassDefaults.CardTintAlphaLightTranslucent)
        }
    } else {
        base.copy(alpha = maxOf(base.alpha, GlassDefaults.CardTintAlphaMin))
    }
    return CardDefaults.defaultColors(color = color)
}

/**
 * Progressive (gradient) blur edge, Bilibili/HyperOS style.
 * Scrolling content melts into the screen edge. Phase 416:
 * both edges now use Miuix's stock GlassTopAppBar band
 * recipe verbatim -- native progressiveTextureBlur with
 * ProgressiveBlur.Top/Bottom (curve 0.6), radius
 * GlassTopAppBarDefaults.ProgressiveBlurRadius (32dp),
 * default BlurColors (no saturation boost), and the stock
 * surface scrim gradient. The old top-edge variant (custom
 * radius/saturation plus a separate background melt wash)
 * is gone. rc06 has no bottom-bar equivalent component
 * (GlassNavigationBar has no progressiveBlur parameter),
 * so bottom edges mirror the same recipe. With
 * backdrop == null (blur disabled) only the scrim gradient
 * remains, as the solid fallback. Callers keep the band a
 * sibling of the recorded content (366 self-sampling rule).
 */
@Composable
fun ProgressiveBlurEdge(
    backdrop: MiuixBackdrop?,
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    val edgeHeight = height * GlassDefaults.EdgeRangeScale
    val surfaceColor = MiuixTheme.colorScheme.surface
    val scrimBrush = remember(surfaceColor, isTop) {
        if (isTop) {
            Brush.verticalGradient(
                0f to surfaceColor.copy(alpha = 0.56f),
                0.25f to surfaceColor.copy(alpha = 0.48f),
                0.5f to surfaceColor.copy(alpha = 0.34f),
                0.75f to surfaceColor.copy(alpha = 0.16f),
                0.9f to surfaceColor.copy(alpha = 0.05f),
                1f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.1f to surfaceColor.copy(alpha = 0.05f),
                0.25f to surfaceColor.copy(alpha = 0.16f),
                0.5f to surfaceColor.copy(alpha = 0.34f),
                0.75f to surfaceColor.copy(alpha = 0.48f),
                1f to surfaceColor.copy(alpha = 0.56f),
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(edgeHeight)
            .then(
                if (backdrop != null) {
                    Modifier.progressiveTextureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        gradient = (if (isTop) ProgressiveBlur.Top
                        else ProgressiveBlur.Bottom).copy(curve = 0.6f),
                        blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                    )
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                drawRect(brush = scrimBrush)
            },
    )
}


/**
 * HyperOS 4 shell (phase 48): pull-to-refresh via Miuix's own
 * PullToRefresh — the genuine MIUI interaction (the header pushes the
 * content down, state texts, threshold haptics) — themed to the app:
 * primary-colored spinner and Chinese state texts. Replaces both the
 * stock Material 2 setup and the short-lived phase 47 custom indicator
 * on every page.
 */
val HyperRefreshTexts = listOf("下拉刷新", "松开刷新", "刷新中", "刷新完成")

@Composable
fun HyperPullRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    enabled: Boolean = true,
    // Phase 443: hoisted state so a caller can follow the
    // pull (the forum page's tab plate rides the reserved
    // space below). Null keeps the internal state.
    pullToRefreshState: PullToRefreshState? = null,
    // Phase 443: extra space reserved above the content
    // while pulling / refreshing, on top of the stock
    // header height (circle 20dp + 36dp = 56dp) that
    // already pushes the content down. The forum page
    // passes its top-bar clearance in flat style so the
    // indicator (offset by that clearance) sits in blank
    // space above the head image instead of overlaying
    // it, and the page genuinely makes room for the
    // animation for the whole refresh. Scaled by
    // visualProgress in the layout phase, so it grows
    // and retracts with the pull, no recomposition.
    contentTopReserve: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val internalRefreshState = rememberPullToRefreshState()
    val refreshState = pullToRefreshState ?: internalRefreshState
    if (!enabled) {
        Box(modifier = modifier) { content() }
        return
    }
    // Phase 215: refresh latch. One pull could fire
    // onRefresh twice in quick succession (threshold
    // bounce / leftover fling feeding a second pull
    // while the header retracts): the first request
    // finished fast, the header showed the complete
    // text, then the second request flipped
    // isRefreshing back on and the refresh animation
    // popped up again. Forward at most one refresh
    // per second, and never while one is running.
    var lastRefreshAt by remember { mutableStateOf(0L) }
    val curIsRefreshing by androidx.compose.runtime.rememberUpdatedState(isRefreshing)
    val curOnRefresh by androidx.compose.runtime.rememberUpdatedState(onRefresh)
    // Phase 216: optimistic local refreshing. Miuix's
    // PullToRefresh contract requires isRefreshing to
    // be true promptly -- synchronously -- when
    // onRefresh fires. Our pages raise it through an
    // MVI intent pipeline that lands a few frames
    // later; if the indicator settled first, it read
    // the still-false flag as "already finished", ran
    // the completion animation at once, and then
    // showed the indicator AGAIN when the real true
    // arrived -- the "complete text, then the refresh
    // animation pops back" glitch (the phase 215 latch
    // could not fix it: only one refresh ever fired).
    // Hold a local flag from the moment of the pull
    // until the real state has been observed.
    var localRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) localRefreshing = false
    }
    LaunchedEffect(localRefreshing) {
        if (localRefreshing) {
            // Watchdog: if the real refreshing state
            // never arrives, do not spin forever.
            kotlinx.coroutines.delay(5000)
            localRefreshing = false
        }
    }
    PullToRefresh(
        isRefreshing = isRefreshing || localRefreshing,
        onRefresh = {
            val now = System.currentTimeMillis()
            if (!curIsRefreshing && now - lastRefreshAt > 1000L) {
                lastRefreshAt = now
                localRefreshing = true
                curOnRefresh()
            }
        },
        modifier = modifier,
        pullToRefreshState = refreshState,
        contentPadding = PaddingValues(top = topPadding),
        color = ExtendedTheme.colors.primary,
        refreshTexts = HyperRefreshTexts,
        refreshTextStyle = MiuixTheme.textStyles.footnote1.copy(
            color = ExtendedTheme.colors.text.copy(alpha = 0.55f)
        ),
        content = {
            if (contentTopReserve > 0.dp) {
                Box(
                    modifier = Modifier.layout { measurable, constraints ->
                        // Phase 445: visualProgress saturates
                        // after only ~33dp of drag (Miuix
                        // scale end = windowHeight / 24), so
                        // scaling the whole clearance reserve
                        // linearly by it made the content fly
                        // down at the start of the pull and
                        // then stop dead while the finger kept
                        // moving -- the wrong pull feel. A
                        // smoothstep spreads the reserve over
                        // the same range with a damped start.
                        // The content is also measured at its
                        // full size now instead of shrinking
                        // the LazyList viewport by the reserve
                        // every frame (re-anchoring jitter);
                        // the overflow is clipped below.
                        val progress = refreshState.visualProgress
                        val eased = progress * progress *
                            (3f - 2f * progress)
                        val reservePx = (
                            contentTopReserve.toPx() * eased
                            ).roundToInt()
                        val placeable = measurable.measure(constraints)
                        layout(
                            placeable.width,
                            placeable.height + reservePx,
                        ) {
                            placeable.placeRelative(0, reservePx)
                        }
                    }
                ) {
                    content()
                }
            } else {
                content()
            }
        }
    )
}

