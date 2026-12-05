package com.huanchengfly.tieba.post.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Image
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
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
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
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.effect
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


/**
 * Phase 54: bdFun TeakUI-style liquid lens for the bottom bar's glass
 * base. The AGSL below is adapted from QxTeak/bdFun's
 * `GlassRefractionShader` (TeakUI, GPL-3.0), whose rounded-rect SDF +
 * circular lens profile approach is informed by Kyant0/
 * AndroidLiquidGlass (Apache-2.0). It runs on Kyant Backdrop's
 * runtime-shader pipeline (the input uniform is therefore named
 * "content", not "source" as in the Miuix variant): rounded-rect SDF,
 * circular lens refraction, directional edge highlight, slight
 * chromatic aberration and a touch of noise.
 */
const val LiquidLensShaderKey = "tieba_liquid_lens_v1"

const val LiquidLensShader = """
    uniform shader content;
    uniform float2 content_origin;
    uniform float2 content_size;
    uniform float corner_radius;
    uniform float refraction_height;
    uniform float refraction_amount;
    uniform float depth_effect;
    uniform float chromatic_aberration;
    uniform float noise_coefficient;
    uniform float highlight_width;
    uniform float highlight_alpha;
    uniform float highlight_gray;

    float roundedRectSdf(float2 coord, float2 halfSize, float radius) {
        float2 corner = abs(coord) - (halfSize - float2(radius));
        float outside = length(max(corner, float2(0.0))) - radius;
        float inside = min(max(corner.x, corner.y), 0.0);
        return outside + inside;
    }

    float2 roundedRectGradient(float2 coord, float2 halfSize, float radius) {
        float2 corner = abs(coord) - (halfSize - float2(radius));
        if (corner.x >= 0.0 || corner.y >= 0.0) {
            return sign(coord) * normalize(max(corner, float2(0.0)) + float2(0.0001));
        }
        float horizontal = step(corner.y, corner.x);
        return sign(coord) * float2(horizontal, 1.0 - horizontal);
    }

    float circularLens(float x) {
        x = clamp(x, 0.0, 1.0);
        return 1.0 - sqrt(max(1.0 - x * x, 0.0));
    }

    float random(float2 coord, float seed) {
        return fract(sin(dot(coord, float2(6.9898 + seed, 78.233))) * (43734.5453 + seed));
    }

    half4 main(float2 position) {
        float2 halfSize = content_size * 0.5;
        float2 center = content_origin + halfSize;
        float2 centered = position - center;
        float radius = clamp(corner_radius, 0.0, min(halfSize.x, halfSize.y));
        float signedDistance = roundedRectSdf(centered, halfSize, radius);
        float innerDepth = max(-signedDistance, 0.0);
        float lensProgress = 1.0 - innerDepth / max(refraction_height, 0.001);
        float lens = circularLens(lensProgress);

        float gradientRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
        float2 normal = roundedRectGradient(centered, halfSize, gradientRadius);
        float2 radial = centered / max(length(centered), 0.001);
        normal = normalize(normal + radial * depth_effect + float2(0.0001));

        float2 sampleMin = content_origin + float2(0.5);
        float2 sampleMax = content_origin + content_size - float2(0.5);
        float2 refractedPosition = clamp(
            position - normal * refraction_amount * lens,
            sampleMin,
            sampleMax
        );
        float2 dispersion = normal * chromatic_aberration * lens;
        half4 color = content.eval(refractedPosition);
        if (chromatic_aberration > 0.001) {
            half4 redSample = content.eval(clamp(refractedPosition - dispersion, sampleMin, sampleMax));
            half4 blueSample = content.eval(clamp(refractedPosition + dispersion, sampleMin, sampleMax));
            color.r = redSample.r;
            color.b = blueSample.b;
        }

        float edgeWidth = max(0.5, highlight_width);
        float rim = 1.0 - smoothstep(0.0, edgeWidth, innerDepth);
        float2 lightDirection = normalize(float2(-0.58, -0.82));
        float directional = pow(abs(dot(normal, lightDirection)), 4.0);
        float edgeLight = highlight_alpha * rim * (0.30 + directional * 0.70);
        color.rgb = mix(color.rgb, half3(highlight_gray), half(edgeLight));

        if (noise_coefficient > 0.0) {
            color.r += half((random(position, 0.0) - 0.5) * noise_coefficient);
            color.g += half((random(position, 1.0) - 0.5) * noise_coefficient);
            color.b += half((random(position, 2.0) - 0.5) * noise_coefficient);
        }
        return color;
    }
"""

