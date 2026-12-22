/*
 * Phase 140: the about page rebuilt after QxTeak/bdFun's
 * about page (GPL-3.0): an animated glow background
 * (AboutBackground.kt), a floating identity header whose
 * bear artwork carries a slowly rotating flowing outline
 * in the background's own palette (the outline technique
 * is bdFun's, adapted from Deadliner, MIT), and the links
 * as a Miuix card group. Phase 168: the 7-tap version
 * easter egg is gone, a check-for-updates row queries the
 * Tieba-Hylite GitHub releases, and the source links point
 * at the renamed repository.
 */
package com.huanchengfly.tieba.post.ui.page.settings.about

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.ui.widgets.compose.UpdateResult
import com.huanchengfly.tieba.post.ui.widgets.compose.UpdateDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.fetchLatestRelease
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.mutableStateOf
import top.yukonga.miuix.kmp.glass.GlassCard
import kotlin.math.PI
import kotlin.math.cos
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

@Destination
@Composable
fun AboutPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current

    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    // Phase 119/120: a real scroll container whose content
    // is one viewport + the collapse range tall, so the
    // page flings and collapses like every other page.
    val aboutScrollState = rememberScrollState()
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 406: no large title; the compact "关于"
    // still only appears once the page scrolls, as it
    // did when the large title collapsed.
    val aboutTitleAlpha by animateFloatAsState(
        targetValue = if (aboutScrollState.value > 0) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "about-title-alpha",
    )
    // Phase 140: one shared animation clock for the glow
    // background and the header's flowing outline.
    val aboutTime = rememberAboutAnimationTime()
    val glowFadePx = with(LocalDensity.current) { 240.dp.toPx() }
    var updateInfo by remember {
        mutableStateOf<UpdateResult.Available?>(null)
    }
    var latestInfo by remember {
        mutableStateOf<UpdateResult.Latest?>(null)
    }
    var updateChecking by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
            ) {
                AboutGlowBackground(
                    modifier = Modifier.matchParentSize(),
                    alpha = {
                        1f - (aboutScrollState.value / glowFadePx)
                            .coerceIn(0f, 1f)
                    },
                    animationTime = aboutTime,
                )
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val aboutViewportH = maxHeight
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(
                                topBarScrollBehavior.nestedScrollConnection,
                            )
                            .verticalScroll(aboutScrollState)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(aboutViewportH)
                                // Phase 406: compact bar only,
                                // no large-title block to clear.
                                .padding(top = topClearance),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AboutIdentityHeader(
                                animationTime = aboutTime,
                            )
                            Spacer(modifier = Modifier.height(30.dp))
                            AboutLinkCard(
                                onUpdateAvailable = { updateInfo = it },
                                onAlreadyLatest = { latestInfo = it },
                                onCheckStart = {
                                    // Keep downloadedVersion: it
                                    // is gated by matching the
                                    // available version, so
                                    // re-checking does not force
                                    // a re-download.
                                    updateChecking = true
                                    updateInfo = null
                                    latestInfo = null
                                },
                                onCheckEnd = {
                                    updateChecking = false
                                },
                                onOpen = { url -> launchUrl(context, navigator, url) },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        // Phase 125: blank travel at the very bottom.
                        Spacer(modifier = Modifier.height(96.dp))
                    }
                }
            }
        }
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_about),
            scrollBehavior = topBarScrollBehavior,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
            isContentScrolled = aboutScrollState.value > 0,
            expandable = false,
            titleAlpha = { aboutTitleAlpha },
        )
        (updateInfo?.let {
            Triple(it.version, it.body, it.apkUrl ?: it.url)
        } ?: latestInfo?.let {
            Triple(it.version, it.body, null)
        } ?: if (updateChecking) {
            Triple(
                BuildConfig.VERSION_NAME.substringBefore('+'),
                "",
                null,
            )
        } else {
            null
        })?.let { (version, body, downloadUrl) ->
            // Phase 544: dialog + download state moved
            // to shared UpdateDialog (also used by the
            // launch-time auto check); phase 545 it is
            // a GlassDialog sampling this page.
            UpdateDialog(
                version = version,
                body = body,
                downloadUrl = downloadUrl,
                apkSize = updateInfo?.apkSize ?: -1L,
                checking = updateChecking,
                backdrop = dualBackdrops.miuix,
                onDismiss = {
                    updateInfo = null
                    latestInfo = null
                    updateChecking = false
                },
            )
        }
    }
}

/**
 * The identity block: the bear artwork from the launcher
 * icon's foreground layer, floating gently, with a 1dp
 * flowing outline traced around its silhouette in the
 * glow background's current palette. The artwork itself
 * occupies the centre of the square canvas, so the image
 * is shown large and the bear lands at about half size.
 */
