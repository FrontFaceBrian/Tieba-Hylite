/**
 * Phase 101: the bdFun/HyperOS 4 glass recipe for the
 * top-bar button group, ported from QxTeak/bdFun's TeakUI
 * material layer (GPL-3.0): TeakGlassRecipes
 * .floatingNavigation, TeakMaterialFineTuning,
 * GlassMaterialSpec, TeakGlassShadow (BalancedDiffuse /
 * TopBarControl) and the GlassRefractionShader AGSL
 * (itself informed by Kyant0/AndroidLiquidGlass,
 * Apache-2.0).
 *
 * Every magic number for the button glass lives in
 * [GlassDefaults]; components reference it, nothing is
 * hard-coded at the call site. The blur radius is a
 * three-factor product -- global base x recipe multiplier
 * x user multiplier -- so changing the user's blur
 * strength setting moves every button at once.
 *
 * There is deliberately NO official-Miuix-glass path for
 * these buttons: bdFun's useOfficialMiuixGlass branch
 * (role = FloatingBar, tint alpha 0.22) would void the
 * refraction / highlight parameters below, so the button
 * group has exactly one material path -- this recipe.
 */
package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.colorControls
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.effect
import top.yukonga.miuix.kmp.blur.runtimeShaderEffect
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme

object GlassDefaults {
    /** DataStore key (string) for the user blur multiplier. */
    const val UserBlurMultiplierKey = "glass_blur_multiplier"

    /** DataStore key (boolean) for the performance mode. */
    const val PerformanceModeKey = "glass_performance_mode"

    /** DataStore key (boolean) for disabling card press tilt. */
    const val DisableCardPressKey = "disable_card_press"

    /** Phase 208 (user redefinition of 207's mode):
     *  performance mode removes the backdrop glass
     *  entirely; glass surfaces fall back to these
     *  opaque solids, picked to sit where the tinted
     *  glass composite lands over the page background. */
    val PerformanceSolidLight: Color = Color(0xFFF7F7F9)
    val PerformanceSolidDark: Color = Color(0xFF131315)

    fun topBarSolid(isDark: Boolean): Color =
        if (isDark) PerformanceSolidDark else PerformanceSolidLight

    // -- Blur: three factors, never written as one number --
    /** Global base radius (TeakMaterialTuning.DefaultBlurRadius). */
    const val BaseBlurRadius = 92f

    /** Absolute cap (Miuix BlurDefaults.MaxBlurRadius). */
    const val GlobalMaxBlurRadius = 256f

    /** FloatingNavigation recipe multiplier. */
    const val RecipeRadiusMultiplier = 1.36f

    /** Cap on the shader-backed path (GlassBlurSpec.maxRadius). */
    const val RecipeMaxBlurRadius = 150f

    const val DefaultUserBlurMultiplier = 0.25f
    const val MinUserBlurMultiplier = 0.10f
    const val MaxUserBlurMultiplier = 1f

    // -- Fine tuning (TeakMaterialFineTuning defaults) --
    const val NoiseCoefficient = 0.095f
    const val Saturation = 1.40f
    const val Brightness = 0f
    const val Contrast = 1f

    // -- Top-bar progressive blur (was CollapseChromeDefaults'
    // Bar* set; values unchanged, this is now the one source) --
    const val TopBarBlurRadius = 8f

    /** Bar background blend alpha. Phase 228: was 0.94, the
     *  user asked for less background tint. */
    const val TopBarTintAlpha = 0.55f
    val TopBarProgressiveBlur: ProgressiveBlur = ProgressiveBlur.Top.copy(
        startFraction = 0.60f,
        endFraction = 1f,
        curve = 1f,
    )

    // -- Progressive blur edge (was ProgressiveBlurDefaults in
    // GlassMaterial.kt; values unchanged). BlurRadius is in dp
    // at full strength (the screen edge); the gradient runs
    // StartFraction -> EndFraction with Curve < 1 concentrating
    // the change toward the strong end; Saturation is the
    // vibrancy equivalent inside BlurColors; MeltAlpha is the
    // background wash of the separate fade layer. --
    const val EdgeBlurRadius: Float = 18f
    const val EdgeSaturation: Float = 1.5f
    const val EdgeStartFraction: Float = 0f
    const val EdgeEndFraction: Float = 1f
    const val EdgeCurve: Float = 1f
    const val EdgeMeltAlpha: Float = 0.40f // Phase 228: was 0.72

