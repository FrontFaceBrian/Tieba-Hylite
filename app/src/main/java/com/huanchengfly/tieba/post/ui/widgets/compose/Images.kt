package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import android.graphics.Color
import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.Depth
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.stateimage.ThumbnailMemoryCacheStateImage
import com.github.panpf.sketch.transform.MaskTransformation
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.PhotoViewPageDestination
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity.Companion.EXTRA_PHOTO_VIEW_DATA
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.NetworkUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

fun shouldLoadImage(context: Context, skipNetworkCheck: Boolean): Boolean {
    val imageLoadSettings =
        context.appPreferences.imageLoadType?.toIntOrNull() ?: ImageUtil.SETTINGS_SMART_ORIGIN
    return skipNetworkCheck
            || imageLoadSettings == ImageUtil.SETTINGS_SMART_ORIGIN
            || imageLoadSettings == ImageUtil.SETTINGS_ALL_ORIGIN
            || (imageLoadSettings == ImageUtil.SETTINGS_SMART_LOAD && NetworkUtil.isWifiConnected(
        context
    ))
}

@Composable
private fun PreviewImage(
    imageUri: String,
    show: Boolean,
    layoutSizeProvider: () -> IntSize,
    layoutOffsetProvider: () -> Offset,
    imageAspectRatioProvider: () -> Float,
    originImageUri: String? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var showFullScreenLayout by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            showFullScreenLayout = true
            showPreview = true
        } else {
            showPreview = false
        }
    }

    val windowWidthSizeClass = LocalWindowSizeClass.current.widthSizeClass
    val widthFraction = remember(windowWidthSizeClass) {
        when (windowWidthSizeClass) {
            WindowWidthSizeClass.Compact -> 0.8f
            WindowWidthSizeClass.Medium -> 0.6f
            else -> 0.4f
        }
    }
    val imageAspectRatio = imageAspectRatioProvider()
    // Phase 692: size/centre against the current window, not
    // the full display -- in a freeform small window the old
    // EXACT_SCREEN_* basis made the long-press preview wider
    // than the window and centred on the display, i.e.
    // visibly misaligned. Tall images also cap at 80% of the
    // window height (small windows are short too).
    val windowSize = LocalWindowInfo.current.containerSize
    val previewImageWidthPx = remember(widthFraction, windowSize, imageAspectRatio) {
        var w = windowSize.width * widthFraction
        if (imageAspectRatio > 0f && w * imageAspectRatio > windowSize.height * 0.8f) {
            w = windowSize.height * 0.8f / imageAspectRatio
        }
        w
    }
    val previewImageHeightPx = remember(imageAspectRatio, previewImageWidthPx) {
        previewImageWidthPx * imageAspectRatio
    }
    val previewImageWidthDp = remember(previewImageWidthPx, density) {
        with(density) { previewImageWidthPx.toDp() }
    }
    val previewImageHeightDp = remember(previewImageHeightPx, density) {
        with(density) { previewImageHeightPx.toDp() }
    }

    val screenCenterX = windowSize.width / 2
    val screenCenterY = windowSize.height / 2
    // Phase 720: systemBars top (incl. freeform
    // caption bar), not statusBars -- the preview
    // centring offset must count the caption bar
    // in a small window too.
    val statusBarHeight = WindowInsets.systemBars.getTop(density)

    if (showFullScreenLayout) {
        val animProgress = remember { Animatable(0f) }

        LaunchedEffect(showPreview) {
            animProgress.animateTo(
                if (showPreview) 1f else 0f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMedium,
                )
            )
            if (!showPreview) {
                showFullScreenLayout = false
            }
        }

        FullScreen {
            val (layoutWidthPx, layoutHeightPx) = layoutSizeProvider()
            val layoutWidthDp = remember(layoutWidthPx, density) {
                with(density) { layoutWidthPx.toDp() }
            }
            val layoutHeightDp = remember(layoutHeightPx, density) {
                with(density) { layoutHeightPx.toDp() }
            }

            val request = remember(imageUri) {
                DisplayRequest(context, imageUri)
            }

            val originRequest = remember(imageUri, originImageUri) {
                DisplayRequest(context, originImageUri ?: imageUri) {
                    placeholder(ThumbnailMemoryCacheStateImage(imageUri))
                    crossfade(fadeStart = false)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(
                            lerp(layoutWidthDp, previewImageWidthDp, animProgress.value)
                        )
                        .height(
                            lerp(layoutHeightDp, previewImageHeightDp, animProgress.value)
                        )
                        .absoluteOffset {
                            val layoutOffset = layoutOffsetProvider()
                            val currentLayoutWidthPx = lerp(
                                layoutWidthPx.toFloat(),
                                previewImageWidthPx,
                                animProgress.value
                            )
                            val currentLayoutHeightPx = lerp(
                                layoutHeightPx.toFloat(),
                                previewImageHeightPx,
                                animProgress.value
                            )
                            IntOffset(
                                lerp(
                                    layoutOffset.x - (screenCenterX - currentLayoutWidthPx / 2),
                                    0f,
                                    animProgress.value
                                ).toInt(),
                                lerp(
                                    layoutOffset.y - (screenCenterY - currentLayoutHeightPx / 2 + statusBarHeight / 2),
                                    0f,
                                    animProgress.value
                                ).toInt()
                            )
                        }
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    AsyncImage(
                        request = request,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    if (originImageUri != null && animProgress.value >= 1f) {
                        AsyncImage(
                            request = originRequest,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NetworkImage(
    imageUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    photoViewData: PhotoViewData? = null,
    contentScale: ContentScale = ContentScale.Fit,
    skipNetworkCheck: Boolean = false,
    enablePreview: Boolean = false,
    // Phase 773/774: non-null only for post/comment
    // images -- binds this image as the component-
    // expansion source and routes the tap into the nav
    // photo viewer. Null (avatar, private chat, feed
    // card media, ...) keeps the PhotoViewActivity path.
    photoExpandSource: String? = null,
    photoCornerRadius: Dp = 0.dp,
) {
    val context = LocalContext.current
    val navigator =
        if (photoExpandSource != null) LocalNavigator.current else null
    // Bound route and pushed route are this one value, so
    // they are equal by construction (766 lesson).
    val photoRoute = remember(photoViewData, photoExpandSource, imageUri) {
        if (photoViewData != null && photoExpandSource != null) {
            PhotoViewPageDestination(
                data = photoViewData,
                expandSource = photoExpandSource,
                placeholderUrl = imageUri,
            )
        } else {
            null
        }
    }

    var shouldLoad by remember { mutableStateOf(shouldLoadImage(context, skipNetworkCheck)) }
    val enableClick = remember(photoViewData, shouldLoad) { photoViewData != null || !shouldLoad }

    val colorMask =
        if (ExtendedTheme.colors.isNightMode && context.appPreferences.imageDarkenWhenNightMode) {
            MaskTransformation(Color.parseColor("#99000000"))
        } else null

    var layoutSize by remember { mutableStateOf(IntSize.Zero) }

    var layoutOffset by remember { mutableStateOf(Offset.Zero) }

    val request = remember(imageUri, shouldLoad, colorMask) {
        DisplayRequest(context, imageUri) {
            placeholder(ThumbnailMemoryCacheStateImage())
            crossfade(fadeStart = false)
            if (!shouldLoad) {
                depth(Depth.LOCAL)
            }
            if (colorMask != null) {
                transformations(colorMask)
            }
        }
    }

    val state = rememberAsyncImageState()
    val imageAspectRatio by remember {
        derivedStateOf {
            with(state.result) {
                if (this is DisplayResult.Success) imageInfo.height.toFloat() / imageInfo.width
                else 0f
            }
        }
    }

    var isLongPressing by remember { mutableStateOf(false) }

    if (enablePreview) {
        PreviewImage(
            imageUri = imageUri,
            show = isLongPressing,
            layoutSizeProvider = { layoutSize },
            layoutOffsetProvider = { layoutOffset },
            imageAspectRatioProvider = { imageAspectRatio },
            originImageUri = photoViewData?.data?.originUrl
        )
    }

    Box(
        modifier = Modifier
            .pointerInput(enableClick) {
                if (enableClick) {
                    detectTapGestures(
                        onLongPress = {
                            isLongPressing = true
                        },
                        onPress = {
                            tryAwaitRelease()
                            isLongPressing = false
                        },
                        onTap = {
                            if (!shouldLoad) {
                                shouldLoad = true
                            } else if (photoRoute != null && navigator != null) {
                                navigator.navigate(photoRoute)
                            } else if (photoViewData != null) {
                                context.goToActivity<PhotoViewActivity> {
                                    putExtra(
                                        EXTRA_PHOTO_VIEW_DATA,
                                        photoViewData
                                    )
                                }
                            }
                        }
                    )
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress { change, dragAmount ->
                    Log.i("NetworkImage", "dragAmount: $dragAmount")
                }
            }
            .then(modifier)
            .then(
                if (photoRoute != null && photoExpandSource != null) {
                    Modifier.navTransitionSource(
                        route = photoRoute,
                        cornerRadius = photoCornerRadius,
                        containerColor =
                            androidx.compose.ui.graphics.Color.Black,
                        sourceKey = photoExpandSource,
                    )
                } else {
                    Modifier
                }
            )
    ) {
        AsyncImage(
            request = request,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    layoutSize = it
                }
                .onGloballyPositioned {
                    layoutOffset = it.positionInWindow()
                },
            contentDescription = contentDescription,
            contentScale = contentScale,
            state = state,
        )
    }
}

@Composable
fun NetworkImage(
    imageUriProvider: () -> String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    photoViewDataProvider: (() -> PhotoViewData)? = null,
    contentScale: ContentScale = ContentScale.Fit,
    skipNetworkCheck: Boolean = false,
    enablePreview: Boolean = false,
    photoExpandSource: String? = null,
    photoCornerRadius: Dp = 0.dp,
) {
    val imageUri by rememberUpdatedState(newValue = imageUriProvider())
    val photoViewData by rememberUpdatedState(newValue = photoViewDataProvider?.invoke())

    NetworkImage(
        imageUri = imageUri,
        contentDescription = contentDescription,
        modifier = modifier,
        photoViewData = photoViewData,
        contentScale = contentScale,
        skipNetworkCheck = skipNetworkCheck,
        enablePreview = enablePreview,
        photoExpandSource = photoExpandSource,
        photoCornerRadius = photoCornerRadius
    )
}