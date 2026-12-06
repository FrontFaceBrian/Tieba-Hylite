package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.effect
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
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
    val kyant: LayerBackdrop,
    val miuix: MiuixLayerBackdrop,
)

@Composable
fun rememberDualGlassBackdrops(): DualGlassBackdrops {
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val kyant = rememberLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    val miuix = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    return remember(kyant, miuix) { DualGlassBackdrops(kyant, miuix) }
}

fun Modifier.glassRecord(dual: DualGlassBackdrops): Modifier =
    this
        .layerBackdrop(dual.kyant)
        .miuixLayerBackdrop(dual.miuix)

@Composable
fun glassTopClearance(): Dp =
    WindowInsets.statusBars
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
    val userBlurMultiplier = rememberGlassUserBlurMultiplier()
    val optical = glassOpticalSupported()
    return this
        .topGlassShadow(isDark, G2Capsule)
        .clip(G2Capsule)
        .topGlassBackdrop(
            backdrop = backdrop,
            isDark = isDark,
            userBlurMultiplier = userBlurMultiplier,
            shape = G2Capsule,
        )
        .border(
            width = GlassDefaults.edgeStrokeWidth(isDark),
            brush = GlassDefaults.edgeBrush(isDark, optical),
            shape = G2Capsule,
        )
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
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
            )
        } else {
            androidx.compose.foundation.layout.Column {
                Text(
                    text = title,
                    color = glassContentColor(),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    color = glassContentColor().copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    maxLines = 1,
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
            .statusBarsPadding()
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