/**
 * Applies the phase-54 liquid lens as one backdrop effect. Must be
 * called after blur() in the effects block so the lens refracts the
 * already-frosted backdrop. No-op below API 33 (no RuntimeShader).
 */
fun BackdropEffectScope.liquidLens(
    refractionHeightPx: Float,
    refractionAmountPx: Float,
    cornerRadiusPx: Float,
    depthEffect: Float = 0.6f,
    chromaticAberrationPx: Float = 0f,
    noiseCoefficient: Float = 0f,
    highlightWidthPx: Float = 0f,
    highlightAlpha: Float = 0f,
    highlightGray: Float = 1f,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val shader = obtainRuntimeShader(LiquidLensShaderKey, LiquidLensShader)
    shader.setFloatUniform("content_origin", 0f, 0f)
    shader.setFloatUniform("content_size", size.width, size.height)
    shader.setFloatUniform("corner_radius", cornerRadiusPx)
    shader.setFloatUniform("refraction_height", refractionHeightPx)
    shader.setFloatUniform("refraction_amount", refractionAmountPx)
    shader.setFloatUniform("depth_effect", depthEffect)
    shader.setFloatUniform("chromatic_aberration", chromaticAberrationPx)
    shader.setFloatUniform("noise_coefficient", noiseCoefficient)
    shader.setFloatUniform("highlight_width", highlightWidthPx)
    shader.setFloatUniform("highlight_alpha", highlightAlpha)
    shader.setFloatUniform("highlight_gray", highlightGray)
    effect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
}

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

/**
 * Phase 87: the translucent theme's wallpaper layer, painted
 * centrally by BaseComposeActivity under every Compose
 * screen: an opaque fallback color first, then the wallpaper
 * from the shared backdrop source. Non-translucent themes
 * paint nothing. Together with BaseActivity's opaque window
 * background this removes the see-through window the
 * long-standing black-background bug fed on.
 */
@Composable
fun TranslucentWallpaperLayer() {
    if (!isTranslucentTheme()) return
    val wallpaper = rememberWallpaperBackdropSource()
    val fallback = if (ExtendedTheme.colors.text.luminance() > 0.5f) {
        Color(0xFF202020)
    } else {
        Color.White
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fallback)
    )
    wallpaper.bitmap?.let { bmp ->
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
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
    const val MeltAlpha: Float = 0.72f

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
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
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

/**
 * The Kyant-pipeline twin of [ProgressiveBlurEdge] (phase 37
 * recipe): constant-strength platform blur whose visibility is
 * ramped by a DstIn gradient mask, plus the background melt
 * layer. Kept for pages where the Miuix progressive pipeline
 * renders as a solid strip on the user's GPU (phase 83:
 * profile page top).
 */
@Composable
fun ProgressiveBlurEdgeKyant(
    backdrop: Backdrop?,
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    // Phase 84: same translucent treatment as the native
    // variant -- no melt wash, no vibrancy, bigger radius,
    // and the surface wash becomes a contrast tint.
    val translucent = isTranslucentTheme()
    val blurPx = with(LocalDensity.current) {
        (if (translucent) {
            ProgressiveBlurDefaults.BlurRadiusTranslucent
        } else {
            ProgressiveBlurDefaults.BlurRadius
        }).dp.toPx()
    }
    val bg = MiuixTheme.colorScheme.background
    val surfaceWash = if (translucent) {
        glassTintColor(0.35f)
    } else {
        bg.copy(alpha = 0.25f)
    }
    val maskBrush = if (isTop) {
        Brush.verticalGradient(
            0f to Color.Black,
            0.55f to Color.Black.copy(alpha = 0.5f),
            1f to Color.Transparent,
        )
    } else {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to Color.Black.copy(alpha = 0.5f),
            1f to Color.Black,
        )
    }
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(edgeHeight)
                .graphicsLayer { alpha = 0.99f }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                }
                .then(
                    if (backdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RectangleShape },
                            effects = {
                                if (!translucent) {
                                    vibrancy()
                                }
                                blur(blurPx)
                            },
                            onDrawSurface = { drawRect(surfaceWash) },
                        )
                    } else {
                        Modifier
                    }
                )
        )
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
