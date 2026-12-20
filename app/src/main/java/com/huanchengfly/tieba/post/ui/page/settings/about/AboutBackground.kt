/*
 * Phase 393: the about page background is Miuix's OS3
 * foreground-blur background effect (example AboutPage's
 * BgEffectBackground with isOs3Effect=true, Apache-2.0,
 * compose-miuix-ui contributors): a RuntimeShader field
 * of four drifting colour points with perlin-noise
 * saturation/light offsets, colour sets crossfading on a
 * spring. Ported phone/pad OS3 presets only; the field
 * fades out while scrolling away (alpha), and falls back
 * to the plain page surface when the runtime shader is
 * unsupported or blur is disabled (performance mode).
 * The header outline keeps its phase-140 palette below.
 */
package com.huanchengfly.tieba.post.ui.page.settings.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.material.RuntimeShader
import top.yukonga.miuix.kmp.material.asBrush
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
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
    val performanceMode = rememberGlassPerformanceMode()
    val shaderSupported = remember { isRuntimeShaderSupported() }
    if (performanceMode || !shaderSupported) {
        Canvas(modifier = modifier) { drawRect(color = surface) }
        return
    }
    BoxWithConstraints(modifier = modifier) {
        val preset = remember(maxWidth, dark) {
            os3Preset(pad = maxWidth >= 600.dp, dark = dark)
        }
        val painter = remember { Os3BgPainter() }
        val colorStage = remember { Animatable(0f) }
        LaunchedEffect(preset) {
            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((preset.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = surface)
            val shown = alpha().coerceIn(0f, 1f)
            if (shown <= 0f) return@Canvas
            // Time/stage are read in the draw phase only.
            val time = animationTime.floatValue
            painter.update(size.width, size.height, preset, dark, time, colorStage.value)
            drawRect(painter.brush, alpha = shown)
        }
    }
}

private class Os3Preset(
    val points: FloatArray,
    val colors1: FloatArray,
    val colors2: FloatArray,
    val colors3: FloatArray,
    val colorInterpPeriod: Float,
    val lightOffset: Float,
    val saturateOffset: Float,
    val pointOffset: Float,
)

// OS3 presets verbatim from Miuix example BgEffectConfig.
private fun os3Preset(pad: Boolean, dark: Boolean): Os3Preset {
    val points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f)
    return when {
        !pad && !dark -> Os3Preset(
            points = points,
            colors1 = floatArrayOf(1.0f, 0.9f, 0.94f, 1.0f, 1.0f, 0.84f, 0.89f, 1.0f, 0.97f, 0.73f, 0.82f, 1.0f, 0.64f, 0.65f, 0.98f, 1.0f),
            colors2 = floatArrayOf(0.58f, 0.74f, 1.0f, 1.0f, 1.0f, 0.9f, 0.93f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
            colors3 = floatArrayOf(0.98f, 0.86f, 0.9f, 1.0f, 0.6f, 0.73f, 0.98f, 1.0f, 0.92f, 0.93f, 1.0f, 1.0f, 0.56f, 0.69f, 1.0f, 1.0f),
            colorInterpPeriod = 5.0f, lightOffset = 0.1f, saturateOffset = 0.2f, pointOffset = 0.2f,
        )
        !pad && dark -> Os3Preset(
            points = points,
            colors1 = floatArrayOf(0.2f, 0.06f, 0.88f, 0.4f, 0.3f, 0.14f, 0.55f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.11f, 0.16f, 0.83f, 0.4f),
            colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.62f, 0.21f, 0.67f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.2f, 0.78f, 0.5f),
            colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.4f, 0.27f, 0.18f, 0.6f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.12f, 0.16f, 0.7f, 0.6f),
            colorInterpPeriod = 8.0f, lightOffset = 0.0f, saturateOffset = 0.17f, pointOffset = 0.4f,
        )
        pad && !dark -> Os3Preset(
            points = points,
            colors1 = floatArrayOf(0.99f, 0.77f, 0.86f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.72f, 0.74f, 1.0f, 1.0f, 0.98f, 0.76f, 0.8f, 1.0f),
            colors2 = floatArrayOf(0.66f, 0.75f, 1.0f, 1.0f, 1.0f, 0.86f, 0.91f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
            colors3 = floatArrayOf(0.97f, 0.79f, 0.85f, 1.0f, 0.65f, 0.68f, 0.98f, 1.0f, 0.66f, 0.77f, 1.0f, 1.0f, 0.72f, 0.73f, 0.98f, 1.0f),
            colorInterpPeriod = 7.0f, lightOffset = 0.1f, saturateOffset = 0.2f, pointOffset = 0.2f,
        )
        else -> Os3Preset(
            points = points,
            colors1 = floatArrayOf(0.66f, 0.26f, 0.62f, 0.4f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.14f, 0.18f, 0.55f, 0.5f),
            colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f),
            colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.27f, 0.18f, 0.6f, 0.6f),
            colorInterpPeriod = 7.0f, lightOffset = 0.0f, saturateOffset = 0.0f, pointOffset = 0.2f,
        )
    }
}

