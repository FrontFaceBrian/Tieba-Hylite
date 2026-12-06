package com.huanchengfly.tieba.post.ui.widgets.compose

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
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
import top.yukonga.miuix.kmp.blur.drawBackdrop as drawBackdropMiuix
import top.yukonga.miuix.kmp.blur.colorControls
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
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
 * Phase 99: the shared glass chrome samples through the
 * Miuix pipeline, at the user's direction. The optical
 * stack mirrors the phase-56 tuning (a brightness lift
 * and strong saturation against the dusty-gray cast, the
 * platform BlurEffect instead of Miuix's downscaling
 * blur()); no AGSL lens -- refraction was retired in
 * phase 58.
 */
@Composable
internal fun Modifier.hyperGlassSurface(
    backdrop: MiuixLayerBackdrop,
    tint: Color,
): Modifier {
    val blurPx = with(LocalDensity.current) { 20.dp.toPx() }
    return drawBackdropMiuix(
        backdrop = backdrop,
        shape = { G2Capsule },
        effects = {
            padding = 0f
            colorControls(
                brightness = 0.04f,
                contrast = 0f,
                saturation = 1.5f,
            )
            effect(
                BlurEffect(
                    radiusX = blurPx,
                    radiusY = blurPx,
                    edgeTreatment = TileMode.Clamp,
                ),
            )
        },
        onDrawSurface = { drawRect(tint) },
    )
}

@Composable
fun HyperGlassBackButton(
    backdrop: MiuixLayerBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = glassTintColor(0.65f)
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .hyperGlassSurface(backdrop = backdrop, tint = tint)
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
    val tint = glassTintColor(0.65f)
    Box(
        modifier = modifier
            .height(if (subtitle == null) 40.dp else 48.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .hyperGlassSurface(backdrop = backdrop, tint = tint)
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
    val tint = glassTintColor(0.65f)
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .hyperGlassSurface(backdrop = backdrop, tint = tint),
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
