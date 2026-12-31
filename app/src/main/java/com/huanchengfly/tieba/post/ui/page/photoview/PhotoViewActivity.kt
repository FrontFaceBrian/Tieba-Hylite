package com.huanchengfly.tieba.post.ui.page.photoview

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.stateimage.ThumbnailMemoryCacheStateImage
import com.github.panpf.sketch.request.LoadState
import com.github.panpf.zoomimage.SketchZoomAsyncImage
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import com.huanchengfly.tieba.post.arch.BaseComposeActivityWithParcelable
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.download
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassActionBar
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.utils.AppLog

/**
 * Phase 723: dark glass material for the photo chrome.
 * The stock components sample the image behind them, so
 * a light stock material over a white long image washed
 * the white icons out completely (user feedback). The
 * first layer is a 45% black SrcOver scrim over the
 * blurred backdrop, which caps the sampled luminance
 * and keeps white icons/text readable on any image;
 * the soft-light layer keeps a hint of glass sheen.
 * Components are stock Miuix; only this material's
 * layer values are house-tuned.
 */
private val PhotoGlassMaterial = GlassMaterial(
    blurRadius = 20.dp,
    first = GlassColorLayer(
        Color.Black.copy(alpha = 0.45f),
        GlassColorBlendMode.SrcOver,
    ),
    second = GlassColorLayer(
        Color.White.copy(alpha = 0.20f),
        GlassColorBlendMode.SoftLight,
    ),
)

@Composable
private fun ViewPhoto(
    imageUri: String,
    modifier: Modifier = Modifier,
    placeholderUri: String? = null,
    onTap: (offset: Offset) -> Unit = {},
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val state = rememberAsyncImageState()
        val progress by remember {
            derivedStateOf {
                (state.progress?.completedLength?.toFloat() ?: 0f) / (state.progress?.totalLength
                    ?: 1)
            }
        }
        val showProgress by remember {
            derivedStateOf {
                state.loadState is LoadState.Started
            }
        }
        // Phase 774: thumbnail placeholder under the zoom
        // image while the big/original tier loads, so the
        // expansion reveal does not drop to black once the
        // source snapshot is covered. Same memory-cache
        // thumbnail the long-press preview uses
        // (PreviewImage); hidden once the real image lands.
        val imageLoaded by remember {
            derivedStateOf { state.result is DisplayResult.Success }
        }
        if (!placeholderUri.isNullOrBlank() && !imageLoaded) {
            val context = LocalContext.current
            val placeholderRequest = remember(placeholderUri) {
                DisplayRequest(context, placeholderUri) {
                    placeholder(
                        ThumbnailMemoryCacheStateImage(placeholderUri)
                    )
                    crossfade(fadeStart = false)
                }
            }
            AsyncImage(
                request = placeholderRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
        SketchZoomAsyncImage(
            imageUri = imageUri,
            contentDescription = stringResource(id = R.string.desc_image),
            modifier = Modifier.fillMaxSize(),
            onTap = onTap,
            imageState = state,
        )
        if (showProgress) {
            // Phase 280: Miuix stock spinner, same as the
            // rest of the app, with the percent under it.
            // Phase 723: stock GlassCard container (it
            // does not sample the backdrop, so it is safe
            // inside the recorded pager) with a dark fill
            // for white-image legibility; the spinner was
            // already the stock InfiniteProgressIndicator.
            GlassCard(
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(
                    horizontal = 20.dp,
                    vertical = 16.dp,
                ),
                colors = CardDefaults.defaultColors(
                    color = Color.Black.copy(alpha = 0.45f),
                ),
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    InfiniteProgressIndicator()
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        color = Color.White,
                        style = MiuixTheme.textStyles.footnote1
                    )
                }
            }
        }
    }
}

