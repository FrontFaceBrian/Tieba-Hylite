package com.huanchengfly.tieba.post.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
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
