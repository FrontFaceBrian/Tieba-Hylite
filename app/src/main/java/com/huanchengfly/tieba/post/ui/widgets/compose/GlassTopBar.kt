package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Phase 373: stock Miuix glass top bar (GlassTopAppBar +
 * GlassIconButton), replacing the hand-rolled
 * CollapsingTopBar on standard title+back pages. The page
 * records its content backdrop (366: recording on the
 * content container), keeps the bar as a sibling / Scaffold
 * topBar outside that recording, and feeds the same
 * [ScrollBehavior] to the bar and to the scrollable's
 * nestedScroll connection. Buttons inherit the bar's
 * backdrop/material through the header context, so their
 * glass base floats in as content scrolls under the bar.
 *
 * Performance mode (关闭模糊): no backdrop sampling, no
 * progressive band, no button shadow; the button fill is
 * the house solid colour, matching the old recipe.
 */
@Composable
fun rememberGlassTopBarScrollBehavior(): ScrollBehavior = MiuixScrollBehavior()

@Composable
fun GlassCollapsingTopBar(
    backdrop: MiuixLayerBackdrop?,
    title: String,
    scrollBehavior: ScrollBehavior,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    isContentScrolled: Boolean? = null,
    // Phase 375: title-less bars (home tab) keep the compact
    // row only; leading replaces the back button slot.
    expandable: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val performanceMode = rememberGlassPerformanceMode()
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val effectiveBackdrop = if (performanceMode) null else backdrop
    val fill = if (performanceMode) {
        if (isDark) GlassDefaults.PerformanceSolidDark
        else GlassDefaults.PerformanceSolidLight
    } else {
        GlassTopAppBarDefaults.buttonFill()
    }
    val bandColor = MiuixTheme.colorScheme.background
    val bandBrush = remember(bandColor) {
        GlassTopAppBarDefaults.bandBrush(bandColor)
    }
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = AppIcons.ArrowBackIcon,
                    contentDescription = stringResource(
                        id = R.string.button_back,
                    ),
                    tint = glassContentColor(),
                    modifier = Modifier.size(28.dp),
                )
            }
        } else {
            leading?.invoke()
        }
    }
    if (isContentScrolled != null) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = isContentScrolled,
            modifier = modifier,
            backdrop = effectiveBackdrop,
            subtitle = subtitle,
            scrollBehavior = scrollBehavior,
            expandable = expandable,
            bandBrush = bandBrush,
            progressiveBlur = effectiveBackdrop != null,
            fill = fill,
            buttonShadow = if (performanceMode) null
            else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
            navigationIcon = navigationIcon,
            actions = trailing,
        )
    } else {
        GlassTopAppBar(
            title = title,
            modifier = modifier,
            backdrop = effectiveBackdrop,
            subtitle = subtitle,
            scrollBehavior = scrollBehavior,
            expandable = expandable,
            bandBrush = bandBrush,
            progressiveBlur = effectiveBackdrop != null,
            fill = fill,
            buttonShadow = if (performanceMode) null
            else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
            navigationIcon = navigationIcon,
            actions = trailing,
        )
    }
}

/** Stock glass icon button for top-bar actions. */
@Composable
fun GlassTopBarIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = glassContentColor(),
) {
    GlassIconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}
