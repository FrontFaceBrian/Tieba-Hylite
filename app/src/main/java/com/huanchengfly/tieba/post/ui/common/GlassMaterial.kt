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
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import com.kyant.shapes.Capsule
import android.graphics.RenderEffect
import android.os.Build
import com.kyant.shapes.RoundedRectangle

/**
 * Phase 52: liquid glass (Kyant AndroidLiquidGlass) + G2 corners (Kyant
 * Shapes). The lens refraction is what turns the frosted glass into
 * liquid glass; its AGSL shader reads the shape's corner radii, which is
 * why the glass shapes switch from RoundedCornerShape to the Shapes
 * library's G2 continuous shapes (Capsule / RoundedRectangle). Kill
 * switch: if the refraction shader misbehaves on the device GPU, flip
 * this to false and every glass surface falls back to plain frosted
 * glass (the shapes stay G2, only the lens turns off).
 */
const val LIQUID_GLASS_ENABLED = true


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
        val boosted = (alpha * 1.25f).coerceAtMost(1f)
        if (ext.text.luminance() > 0.5f) {
            Color.Black.copy(alpha = boosted * 0.72f)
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
fun advancedGlassTint(alpha: Float = 0.4f): Color {
    val ext = ExtendedTheme.colors
    // Phase 84: same readability boost on translucent themes.
    val effective = if (ext.theme.contains("translucent")) {
        (alpha * 1.4f).coerceAtMost(1f)
    } else {
        alpha
    }
    return if (ext.text.luminance() > 0.5f) {
        Color.Black.copy(alpha = effective * 0.85f)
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
            Color.Black.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.55f)
        }
    } else {
        base.copy(alpha = maxOf(base.alpha, 0.94f))
    }
    return CardDefaults.defaultColors(color = color)
}

/**
 * Phase 80: single source for the progressive blur numbers,
 * so no call site carries its own magic values. BlurRadius is
 * in dp at full strength (the edge of the screen); the
 * gradient runs StartFraction -> EndFraction with Curve < 1
 * concentrating the change toward the strong end; Saturation
 * is the vibrancy equivalent inside BlurColors; MeltAlpha is
 * the background wash of the separate fade layer.
 */
object ProgressiveBlurDefaults {
    const val BlurRadius: Float = 18f
    const val Saturation: Float = 1.5f
    const val StartFraction: Float = 0f
    const val EndFraction: Float = 1f
    const val Curve: Float = 1f
    const val MeltAlpha: Float = 0.40f // Phase 228: was 0.72

    /** Phase 84: translucent-theme edge values -- a bigger
     * radius abstracts the photo background into a color haze,
     * and no saturation boost (it only muddies photos). */
    const val BlurRadiusTranslucent: Float = 28f
    const val SaturationTranslucent: Float = 1.0f

    /** Phase 81: every edge band renders at this fraction of
     * the height its call site asks for -- the user found the
     * full bands too wide. */
    const val RangeScale: Float = 0.75f
}

/**
 * Progressive (gradient) blur edge, Bilibili/HyperOS style.
 * Scrolling content melts into the screen edge. Phase 37 built
 * this from a Kyant blur plus a DstIn mask; phase 80 migrated
 * the blur to Miuix's native progressiveTextureBlur sampling a
 * Miuix Backdrop, keeping only the background melt as a
 * separate gradient layer.
 */
@Composable
fun ProgressiveBlurEdge(
    backdrop: MiuixBackdrop?,
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    val bg = MiuixTheme.colorScheme.background
    // Phase 84: on translucent themes the melt wash paints a
    // flat color over the user's photo -- skip it there, use
    // a bigger radius and no saturation boost instead.
    val translucent = isTranslucentTheme()
    // Phase 80: the blur itself is Miuix's native progressive
    // texture blur now -- its strength ramps along the gradient
    // (full at the screen edge, zero at the inner end). The
    // direction follows the edge: Top (90 deg) for top bars,
    // Bottom (270 deg) for bottom bars.
    val gradient = ProgressiveBlur(
        angle = if (isTop) 90f else 270f,
        startFraction = ProgressiveBlurDefaults.StartFraction,
        endFraction = ProgressiveBlurDefaults.EndFraction,
        curve = ProgressiveBlurDefaults.Curve,
    )
    // The melt into the page background is a separate fade
    // layer (a plain gradient wash), kept apart from the blur
    // on purpose: fading out and blurring are different jobs.
    val tintBrush = if (isTop) {
        Brush.verticalGradient(
            0f to bg.copy(alpha = ProgressiveBlurDefaults.MeltAlpha),
            1f to bg.copy(alpha = 0f)
        )
    } else {
        Brush.verticalGradient(
            0f to bg.copy(alpha = 0f),
            1f to bg.copy(alpha = ProgressiveBlurDefaults.MeltAlpha)
        )
    }
    val edgeHeight = height * ProgressiveBlurDefaults.RangeScale
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(edgeHeight)
    ) {
        if (backdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
                    .progressiveTextureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        blurRadius = if (translucent) {
                            ProgressiveBlurDefaults.BlurRadiusTranslucent
                        } else {
                            ProgressiveBlurDefaults.BlurRadius
                        },
                        gradient = gradient,
                        colors = BlurColors(
                            saturation = if (translucent) {
                                ProgressiveBlurDefaults.SaturationTranslucent
                            } else {
                                ProgressiveBlurDefaults.Saturation
                            }
                        ),
                    )
            )
        }
        if (!translucent) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(edgeHeight)
                    .background(tintBrush)
            )
        }
    }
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
    content: @Composable () -> Unit,
) {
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
        contentPadding = PaddingValues(top = topPadding),
        color = ExtendedTheme.colors.primary,
        refreshTexts = HyperRefreshTexts,
        refreshTextStyle = TextStyle(
            fontSize = 13.sp,
            color = ExtendedTheme.colors.text.copy(alpha = 0.55f)
        ),
        content = content
    )
}

