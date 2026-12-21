package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ln
import kotlin.math.pow

/**
 * Phase 356: HyperOS-style fading edges for horizontal scrollers.
 * Content dissolves into alpha at the start/end edge instead of
 * being hard-clipped at a straight boundary. Each side fades only
 * while more content is scrollable that way ([fadeStart] /
 * [fadeEnd], typically canScrollBackward / canScrollForward), with
 * the strength animated so reaching an end doesn't pop.
 *
 * Apply OUTSIDE the scroll modifier (before horizontalScroll in
 * the chain, or directly on a LazyRow) so the mask stays in
 * viewport coordinates instead of scrolling with the content.
 * Alpha-only, so light/dark themes need no variants.
 */
@Composable
fun Modifier.horizontalFadingEdge(
    fadeStart: Boolean,
    fadeEnd: Boolean,
    width: Dp = 24.dp,
): Modifier {
    val startStrength by animateFloatAsState(
        targetValue = if (fadeStart) 1f else 0f,
        label = "fadingEdgeStart",
    )
    val endStrength by animateFloatAsState(
        targetValue = if (fadeEnd) 1f else 0f,
        label = "fadingEdgeEnd",
    )
    if (startStrength == 0f && endStrength == 0f) return this
    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val fadePx = width.toPx().coerceAtMost(size.width / 2f)
            if (fadePx <= 0f) return@drawWithContent
            if (startStrength > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 1f - startStrength),
                            Color.Black,
                        ),
                        startX = 0f,
                        endX = fadePx,
                    ),
                    size = Size(fadePx, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (endStrength > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black,
                            Color.Black.copy(alpha = 1f - endStrength),
                        ),
                        startX = size.width - fadePx,
                        endX = size.width,
                    ),
                    topLeft = Offset(size.width - fadePx, 0f),
                    size = Size(fadePx, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            // Keep the middle fully opaque under DstIn.
            val middleStart = if (startStrength > 0f) fadePx else 0f
            val middleEnd = if (endStrength > 0f) size.width - fadePx else size.width
            if (middleEnd > middleStart) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(middleStart, 0f),
                    size = Size(middleEnd - middleStart, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}

/**
 * Phase 476: bottom-edge alpha fade (DstIn erase) for the
 * forum header banner, replacing the background-colour
 * scrim. The scrim had to guess the colour behind the
 * banner, which breaks under dark / pure-black / seed
 * themes; erasing alpha lets whatever is actually behind
 * show through. Content stays fully opaque until [height]
 * above the bottom edge, then dissolves to transparent
 * at the edge; [midAlpha] is the remaining alpha halfway
 * through the fade (0.5 = symmetric, higher eases most of
 * the fade into the lower half, phase 475).
 *
 * Phase 487: the alpha profile is a smootherstep curve
 * sampled into stops, not the old three-stop piecewise
 * linear ramp -- that had slope kinks at the fade start,
 * midpoint and bottom edge, and the steep slope right at
 * the edge read as a hard seam against the page below
 * (user screenshot of the avatar-gradient banner). The
 * smootherstep slope is zero at both ends, so the fade
 * feathers in and out; raising it to the power that
 * passes through [midAlpha] at the halfway point keeps
 * the 475 late-fade shaping.
 *
 * Apply BEFORE any background/placeholder modifier in the
 * chain so that drawing sits inside the offscreen layer
 * the DstIn pass erases.
 */
fun Modifier.bottomFadingEdge(
    height: Dp,
    midAlpha: Float = 0.5f,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fadePx = height.toPx().coerceAtMost(size.height)
        if (fadePx <= 0f) return@drawWithContent
        val fadeStart = 1f - fadePx / size.height
        // Exponent so alpha(midpoint) == midAlpha:
        // alpha = 1 - smootherstep(t)^k, smootherstep(0.5)
        // is 0.5, so k = ln(1 - midAlpha) / ln(0.5).
        val exponent = ln(1f - midAlpha.coerceIn(0.05f, 0.95f)) /
            ln(0.5f)
        val stops = buildList {
            add(0f to Color.Black)
            add(fadeStart to Color.Black)
            for (i in 1..8) {
                val t = i / 8f
                val smoother = t * t * t * (t * (t * 6f - 15f) + 10f)
                val alpha = 1f - smoother.pow(exponent)
                add(
                    fadeStart + (1f - fadeStart) * t to
                        Color.Black.copy(alpha = alpha),
                )
            }
        }
        drawRect(
            brush = Brush.verticalGradient(
                *stops.toTypedArray(),
            ),
            size = size,
            blendMode = BlendMode.DstIn,
        )
    }
