package com.huanchengfly.tieba.post.ui.widgets.compose.states

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.isTranslucentTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator

val DefaultLoadingScreen: @Composable StateScreenScope.() -> Unit = {
    // Phase 171: the stock Miuix indicator replaces the
    // paper-plane Lottie (StateScreen's Box already centers it).
    InfiniteProgressIndicator()
}

val DefaultEmptyScreen: @Composable StateScreenScope.() -> Unit = {
    TipScreen(
        title = {
            Text(
                text = stringResource(id = R.string.title_empty),
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            )
        },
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
                    Text(
                        text = stringResource(id = R.string.btn_refresh),
                        style = MiuixTheme.textStyles.body2.copy(
                            fontWeight = FontWeight.Medium
                        ),
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

val DefaultErrorScreen: @Composable StateScreenScope.() -> Unit = {
    Text(
        text = stringResource(id = R.string.error_tip),
        style = MiuixTheme.textStyles.body1,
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
    // Phase 571: every page shows its skeleton from
    // the first frame, so the grace period defaults
    // to 0 (the phase-250 250ms grace left empty +
    // loading pages blank before the skeleton, as
    // phase 570 found on the forum page). The
    // parameter stays for a page that ever needs a
    // grace period again.
    skeletonGraceMillis: Long = 0,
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
    // Skeleton-backed screens share one crossfade, so every
    // loading state has the same reveal rhythm.
    // Phase 570: with no grace period the skeleton is
    // visible from the first frame; waiting for the
    // effect below would still paint one blank frame
    // (the content branch draws nothing while empty
    // and loading), which is exactly the blank page
    // the forum showed before its skeleton.
    var skeletonVisible by remember {
        mutableStateOf(
            skeletonGraceMillis == 0L && isEmpty && isLoading
        )
    }
    LaunchedEffect(isEmpty, isLoading) {
        if (isEmpty && isLoading) {
            // Phase 250: fast loads must not flash the
            // skeleton -- only reveal it if loading is
            // still going after a grace period.
            kotlinx.coroutines.delay(skeletonGraceMillis)
            if (isEmpty && isLoading) {
                skeletonVisible = true
            }
        } else {
            skeletonVisible = false
        }
    }
    SkeletonCrossfade(
        // Phase 571: derive the no-grace case directly
        // so a page whose loading flag flips true after
        // the first frame (initial state not loading)
        // still shows the skeleton in that same frame
        // instead of waiting for the effect above.
        visible = skeletonVisible ||
            (skeletonGraceMillis == 0L && isEmpty && isLoading),
        modifier = modifier
            .then(clickableModifier),
        skeleton = {
            // Phase 597: paint the page background
            // behind the skeleton. The skeleton pieces
            // are opaque but the gaps between them were
            // transparent, and a loading page paints no
            // background of its own (the forum page's
            // seeded bottom layer is transparent until
            // the seed arrives, 556), so on entry the
            // gaps showed the previous destination
            // dimmed by the nav transition -- a grey
            // flash under the light skeleton (user
            // screenshot: banner placeholder light, the
            // rest of the page grey). colorScheme
            // background is the token every page paints
            // with (575), seeded inside a seed subtree
            // (586/589), so the skeleton base matches
            // the loaded page. Translucent themes keep
            // the gaps transparent so the wallpaper
            // shows through, as on the loaded page.
            val skeletonBackground =
                if (isTranslucentTheme()) {
                    Modifier
                } else {
                    Modifier.background(
                        MiuixTheme.colorScheme.background
                    )
                }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(skeletonBackground),
                contentAlignment = Alignment.Center,
            ) {
                stateScreenScope.loadingScreen()
            }
        },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (!isEmpty) {
                stateScreenScope.content()
            } else if (!isLoading) {
                if (isError) {
                    stateScreenScope.errorScreen()
                } else {
                    stateScreenScope.emptyScreen()
                }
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
