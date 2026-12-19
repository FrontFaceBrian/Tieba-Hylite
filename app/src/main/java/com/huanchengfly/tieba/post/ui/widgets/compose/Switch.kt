package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.interaction.MutableInteractionSource
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch

/**
 * Phase 34: the app-wide Switch is now the Miuix (HyperOS) switch.
 * The legacy [interactionSource] and [colors] parameters are kept so
 * existing call sites compile unchanged; they are ignored.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: SwitchColors = SwitchDefaults.colors(),
) {
    MiuixSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

@Stable
interface SwitchColors {
    @Composable
    fun thumbColor(enabled: Boolean, checked: Boolean): State<Color>

    @Composable
    fun trackColor(enabled: Boolean, checked: Boolean): State<Color>
}

/**
 * Contains the default values used by [Switch]. Retained for source
 * compatibility; the Miuix switch colors come from the Miuix theme.
 */
// Material 2 ContentAlpha.disabled was 0.38f; kept as a literal so the
// retained SwitchColors defaults keep their previous values.
object SwitchDefaults {
    @Composable
    fun colors(
        checkedThumbColor: Color = MiuixTheme.colorScheme.onSecondary,
        checkedTrackColor: Color = MiuixTheme.colorScheme.secondary,
        checkedTrackAlpha: Float = 1f,
        uncheckedThumbColor: Color = MiuixTheme.colorScheme.onBackground,
        uncheckedTrackColor: Color = MiuixTheme.colorScheme.onBackground,
        uncheckedTrackAlpha: Float = 1f,
        disabledCheckedThumbColor: Color = checkedThumbColor
            .copy(alpha = 0.38f)
            .compositeOver(MiuixTheme.colorScheme.surface),
        disabledCheckedTrackColor: Color = checkedTrackColor
            .copy(alpha = 0.38f)
            .compositeOver(MiuixTheme.colorScheme.surface),
        disabledUncheckedThumbColor: Color = uncheckedThumbColor
            .copy(alpha = 0.38f)
            .compositeOver(MiuixTheme.colorScheme.surface),
        disabledUncheckedTrackColor: Color = uncheckedTrackColor
            .copy(alpha = 0.38f)
            .compositeOver(MiuixTheme.colorScheme.surface)
    ): SwitchColors = object : SwitchColors {
        @Composable
        override fun thumbColor(enabled: Boolean, checked: Boolean): State<Color> {
            return rememberUpdatedState(
                when {
                    !enabled && checked -> disabledCheckedThumbColor
                    !enabled && !checked -> disabledUncheckedThumbColor
                    checked -> checkedThumbColor
                    else -> uncheckedThumbColor
                }
            )
        }

        @Composable
        override fun trackColor(enabled: Boolean, checked: Boolean): State<Color> {
            return rememberUpdatedState(
                when {
                    !enabled && checked -> disabledCheckedTrackColor
                    !enabled && !checked -> disabledUncheckedTrackColor
                    checked -> checkedTrackColor.copy(alpha = checkedTrackAlpha)
                    else -> uncheckedTrackColor.copy(alpha = uncheckedTrackAlpha)
                }
            )
        }
    }
}
