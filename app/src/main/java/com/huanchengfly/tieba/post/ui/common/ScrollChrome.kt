package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import kotlin.math.abs
import kotlinx.coroutines.flow.drop

// Phase 727: shared scroll-direction chrome, extracted
// from the thread page (726) so every scrolling page
// behaves the same: swiping up (reading on) retracts
// the floating controls together with their
// progressive-blur bands, one swipe down brings them
// back. Chrome stays composed (backdrop sampling
// untouched); only offsets animate, and list
// clearances stay constant so the list never jumps
// under the finger.
// Phase 743: gated by the immersive-mode switch in
// habit settings (default on, preserving the 726-742
// behaviour). Off keeps every control put, exactly
// as before 726; flipping it off while chrome is
// retracted recalls it at once. The gate lives here
// so the shell, thread, forum (plate + bottom-end
// button; its top bar retracts with the plate
// once the plate touches it, 744)
// and sub-posts capsule all follow one switch. This
// is not the thread page's immersive-reading style
// (566, card-less content), which is untouched.
const val IMMERSIVE_SCROLL_CHROME_KEY =
    "immersiveScrollChrome"

class ScrollChromeState internal constructor(
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float,
    private val canHide: () -> Boolean,
    private val enabled: () -> Boolean = { true },
) {
    var visible by mutableStateOf(true)
        private set

    fun show() {
        visible = true
        accumulatedPx = 0f
    }

    // Direction accumulator: only the direction that
    // changes the current state counts, the opposite
    // direction resets it, so a short swipe down after
    // a long scroll up still recalls the chrome at once
    // instead of first cancelling the accumulated
    // travel. Hide needs a deliberate 72dp of upward
    // travel, show only 24dp down.
    private var accumulatedPx = 0f

    // Observes only, consumes nothing. Hiding counts
    // actually-consumed upward travel (onPostScroll),
    // so a short page that cannot scroll never loses
    // its chrome to a futile swipe, and canHide can
    // additionally gate on being away from the top.
    // Showing counts the raw downward swipe
    // (onPreScroll) so it recalls even at the point
    // where the list itself can no longer move.
    // Fling deltas count too: a flick up hides, a
    // flick down shows.
    val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!enabled()) {
                    accumulatedPx = 0f
                    return Offset.Zero
                }
                if (!visible &&
                    abs(available.y) >= abs(available.x)
                ) {
                    if (available.y > 0f) {
                        accumulatedPx += available.y
                        if (accumulatedPx >=
                            showThresholdPx
                        ) {
                            visible = true
                            accumulatedPx = 0f
                        }
                    } else if (available.y < 0f) {
                        accumulatedPx = 0f
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!enabled()) {
                    accumulatedPx = 0f
                    return Offset.Zero
                }
                if (visible &&
                    abs(consumed.y) >= abs(consumed.x)
                ) {
                    if (consumed.y < 0f) {
                        accumulatedPx += -consumed.y
                        if (accumulatedPx >=
                            hideThresholdPx && canHide()
                        ) {
                            visible = false
                            accumulatedPx = 0f
                        }
                    } else if (consumed.y > 0f) {
                        accumulatedPx = 0f
                    }
                }
                return Offset.Zero
            }
        }
}

@Composable
fun rememberScrollChromeState(
    canHide: () -> Boolean = { true },
): ScrollChromeState {
    val density = LocalDensity.current
    val currentCanHide by rememberUpdatedState(canHide)
    val immersiveEnabled by LocalContext.current.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                IMMERSIVE_SCROLL_CHROME_KEY
            ),
            defaultValue = true,
        )
    val currentImmersiveEnabled by
        rememberUpdatedState(immersiveEnabled)
    val state = remember(density) {
        ScrollChromeState(
            hideThresholdPx = with(density) { 72.dp.toPx() },
            showThresholdPx = with(density) { 24.dp.toPx() },
            canHide = { currentCanHide() },
            enabled = { currentImmersiveEnabled },
        )
    }
    // Turning the switch off recalls any retracted
    // chrome immediately instead of leaving it hidden
    // until the next downward swipe.
    LaunchedEffect(immersiveEnabled, state) {
        if (!immersiveEnabled) {
            state.show()
        }
    }
    return state
}

