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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.DpSize
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import java.io.File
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
    // Phase 339: persisted in appPreferences (seeded
    // here, written through at every assignment below)
    // instead of rememberSaveable, which did not
    // survive navigating back out of About and
    // re-entering: a finished APK was downloaded again,
    // and leaving mid-download then re-tapping could
    // enqueue a second DownloadManager request to the
    // same file. The finished APK stays installable
    // without downloading it again (e.g. after granting
    // unknown-sources permission in system settings and
    // coming back); "downloaded" is derived from
    // downloadedVersion being non-empty.
    var downloadId by remember {
        mutableStateOf(context.appPreferences.updateDownloadId)
    }
    var downloadProgress by remember { mutableIntStateOf(-1) }
    // Phase 335: which version the downloaded APK is.
    // The file survives installing it, so a bare
    // "downloaded" flag would offer the old APK again
    // when the next release appears; only offer
    // install when it matches the available version.
    // This also lets the flag survive re-checking for
    // updates (dismissing the sheet and checking again
    // used to clear it and re-download the same APK).
    var downloadedVersion by remember {
        mutableStateOf(
            context.appPreferences.updateDownloadedVersion ?: ""
        )
    }
    var downloadingVersion by remember {
        mutableStateOf(
            context.appPreferences.updateDownloadingVersion ?: ""
        )
    }
    LaunchedEffect(downloadId) {
        if (downloadId < 0) return@LaunchedEffect
        val dm = context.getSystemService(
            Context.DOWNLOAD_SERVICE
        ) as DownloadManager
        while (true) {
            val cursor = dm.query(
                DownloadManager.Query().setFilterById(downloadId)
            )
            var done = false
            if (cursor == null || !cursor.moveToFirst()) {
                // Download row gone (cleared from the
                // system Downloads UI): stop polling
                // instead of looping forever.
                cursor?.close()
                downloadId = -1L
                context.appPreferences.updateDownloadId = -1L
                downloadProgress = -1
                downloadingVersion = ""
                context.appPreferences.updateDownloadingVersion = ""
                context.toastShort(
                    R.string.toast_check_update_failed
                )
                break
            }
            cursor.use {
                val status = it.getInt(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_STATUS
                    )
                )
                val soFar = it.getLong(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                    )
                )
                val total = it.getLong(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_TOTAL_SIZE_BYTES
                    )
                )
                if (total > 0) {
                    downloadProgress =
                        (soFar * 100 / total).toInt()
                }
                if (status ==
                    DownloadManager.STATUS_SUCCESSFUL
                ) {
                    done = true
                    if (downloadingVersion.isNotEmpty()) {
                        downloadedVersion = downloadingVersion
                        context.appPreferences
                            .updateDownloadedVersion =
                            downloadingVersion
                        downloadingVersion = ""
                        context.appPreferences
                            .updateDownloadingVersion = ""
                    }
                    // Phase 339: the persisted id can be
                    // reconciled on a later visit to About,
                    // possibly after that version was
                    // already installed (e.g. via the
                    // download notification); only pop the
                    // installer for a version newer than
                    // the running one, and drop stale
                    // downloaded state otherwise. A missing
                    // file (installUpdateApk false) also
                    // clears it so the button offers a
                    // fresh download.
                    if (isNewerVersion(
                            downloadedVersion,
                            BuildConfig.VERSION_NAME
                                .substringBefore('+'),
                        )
                    ) {
                        if (!installUpdateApk(context)) {
                            downloadedVersion = ""
                            context.appPreferences
                                .updateDownloadedVersion = ""
                        }
                    } else {
                        downloadedVersion = ""
                        context.appPreferences
                            .updateDownloadedVersion = ""
                    }
                } else if (status ==
                    DownloadManager.STATUS_FAILED
                ) {
                    done = true
                    downloadingVersion = ""
                    context.appPreferences
                        .updateDownloadingVersion = ""
                    context.toastShort(
                        R.string.toast_check_update_failed
                    )
                }
            }
            if (done) {
                downloadId = -1L
                context.appPreferences.updateDownloadId = -1L
                downloadProgress = -1
                break
            }
            delay(500)
        }
    }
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
            MiuixScaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { _ ->
                GlassBottomSheet(
                    show = true,
                    renderInRootScaffold = false,
                    onDismissRequest = {
                        updateInfo = null
                        latestInfo = null
                        updateChecking = false
                    },
                    backdrop = dualBackdrops.miuix,
                    insideMargin = DpSize(16.dp, 12.dp),
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp),
                    ) {
                        Text(
                            text = "v" + version,
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        if (body.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = body,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme
                                    .onSurfaceVariantSummary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        val canInstallDownloaded =
                            downloadedVersion.isNotEmpty() &&
                                downloadUrl != null &&
                                downloadedVersion == version &&
                                updateApkFile(context)
                                    .let { it.exists() && it.length() > 0 }
                        Button(
                            onClick = {
                                if (canInstallDownloaded &&
                                    downloadId < 0
                                ) {
                                    if (!installUpdateApk(context)) {
                                        // File vanished (cleaned
                                        // up externally): reset so
                                        // the button offers a fresh
                                        // download instead of doing
                                        // nothing.
                                        downloadedVersion = ""
                                        context.appPreferences
                                            .updateDownloadedVersion = ""
                                        context.toastShort(
                                            R.string.toast_check_update_failed
                                        )
                                    }
                                } else if (downloadUrl != null &&
                                    downloadId < 0
                                ) {
                                    downloadingVersion = version
                                    context.appPreferences
                                        .updateDownloadingVersion =
                                        version
                                    downloadedVersion = ""
                                    context.appPreferences
                                        .updateDownloadedVersion = ""
                                    downloadId = startUpdateDownload(
                                        context,
                                        downloadUrl,
                                    )
                                    context.appPreferences
                                        .updateDownloadId = downloadId
                                    if (downloadId < 0) {
                                        downloadingVersion = ""
                                        context.appPreferences
                                            .updateDownloadingVersion =
                                            ""
                                        openUpdateInBrowser(
                                            context,
                                            downloadUrl,
                                        )
                                    }
                                }
                            },
                            enabled = downloadUrl != null &&
                                downloadId < 0,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = when {
                                    downloadId >= 0 &&
                                        downloadProgress >= 0 ->
                                        "下载中 $downloadProgress%"
                                    downloadId >= 0 -> "下载中…"
                                    updateChecking -> "检查中…"
                                    canInstallDownloaded -> "安装更新"
                                    downloadUrl != null -> "下载更新"
                                    else -> "暂无更新"
                                },
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    }
                }
            }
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

/** Phase 168: manual update check against this fork's GitHub releases. */
private sealed interface UpdateResult {
    data class Available(
        val version: String,
        val url: String,
        val apkUrl: String?,
        val body: String,
    ) : UpdateResult
    data class Latest(
        val version: String,
        val body: String,
    ) : UpdateResult
    data object None : UpdateResult
    data object Failed : UpdateResult
}

private suspend fun fetchLatestRelease(): UpdateResult =
    withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/repos/FrontFaceBrian/Tieba-Hylite/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()
            com.huanchengfly.tieba.post.utils.HttpClients.shared.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> UpdateResult.None
                    !response.isSuccessful -> UpdateResult.Failed
                    else -> {
                        val json = JSONObject(response.body?.string().orEmpty())
                        val tag = json.optString("tag_name").removePrefix("v")
                        val url = json.optString("html_url")
                        // Phase 212: grab the APK asset
                        // too -- the update action downloads
                        // it directly instead of landing on
                        // the release page.
                        val assets = json.optJSONArray("assets")
                        var apkUrl: String? = null
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val asset = assets.optJSONObject(i) ?: continue
                                if (asset.optString("name").endsWith(".apk")) {
                                    apkUrl = asset.optString("browser_download_url")
                                        .takeIf { it.isNotEmpty() }
                                    break
                                }
                            }
                        }
                        val local = BuildConfig.VERSION_NAME.substringBefore('+')
                        if (tag.isNotEmpty() && isNewerVersion(tag, local)) {
                            UpdateResult.Available(
                                tag,
                                url,
                                apkUrl,
                                json.optString("body"),
                            )
                        } else {
                            UpdateResult.Latest(
                                tag.ifEmpty { local },
                                json.optString("body"),
                            )
                        }
                    }
                }
            }
        }.getOrElse { UpdateResult.Failed }
    }

