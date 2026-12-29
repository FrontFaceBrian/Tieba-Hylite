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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.LoadState
import com.github.panpf.zoomimage.SketchZoomAsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivityWithParcelable
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.download
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassIconButton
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
 */
class PhotoViewActivity : BaseComposeActivityWithParcelable<PhotoViewData>() {
    private val viewModel: PhotoViewViewModel by viewModels()

    override val dataExtraKey: String = EXTRA_PHOTO_VIEW_DATA

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content(data: PhotoViewData) {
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
                        onClick = { finish() },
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
                AnimatedVisibility(
                    visible = chromeVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp),
                ) {
                    val index = pagerState.currentPage
                    GlassFloatingToolbar(
                        backdrop = chromeBackdrop,
                        material = PhotoGlassMaterial,
                        fill = Color.Black.copy(alpha = 0.45f),
                        outSidePadding = PaddingValues(0.dp),
                    ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (totalAmount > 1) {
                            val picIndex = items[index].overallIndex
                            Text(
                                text = "$picIndex / $totalAmount",
                                color = Color.White,
                                style = MiuixTheme.textStyles.body2,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        // Phase 724: 查看原图 entry, only
                        // when a distinct big image is
                        // showing; after the tap it becomes
                        // a muted 原图 label. Share/download
                        // always use the original already.
                        val currentItem = items[index]
                        val currentBigUrl = currentItem.url?.takeIf {
                            it.isNotBlank() && it != currentItem.originUrl
                        }
                        if (currentBigUrl != null) {
                            val currentKey =
                                "${currentItem.picId}_${currentItem.postId}"
                            if (currentKey in originLoadedKeys) {
                                Text(
                                    text = stringResource(
                                        id = R.string.origin_image
                                    ),
                                    color = Color.White.copy(alpha = 0.6f),
                                    style = MiuixTheme.textStyles.body2,
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 8.dp,
                                    ),
                                )
                            } else {
                                Text(
                                    text = stringResource(
                                        id = R.string.view_origin_image
                                    ),
                                    color = Color.White,
                                    style = MiuixTheme.textStyles.body2,
                                    modifier = Modifier
                                        .clickable {
                                            originLoadedKeys =
                                                originLoadedKeys + currentKey
                                        }
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 8.dp,
                                        ),
                                )
                            }
                        }
                        IconButton(onClick = {
                            ImageUtil.download(
                                this@PhotoViewActivity,
                                items[index].originUrl,
                                true
                            ) { uri: Uri ->
                                val chooser = Intent(Intent.ACTION_SEND).apply {
                                    type = Intent.normalizeMimeType("image/jpeg")
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    } else {
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                    }
                                }.let {
                                    Intent.createChooser(
                                        it,
                                        getString(R.string.title_share_pic)
                                    )
                                }
                                runCatching {
                                    startActivity(chooser)
                                }
                            }
                        }) {
                            Icon(
                                imageVector = AppIcons.ShareIcon,
                                contentDescription = stringResource(id = R.string.title_share_pic),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = {
                            ImageUtil.download(
                                this@PhotoViewActivity,
                                items[index].originUrl
                            )
                        }) {
                            Icon(
                                imageVector = AppIcons.DownloadIcon,
                                contentDescription = stringResource(id = R.string.desc_download_pic),
                                tint = Color.White,
                            )
                        }
                    }
                    }
                }
            }
        }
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
