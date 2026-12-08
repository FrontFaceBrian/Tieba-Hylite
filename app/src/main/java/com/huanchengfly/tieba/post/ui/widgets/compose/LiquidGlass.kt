/**
 * Phase 153: the app's Miuix Liquid Glass styles, on the
 * official miuix-material / miuix-glass stack (the shader
 * is the library's; nothing is hand-rolled here).
 *
 * One style entry point for every migrated surface:
 * [rememberAppGlassStyle] returns the liquid style, or the
 * classic style when the user turns the glass-refraction
 * switch off. (The switch came with phase 152 for the old
 * recipe's hand-rolled lens; phase 154 voided 152 and
 * retired that lens, and the switch now drives only this
 * official style.)
 *
 * Tuning is by copy() on the official presets, per the
 * library's GlassStyles: ior 2.4 (between window glass
 * 1.5 and the preset's strong 3.0) and a thicker edge
 * (120 vs the preset's 80) for a stronger lens. Global
 * material constants (corner radius 24dp, smoothing 1,
 * source density 3, noise 0.0045, overspill 3) are the
 * library's GlassDefaults and are not overridden.
 */
package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassRefract
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassStyle

/** The liquid style: official preset, tuned by copy. */
fun appLiquidStyle(isDark: Boolean): GlassStyle {
    val base = GlassDefaults.style(isDark)
    return base.copy(
        refract = GlassRefract(ior = 2.4f),
        edge = base.edge.copy(thickness = 120f),
    )
}

/**
 * The classic fallback (phase spec): the same style with
 * refraction and reflection switched off -- blur, tint,
 * corner and shadow all stay, so the two modes differ
 * only in the liquid optics.
 */
fun appClassicStyle(isDark: Boolean): GlassStyle {
    val liquid = appLiquidStyle(isDark)
    return liquid.copy(
        refract = GlassRefract(ior = 1f),
        reflect = liquid.reflect.copy(strength = 0f),
    )
}

/** The app's current glass style, read live. */
@Composable
fun rememberAppGlassStyle(): GlassStyle {
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    return if (rememberGlassRefractionEnabled()) {
        appLiquidStyle(isDark)
    } else {
        appClassicStyle(isDark)
    }
}

/**
 * The library's glass panel with the app style. The
 * glass components must stay OUTSIDE the backdrop's
 * recorded subtree (the app's standing layering rule);
 * [fallback] is what a device without runtime shaders --
 * or a missing backdrop -- draws instead.
 */
@Composable
fun Modifier.appGlassPanel(
    backdrop: Backdrop?,
    shape: GlassShape,
    fallback: Modifier,
): Modifier = glassPanel(
    backdrop = backdrop,
    shape = shape,
    style = rememberAppGlassStyle(),
    fallback = fallback,
)