    /** Phase 84: translucent-theme edge values -- a bigger
     *  radius abstracts the photo background into a color haze,
     *  and no saturation boost (it only muddies photos). */
    const val EdgeBlurRadiusTranslucent: Float = 28f
    const val EdgeSaturationTranslucent: Float = 1.0f

    /** Phase 81: every edge band renders at this fraction of
     *  the height its call site asks for -- the user found the
     *  full bands too wide. */
    const val EdgeRangeScale: Float = 0.75f

    // -- Tint alphas (glassTintColor / advancedGlassTint call
    // sites and their internal factors; values unchanged) --
    /** The standard glass tint strength. */
    const val GlassTintAlpha = 0.65f
    /** Raised tint (bottom capsules, strong variant). */
    const val GlassTintAlphaRaised = 0.7f
    /** Solid-fallback tint where there is nothing to blur. */
    const val GlassTintAlphaStrong = 0.78f
    /** Near-opaque capsule fallback tint. */
    const val GlassTintAlphaNearOpaque = 0.92f
    /** Opaque capsule tint paired with the near-opaque glass. */
    const val CapsuleTintAlphaOpaque = 0.96f
    /** advancedGlassTint's default / standard strength. */
    const val AdvancedTintAlpha = 0.4f
    /** Selectable glass tab tints (block-list tabs). */
    const val TabTintAlphaSelected = 0.85f
    const val TabTintAlphaUnselected = 0.45f
    /** Phase 84 translucent-theme readability factors. */
    const val TranslucentTintBoost = 1.25f
    const val TranslucentDarkTintFactor = 0.72f
    const val AdvancedTranslucentTintBoost = 1.4f
    const val AdvancedDarkTintFactor = 0.85f
    /** hyperCardColors translucent / floor alphas. */
    const val CardTintAlphaDarkTranslucent = 0.42f
    const val CardTintAlphaLightTranslucent = 0.55f
    const val CardTintAlphaMin = 0.94f

    /** Neutral tint grays: light / dark. */
    const val TintLightGray = 1f
    const val TintDarkGray = 0.12f

    // -- Refraction (GlassRefractionSpec defaults) --
    const val RefractionEnabled = true
    val RefractionHeight: Dp = 18.dp
    val RefractionAmount: Dp = 18.dp
    const val RefractionDepthEffect = 0.60f
    val ChromaticAberration: Dp = 1.dp

    // -- Edge optics (GlassEdgeOpticsSpec defaults) --
    val RimWidth: Dp = 0.6.dp
    const val HighlightAlpha = 0.95f
    const val HighlightGray = 1f
    const val DarkHighlightMultiplier = 0.20f
    val FallbackEdgeWidth: Dp = 0.5.dp
    const val FallbackLightAlpha = 0.46f
    const val FallbackDarkAlpha = 0.08f

    // -- Layering --
    val PostRefractionBlurRadius: Dp = 0.5.dp

    // -- Shadow: BalancedDiffuse preset, TopBarControl profile --
    // Light: ambient 34dp / 0.043 (top-bar widening of the
    // standard 26dp / 0.035), outer 10dp / 0.065,
    // contact 2dp / 0.009. Dark: ambient 22dp / 0.020,
    // outer 11dp / 0.038, contact 4dp / 0.008.
    val ShadowLightAmbientRadius: Dp = 34.dp
    const val ShadowLightAmbientAlpha = 0.043f
    val ShadowLightOuterRadius: Dp = 10.dp
    const val ShadowLightOuterAlpha = 0.065f
    val ShadowLightContactRadius: Dp = 2.dp
    const val ShadowLightContactAlpha = 0.009f
    val ShadowDarkAmbientRadius: Dp = 22.dp
    const val ShadowDarkAmbientAlpha = 0.020f
    val ShadowDarkOuterRadius: Dp = 11.dp
    const val ShadowDarkOuterAlpha = 0.038f
    val ShadowDarkContactRadius: Dp = 4.dp
    const val ShadowDarkContactAlpha = 0.008f
    val ShadowAmbientSpread: Dp = (-2).dp
    val ShadowOuterSpread: Dp = (-1).dp
    val ShadowContactSpread: Dp = (-0.5).dp

