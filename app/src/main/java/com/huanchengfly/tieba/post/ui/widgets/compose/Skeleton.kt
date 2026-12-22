package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

// Phase 284: one rhythm everywhere -- the 350ms the
// forum pages settled on in phase 262. The crossfade, the
// fade-in, SkeletonBlock's breathing alpha and the
// placeholder library's fade highlight all run on it.
private const val SKELETON_CROSSFADE_DURATION_MILLIS = 350
private const val SKELETON_BREATHE_MIN_ALPHA = 0.35f

// Phase 490: Oolong ContentSwap condense -- content
// arrives blurred and a little smaller and condenses
// into focus, opacity running 2.5x ahead of the spring
// (a spring starts from rest and would keep it faint).
private val CONDENSE_BLUR = 8.dp
private const val CONDENSE_SCALE = 0.96f
private const val CONDENSE_FADE_FASTER = 2.5f

/** The shared skeleton breathing spec (350ms, reversing). */
fun skeletonBreatheSpec(): InfiniteRepeatableSpec<Float> =
    infiniteRepeatable(
        animation = tween(
            durationMillis = SKELETON_CROSSFADE_DURATION_MILLIS,
            easing = FastOutSlowInEasing,
        ),
        repeatMode = RepeatMode.Reverse,
    )

/**
 * Phase 224: skeleton loading screens. The home page had
 * one since upstream; the forum thread list, the feed,
 * search results and the thread page still showed a
 * spinner or a blank list on first load. These skeletons
 * mirror the real Miuix cards (same shell, same margins)
 * so content lands without a layout jump.
 *
 * Skeletons appear after a short delay: fast loads and
 * one-frame state deliveries never flash them.
 */
@Composable
fun SkeletonCrossfade(
    visible: Boolean,
    modifier: Modifier = Modifier,
    // Phase 491: hosts without a bounded height (a
    // scrolling column, a card) pass fill = false so the
    // two layers wrap their content instead of taking
    // fillMaxSize under infinite constraints; the box
    // then measures to the taller layer.
    fill: Boolean = true,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val skeletonTransition = updateTransition(
        targetState = visible,
        label = "skeletonToContentTransition",
    )
    // Phase 490: Oolong's settle spring (damping 1,
    // response 0.4s -> stiffness (2pi/0.4)^2), threshold
    // 0.001 so the tail is not cut off visibly.
    val revealProgress = skeletonTransition.animateFloat(
        transitionSpec = {
            spring(
                dampingRatio = 1f,
                stiffness = 246.7f,
                visibilityThreshold = 0.001f,
            )
        },
        label = "skeletonRevealProgress",
    ) { loading -> if (loading) 0f else 1f }
    // Closing blur (performance mode) drops the blur
    // only; fade and scale stay. The blur itself is the
    // platform BlurEffect render effect (CollapseChrome
    // large title uses the same), never a runtime
    // shader -- those have a compile-failure record on
    // the user's GPU driver.
    val performanceMode = rememberGlassPerformanceMode()
    // Phase 511: the skeleton layer sits over the content
    // and eats touches (its scroll-disabled LazyColumn and
    // card press feedback still consume), so keeping it
    // composed until the spring fully settles left the
    // revealed page unresponsive for ~0.5s after the fade.
    // Its alpha hits 0 once progress reaches
    // 1 / CONDENSE_FADE_FASTER (~90ms in); drop the layer
    // then and let blur/scale settle touchable.
    // derivedStateOf so per-frame progress only recomposes
    // on the threshold flip (CollapseChrome revealVisible
    // pattern).
    val skeletonFaded by remember {
        derivedStateOf {
            revealProgress.value * CONDENSE_FADE_FASTER >= 1f
        }
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .then(if (fill) Modifier.fillMaxSize() else Modifier)
                .graphicsLayer {
                    val progress = revealProgress.value
                    alpha = (progress * CONDENSE_FADE_FASTER)
                        .coerceIn(0f, 1f)
                    val scale = CONDENSE_SCALE +
                        (1f - CONDENSE_SCALE) * progress
                    // Phase 601: explicit centre origin --
                    // the condense must grow from the
                    // middle of the page, never from a
                    // corner (forum entry sometimes read
                    // as expanding from the top-left).
                    transformOrigin = TransformOrigin.Center
                    scaleX = scale
                    scaleY = scale
                    val radius = if (performanceMode) {
                        0f
                    } else {
                        (1f - progress.coerceAtMost(1f)) *
                            CONDENSE_BLUR.toPx()
                    }
                    renderEffect = if (radius > 0.01f) {
                        BlurEffect(radius, radius, TileMode.Decal)
                    } else {
                        null
                    }
                }
        ) {
            content()
        }
        // Phase 511: visible keeps the layer for the
        // re-show path (alpha is 0 when it re-enters above
        // the threshold, so no pop); once revealed and
        // faded it leaves composition instead of waiting
        // out the spring tail over the content.
        if (visible || !skeletonFaded) {
            Box(
                modifier = Modifier
                    .then(if (fill) Modifier.fillMaxSize() else Modifier)
                    .graphicsLayer {
                        // The skeleton is gone once the
                        // content's faster fade completes;
                        // blur and scale settle after it.
                        alpha = (1f - revealProgress.value *
                            CONDENSE_FADE_FASTER).coerceIn(0f, 1f)
                    }
            ) {
                skeleton()
            }
        }
    }
}

