package com.huanchengfly.tieba.post.ui.page.video

import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.ui.widgets.compose.video.DefaultVideoPlayerController
import com.huanchengfly.tieba.post.ui.widgets.compose.video.FullScreenVideoHandoff
import com.huanchengfly.tieba.post.ui.widgets.compose.video.OnFullScreenModeChangedListener
import com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayer
import com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayerSource
import com.huanchengfly.tieba.post.ui.widgets.compose.video.rememberVideoPlayerController
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker

/**
 * Phase 717: standalone fullscreen video page -- the
 * root fix for the 712-716 series.
 *
 * Fullscreen used to be a Dialog layered over the
 * inline player in the list. 712's Dialog never
 * rotated the display (a Dialog window's
 * screenOrientation does not drive the display here),
 * so a landscape video expanded into a portrait page;
 * forcing the activity landscape instead rotated the
 * whole list behind it, and 714's two orientation
 * authorities (activity + Dialog window) oscillated.
 *
 * Now fullscreen is a real navigation destination.
 * This page is the single orientation authority: it
 * requests landscape (or sensor-portrait for portrait
 * videos, 362) from the activity on entry and
 * restores UNSPECIFIED on exit. The page behind is
 * covered by this page's black background for the
 * whole rotation, and the nav transition for this
 * route is a hard cut (see TiebaNavHostDefaults), so
 * the list is never seen rotating. Playback continues
 * from the inline player's position via the nav
 * arguments, and the final position/playing state is
 * handed back through [FullScreenVideoHandoff] before
 * popping, so the inline player resumes in place.
 */
@Destination
@Composable
fun FullScreenVideoPage(
    videoUrl: String,
    thumbnailUrl: String,
    startPositionMs: Long,
    playWhenReady: Boolean,
    videoWidth: Float,
    videoHeight: Float,
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val systemUIBarsTweaker = rememberSystemUIBarsTweaker()

    // The listener is captured when the controller is
    // created; route it through holders so it always
    // sees the live controller and exit action.
    val controllerHolder = remember {
        mutableStateOf<DefaultVideoPlayerController?>(null)
    }
    val returnedHolder = remember { mutableStateOf(false) }

    fun restoreWindow() {
        context.findActivity()?.requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        systemUIBarsTweaker.tweakStatusBarVisibility(true)
        systemUIBarsTweaker.tweakNavigationBarVisibility(true)
    }

    fun exit() {
        if (returnedHolder.value) return
        returnedHolder.value = true
        val controller = controllerHolder.value
        if (controller != null) {
            // Hand the final state back before popping
            // so the inline player can resume as it
            // recomposes, then pause here so the two
            // players never overlap in audio.
            FullScreenVideoHandoff.storeReturn(
                videoUrl = videoUrl,
                positionMs = controller.currentPositionMs(),
                isPlaying = controller.isPlayingNow(),
            )
            controller.pause()
        }
        // Restore orientation before popping: the
        // display rotates back while this black page
        // is still the top destination, instead of
        // after disposal when the list is already
        // visible in landscape.
        restoreWindow()
        navigator.navigateUp()
    }
    val exitHolder = remember { mutableStateOf<() -> Unit>({}) }
    SideEffect { exitHolder.value = ::exit }

    val videoPlayerController = rememberVideoPlayerController(
        source = VideoPlayerSource.Network(videoUrl),
        thumbnailUrl = thumbnailUrl,
        fullScreenModeChangedListener =
            object : OnFullScreenModeChangedListener {
                override fun onFullScreenModeChanged(
                    isFullScreen: Boolean
                ): Boolean {
                    if (!isFullScreen) {
                        exitHolder.value()
                    }
                    // Handled by navigation; keep the
                    // controller's isFullScreen state
                    // true so the exit icon and back
                    // handling stay in fullscreen mode.
                    return true
                }
            },
        playWhenReady = playWhenReady,
        startPositionMs = startPositionMs,
        initialFullScreen = true,
        initialVideoWidth = videoWidth,
        initialVideoHeight = videoHeight,
    )
    SideEffect {
        controllerHolder.value =
            videoPlayerController as? DefaultVideoPlayerController
    }

    // Single orientation authority for this page.
    DisposableEffect(videoWidth, videoHeight) {
        context.findActivity()?.requestedOrientation =
            if (videoWidth >= videoHeight) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            }
        systemUIBarsTweaker.tweakStatusBarVisibility(false)
        systemUIBarsTweaker.tweakNavigationBarVisibility(false)
        onDispose {
            // Fallback for exits that bypass exit()
            // (e.g. the destination being replaced):
            // still hand state back and never leave
            // the activity pinned landscape.
            if (!returnedHolder.value) {
                returnedHolder.value = true
                controllerHolder.value?.let { controller ->
                    FullScreenVideoHandoff.storeReturn(
                        videoUrl = videoUrl,
                        positionMs = controller.currentPositionMs(),
                        isPlaying = controller.isPlayingNow(),
                    )
                }
            }
            restoreWindow()
        }
    }

    DisposableEffect(videoPlayerController) {
        onDispose {
            videoPlayerController.release()
        }
    }

    // Own back handling so system back goes through
    // exit() (state handoff + orientation restore
    // before pop) instead of a bare navigateUp. The
    // player's internal BackHandler also lands here
    // via toggleFullScreen -> listener -> exit().
    BackHandler { exit() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VideoPlayer(
            videoPlayerController = videoPlayerController,
            modifier = Modifier.fillMaxSize(),
            backgroundColor = Color.Black,
        )
    }
}