    /** 92 x 1.36 x user, capped at the shader path's 150. */
    fun effectiveBlurRadius(userMultiplier: Float): Float =
        (BaseBlurRadius * RecipeRadiusMultiplier *
            userMultiplier.coerceIn(MinUserBlurMultiplier, MaxUserBlurMultiplier))
            .coerceAtMost(RecipeMaxBlurRadius)

    /** Neutral tint: pure gray, alpha 0.90 x 0.90 = 0.81. */
    // Phase 117 (user feedback on 116): the 0.765-alpha
    // neutral veil read as a white wash in light mode and a
    // gray film in dark mode. The veil is now much thinner
    // and asymmetric (dark mode gets less of it), and the
    // saturation lift in the backdrop chain went 1.05 -> 1.40
    // so the colors behind the glass stay vivid.
    const val LightTintAlpha = 0.42f
    const val DarkTintAlpha = 0.32f

    fun topBarTint(isDark: Boolean): Color {
        val gray = if (isDark) TintDarkGray else TintLightGray
        return Color(
            red = gray,
            green = gray,
            blue = gray,
            alpha = if (isDark) DarkTintAlpha else LightTintAlpha,
        )
    }

    /** Shader rim alpha: full in light, x0.20 in dark. */
    fun highlightAlpha(isDark: Boolean): Float =
        (HighlightAlpha * if (isDark) DarkHighlightMultiplier else 1f)
            .coerceIn(0f, 1f)

    /** Boundary-ring alpha when the shader drew the rim. */
    fun boundaryAlpha(isDark: Boolean, optical: Boolean): Float =
        if (optical) {
            highlightAlpha(isDark)
        } else {
            // bdFun's glassBoundary fallback adjustment.
            (if (isDark) FallbackDarkAlpha * 0.45f else FallbackLightAlpha * 1.6f)
                .coerceIn(0f, 1f)
        }

    fun edgeStrokeWidth(isDark: Boolean): Dp =
        FallbackEdgeWidth * if (isDark) 0.75f else 1.5f

    /** The boundary ring's vertical gradient (bdFun edgeBrush). */
    fun edgeBrush(isDark: Boolean, optical: Boolean): Brush {
        val alpha = boundaryAlpha(isDark, optical)
        val gray = HighlightGray.coerceIn(0f, 1f)
        val light = Color(gray, gray, gray)
        return if (isDark) {
            Brush.verticalGradient(
                listOf(
                    light.copy(alpha = alpha),
                    light.copy(alpha = alpha * if (optical) 0.72f else 0.66f),
                    light.copy(alpha = alpha * if (optical) 0.46f else 0.42f),
                )
            )
        } else {
            Brush.verticalGradient(
                0f to light.copy(alpha = alpha),
                0.38f to light.copy(alpha = alpha * 0.90f),
                0.78f to light.copy(alpha = alpha * 0.72f),
                1f to light.copy(alpha = alpha * 0.82f),
            )
        }
    }
}

private const val GlassRefractionShaderKey = "deadliner_glass_capsule_lens_v4"