/**
 * Phase 514: the 490 condense as a one-shot entrance for
 * content that arrives into an already-visible page (the
 * thread page's comments under a previewed first post),
 * where there is no skeleton layer to crossfade from.
 * Same settle spring, 8dp platform BlurEffect and 0.96
 * scale as [SkeletonCrossfade]; [enabled] is captured on
 * first composition, so flipping it off afterwards (the
 * caller's load window closing) neither cancels a running
 * entrance nor replays it when a lazy item is recycled
 * back into view.
 */
@Composable
fun CondenseEnter(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val animate = remember { enabled }
    if (!animate) {
        Box(modifier = modifier) { content() }
        return
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 1f,
                stiffness = 246.7f,
                visibilityThreshold = 0.001f,
            ),
        )
    }
    // Closing blur (performance mode) drops the blur only,
    // same as SkeletonCrossfade.
    val performanceMode = rememberGlassPerformanceMode()
    Box(
        modifier = modifier.graphicsLayer {
            val value = progress.value
            alpha = (value * CONDENSE_FADE_FASTER)
                .coerceIn(0f, 1f)
            val scale = CONDENSE_SCALE +
                (1f - CONDENSE_SCALE) * value
            // Phase 601: centre origin, as in
            // SkeletonCrossfade above.
            transformOrigin = TransformOrigin.Center
            scaleX = scale
            scaleY = scale
            val radius = if (performanceMode) {
                0f
            } else {
                (1f - value.coerceAtMost(1f)) *
                    CONDENSE_BLUR.toPx()
            }
            renderEffect = if (radius > 0.01f) {
                BlurEffect(radius, radius, TileMode.Decal)
            } else {
                null
            }
        }
    ) {
        content()
    }
}

/**
 * Delays the first skeleton frame so very fast loads do not flash it.
 */
@Composable
private fun SkeletonFadeIn(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(180)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        // Same 350ms rhythm as the skeleton crossfade,
        // not fadeIn's 300ms default.
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = SKELETON_CROSSFADE_DURATION_MILLIS,
            )
        ),
    ) {
        content()
    }
}

/**
 * Phase 247: shimmer sweep instead of the placeholder
 * library's fade pulse -- a soft light band travels
 * across each block on an infinite loop. One shared
 * transition per block; progress is read in the draw
 * phase only, so blocks don't recompose per frame.
 */
@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    // Phase 251: breathing fade (Oolong-style) instead of
    // the shimmer band -- the whole block's alpha eases
    // down and back up.
    val base = MiuixTheme.colorScheme.secondaryContainer
    val transition = rememberInfiniteTransition(label = "skeleton_breathe")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = SKELETON_BREATHE_MIN_ALPHA,
        animationSpec = skeletonBreatheSpec(),
        label = "skeleton_breathe_alpha",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(base.copy(alpha = alpha))
    )
}

@Composable
private fun SkeletonHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SkeletonBlock(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            SkeletonBlock(modifier = Modifier.width(96.dp).height(14.dp))
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBlock(modifier = Modifier.width(64.dp).height(11.dp))
        }
    }
}

@Composable
private fun SkeletonActionRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        repeat(3) {
            SkeletonBlock(modifier = Modifier.width(52.dp).height(14.dp))
        }
    }
}

/**
 * One thread card skeleton. Outer padding is the caller's
 * job, matching how the real lists pad their cards.
 */
