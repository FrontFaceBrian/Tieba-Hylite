package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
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
    // Phase 379: nullable -- bars whose material is pinned
    // (alwaysShowMaterial) need no scroll driving at all.
    scrollBehavior: ScrollBehavior? = null,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    isContentScrolled: Boolean? = null,
    // Phase 379: pin the material fully shown (explore /
    // notifications tab capsules are always visible, no
    // float-in on scroll). Stock mechanism: the explicit
    // isContentScrolled overload with a constant true keeps
    // materialProgress and the progressive band at 1.
    alwaysShowMaterial: Boolean = false,
    // Phase 375: title-less bars (home tab) keep the compact
    // row only; leading replaces the back button slot.
    expandable: Boolean = true,
    // Phase 406: draw-phase title opacity. Pages that
    // drop the large title (expandable = false) can
    // still keep the compact title hidden until the
    // content scrolls, matching the old collapse
    // appearance instead of showing it from the start.
    titleAlpha: () -> Float = { 1f },
    // Phase 416: sheet-hosted bars (sub-posts / reply
    // editor) must not re-apply the status-bar inset the
    // sheet already sits below; consuming it here makes
    // the stock bar's systemBars top padding a no-op.
    consumeTopInset: Boolean = false,
    // Phase 441/442: escape hatch to turn the progressive
    // band off (scrim-only bandBrush fade, buttons keep
    // sampling the raw backdrop). The forum-rules page
    // no longer needs it -- see bandOverhang below.
    progressiveBlur: Boolean = true,
    // Phase 442/481: how far the band reaches past the
    // bar. Keep the stock overhang: 442 tried 40dp on
    // the forum-rules page and it made jagged aliasing
    // worse -- the 32dp progressive radius sits in the
    // 8x downsample tier, and a longer overhang pulls
    // the visible tail back into that low-res blend
    // (stock 10dp keeps it in the saturated 2x bridge).
    bandOverhang: Dp =
        GlassTopAppBarDefaults.BandOverhang,
    // Phase 442/481: draw-phase cap on band opacity.
    // Keep 1f for progressive bands: below 1 the
    // unblurred content leaks through the band as a
    // double image (481). ReplyPage sheet mode passes
    // 0f deliberately (478, scrim off entirely).
    backgroundAlpha: () -> Float = { 1f },
    leading: (@Composable () -> Unit)? = null,
    // Phase 378: tab band pinned below the title inside
    // the bar (stock bottomContent); it rides the collapse
    // with the bar instead of a hand-rolled overlay offset.
    bottomContent: @Composable () -> Unit = {},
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
    val effectiveScrolled = if (alwaysShowMaterial) true else isContentScrolled
    val barModifier = if (consumeTopInset) {
        modifier.consumeWindowInsets(
            WindowInsets.systemBars.only(WindowInsetsSides.Top)
        )
    } else {
        modifier
    }
    if (effectiveScrolled != null) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = effectiveScrolled,
            modifier = barModifier,
            backdrop = effectiveBackdrop,
            subtitle = subtitle,
            scrollBehavior = scrollBehavior,
            expandable = expandable,
            titleAlpha = titleAlpha,
            bandBrush = bandBrush,
            progressiveBlur = progressiveBlur && effectiveBackdrop != null,
            bandOverhang = bandOverhang,
            backgroundAlpha = backgroundAlpha,
            fill = fill,
            buttonShadow = if (performanceMode) null
            else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
            navigationIcon = navigationIcon,
            actions = trailing,
            bottomContent = bottomContent,
        )
    } else {
        GlassTopAppBar(
            title = title,
            modifier = barModifier,
            backdrop = effectiveBackdrop,
            subtitle = subtitle,
            scrollBehavior = scrollBehavior,
            expandable = expandable,
            titleAlpha = titleAlpha,
            bandBrush = bandBrush,
            progressiveBlur = progressiveBlur && effectiveBackdrop != null,
            bandOverhang = bandOverhang,
            backgroundAlpha = backgroundAlpha,
            fill = fill,
            buttonShadow = if (performanceMode) null
            else top.yukonga.miuix.kmp.material.GlassShadows.Regular,
            navigationIcon = navigationIcon,
            actions = trailing,
            bottomContent = bottomContent,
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