// Ported verbatim from bdFun's GlassRefractionShader.kt
// (the circular lens profile and rounded-rectangle SDF
// approach are informed by Kyant0/AndroidLiquidGlass,
// Apache-2.0).
private const val GlassRefractionShader = """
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

/** The user's blur-strength multiplier, read live from DataStore. */
@Composable
fun rememberGlassUserBlurMultiplier(): Float {
    val context = LocalContext.current
    val raw by context.dataStore.collectPreferenceAsState(
        key = stringPreferencesKey(GlassDefaults.UserBlurMultiplierKey),
        defaultValue = GlassDefaults.DefaultUserBlurMultiplier.toString(),
    )
    return raw.toFloatOrNull()
        ?.coerceIn(GlassDefaults.MinUserBlurMultiplier, GlassDefaults.MaxUserBlurMultiplier)
        ?: GlassDefaults.DefaultUserBlurMultiplier
}

/** Whether the user turned on the glass performance mode. */
@Composable
fun rememberGlassPerformanceMode(): Boolean {
    val context = LocalContext.current
    val on by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(GlassDefaults.PerformanceModeKey),
        defaultValue = false,
    )
    return on
}

/** Card press feedback honoring the user's disable switch. */
@Composable
fun rememberCardPressFeedbackType(): top.yukonga.miuix.kmp.utils.PressFeedbackType {
    val context = LocalContext.current
    val off by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(GlassDefaults.DisableCardPressKey),
        defaultValue = false,
    )
    return if (off) top.yukonga.miuix.kmp.utils.PressFeedbackType.None
    else top.yukonga.miuix.kmp.utils.PressFeedbackType.Tilt
}

/** Whether the AGSL refraction stack can run on this device. */
fun glassOpticalSupported(): Boolean =
    GlassDefaults.RefractionEnabled && isRuntimeShaderSupported()

/**
 * BalancedDiffuse three-layer shadow (TopBar profile).
 * dropShadow draws outside the element's bounds and is
 * placed before any clip in the chain, so the shadow is
 * never clipped by the glass circle.
 */
fun Modifier.topGlassShadow(
    isDark: Boolean,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    enabled: Boolean = true,
): Modifier {
    // Phase 210: with the blur off (performance mode)
    // the floating controls lose their drop shadows
    // too -- a solid surface sitting flat needs none.
    if (!enabled) return this
    val ambientRadius: Dp
    val ambientAlpha: Float
    val outerRadius: Dp
    val outerAlpha: Float
    val contactRadius: Dp
    val contactAlpha: Float
    if (isDark) {
        ambientRadius = GlassDefaults.ShadowDarkAmbientRadius
        ambientAlpha = GlassDefaults.ShadowDarkAmbientAlpha
        outerRadius = GlassDefaults.ShadowDarkOuterRadius
        outerAlpha = GlassDefaults.ShadowDarkOuterAlpha
        contactRadius = GlassDefaults.ShadowDarkContactRadius
        contactAlpha = GlassDefaults.ShadowDarkContactAlpha
    } else {
        ambientRadius = GlassDefaults.ShadowLightAmbientRadius
        ambientAlpha = GlassDefaults.ShadowLightAmbientAlpha
        outerRadius = GlassDefaults.ShadowLightOuterRadius
        outerAlpha = GlassDefaults.ShadowLightOuterAlpha
        contactRadius = GlassDefaults.ShadowLightContactRadius
        contactAlpha = GlassDefaults.ShadowLightContactAlpha
    }
    return dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = ambientRadius,
            spread = GlassDefaults.ShadowAmbientSpread,
            offset = DpOffset.Zero,
            color = Color.Black,
            alpha = ambientAlpha,
        ),
    ).dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = outerRadius,
            spread = GlassDefaults.ShadowOuterSpread,
            offset = DpOffset.Zero,
            color = Color.Black,
            alpha = outerAlpha,
        ),
    ).dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = contactRadius,
            spread = GlassDefaults.ShadowContactSpread,
            offset = DpOffset.Zero,
            color = Color.Black,
            alpha = contactAlpha,
        ),
    )
}

/**
 * The recipe's single effect chain on Miuix drawBackdrop
 * (bdFun's glassOpticalBackdrop): color treatment -> full
 * material blur -> AGSL refraction lens (rim highlight +
 * noise inside) -> gentle post softening; the neutral
 * tint is drawn on the surface. Without shader support
 * the same chain runs minus the lens, and the caller
 * draws the fallback rim instead.
 */
@Composable
fun Modifier.topGlassBackdrop(
    backdrop: MiuixLayerBackdrop,
    isDark: Boolean,
    userBlurMultiplier: Float,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    cornerRadius: Dp? = null,
    performanceMode: Boolean = false,
): Modifier {
    // Phase 208: performance mode skips the backdrop
    // chain completely -- no recording, no blur, just
    // an opaque fill in the same shape.
    if (performanceMode) {
        return background(GlassDefaults.topBarSolid(isDark), shape)
    }
    val tint = GlassDefaults.topBarTint(isDark)
    val blurRadius = GlassDefaults.effectiveBlurRadius(userBlurMultiplier)
    val optical = false // Phase 118: shader off, see the blur() note above.
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            padding = 0f
            colorControls(
                brightness = GlassDefaults.Brightness,
                contrast = GlassDefaults.Contrast,
                saturation = GlassDefaults.Saturation,
            )
            // Phase 118: miuix-blur's own blur() (the
            // shader-ladder Gaussian the progressive edges
            // use), NOT a raw compose BlurEffect chained via
            // effect(): on the user's GPU the raw effect
            // rendered almost no blur at large radii, which
            // made the strength setting look inverted/dead
            // (10% read as the strongest glass). blur()
            // raises the sampling padding itself; the AGSL
            // refraction below is disabled for now because
            // its pixel uniforms assume an un-downscaled
            // layer (see the phase note in the file header
            // of this function).
            if (blurRadius > 0f) {
                blur(blurRadius)
            }
            if (optical) {
                runtimeShaderEffect(
                    key = GlassRefractionShaderKey,
                    shaderString = GlassRefractionShader,
                    uniformShaderName = "source",
                ) {
                    setFloatUniform("content_origin", 0f, 0f)
                    setFloatUniform("content_size", size.width, size.height)
                    setFloatUniform(
                        "corner_radius",
                        cornerRadius?.toPx() ?: size.height / 2f,
                    )
                    setFloatUniform(
                        "refraction_height",
                        GlassDefaults.RefractionHeight.toPx(),
                    )
                    setFloatUniform(
                        "highlight_width",
                        GlassDefaults.RimWidth.toPx(),
                    )
                    setFloatUniform(
                        "refraction_amount",
                        GlassDefaults.RefractionAmount.toPx(),
                    )
                    setFloatUniform(
                        "depth_effect",
                        GlassDefaults.RefractionDepthEffect.coerceIn(0f, 1f),
                    )
                    setFloatUniform(
                        "chromatic_aberration",
                        GlassDefaults.ChromaticAberration.toPx(),
                    )
                    setFloatUniform(
                        "noise_coefficient",
                        GlassDefaults.NoiseCoefficient.coerceAtLeast(0f),
                    )
                    setFloatUniform(
                        "highlight_alpha",
                        GlassDefaults.highlightAlpha(isDark),
                    )
                    setFloatUniform(
                        "highlight_gray",
                        GlassDefaults.HighlightGray.coerceIn(0f, 1f),
                    )
                }
            }
        },
        onDrawSurface = { drawRect(tint) },
    )
}

/**
 * Phase 116: the recipe as a drop-in surface for the app's
 * bespoke glass pieces (the bottom bar, the floating tab
 * capsules, the forum header card and tab plate, the thread
 * page's sort and reply capsules, and every other Kyant-era
 * drawBackdrop call site): the recipe's backdrop chain plus
 * its boundary rim. Each call site keeps its own shadow,
 * clip and layout; only the material changes. The Kyant
 * pipeline's remaining job after this phase is the
 * progressive blur edges and the backdrop recordings.
 */
@Composable
fun Modifier.miuixRecipeGlass(
    backdrop: MiuixLayerBackdrop,
    shape: androidx.compose.ui.graphics.Shape,
    cornerRadius: Dp? = null,
): Modifier {
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val userBlurMultiplier = rememberGlassUserBlurMultiplier()
    val performanceMode = rememberGlassPerformanceMode()
    val optical = glassOpticalSupported()
    return this
        .topGlassBackdrop(
            backdrop = backdrop,
            isDark = isDark,
            userBlurMultiplier = userBlurMultiplier,
            shape = shape,
            cornerRadius = cornerRadius,
            performanceMode = performanceMode,
        )
        .border(
            width = GlassDefaults.edgeStrokeWidth(isDark),
            brush = GlassDefaults.edgeBrush(isDark, optical),
            shape = shape,
        )
}
