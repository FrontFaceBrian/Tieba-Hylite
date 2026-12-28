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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.utils.AppLog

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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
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
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val item = items[it]
                    ViewPhoto(
                        imageUri = item.originUrl,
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
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        IconButton(onClick = { finish() }) {
                            Icon(
                                imageVector = AppIcons.CloseIcon,
                                contentDescription = stringResource(id = R.string.button_cancel),
                                tint = Color.White,
                            )
                        }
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
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100))
                            .background(Color.White.copy(alpha = 0.14f))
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
