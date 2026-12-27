package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop

/**
 * Phase 97: shared HyperOS chrome for the pages that still had the
 * original solid toolbar. A page records [DualGlassBackdrops] on
 * its content, publishes the Miuix one to the morph-menu host,
 * and floats a [HyperGlassTitleBar] (back button + title capsule)
 * as a SIBLING of the recorded content -- glass consumers must
 * never live inside the layer they sample (phase 89 crash).
 */
class DualGlassBackdrops(
    val miuix: MiuixLayerBackdrop,
)

@Composable
fun rememberDualGlassBackdrops(): DualGlassBackdrops {
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 127: the Kyant recording twin is gone -- nothing
    // has sampled it since the phase-116 recipe migration,
    // so pages now record only the Miuix layer.
    val miuix = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
    }
    return remember(miuix) { DualGlassBackdrops(miuix) }
}

fun Modifier.glassRecord(dual: DualGlassBackdrops): Modifier =
    this
        .miuixLayerBackdrop(dual.miuix)

// Phase 720: systemBars, not statusBars. The stock
// GlassTopAppBar these pages sit under pads by
// systemBars (incl. the freeform caption bar), but
// statusBars is 0 in a small window, so every page
// using this clearance slid its first content under
// the bar there. Fullscreen systemBars top ==
// status bar, geometry unchanged. Covers forum
// detail/rule, topic detail/list, login, settings
// (SettingsKit/about/block/font size), edit profile,
// fans/follow lists, webview, private chat,
// chatroom and the photo picker.
@Composable
fun glassTopClearance(): Dp =
    WindowInsets.systemBars
        .asPaddingValues()
        .calculateTopPadding() + 56.dp

/**
 * Phase 112: the shared glass chrome now runs the phase-101
 * recipe (GlassRecipe.kt) -- the phase-99 house stack
 * (saturation 1.5, fixed 20dp blur, theme tint) is retired,
 * so the back buttons, title capsules and icon discs on the
 * phase-97 pages share one material with the collapsing-bar
 * button group: neutral tint, the three-factor blur driven
 * by the user's blur-strength setting, the AGSL refraction
 * lens with its rim, the boundary ring and the
 * BalancedDiffuse shadow. The shader's corner radius is
 * height / 2, which fits both the round buttons and the
 * G2 capsules.
 */
@Composable
internal fun Modifier.recipeGlassSurface(
    backdrop: MiuixLayerBackdrop,
): Modifier {
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val performanceMode = rememberGlassPerformanceMode()
    return this
        .topGlassShadow(isDark, G2Capsule, enabled = !performanceMode)
        .clip(G2Capsule)
        .miuixRecipeGlass(backdrop = backdrop, shape = G2Capsule)
}

@Composable
fun HyperGlassBackButton(
    backdrop: MiuixLayerBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .recipeGlassSurface(backdrop = backdrop)
            .debounceClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.ArrowBackIcon,
            contentDescription = stringResource(id = R.string.button_back),
            tint = glassContentColor(),
        )
    }
}

@Composable
fun HyperGlassTitleCapsule(
    backdrop: MiuixLayerBackdrop,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Box(
        modifier = modifier
            .height(if (subtitle == null) 42.dp else 48.dp)
            .recipeGlassSurface(backdrop = backdrop)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (subtitle == null) {
            Text(
                text = title,
                color = glassContentColor(),
                // Phase 367: ordinary top-bar title tier is
                // headline2 (16sp), same as the collapsing
                // small title and the chatroom bar.
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        } else {
            androidx.compose.foundation.layout.Column {
                Text(
                    text = title,
                    color = glassContentColor(),
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = glassContentColor().copy(alpha = 0.65f),
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun HyperGlassIconVisual(
    backdrop: MiuixLayerBackdrop,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .recipeGlassSurface(backdrop = backdrop),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = glassContentColor(),
        )
    }
}

@Composable
fun HyperGlassTitleBar(
    backdrop: MiuixLayerBackdrop,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Top)
            )
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HyperGlassBackButton(backdrop = backdrop, onClick = onBack)
        Spacer(modifier = Modifier.width(8.dp))
        HyperGlassTitleCapsule(backdrop = backdrop, title = title)
        Spacer(modifier = Modifier.weight(1f))
        trailing()
    }
}