@Composable
fun ThreadCardSkeleton(
    modifier: Modifier = Modifier,
    withImage: Boolean = false,
) {
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier,
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SkeletonHeader()
            Spacer(modifier = Modifier.height(14.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth().height(16.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.72f).height(14.dp))
            if (withImage) {
                Spacer(modifier = Modifier.height(12.dp))
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth().height(168.dp),
                    shape = RoundedCornerShape(12.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            SkeletonActionRow()
        }
    }
}

/**
 * Full-list skeleton for thread lists (forum tabs, feed,
 * search results). Not scrollable; cards alternate with
 * and without an image block like a real feed.
 */
@Composable
fun ThreadListSkeleton(
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    SkeletonFadeIn {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, bottom = 12.dp),
            userScrollEnabled = false,
        ) {
            items(6) { index ->
                ThreadCardSkeleton(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    withImage = index % 2 == 1,
                )
            }
        }
    }
}

@Composable
private fun PostCardSkeleton(
    modifier: Modifier = Modifier,
    isOriginalPost: Boolean = false,
) {
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier,
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isOriginalPost) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.85f).height(20.dp))
                Spacer(modifier = Modifier.height(10.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.55f).height(20.dp))
                Spacer(modifier = Modifier.height(16.dp))
            }
            SkeletonHeader()
            Spacer(modifier = Modifier.height(14.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth().height(14.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth().height(14.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp))
            if (isOriginalPost) {
                Spacer(modifier = Modifier.height(12.dp))
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    shape = RoundedCornerShape(12.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            SkeletonActionRow()
        }
    }
}

/**
 * Thread page skeleton: the original post card followed
 * by reply cards.
 */
@Composable
fun PostListSkeleton(
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    SkeletonFadeIn {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, bottom = 12.dp),
            userScrollEnabled = false,
        ) {
            item {
                PostCardSkeleton(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    isOriginalPost = true,
                )
            }
            items(4) {
                PostCardSkeleton(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Phase 241: row-list skeleton for avatar+text rows
 * (notifications, history, store, like-forum...). One
 * Miuix card holding repeated rows, mirroring the real
 * grouped cards.
 */
@Composable
fun RowListSkeleton(
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    rows: Int = 8,
) {
    SkeletonFadeIn {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, bottom = 12.dp),
            userScrollEnabled = false,
        ) {
            item {
                MiuixCard(
                    pressFeedbackType = rememberCardPressFeedbackType(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    insideMargin = PaddingValues(0.dp),
                    colors = hyperCardColors(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        repeat(rows) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SkeletonBlock(
                                    modifier = Modifier.size(40.dp),
                                    shape = CircleShape,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    SkeletonBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(14.dp)
                                    )
                                    Spacer(modifier = Modifier.height(7.dp))
                                    SkeletonBlock(
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .height(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 241: profile-page skeleton -- header card with
 * avatar/name/stats followed by thread cards.
 */
@Composable
fun ProfileSkeleton(
    topPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    SkeletonFadeIn {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, bottom = 12.dp),
            userScrollEnabled = false,
        ) {
            item {
                MiuixCard(
                    pressFeedbackType = rememberCardPressFeedbackType(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    insideMargin = PaddingValues(0.dp),
                    colors = hyperCardColors(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SkeletonBlock(
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                SkeletonBlock(
                                    modifier = Modifier.width(120.dp).height(18.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                SkeletonBlock(
                                    modifier = Modifier.width(180.dp).height(12.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                        ) {
                            repeat(3) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    SkeletonBlock(
                                        modifier = Modifier.width(36.dp).height(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SkeletonBlock(
                                        modifier = Modifier.width(28.dp).height(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            items(3) { index ->
                ThreadCardSkeleton(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    withImage = index == 1,
                )
            }
        }
    }
}

/**
 * Phase 294: chat-channel list skeleton -- one card per
 * channel (icon + name + latest-message preview), matching
 * ChatroomListPage's cards.
 */
@Composable
fun ChatroomListSkeleton(
    modifier: Modifier = Modifier,
    rows: Int = 5,
) {
    SkeletonFadeIn {
        Column(modifier = modifier.fillMaxWidth()) {
            repeat(rows) {
                MiuixCard(
                    pressFeedbackType = rememberCardPressFeedbackType(),
                    modifier = Modifier.padding(vertical = 4.dp),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(12.dp),
                    colors = hyperCardColors(),
                ) {
                    Row(
modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBlock(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SkeletonBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(15.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SkeletonBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
