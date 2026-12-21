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
 * through the fade (0.5 = linear, higher eases most of
 * the fade into the lower half, phase 475).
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
        val fadeMid = 1f - fadePx / 2f / size.height
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                fadeStart to Color.Black,
                fadeMid to Color.Black.copy(alpha = midAlpha),
                1f to Color.Transparent,
            ),
            size = size,
            blendMode = BlendMode.DstIn,
        )
    }
