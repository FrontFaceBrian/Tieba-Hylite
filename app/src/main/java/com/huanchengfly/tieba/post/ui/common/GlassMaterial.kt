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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
 * HyperOS 4 shell (phase 47): pull-to-refresh indicator in the HyperOS
 * style, replacing the stock Material 2 spinner on every page. A small
 * disc follows the drag: its ring fills with the pull progress, spins
 * while refreshing, and springs away when done.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HyperRefreshIndicator(
    refreshing: Boolean,
    state: PullRefreshState,
    modifier: Modifier = Modifier,
) {
    val discColor = ExtendedTheme.colors.pullRefreshIndicator
    val arcColor = ExtendedTheme.colors.primary
    val progress = state.progress
    val settleOffset by animateDpAsState(
        targetValue = if (refreshing) 56.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "hyperRefreshSettle"
    )
    val offsetY = if (refreshing) {
        settleOffset
    } else {
        (progress.coerceIn(0f, 1.25f) * 56f).dp
    }
    val visibleFraction = if (refreshing) 1f else progress.coerceIn(0f, 1f)
    val spinTransition = rememberInfiniteTransition(label = "hyperRefreshSpin")
    val spin by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hyperRefreshSpinAngle"
    )
    val rotation = if (refreshing) spin else progress * 120f
    val sweep = if (refreshing) 300f else progress.coerceIn(0f, 1f) * 360f
    if (visibleFraction > 0.01f || refreshing) {
        Canvas(
            modifier = modifier
                .offset(y = offsetY - 40.dp)
                .size(40.dp)
                .graphicsLayer {
                    alpha = visibleFraction
                    val s = 0.7f + 0.3f * visibleFraction
                    scaleX = s
                    scaleY = s
                }
        ) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawCircle(color = discColor)
            drawArc(
                color = arcColor.copy(alpha = 0.15f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (sweep > 1f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f + rotation,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
    }
}
