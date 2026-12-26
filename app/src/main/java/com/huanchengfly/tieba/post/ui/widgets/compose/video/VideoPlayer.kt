package com.huanchengfly.tieba.post.ui.widgets.compose.video

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.getDurationString

internal val LocalVideoPlayerController =
    compositionLocalOf<DefaultVideoPlayerController> { error("VideoPlayerController is not initialized") }

@Composable
fun rememberVideoPlayerController(
    source: VideoPlayerSource? = null,
    thumbnailUrl: String? = null,
    fullScreenModeChangedListener: OnFullScreenModeChangedListener? = null,
    playWhenReady: Boolean = false,
    // Phase 717: seed for the standalone fullscreen
    // page, handed over from the inline player so
    // playback continues where it left off and the
    // surface keeps the real aspect ratio from the
    // first frame instead of the 16:9 default.
    startPositionMs: Long = 0L,
    initialFullScreen: Boolean = false,
    initialVideoWidth: Float = 1920f,
    initialVideoHeight: Float = 1080f,
): VideoPlayerController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val controller = rememberSaveable(
        context, coroutineScope,
        saver = object : Saver<DefaultVideoPlayerController, VideoPlayerState> {
            override fun restore(value: VideoPlayerState): DefaultVideoPlayerController {
                return DefaultVideoPlayerController(
                    context = context,
                    initialState = value.copy(isPlaying = playWhenReady),
                    coroutineScope = coroutineScope,
                    fullScreenModeChangedListener = fullScreenModeChangedListener
                ).apply {
                    source?.let { setSource(it) }
                }
            }

            override fun SaverScope.save(value: DefaultVideoPlayerController): VideoPlayerState {
                return value.currentState { it }
            }
        },
        init = {
            DefaultVideoPlayerController(
                context = context,
                initialState = VideoPlayerState(
                    thumbnailUrl = thumbnailUrl,
                    // The fullscreen page opens on an
                    // already-started video: show the
                    // surface and controls, not the
                    // thumbnail play button.
                    startedPlay = initialFullScreen || playWhenReady,
                    isPlaying = playWhenReady,
                    currentPosition = startPositionMs,
                    videoSize = initialVideoWidth to initialVideoHeight,
                    isFullScreen = initialFullScreen
                ),
                coroutineScope = coroutineScope,
                fullScreenModeChangedListener = fullScreenModeChangedListener
            ).apply {
                source?.let { setSource(it) }
            }
        }
    )
    // Phase 636: rememberSaveable only seeds source and
    // thumbnail at creation. When the data behind an
    // already-composed player is replaced (anchored stub
    // first floor -> full page-1 floor on refresh, 636),
    // the new url/cover must reach the controller or the
    // player keeps the placeholder cover and dead link
    // until something remounts it. Same values are a
    // no-op, so a refresh mid-playback does not restart
    // an unchanged video.
    var appliedSource by remember { mutableStateOf(source) }
    var appliedThumbnail by remember { mutableStateOf(thumbnailUrl) }
    LaunchedEffect(source, thumbnailUrl) {
        if (source != appliedSource) {
            appliedSource = source
            source?.let { controller.setSource(it) }
        }
        if (thumbnailUrl != appliedThumbnail) {
            appliedThumbnail = thumbnailUrl
            controller.setThumbnail(thumbnailUrl)
        }
    }
    return controller
}

