/**
 * CURRENTLY UNUSED (phase 57): the bar and the explore pill went
 * back to the Kyant pipeline after the Miuix pipeline rendered a
 * fixed dusty gray on the user's GPU. Kept as the reference
 * implementation of the Miuix-pipeline port.
 */
package com.huanchengfly.tieba.post.ui.common

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.colorControls
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.effect
import top.yukonga.miuix.kmp.blur.runtimeShaderEffect
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/**
 * Phase 55: the bdFun TeakUI glass base on Miuix's own backdrop
 * pipeline (user choice 2026-12-04, minSdk raised to 33 for it). The
 * AGSL below is QxTeak/bdFun's `GlassRefractionShader` (TeakUI,
 * GPL-3.0), whose rounded-rect SDF + circular lens profile approach is
 * informed by Kyant0/AndroidLiquidGlass (Apache-2.0): rounded-rect
 * SDF, circular lens refraction, directional edge highlight, slight
 * chromatic aberration and a touch of noise. On Miuix's pipeline the
 * input uniform is named "source".
 */
const val TeakLensShaderKey = "tieba_teak_glass_lens_v1"

const val TeakLensShader = """
    uniform shader source;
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
        half4 color = source.eval(refractedPosition);
        if (chromatic_aberration > 0.001) {
            half4 redSample = source.eval(clamp(refractedPosition - dispersion, sampleMin, sampleMax));
            half4 blueSample = source.eval(clamp(refractedPosition + dispersion, sampleMin, sampleMax));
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
 * bdFun's optical stack, one Miuix drawBackdrop chain: color controls
 * -> native BlurEffect -> the AGSL lens. Like bdFun, the blur is the
 * platform BlurEffect (not Miuix's blur(), which downscales the
 * recorded layer and would throw the shader's pixel-space uniforms
 * off), and the effect padding stays 0 so the lens clamps its samples
 * inside the content area instead of reserving an expanded layer.
 * Falls back to a flat tint when there is no backdrop or runtime
 * shaders are unavailable.
 */
fun Modifier.teakGlassBase(
    backdrop: Backdrop?,
    shape: Shape,
    tint: Color,
    blurRadiusPx: Float,
    refractionHeightPx: Float,
    refractionAmountPx: Float,
    cornerRadiusPx: Float,
    chromaticAberrationPx: Float,
    noiseCoefficient: Float,
    highlightWidthPx: Float,
    highlightAlpha: Float,
): Modifier {
    if (backdrop == null || !isRuntimeShaderSupported()) {
        return background(tint, shape)
    }
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            padding = 0f
            // Phase 56: tuned toward HyperOS's "advanced material"
            // look -- a brightness lift and strong saturation keep the
            // backdrop vivid instead of washing out dusty gray.
            colorControls(
                brightness = 0.04f,
                contrast = 0f,
                saturation = 1.5f,
            )
            effect(
                BlurEffect(
                    radiusX = blurRadiusPx,
                    radiusY = blurRadiusPx,
                    edgeTreatment = TileMode.Clamp,
                ),
            )
            runtimeShaderEffect(
                key = TeakLensShaderKey,
                shaderString = TeakLensShader,
                uniformShaderName = "source",
            ) {
                setFloatUniform("content_origin", 0f, 0f)
                setFloatUniform("content_size", size.width, size.height)
                setFloatUniform("corner_radius", cornerRadiusPx)
                setFloatUniform("refraction_height", refractionHeightPx)
                setFloatUniform("refraction_amount", refractionAmountPx)
                setFloatUniform("depth_effect", 0.6f)
                setFloatUniform("chromatic_aberration", chromaticAberrationPx)
                setFloatUniform("noise_coefficient", noiseCoefficient)
                setFloatUniform("highlight_width", highlightWidthPx)
                setFloatUniform("highlight_alpha", highlightAlpha)
                setFloatUniform("highlight_gray", 1f)
            }
        },
        onDrawSurface = { drawRect(tint) },
    )
}