@Composable
private fun AboutIdentityHeader(
    animationTime: MutableFloatState,
) {
    val bear = rememberDrawablePainter(
        drawable = LocalContext.current.getDrawable(R.mipmap.ic_launcher_new_foreground)
    )
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val bearFilter = remember(dark) {
        if (dark) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.72f) })
        } else {
            null
        }
    }
    val outlinePaint = remember { Paint() }
    val floatTransition = rememberInfiniteTransition(label = "about-bear-float")
    val offsetY by floatTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = SineEaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "about-bear-offset",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 10.dp),
    ) {
        Image(
            painter = bear,
            colorFilter = bearFilter,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(196.dp)
                .graphicsLayer {
                    translationY = offsetY.dp.toPx()
                    alpha = if (dark) 0.88f else 1f
                }
                .drawWithContent {
                    drawFlowingOutline(bear, animationTime.floatValue, dark, outlinePaint)
                    drawContent()
                },
        )
        Text(
            text = stringResource(id = R.string.app_name),
            color = MiuixTheme.colorScheme.onBackground,
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.tip_about, BuildConfig.VERSION_NAME),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AboutLinkCard(
    onUpdateAvailable: (UpdateResult.Available) -> Unit,
    onAlreadyLatest: (UpdateResult.Latest) -> Unit,
    onCheckStart: () -> Unit,
    onCheckEnd: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Phase 405: KernelSU-style about card -- a
    // translucent fill the OS3 colour field shows
    // through, no dividers between rows and no
    // opaque theme-coloured container. GlassCard
    // does not sample the backdrop, so it is safe
    // inside the recorded content.
    GlassCard(
        cornerRadius = 20.dp,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer
                .copy(alpha = 0.42f),
        ),
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier.fillMaxWidth(),
    ) {
        val updateScope = rememberCoroutineScope()
        val updateContext = LocalContext.current
        AboutLinkRow(
            title = stringResource(id = R.string.title_check_update),
            summary = stringResource(
                id = R.string.tip_about,
                BuildConfig.VERSION_NAME.substringBefore('+'),
            ),
            onClick = {
                onCheckStart()
                updateScope.launch {
                    val result = fetchLatestRelease()
                    onCheckEnd()
                    when (result) {
                        is UpdateResult.Available ->
                            onUpdateAvailable(result)
                        is UpdateResult.Latest ->
                            onAlreadyLatest(result)
                        UpdateResult.None ->
                            updateContext.toastShort(R.string.toast_no_update_available)
                        UpdateResult.Failed ->
                            updateContext.toastShort(R.string.toast_check_update_failed)
                    }
                }
            },
        )
        AboutLinkRow(
            title = stringResource(id = R.string.source_code),
            summary = "FrontFaceBrian/Tieba-Hylite",
            onClick = { onOpen("https://github.com/FrontFaceBrian/Tieba-Hylite") },
        )
        AboutLinkRow(
            title = stringResource(id = R.string.text_original_project),
            summary = "zzc10086/TiebaLite",
            onClick = { onOpen("https://github.com/zzc10086/TiebaLite") },
        )
        AboutLinkRow(
            title = stringResource(id = R.string.text_open_source_license),
            summary = "GNU GPL v3",
            onClick = {
                onOpen("https://github.com/FrontFaceBrian/Tieba-Hylite/blob/4.0-dev/LICENSE")
            },
        )
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.headline2,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = AppIcons.KeyboardArrowRightIcon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Trace the artwork's silhouette with a 1dp outline in
 * the glow palette: draw eight 1dp-offset copies of the
 * artwork into an offscreen layer, keep only their union
 * via a rotating sweep gradient with SrcIn, then the
 * caller draws the artwork itself over the middle.
 * Ported from bdFun's SettingsAboutIdentity (which
 * adapted it from Deadliner, MIT).
 */
private fun DrawScope.drawFlowingOutline(
    artwork: Painter,
    time: Float,
    dark: Boolean,
    layerPaint: Paint,
) {
    val palette = animatedAboutColors(time, dark)
    if (palette.isEmpty()) return
    val colors = outlineColors(palette, dark)
    val edge = 1.dp.toPx()
    val center = Offset(size.width / 2f, size.height / 2f)
    // The offscreen layer must extend past the canvas, or
    // the outline drawn outside the artwork is clipped.
    val pad = edge * 3f
    drawIntoCanvas { canvas ->
        canvas.saveLayer(
            Rect(Offset(-pad, -pad), Size(size.width + pad * 2f, size.height + pad * 2f)),
            layerPaint,
        )
        RingDirections.forEach { (ux, uy) ->
            translate(ux * edge, uy * edge) { with(artwork) { draw(size) } }
        }
        canvas.save()
        // 70 degrees per second, about five seconds a turn.
        canvas.translate(center.x, center.y)
        canvas.rotate((time * 70f) % 360f)
        canvas.translate(-center.x, -center.y)
        drawRect(
            brush = Brush.sweepGradient(colors + colors.first(), center),
            topLeft = Offset(-size.width, -size.height),
            size = Size(size.width * 3f, size.height * 3f),
            blendMode = BlendMode.SrcIn,
        )
        canvas.restore()
        canvas.restore()
    }
}

/** The eight 1dp offset directions for the silhouette union. */
private val RingDirections = listOf(
    -1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f,
    -1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f,
)

/**
 * The background palette is tuned for large soft blobs;
 * on a 1dp line it would vanish, so keep the hues and
 * raise saturation/value until the line reads.
 */
private fun outlineColors(palette: List<Color>, dark: Boolean): List<Color> {
    if (dark) return palette.map { it.copy(alpha = 1f) }
    val hsv = FloatArray(3)
    return palette.map { color ->
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = (hsv[1] * 2.2f).coerceIn(0.35f, 0.9f)
        hsv[2] = (hsv[2] * 0.9f).coerceIn(0.55f, 1f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
}

private val SineEaseInOut = Easing { fraction ->
    ((1f - cos(fraction * PI)) / 2f).toFloat()
}