/**
 * Phase 280: image viewer rebuilt with Miuix components --
 * floating translucent capsules for close (top start) and
 * index/share/download (bottom center), tap toggles the
 * chrome. Pager, zoom, paging loads and share/download
 * behaviour are unchanged.
 *
 * Phase 723: the hand-rolled white-14% capsules are gone.
 * Close is the stock GlassIconButton and the bottom
 * index/share/download capsule is the stock
 * GlassFloatingToolbar (inner share/download are stock
 * basic IconButtons, count is stock Text), all sampling
 * the recorded pager as siblings outside it -- never
 * inside the layer they sample. Dark PhotoGlassMaterial
 * (house-tuned layers on stock components) keeps the
 * white content readable over white images; performance
 * mode passes backdrop = null with the same dark fill,
 * matching the thread-page capsule pattern.
 *
 * Phase 746: bottom capsule is the stock rc07
 * GlassActionBar (查看原图/分享/下载 as labelled items,
 * stock visible fade/slide, stock bottom insets); the
 * page index is not an action, so it stays a small dark
 * GlassCard pill above the bar. PhotoGlassMaterial is
 * kept for white-image legibility; performance mode has
 * no fill parameter to darken, so content falls back to
 * the theme onBackground over the stock surface fill.
 */
class PhotoViewActivity : BaseComposeActivityWithParcelable<PhotoViewData>() {
    private val viewModel: PhotoViewViewModel by viewModels()

    override val dataExtraKey: String = EXTRA_PHOTO_VIEW_DATA

    @Composable
    override fun Content(data: PhotoViewData) {
        PhotoViewContent(
            data = data,
            viewModel = viewModel,
            placeholderUrl =
                data.picItems.getOrNull(data.index)?.url ?: "",
            onClose = { finish() },
        )
    }

    // Phase 721: status bar and navigation bar stay
    // visible (user: neither needs hiding). The old
    // onCreateContent hid both with no restore, so the
    // three-button bar / gesture pill vanished and the
    // first bottom swipe was eaten by the system just
    // to reveal the bar -- exiting took two swipes.
    // BaseComposeActivity only styles the bars
    // transparent, so dropping the override is enough.

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        return try {
            super.dispatchTouchEvent(ev)
        } catch (e: RuntimeException) {
            AppLog.e("PhotoViewActivity", e)
            true
        }
    }

    companion object {
        const val EXTRA_PHOTO_VIEW_DATA = "photo_view_data"
    }
}

