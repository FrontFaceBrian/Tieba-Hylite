/*
 * Phase 140: the about page's animated glow background,
 * ported from QxTeak/bdFun's SettingsAboutBackground
 * (GPL-3.0), itself adapted from HyperIsland's about page
 * (GPL-3.0): several soft colour blobs drift slowly over
 * the page surface, the palettes crossfade every 12 s,
 * and the whole field fades into the background colour
 * towards the bottom and while scrolling away. The
 * palettes here are re-themed to this app's bear icon
 * (warm orange + sky blue) instead of bdFun's pink.
 */
package com.huanchengfly.tieba.post.ui.page.settings.about

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
internal fun AboutGlowBackground(
    modifier: Modifier = Modifier,
    alpha: () -> Float,
    animationTime: MutableFloatState,
) {
    val surface = MiuixTheme.colorScheme.background
    val dark = surface.luminance() < 0.5f
    // The DstIn fade must only erase this layer, hence the
    // offscreen compositing strategy.
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        drawRect(color = surface)
        val shown = alpha().coerceIn(0f, 1f)
        if (shown <= 0f) return@Canvas
        // Time is read in the draw phase only: the animation
        // redraws this layer without recomposing the page.
        val time = animationTime.floatValue
        val colors = animatedAboutColors(time, dark)
        drawAboutGradientField(
            animationTime = time,
            colors = colors,
            fieldSize = size,
            strength = shown,
        )
        // Soften the field into the page colour at the bottom
        // so the blobs never end in a hard cut.
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.White,
                    0.68f to Color.White,
                    1f to Color.Transparent,
                ),
            ),
            blendMode = BlendMode.DstIn,
        )
        drawRect(color = surface.copy(alpha = (1f - 0.72f) * shown))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAboutGradientField(
    animationTime: Float,
    colors: List<Color>,
    fieldSize: Size,
    strength: Float,
) {
    val radius = fieldSize.maxDimension * 0.62f
    val motion = animationTime * ABOUT_BACKGROUND_SPEED
    // A diagonal base gradient so the gaps between blobs
    // carry colour too.
    drawRect(
        brush = Brush.linearGradient(
            colors = colors.map { it.copy(alpha = 0.58f * strength) },
            start = Offset(-fieldSize.width * 0.2f, -fieldSize.height * 0.2f),
            end = Offset(fieldSize.width * 1.2f, fieldSize.height),
        ),
    )
    val centers = listOf(
        Offset(
            x = fieldSize.width * (0.18f + 0.10f * sin(motion)),
            y = fieldSize.height * (0.20f + 0.08f * cos(motion * 0.8f)),
        ),
        Offset(
            x = fieldSize.width * (0.82f + 0.10f * cos(motion * 0.9f)),
            y = fieldSize.height * (0.78f + 0.10f * sin(motion * 0.7f)),
        ),
        Offset(
            x = fieldSize.width * (0.22f + 0.12f * cos(motion * 0.65f)),
            y = fieldSize.height * (0.80f + 0.08f * sin(motion * 0.85f)),
        ),
        Offset(
            x = fieldSize.width * (0.80f + 0.12f * sin(motion * 0.72f)),
            y = fieldSize.height * (0.20f + 0.08f * cos(motion * 0.62f)),
        ),
    )
    centers.forEachIndexed { index, center ->
        val color = colors[index % colors.size]
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.88f * strength),
                    color.copy(alpha = 0f),
                ),
                center = center,
                radius = radius,
            ),
            center = center,
            radius = radius,
            blendMode = BlendMode.SrcOver,
        )
    }
}

/** Frame-accumulated seconds, shared by the background and the header outline. */
@Composable
internal fun rememberAboutAnimationTime(): MutableFloatState {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var previous = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { frameTime ->
                if (previous != 0L) {
                    time.floatValue += (frameTime - previous) / 1_000_000_000f
                }
                previous = frameTime
            }
        }
    }
    return time
}

internal fun animatedAboutColors(time: Float, dark: Boolean): List<Color> {
    val palettes = if (dark) DarkPalettes else LightPalettes
    val segmentValue = time / ABOUT_COLOR_CROSSFADE_SECONDS
    val segment = floor(segmentValue).toInt() % palettes.size
    val raw = segmentValue - floor(segmentValue)
    // Smoothstep so two palettes never hard-cut at the seam.
    val progress = raw * raw * (3f - 2f * raw)
    val start = palettes[segment]
    val end = palettes[(segment + 1) % palettes.size]
    return start.indices.map { index ->
        lerp(start[index], end[index], progress)
    }
}

/** Slightly deepen the saturation so the colours read on the page surface. */
private fun strengthen(color: Color): Color {
    val average = (color.red + color.green + color.blue) / 3f
    val saturation = 1.18f
    return Color(
        red = (average + (color.red - average) * saturation).coerceIn(0f, 1f),
        green = (average + (color.green - average) * saturation).coerceIn(0f, 1f),
        blue = (average + (color.blue - average) * saturation).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
}

private const val ABOUT_BACKGROUND_SPEED = 0.12f
private const val ABOUT_COLOR_CROSSFADE_SECONDS = 12f

private val LightPalettes = listOf(
    listOf(Color(1f, 0.87f, 0.72f), Color(1f, 0.76f, 0.55f), Color(0.62f, 0.80f, 1f), Color(0.85f, 0.78f, 1f)).map(::strengthen),
    listOf(Color(0.58f, 0.76f, 1f), Color(0.80f, 0.88f, 1f), Color(1f, 0.85f, 0.68f), Color(0.72f, 0.70f, 1f)).map(::strengthen),
    listOf(Color(0.88f, 0.82f, 1f), Color(0.64f, 0.78f, 1f), Color(1f, 0.80f, 0.60f), Color(0.58f, 0.72f, 0.98f)).map(::strengthen),
)

// Dark blobs stay in muted warm brown / slate blue so the
// layers keep a soft colour difference when stacked.
private val DarkPalettes = listOf(
    listOf(Color(0xFF4B3A2E), Color(0xFF2E3E50), Color(0xFF503A2C), Color(0xFF37414F)),
    listOf(Color(0xFF2C3A4A), Color(0xFF4A3626), Color(0xFF3A3A4E), Color(0xFF443830)),
    listOf(Color(0xFF40342A), Color(0xFF2E4250), Color(0xFF463A2E), Color(0xFF383E4A)),
)