@Composable
fun VideoPlayer(
    videoPlayerController: VideoPlayerController,
    modifier: Modifier = Modifier,
    controlsEnabled: Boolean = true,
    gesturesEnabled: Boolean = true,
    backgroundColor: Color = Color.Black
) {
    require(videoPlayerController is DefaultVideoPlayerController) {
        "Use [rememberVideoPlayerController] to create an instance of [VideoPlayerController]"
    }

    SideEffect {
        videoPlayerController.videoPlayerBackgroundColor = backgroundColor.value.toInt()
        videoPlayerController.enableControls(controlsEnabled)
        videoPlayerController.enableGestures(gesturesEnabled)
    }

//    DisposableEffect(Unit) {
//        videoPlayerController.initialize()
//        onDispose {
//            videoPlayerController.release()
//        }
//    }
    LaunchedEffect(Unit) { videoPlayerController.initialize() }

    // Phase 637: pause when the app backgrounds / screen turns
    // off instead of playing on unseen. Phase 717: fullscreen
    // is a separate destination on the same activity and the
    // activity handles orientation configChanges, so entering
    // or leaving it never fires ON_PAUSE and cannot mis-pause.
    val view = LocalView.current
    DisposableEffect(view, videoPlayerController) {
        val owner = view.findViewTreeLifecycleOwner()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                videoPlayerController.pauseIfPlaying()
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    CompositionLocalProvider(
        LocalContentColor provides Color.White,
        LocalVideoPlayerController provides videoPlayerController
    ) {
        val startedPlay by videoPlayerController.collect { startedPlay || playbackState != PlaybackState.IDLE }
        val hasError by videoPlayerController.collect { hasError }
        val aspectRatio by videoPlayerController.collect { videoSize.first / videoSize.second }
        val supportFullScreen =
            remember(videoPlayerController) { videoPlayerController.supportFullScreen() }

        if (supportFullScreen) {
            val isFullScreen by videoPlayerController.collect { isFullScreen }

            BackHandler(enabled = isFullScreen) {
                Log.i("VideoPlayer", "handleBackPress")
                videoPlayerController.toggleFullScreen()
            }
        }

        Box(
            modifier = Modifier
                .background(color = backgroundColor)
                .fillMaxSize()
                .then(modifier)
        ) {
            if (startedPlay) {
                PlayerSurface(
                    modifier = Modifier
                        .aspectRatio(aspectRatio.takeUnless { it.isNaN() || it == 0f } ?: 2f)
                        .align(Alignment.Center)
                ) {
                    videoPlayerController.playerViewAvailable(it)
                }

                MediaController()
            } else {
                val thumbnailUrl by videoPlayerController.collect { thumbnailUrl }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbnailUrl != null) {
                        AsyncImage(
                            imageUri = thumbnailUrl,
                            contentDescription = stringResource(id = R.string.desc_video),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    IconButton(
                        onClick = { videoPlayerController.play() },
                        // Material IconButton minimum was 48dp (Miuix default 40dp).
                        minWidth = 48.dp,
                        minHeight = 48.dp
                    ) {
                        Icon(
                            imageVector = AppIcons.PlayArrowIcon,
                            contentDescription = stringResource(id = R.string.btn_play),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }

            // Phase 637: playback failed (expired link / offline
            // / decode). Whole surface retries; sits above the
            // controls and gesture layers.
            if (hasError) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            videoPlayerController.retry()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ShadowedIcon(icon = AppIcons.RestoreIcon, iconSize = 40.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                id = R.string.video_playback_failed_retry
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BoxScope.MediaController() {
    val videoPlayerController = LocalVideoPlayerController.current

    MediaControlButtons(
        modifier = Modifier.matchParentSize()
    )

    val controlsVisible by videoPlayerController.collect { controlsVisible }
    val isFullScreen by videoPlayerController.collect { isFullScreen }

    if (controlsVisible) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .align(Alignment.BottomCenter),
        ) {
            if (isFullScreen) {
                ProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.width(16.dp))
                PositionAndDuration()
                Spacer(modifier = Modifier.weight(1f))
                if (videoPlayerController.supportFullScreen()) {
                    FullScreenButton()
                }
            }
        }
    }
    if (!isFullScreen || !controlsVisible) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 12.dp)
        ) {
            ProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    MediaControlGestures(modifier = Modifier.matchParentSize())
}

@Composable
fun PositionAndDuration(
    modifier: Modifier = Modifier
) {
    val controller = LocalVideoPlayerController.current

    val positionText by controller.collect {
        getDurationString(currentPosition, false)
    }
    val durationText by controller.collect {
        getDurationString(duration, false)
    }

    Text(
        "$positionText/$durationText",
        style = TextStyle(
            shadow = Shadow(
                blurRadius = 8f,
                offset = Offset(2f, 2f)
            )
        ),
        modifier = modifier
    )
}

@Composable
private fun FullScreenButton() {
    val videoPlayerController = LocalVideoPlayerController.current
    val isFullScreen by videoPlayerController.collect { isFullScreen }
    val icon = if (isFullScreen) {
        AppIcons.FullscreenExitIcon
    } else {
        AppIcons.FullscreenIcon
    }
    Box(
        modifier = Modifier
            .padding(8.dp)
            .clickable(
                indication = LocalIndication.current,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                videoPlayerController.toggleFullScreen()
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(id = R.string.btn_full_screen)
        )
    }
}