/**
 * Phase 773: photo viewer as a miuix-nav destination, so
 * post/comment images can component-expand into it (774
 * binds the source). The Activity above stays as the
 * rollback / non-post entry (avatar, private chat,
 * feed-card placeholder keep the old behaviour). The
 * entry provides its own ViewModelStore, so the plain
 * no-arg [PhotoViewViewModel] resolves via the default
 * factory, same as `by viewModels()` in the Activity.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewPage(
    data: PhotoViewData,
    placeholderUrl: String,
    navigator: DestinationsNavigator,
    viewModel: PhotoViewViewModel = viewModel(),
) {
    PhotoViewContent(
        data = data,
        viewModel = viewModel,
        placeholderUrl = placeholderUrl,
        onClose = { navigator.navigateUp() },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoViewContent(
    data: PhotoViewData,
    viewModel: PhotoViewViewModel,
    placeholderUrl: String,
    onClose: () -> Unit,
) {
        val context = LocalContext.current
        val activity = remember(context) { context.findActivity() }
        val placeholderPicId = remember(data) {
            data.data?.picId
                ?: data.picItems.getOrNull(data.index)?.picId
        }
        LazyLoad(loaded = viewModel.initialized) {
            viewModel.send(PhotoViewUiIntent.Init(data))
            viewModel.initialized = true
        }
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val items by remember { derivedStateOf { uiState.data } }
        val initialIndex by remember { derivedStateOf { uiState.initialIndex } }
        val totalAmount by remember { derivedStateOf { uiState.totalAmount } }
        val hasPrev by remember { derivedStateOf { uiState.hasPrev } }
        val hasNext by remember { derivedStateOf { uiState.hasNext } }
        val loadPicPageData by remember { derivedStateOf { uiState.loadPicPageData } }
        val loaded by remember { derivedStateOf { uiState.data.isNotEmpty() } }
        var chromeVisible by remember { mutableStateOf(true) }
        // Phase 724: two-tier loading. Items whose
        // server payload carries a big image distinct
        // from the original (showOriginalBtn, mapped
        // to PhotoViewItem.url) open on the big image;
        // tapping 查看原图 in the bottom capsule adds
        // the item here and swaps in the original.
        // No big image (url null/blank/equal) falls
        // back to the original directly, no button.
        var originLoadedKeys by remember {
            mutableStateOf<Set<String>>(emptySet())
        }
        val performanceMode = rememberGlassPerformanceMode()
        val photoBackdrop = rememberLayerBackdrop {
            drawRect(Color.Black)
        }
        val chromeBackdrop = if (performanceMode) null else photoBackdrop

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (loaded) {
                val pageCount by remember { derivedStateOf { items.size } }

                val pagerState = rememberPagerState(initialPage = initialIndex) { pageCount }

                LaunchedEffect(initialIndex) {
                    if (pagerState.currentPage != initialIndex) pagerState.scrollToPage(initialIndex)
                }

                LaunchedEffect(pagerState.currentPage, pageCount, loadPicPageData) {
                    loadPicPageData?.let {
                        val item = items[pagerState.currentPage]
                        if (pagerState.currentPage == 0 && hasPrev) {
                            viewModel.send(
                                PhotoViewUiIntent.LoadPrev(
                                    item.picId,
                                    item.overallIndex,
                                    it
                                )
                            )
                        } else if (pagerState.currentPage == pageCount - 1 && hasNext) {
                            viewModel.send(
                                PhotoViewUiIntent.LoadMore(
                                    item.picId,
                                    item.overallIndex,
                                    it
                                )
                            )
                        }
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    key = { "${items[it].picId}_${items[it].postId}" },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (performanceMode) {
                                Modifier
                            } else {
                                Modifier.layerBackdrop(photoBackdrop)
                            }
                        ),
                ) {
                    val item = items[it]
                    val bigUrl = item.url?.takeIf {
                        it.isNotBlank() && it != item.originUrl
                    }
                    val showOrigin = bigUrl == null ||
                        "${item.picId}_${item.postId}" in originLoadedKeys
                    ViewPhoto(
                        placeholderUri = if (
                            item.picId == placeholderPicId
                        ) {
                            placeholderUrl
                        } else {
                            null
                        },
                        imageUri = if (showOrigin) {
                            item.originUrl
                        } else {
                            bigUrl ?: item.originUrl
                        },
                        modifier = Modifier.fillMaxSize(),
                        onTap = {
                            chromeVisible = !chromeVisible
                        },
                    )
                }
                AnimatedVisibility(
                    visible = chromeVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        // Phase 720: systemBars top, not
                        // statusBars (small-window caption).
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(WindowInsetsSides.Top)
                        )
                        .padding(16.dp),
                ) {
                    GlassIconButton(
                        onClick = onClose,
                        backdrop = chromeBackdrop,
                        material = PhotoGlassMaterial,
                        fill = Color.Black.copy(alpha = 0.45f),
                    ) {
                        Icon(
                            imageVector = AppIcons.CloseIcon,
                            contentDescription = stringResource(id = R.string.button_cancel),
                            tint = Color.White,
                        )
                    }
                }
                // Phase 746: stock rc07 GlassActionBar
                // replaces the 723 GlassFloatingToolbar
                // capsule. 查看原图/分享/下载 are labelled
                // items (equal slots, stock press capsule,
                // stock visible fade/slide/blur and bottom
                // insets); the page index is not an action,
                // so it stays a small dark pill above.
                // Sibling outside the recorded pager, same
                // sampling contract as 723. Tap-to-toggle
                // still drives chromeVisible; the bar's
                // own press guard swallows taps on its
                // footprint while hidden, so re-showing
                // needs a tap outside the capsule area.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val index = pagerState.currentPage
                    val currentItem = items[index]
                    // Phase 724: 查看原图 entry, only
                    // when a distinct big image is
                    // showing; after the tap the item
                    // label becomes 原图 and tapping it
                    // again is a no-op. No distinct big
                    // image means already on the
                    // original, so no entry at all.
                    // Share/download always use the
                    // original already.
                    val currentBigUrl = currentItem.url?.takeIf {
                        it.isNotBlank() && it != currentItem.originUrl
                    }
                    val currentKey =
                        "${currentItem.picId}_${currentItem.postId}"
                    val originLoaded = currentBigUrl != null &&
                        currentKey in originLoadedKeys
                    AnimatedVisibility(
                        visible = chromeVisible && totalAmount > 1,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                        ) {
                            GlassCard(
                                cornerRadius = 20.dp,
                                insideMargin = PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 6.dp,
                                ),
                                colors = CardDefaults.defaultColors(
                                    color = Color.Black
                                        .copy(alpha = 0.45f),
                                ),
                            ) {
                                Text(
                                    text = "${currentItem.overallIndex}" +
                                        " / $totalAmount",
                                    color = Color.White,
                                    style = MiuixTheme
                                        .textStyles.body2,
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                        }
                    }
                    val shareLabel = stringResource(
                        id = R.string.title_share_pic
                    )
                    val downloadLabel = stringResource(
                        id = R.string.desc_download_pic
                    )
                    val originLabel = stringResource(
                        id = if (originLoaded) {
                            R.string.origin_image
                        } else {
                            R.string.view_origin_image
                        }
                    )
                    val actionItems = buildList {
                        if (currentBigUrl != null) {
                            add(
                                GlassNavigationItem(
                                    icon = AppIcons.ImageIcon,
                                    label = originLabel,
                                    contentDescription = originLabel,
                                )
                            )
                        }
                        add(
                            GlassNavigationItem(
                                icon = AppIcons.ShareIcon,
                                label = shareLabel,
                                contentDescription = shareLabel,
                            )
                        )
                        add(
                            GlassNavigationItem(
                                icon = AppIcons.DownloadIcon,
                                label = downloadLabel,
                                contentDescription = downloadLabel,
                            )
                        )
                    }
                    GlassActionBar(
                        items = actionItems,
                        onAction = { actionIndex ->
                            val offset =
                                if (currentBigUrl != null) 1 else 0
                            when (actionIndex - offset) {
                                -1 -> if (!originLoaded) {
                                    originLoadedKeys =
                                        originLoadedKeys + currentKey
                                }
                                0 -> ImageUtil.download(
                                    activity ?: context,
                                    items[index].originUrl,
                                    true
                                ) { uri: Uri ->
                                    val chooser = Intent(
                                        Intent.ACTION_SEND
                                    ).apply {
                                        type = Intent
                                            .normalizeMimeType(
                                                "image/jpeg"
                                            )
                                        if (Build.VERSION.SDK_INT >=
                                            Build.VERSION_CODES.N
                                        ) {
                                            putExtra(
                                                Intent.EXTRA_STREAM,
                                                uri
                                            )
                                            addFlags(
                                                Intent
                                                    .FLAG_GRANT_READ_URI_PERMISSION
                                            )
                                        } else {
                                            putExtra(
                                                Intent.EXTRA_STREAM,
                                                uri
                                            )
                                        }
                                    }.let {
                                        Intent.createChooser(
                                            it,
                                            context.getString(
                                                R.string.title_share_pic
                                            )
                                        )
                                    }
                                    runCatching {
                                        (activity ?: context).startActivity(chooser)
                                    }
                                }
                                1 -> ImageUtil.download(
                                    activity ?: context,
                                    items[index].originUrl
                                )
                            }
                        },
                        backdrop = chromeBackdrop,
                        visible = chromeVisible,
                        material = PhotoGlassMaterial,
                        // Performance mode: backdrop is null
                        // and the bar has no fill parameter,
                        // so it falls back to the stock
                        // surfaceContainer fill; white
                        // content would wash out on the
                        // light theme, use onBackground.
                        contentColor = if (performanceMode) {
                            MiuixTheme.colorScheme.onBackground
                        } else {
                            Color.White
                        },
                    )
                }
            }
        }
}