// The main shell owns one state for the bottom bar and
// publishes it so each tab page retracts its own top
// bar / progressive band in step; null outside the
// shell (pages then keep their chrome put).
val LocalScrollChromeState =
    staticCompositionLocalOf<ScrollChromeState?> { null }

@Composable
fun ScrollChromeState.animateTopOffset(
    hiddenOffset: Dp = (-160).dp,
): State<Dp> = animateDpAsState(
    targetValue = if (visible) 0.dp else hiddenOffset,
    animationSpec = tween(300),
    label = "scrollChromeTopOffset",
)

@Composable
fun ScrollChromeState.animateBottomOffset(
    hiddenOffset: Dp = 180.dp,
): State<Dp> = animateDpAsState(
    targetValue = if (visible) 0.dp else hiddenOffset,
    animationSpec = tween(300),
    label = "scrollChromeBottomOffset",
)

// Phase 800: chrome fades instead of popping in.
// Two appearance paths used to be abrupt: scroll
// recall slid the bars in at full opacity, and a
// navigation transition (expansion shrink-back
// uncovering the source page's bars at the screen
// edges first, or the destination page settling)
// revealed them in one frame. The fade factor is
// the product of the scroll visibility (animated
// over the same 300ms as the offset, so recall /
// retract fade while they slide) and the entry's
// navigation depth factor published by
// TiebaNavHost (1 at the settled top, 0 one level
// covered or entering/leaving), so bars fade in
// as their page is uncovered / settles and fade
// out as it is covered, predictive-back included
// since the depth follows the finger. Hiding
// logic and layout are untouched; the alpha rides
// a graphicsLayer on the existing chrome nodes,
// which stay siblings of the recorded content, so
// backdrop sampling is unaffected. The depth
// factor is read inside the layer block (deferred,
// no per-frame recomposition); outside a nav entry
// (sheet hosts at the activity root) it defaults
// to fully opaque.
val LocalNavChromeAlphaFactor =
    staticCompositionLocalOf<() -> Float> { { 1f } }

@Composable
fun ScrollChromeState.chromeFadeModifier(): Modifier {
    val scrollAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(300),
        label = "scrollChromeAlpha",
    )
    val navAlphaFactor = LocalNavChromeAlphaFactor.current
    return Modifier.graphicsLayer {
        alpha = scrollAlpha * navAlphaFactor()
    }
}

// Tab pages inside the main shell: same fade keyed
// on the shell state's visibility (visible when no
// shell state is provided).
@Composable
fun localChromeFadeModifier(): Modifier {
    val visible = LocalScrollChromeState.current?.visible
        ?: true
    val scrollAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(300),
        label = "localChromeAlpha",
    )
    val navAlphaFactor = LocalNavChromeAlphaFactor.current
    return Modifier.graphicsLayer {
        alpha = scrollAlpha * navAlphaFactor()
    }
}

// Phase 733: horizontal sub-page swipes recall the
// shell chrome too. The nested-scroll connection only
// hears vertical travel, so swiping sideways between
// explore / notification sub-pages left the top pill
// and bottom bar retracted on the new page.
// Phase 735: recall only on a true page switch.
// 733 keyed on isScrollInProgress, which also fires
// for a slight sideways drift during vertical
// reading and for a small drag that rebounds to the
// same page -- the chrome then popped back the
// moment scrolling stopped, though no page switch
// happened. settledPage changes only when the pager
// actually lands on a different page (swipe, fling,
// or a tab tap's animated switch), so a rebound
// never recalls. The initial emission is dropped so
// entering the tab does not recall by itself.
// No-op outside the main shell.
@Composable
fun RecallLocalChromeOnPagerScroll(pagerState: PagerState) {
    val chromeState = LocalScrollChromeState.current
        ?: return
    LaunchedEffect(pagerState, chromeState) {
        snapshotFlow { pagerState.settledPage }
            .drop(1)
            .collect { chromeState.show() }
    }
}

// Tab pages inside the main shell: always-called
// animation keyed on the shell state's visibility
// (visible when no shell state is provided).
@Composable
fun localChromeTopOffset(): Dp {
    val visible = LocalScrollChromeState.current?.visible
        ?: true
    val offset by animateDpAsState(
        targetValue = if (visible) 0.dp else (-160).dp,
        animationSpec = tween(300),
        label = "localChromeTopOffset",
    )
    return offset
}
