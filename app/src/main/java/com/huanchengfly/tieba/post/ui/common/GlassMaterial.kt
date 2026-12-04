package com.huanchengfly.tieba.post.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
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
import com.kyant.shapes.Capsule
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
@Composable
fun isTranslucentTheme(): Boolean =
    ExtendedTheme.colors.theme.contains("translucent")

@Composable
fun glassTintColor(alpha: Float): Color {
    val ext = ExtendedTheme.colors
    return if (ext.theme.contains("translucent")) {
        if (ext.text.luminance() > 0.5f) {
            Color.Black.copy(alpha = alpha * 0.72f)
        } else {
            Color.White.copy(alpha = alpha)
        }
    } else {
        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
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
 * Phase 37: progressive (gradient) blur edge, Bilibili/HyperOS style.
 * Scrolling content melts into the screen edge: a Kyant platform-blur
 * layer is masked with a DstIn gradient so the blur is strongest at the
 * edge and fades out inward, and a background-color gradient on top
 * melts the last stretch into the page background. No custom shaders.
 */
@Composable
fun ProgressiveBlurEdge(
    backdrop: Backdrop?,
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    val blurPx = with(LocalDensity.current) { 18.dp.toPx() }
    val bg = MiuixTheme.colorScheme.background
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
        Brush.verticalGradient(0f to bg.copy(alpha = 0.72f), 1f to bg.copy(alpha = 0f))
    } else {
        Brush.verticalGradient(0f to bg.copy(alpha = 0f), 1f to bg.copy(alpha = 0.72f))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                // Phase 37.1: the mask must wrap the backdrop draw —
                // graphicsLayer + drawWithContent come FIRST in the
                // chain so drawBackdrop draws inside the masked layer.
                // (37.0 had them after, so the blur rendered unmasked
                // as a solid panel with a hard edge.)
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
                                vibrancy()
                                blur(blurPx)
                            },
                            onDrawSurface = { drawRect(bg.copy(alpha = 0.25f)) },
                        )
                    } else {
                        Modifier
                    }
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(tintBrush)
        )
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