/** OS3 shader painter, ported from Miuix example BgEffectPainter (full-size bound). */
private class Os3BgPainter {
    private val shader by lazy {
        RuntimeShader(OS3_BG_FRAG).also {
            it.setFloatUniform("uTranslateY", 0f)
            it.setFloatUniform("uNoiseScale", 1.5f)
            it.setFloatUniform("uPointRadiusMulti", 1f)
            it.setFloatUniform("uAlphaMulti", 1f)
        }
    }
    val brush: Brush get() = shader.asBrush()

    private val colorsBuffer = FloatArray(16)
    private val pointsAnimBuffer = FloatArray(8)
    private var cachedPreset: Os3Preset? = null
    private var cachedDark: Boolean? = null
    private var cachedWidth = Float.NaN
    private var cachedHeight = Float.NaN
    private var cachedStage = Float.NaN
    private var cachedTime = Float.NaN

    fun update(
        width: Float,
        height: Float,
        preset: Os3Preset,
        dark: Boolean,
        time: Float,
        stage: Float,
    ) {
        if (cachedWidth != width || cachedHeight != height) {
            cachedWidth = width
            cachedHeight = height
            shader.setFloatUniform("uResolution", floatArrayOf(width, height))
            // Full-size bound: drawHeight = 0.8 * height (example isFullSize).
            val heightRatio = 0.8f
            val bound = if (width <= height) {
                floatArrayOf(0f, 1f - heightRatio, 1f, heightRatio)
            } else {
                val aspectRatio = width / height
                floatArrayOf(0f, 1f - heightRatio / 2f - aspectRatio / 2f, 1f, aspectRatio)
            }
            shader.setFloatUniform("uBound", bound)
        }
        if (cachedPreset !== preset || cachedDark != dark) {
            cachedPreset = preset
            cachedDark = dark
            shader.setFloatUniform("uPoints", preset.points)
            shader.setFloatUniform("uLightOffset", preset.lightOffset)
            shader.setFloatUniform("uSaturateOffset", preset.saturateOffset)
            cachedStage = Float.NaN
            cachedTime = Float.NaN
        }
        if (cachedStage != stage) {
            cachedStage = stage
            val base = stage.toInt()
            val fraction = stage - base
            val start = colorsForCycle(preset, base)
            val end = colorsForCycle(preset, base + 1)
            for (i in 0 until 16) {
                colorsBuffer[i] = start[i] + (end[i] - start[i]) * fraction
            }
            shader.setFloatUniform("uColors", colorsBuffer)
        }
        if (cachedTime != time) {
            cachedTime = time
            shader.setFloatUniform("uAnimTime", time)
            val offset = preset.pointOffset
            for (i in 0 until 4) {
                val srcX = preset.points[i * 3]
                val srcY = preset.points[i * 3 + 1]
                val animX = srcX + sin(time + srcY) * offset
                pointsAnimBuffer[i * 2] = animX
                pointsAnimBuffer[i * 2 + 1] = srcY + cos(time + animX) * offset
            }
            shader.setFloatUniform("uPointsAnim", pointsAnimBuffer)
        }
    }

    private fun colorsForCycle(preset: Os3Preset, index: Int): FloatArray =
        when (index.mod(4)) {
            1 -> preset.colors1
            3 -> preset.colors3
            else -> preset.colors2
        }
}

private const val OS3_BG_FRAG = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uBound;
    uniform float uTranslateY;
    uniform vec3 uPoints[4];
    uniform vec2 uPointsAnim[4];
    uniform vec4 uColors[4];
    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x); vec2 f = fract(x);

        float a = hash(i); float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0)); float d = hash(i + vec2(1.0, 1.0));

        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
    }

    float gradientNoise(in vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    vec4 main(vec2 fragCoord){
        vec2 vUv = fragCoord/uResolution;
        vUv.y = 1.0-vUv.y;
        vec2 uv = vUv;
        uv -= vec2(0., uTranslateY);
        uv.xy -= uBound.xy;
        uv.xy /= uBound.zw;

        vec4 color = vec4(0.0);
        float noiseValue = perlin(vUv * uNoiseScale + vec2(-uAnimTime, -uAnimTime));

        for (int i = 0; i < 4; i++){
            vec4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            vec2 point = uPointsAnim[i];
            float rad = uPoints[i].z * uPointRadiusMulti;

            float d = distance(uv, point);
            float pct = smoothstep(rad, 0., d);
            color.rgb = mix(color.rgb, pointColor.rgb, pct);
            color.a = mix(color.a, pointColor.a, pct);
        }

        float oppositeNoise = smoothstep(0., 1., noiseValue);
        color.rgb /= color.a;
        vec3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;

        color.a = clamp(color.a, 0., 1.);
        color.a *= uAlphaMulti;

        color += (10.0 / 255.0) * gradientNoise(fragCoord.xy) - (5.0 / 255.0);
        return vec4(color.rgb * color.a, color.a);
    }
"""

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
