package com.huanchengfly.tieba.post.ui.widgets.compose.video

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color

@Composable
fun MediaControlButtons(
    modifier: Modifier = Modifier
) {
    val controller = LocalVideoPlayerController.current

    val controlsEnabled by controller.collect { controlsEnabled }

    // Dictates the direction of appear animation.
    // If controlsVisible is true, appear animation needs to be triggered.
    val controlsVisible by controller.collect { controlsVisible }

    // When controls are not visible anymore we should remove them from UI tree
    // Controls by default should always be on screen.
    // Only when disappear animation finishes, controls can be freely cleared from the tree.
    val (controlsExistOnUITree, setControlsExistOnUITree) = remember(controlsVisible) {
        mutableStateOf(true)
    }

    val appearAlpha = remember { Animatable(0f) }

    LaunchedEffect(controlsVisible) {
        appearAlpha.animateTo(
            targetValue = if (controlsVisible) 1f else 0f,
            animationSpec = tween(
                durationMillis = 250,
                easing = LinearEasing
            )
        )
        setControlsExistOnUITree(controlsVisible)
    }

    val playbackState by controller.collect { playbackState }
    val hasError by controller.collect { hasError }

    if (controlsEnabled && controlsExistOnUITree) {
        MediaControlButtonsContent(
            modifier = Modifier
                .alpha(appearAlpha.value)
                .background(Color.Black.copy(alpha = appearAlpha.value * 0.6f))
                .then(modifier)
        )
    } else {
        Box(modifier = modifier) {
            Box(modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
            )
            // Phase 637: mid-playback buffering with controls
            // hidden used to freeze the frame with no hint.
            if (playbackState == PlaybackState.BUFFERING && !hasError) {
                BufferingSpinner(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun MediaControlButtonsContent(modifier: Modifier = Modifier) {
    val controller = LocalVideoPlayerController.current

    Box(modifier = modifier) {
        Box(modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                controller.hideControls()
            }
        )
        PlayPauseButton(modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
fun PlayPauseButton(modifier: Modifier = Modifier) {
    val controller = LocalVideoPlayerController.current

    val isPlaying by controller.collect { isPlaying }
    val playbackState by controller.collect { playbackState }

    IconButton(
        onClick = { controller.togglePlaying() },
        modifier = modifier,
        // Material IconButton minimum was 48dp (Miuix default 40dp).
        minWidth = 48.dp,
        minHeight = 48.dp
    ) {
        // Phase 637: buffering wins over the pause icon --
        // isPlaying tracks playWhenReady, so a mid-playback
        // stall used to show pause and no spinner at all.
        if (playbackState == PlaybackState.BUFFERING) {
            BufferingSpinner()
        } else if (isPlaying) {
            ShadowedIcon(icon = AppIcons.PauseIcon)
        } else if (playbackState == PlaybackState.ENDED) {
            ShadowedIcon(icon = AppIcons.RestoreIcon)
        } else {
            ShadowedIcon(icon = AppIcons.PlayArrowIcon)
        }
    }
}
@Composable
private fun BufferingSpinner(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        colors = ProgressIndicatorDefaults.progressIndicatorColors(
            foregroundColor = MiuixTheme.colorScheme.primary,
            backgroundColor = Color.Transparent
        ),
        // Material default size was 40dp (Miuix default 30dp).
        size = 40.dp,
        modifier = modifier
    )
}
