package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.execute
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.ImageUtil
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Phase 421: image gradient colours (theme seed, and
// phase 462 the head-image theme seed), cached per image
// URL so re-entering a forum does not re-extract (or flash
// the banner in again). Bounded crudely: cleared wholesale
// past 64 entries, colours are cheap to recompute.
// Phase 489: moved out of ForumPage so the topic page's
// flat header shares the extraction and the banner recipe.
private val imageGradientCache =
    ConcurrentHashMap<String, Pair<Color, Color>>()

/**
 * Extracts a two-stop gradient from an image (forum avatar
 * or head image) via androidx Palette, off the main
 * thread. Null while loading or on any failure (caller
 * keeps the plain header / ambient theme). The first stop
 * (dominant, else vibrant, else muted -- phase 467:
 * dominant first, so the colour matches the image's main
 * colour instead of its most saturated accent) doubles as
 * the phase-462 theme seed.
 */
@Composable
fun rememberImageGradientColors(imageUrl: String?): Pair<Color, Color>? {
    val context = LocalContext.current
    val colors by produceState<Pair<Color, Color>?>(
        initialValue = imageUrl?.let { imageGradientCache[it] },
        imageUrl,
    ) {
        if (imageUrl.isNullOrBlank()) return@produceState
        imageGradientCache[imageUrl]?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val result = DisplayRequest(context, imageUrl).execute()
                if (result !is DisplayResult.Success) return@runCatching null
                val bitmap = ImageUtil.drawableToBitmap(result.drawable)
                // Palette quantizes anyway; downscale first so
                // a large image never costs real time.
                val scaled = if (bitmap.width > 128 || bitmap.height > 128) {
                    val scale = minOf(
                        128f / bitmap.width,
                        128f / bitmap.height,
                    )
                    android.graphics.Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    bitmap
                }
                val palette = Palette.from(scaled).generate()
                // Phase 467: dominant first -- vibrant picks
                // the most saturated accent (e.g. a green
                // avatar's teal shadow), so the gradient and
                // theme seed missed the image's main colour.
                val startSwatch = palette.dominantSwatch
                    ?: palette.vibrantSwatch
                    ?: palette.mutedSwatch
                    ?: return@runCatching null
                val endSwatch = palette.darkVibrantSwatch
                    ?: palette.darkMutedSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch
                val start = Color(startSwatch.rgb)
                val end = endSwatch?.let { Color(it.rgb) }
                    ?.takeIf { it != start }
                    ?: lerp(start, Color.Black, 0.35f)
                val pair = start to end
                if (imageGradientCache.size > 64) imageGradientCache.clear()
                imageGradientCache[imageUrl] = pair
                pair
            }.getOrNull()
        }
    }
    return colors
}

/**
 * Phase 489: the flat-header colour banner (421/461,
 * restored 486, junction softened 487, light side
 * rebalanced 488, light pastel wash 497), shared by the forum page (avatar
 * colour when there is no head image) and the topic page
 * (topic-image colour). Fills its parent; [bannerHeight]
 * is the parent's height, needed for the fade fractions.
 * A null [imageUrl] (extraction not started yet) or a
 * failed extraction holds the slot with a neutral
 * surfaceContainer gradient and the colours animate in
 * over 350ms once they land.
 *
 * Solid start colour until the fade zone (468: a wash
 * gradient read as fading far above the avatar), no top
 * scrim (475: it pressed the solid gradient into a
 * top-down lightening; the top-bar icons adapt by
 * luminance instead). The fade runs over the last 64dp
 * (dark) / 88dp (light) with midAlpha 0.85 -- still
 * mostly solid at the avatar top (28dp above the banner
 * bottom, the flat info overlap), dissolving through the
 * overlap -- on the smootherstep profile (487 in
 * FadingEdge), and the gradient colour itself leans
 * toward the page background through the fade zone so
 * colour and alpha land together. Light blends far
 * harder toward the background (488: at the old 0.1/0.2
 * the banner stayed a saturated block against the pale
 * page and the junction read as a hard seam, while dark
 * already sat close to the page; 497: 488's 0.4/0.5
 * still read as a deep solid block on device, so light
 * goes to a 0.7/0.75 pastel wash -- only ~30% of the
 * extracted colour remains, like Oolong's 18% wash). bottomFadingEdge
 * precedes background so the gradient sits inside the
 * erased offscreen layer (476).
 */
@Composable
fun ImageGradientBanner(
    imageUrl: String?,
    bannerHeight: Dp,
    modifier: Modifier = Modifier,
    // Phase 534: explicit colours (official theme_color)
    // win over Palette extraction; null = extract.
    overrideColors: Pair<Color, Color>? = null,
) {
    val extracted = rememberImageGradientColors(
        if (overrideColors == null) imageUrl else null
    )
    val avatarGradient = overrideColors ?: extracted
    val gradientNight = ExtendedTheme.colors.isNightMode
    val gradientBackground = MiuixTheme.colorScheme.background
    val gradientNeutral = MiuixTheme.colorScheme.surfaceContainer
    val gradientStart by animateColorAsState(
        targetValue = avatarGradient?.first?.let {
            lerp(
                it,
                gradientBackground,
                if (gradientNight) 0.25f else 0.7f,
            )
        } ?: gradientNeutral,
        animationSpec = tween(350),
        label = "avatarGradientStart",
    )
    val gradientEnd by animateColorAsState(
        targetValue = avatarGradient?.second?.let {
            lerp(
                it,
                gradientBackground,
                if (gradientNight) 0.35f else 0.75f,
            )
        } ?: gradientNeutral,
        animationSpec = tween(350),
        label = "avatarGradientEnd",
    )
    val gradientFadeHeight =
        if (gradientNight) 64.dp else 88.dp
    val fadeStartFraction =
        1f - gradientFadeHeight / bannerHeight
    val avatarFraction =
        1f - 28.dp / bannerHeight
    Box(
        modifier = modifier
            .fillMaxSize()
            .bottomFadingEdge(
                height = gradientFadeHeight,
                midAlpha = 0.85f,
            )
            .background(
                Brush.verticalGradient(
                    0f to gradientStart,
                    fadeStartFraction to gradientStart,
                    avatarFraction to lerp(
                        gradientEnd,
                        gradientBackground,
                        if (gradientNight) 0.25f else 0.6f,
                    ),
                    1f to lerp(
                        gradientEnd,
                        gradientBackground,
                        if (gradientNight) 0.7f else 0.96f,
                    ),
                )
            )
    )
}
