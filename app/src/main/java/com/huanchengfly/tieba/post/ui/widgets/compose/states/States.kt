package com.huanchengfly.tieba.post.ui.widgets.compose.states

import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator

val DefaultLoadingScreen: @Composable StateScreenScope.() -> Unit = {
    // Phase 171: the stock Miuix indicator replaces the
    // paper-plane Lottie (StateScreen's Box already centers it).
    InfiniteProgressIndicator()
}

val DefaultEmptyScreen: @Composable StateScreenScope.() -> Unit = {
    TipScreen(
        title = { Text(text = stringResource(id = R.string.title_empty)) },
        image = {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_empty_box))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
            )
        },
        actions = {
            if (canReload) {
                Button(onClick = { reload() }) {
                    Text(text = stringResource(id = R.string.btn_refresh))
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

val DefaultErrorScreen: @Composable StateScreenScope.() -> Unit = {
    Text(
        text = stringResource(id = R.string.error_tip),
        style = MaterialTheme.typography.body1,
        color = ExtendedTheme.colors.textSecondary
    )
}

@Composable
fun StateScreen(
    isEmpty: Boolean,
    isError: Boolean,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    onReload: (() -> Unit)? = null,
    clickToReload: Boolean = false,
    emptyScreen: @Composable StateScreenScope.() -> Unit = DefaultEmptyScreen,
    errorScreen: @Composable StateScreenScope.() -> Unit = DefaultErrorScreen,
    loadingScreen: @Composable StateScreenScope.() -> Unit = DefaultLoadingScreen,
    content: @Composable StateScreenScope.() -> Unit,
) {
    val stateScreenScope = remember(key1 = onReload) { StateScreenScope(onReload) }
    val clickableModifier = if (onReload != null && clickToReload) Modifier.clickable(
        enabled = isEmpty && !isLoading,
        onClick = onReload
    ) else Modifier
    // Phase 248: cross-fade the skeleton out over the
    // arriving content (Oolong-style) instead of a hard
    // switch. The loading screen stays composed as an
    // overlay while its alpha animates to zero.
    var skeletonVisible by remember { mutableStateOf(false) }
    val skeletonAlpha = remember { Animatable(1f) }
    var skeletonShownAt by remember { mutableStateOf(0L) }
    LaunchedEffect(isEmpty, isLoading) {
        if (isEmpty && isLoading) {
            // Phase 250: fast loads must not flash the
            // skeleton -- only reveal it if loading is
            // still going after a grace period.
            kotlinx.coroutines.delay(250)
            if (isEmpty && isLoading) {
                skeletonVisible = true
                skeletonShownAt = System.currentTimeMillis()
                skeletonAlpha.snapTo(1f)
            }
        } else if (skeletonVisible) {
            // Shown only briefly: cut it instead of fading,
            // a fade of a barely-seen skeleton reads as a
            // flash over the content.
            if (System.currentTimeMillis() - skeletonShownAt > 400) {
                skeletonAlpha.animateTo(0f, tween(durationMillis = 350))
            }
            skeletonVisible = false
            skeletonAlpha.snapTo(1f)
        }
    }
    // Phase 250: content fades in when it first arrives
    // (cold start goes straight to a fade-in home instead
    // of a loading animation on fast loads).
    val contentAlpha = remember { Animatable(0f) }
    var contentSeen by remember { mutableStateOf(false) }
    LaunchedEffect(isEmpty) {
        if (!isEmpty && !contentSeen) {
            contentSeen = true
            // If the skeleton was up, it cross-fades out
            // over the content; fading the content in too
            // double-fades and flickers. Only fade in when
            // no skeleton showed (fast load / cold start).
            if (skeletonVisible || skeletonShownAt != 0L) {
                contentAlpha.snapTo(1f)
            } else {
                contentAlpha.animateTo(1f, tween(durationMillis = 300))
            }
        }
    }
    Box(
        modifier = modifier
                then clickableModifier,
        contentAlignment = Alignment.Center
    ) {
        if (!isEmpty) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = if (contentSeen) contentAlpha.value else 1f
                    }
            ) {
                stateScreenScope.content()
            }
        } else if (!isLoading) {
            if (isError) {
                stateScreenScope.errorScreen()
            } else {
                stateScreenScope.emptyScreen()
            }
        }
        if (skeletonVisible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = skeletonAlpha.value },
                contentAlignment = Alignment.Center,
            ) {
                stateScreenScope.loadingScreen()
            }
        }
    }
}

class StateScreenScope(
    private val onReload: (() -> Unit)? = null
) {
    val canReload: Boolean
        get() = onReload != null

    fun reload() {
        onReload?.invoke()
    }
}