private fun openUpdateInBrowser(context: android.content.Context, url: String) {
    val intent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse(url),
    )
    try {
        context.startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        context.toastShort(R.string.toast_check_update_failed)
    }
}

private fun updateApkFile(context: Context): File = File(
    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
    "TiebaHylite-update.apk",
)

private fun startUpdateDownload(
    context: Context,
    url: String,
): Long = runCatching {
    val file = updateApkFile(context)
    if (file.exists()) file.delete()
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("贴吧Hylite 更新")
        .setNotificationVisibility(
            DownloadManager.Request.VISIBILITY_VISIBLE
        )
        .setDestinationInExternalFilesDir(
            context,
            Environment.DIRECTORY_DOWNLOADS,
            "TiebaHylite-update.apk",
        )
    val dm = context.getSystemService(
        Context.DOWNLOAD_SERVICE
    ) as DownloadManager
    dm.enqueue(request)
}.getOrDefault(-1L)

/**
 * Returns false only when there is no APK to install;
 * sending the user to the unknown-sources settings
 * still counts as handled (the downloaded flag stays
 * set so they can tap install again on return).
 */
private fun installUpdateApk(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName),
                )
            )
        }
        return true
    }
    val file = updateApkFile(context)
    if (!file.exists() || file.length() == 0L) return false
    val uri = FileProvider.getUriForFile(
        context,
        context.packageName + ".share.FileProvider",
        file,
    )
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    uri,
                    "application/vnd.android.package-archive",
                )
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
        )
    }
    return true
}

private fun isNewerVersion(remote: String, local: String): Boolean {
    // Segments may carry a letter suffix (1.1.5b is a revision after
    // 1.1.5): compare the numeric part first, then the suffix, where
    // no suffix sorts before any letter. Plain toIntOrNull would turn
    // "5b" into 0 and rank 1.1.5b below 1.1.5.
    fun parts(version: String): List<Pair<Int, String>> =
        version.split('.').map { segment ->
            val number = segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            val suffix = segment.dropWhile { it.isDigit() }
            number to suffix
        }
    val remoteParts = parts(remote)
    val localParts = parts(local)
    for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
        val (rNumber, rSuffix) = remoteParts.getOrElse(i) { 0 to "" }
        val (lNumber, lSuffix) = localParts.getOrElse(i) { 0 to "" }
        if (rNumber != lNumber) return rNumber > lNumber
        if (rSuffix != lSuffix) return rSuffix > lSuffix
    }
    return false
}
