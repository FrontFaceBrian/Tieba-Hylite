package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.advancedGlassTint
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Phase 59: HyperOS 4 style glass morph popup menu.
 *
 * Interaction model referenced from QxTeak/bdFun's TeakMorphMenu
 * (TeakUI, GPL-3.0) -- timing and state flow only; this is an
 * independent implementation. The morph itself is hand-rolled with
 * a spring-driven progress and Kyant Backdrop sampling instead of
 * Miuix's GlassTransformPopup: the miuix-glass shader stack is the
 * one that crashes / washes gray on the user's GPU, while Kyant's
 * pipeline is proven on this device.
 *
 * Timing rules that make the effect read correctly:
 *  - The host composes one frame in the closed state, then opens on
 *    the next frame (two withFrameNanos), or the first open has no
 *    start rect to interpolate from and the panel pops in expanded.
 *  - Item clicks close first and run the action ~240 ms later, once
 *    the panel has fallen back; if the menu was reopened meanwhile
 *    (generation changed / open again), the stale action is dropped.
 *  - The host unmounts only when the exit spring has truly settled
 *    at 0 (onExitFinished), never on a guessed fixed delay.
 *
 * The host must live OUTSIDE the backdrop recording layers of its
 * page (a sibling of the recorded content), or the panel would be
 * recorded into the very backdrop it samples.
 */

/** One menu row. [danger] rows render in iOS-style red. */
data class MorphMenuItem(
    val text: String,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

private val MorphDangerColor = Color(0xFFE5484D)
private const val MorphActionDelayMillis = 240L
private val MorphMenuWidth = 216.dp
private val MorphItemHeight = 48.dp
private val MorphPanelRadius = 24.dp

/** Per-trigger state: anchor geometry + the button copy to morph. */
@Stable
class MorphMenuState {
    internal var open by mutableStateOf(false)

    /** True while the menu is open (exit animation may still run). */
    val isOpen: Boolean get() = open

    internal var anchorCopyVisible by mutableStateOf(true)
    internal var anchorRect by mutableStateOf<Rect?>(null)
    internal var anchorCornerRadius by mutableStateOf(20.dp)
    internal var triggerContent by mutableStateOf<(@Composable () -> Unit)?>(null)

    /** Ask the menu to close (dismiss path; no action runs). */
    fun close() {
        open = false
    }

    internal fun openWithAnchorCopy(showCopy: Boolean) {
        anchorCopyVisible = showCopy
        open = true
    }
}

/**
 * One controller per page (or scope). Any trigger calls [show] with
 * its own [MorphMenuState] and the items to present; the page's
 * single [MorphMenuHost] renders whatever is current.
 */
@Stable
class MorphMenuController {
    var state by mutableStateOf<MorphMenuState?>(null)
        private set
    var items by mutableStateOf<List<MorphMenuItem>>(emptyList())
        private set
    internal var onDismiss by mutableStateOf<(() -> Unit)?>(null)
        private set
    internal var showAnchorCopy by mutableStateOf(true)
        private set

    /** Bumped on every [show]; stale deferred actions check it. */
    var generation by mutableIntStateOf(0)
        private set

    private val pointState = MorphMenuState()

    fun show(
        state: MorphMenuState,
        items: List<MorphMenuItem>,
        onDismiss: () -> Unit = {},
    ) {
        this.state = state
        this.items = items
        this.onDismiss = onDismiss
        this.showAnchorCopy = true
        generation += 1
    }

    /** Long-press variant: morph grows out of the touch point, no copy. */
    fun showAtPoint(
        items: List<MorphMenuItem>,
        point: Offset,
        onDismiss: () -> Unit = {},
    ) {
        pointState.anchorRect = Rect(point, Offset(point.x + 1f, point.y + 1f))
        pointState.anchorCornerRadius = 1.dp
        pointState.triggerContent = null
        this.state = pointState
        this.items = items
        this.onDismiss = onDismiss
        this.showAnchorCopy = false
        generation += 1
    }

    /** Trigger the close animation; content clears when it settles. */
    fun hide() {
        state?.close()
    }

    /** Drop the current menu immediately (page switches, dispose). */
    fun clear() {
        state?.close()
        state = null
        items = emptyList()
        onDismiss = null
    }
}

/** Records the trigger's window rect into [state] on every layout. */
fun Modifier.morphMenuAnchor(
    state: MorphMenuState,
    cornerRadius: Dp,
): Modifier = this.onGloballyPositioned { coordinates ->
    state.anchorRect = coordinates.boundsInWindow()
    state.anchorCornerRadius = cornerRadius
}

/**
 * Wraps a trigger button: records its anchor and registers a copy of
 * its content, which the host morphs/fades while the panel grows.
 * The copy is re-registered via [SideEffect] so it always reflects
 * the latest content lambda without rebuilding identity each frame.
 */
@Composable
fun MorphMenuAnchor(
    state: MorphMenuState,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentContent by rememberUpdatedState(content)
    val copy = remember(state) {
        @Composable { currentContent() }
    }
    SideEffect {
        if (state.triggerContent !== copy) state.triggerContent = copy
    }
    Box(modifier = modifier.morphMenuAnchor(state, cornerRadius)) {
        content()
    }
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

/**
 * The morph menu host. Place it at the page root, OUTSIDE every
 * backdrop recording layer (see the file header). With a null
 * [backdrop] it degrades to the classic branch: a Material
 * [DropdownMenu] with its built-in fade/scale.
 *
 * [onExitFinished] fires when the exit animation has truly settled;
 * the host clears the controller right after, so callers do not
 * need to manage the menu's lifetime themselves.
 */
@Composable
fun MorphMenuHost(
    controller: MorphMenuController,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    onExitFinished: () -> Unit = {},
) {
    val state = controller.state ?: return
    val items = controller.items
    val generation = controller.generation
    val scope = rememberCoroutineScope()

    // First frame composes closed; open on the frame after, so the
    // morph has a start rect to interpolate from (first-click rule).
    LaunchedEffect(generation) {
        withFrameNanos { }
        withFrameNanos { }
        state.openWithAnchorCopy(controller.showAnchorCopy)
    }

    val dismissOnly: () -> Unit = {
        if (state.open) {
            state.close()
            controller.onDismiss?.invoke()
        }
    }
    val dismissWithAction: (MorphMenuItem) -> Unit = { item ->
        if (!item.enabled) {
            // Disabled rows never fire.
        } else if (state.open) {
            val gen = generation
            state.close()
            controller.onDismiss?.invoke()
            scope.launch {
                delay(MorphActionDelayMillis)
                // Reopened (or replaced) meanwhile: drop the stale action.
                if (!state.open && controller.state === state &&
                    controller.generation == gen
                ) {
                    item.onClick()
                }
            }
        } else {
            item.onClick()
        }
    }

    BackHandler(enabled = state.open) { dismissOnly() }

    if (backdrop == null) {
        ClassicMorphMenu(
            controller = controller,
            state = state,
            items = items,
            onExitFinished = onExitFinished,
            modifier = modifier,
        )
        return
    }

    val progress = remember(state) { Animatable(0f) }
    // The host composes in the closed state first (the two-frame
    // rule), so the exit branch must not clear before the first open.
    var hasOpened by remember(state) { mutableStateOf(false) }
    LaunchedEffect(state, state.open) {
        if (state.open) {
            hasOpened = true
            progress.animateTo(
                1f,
                spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else if (hasOpened) {
            progress.animateTo(
                0f,
                spring(
                    dampingRatio = 1f,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            // Exit truly finished: only now may the host unmount.
            if (controller.state === state && !state.open) {
                onExitFinished()
                controller.clear()
            }
        }
    }

    val anchor = state.anchorRect ?: return
    val density = LocalDensity.current
    var hostSize by remember { mutableStateOf(IntSize.Zero) }
    val p = progress.value
    val contentAlpha = (p * 1.5f - 0.35f).coerceIn(0f, 1f)
    val copyAlpha = (1f - p * 1.7f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { hostSize = it },
    ) {
        // Outside-tap scrim (transparent; just a gesture catcher).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { dismissOnly() },
        )

        if (hostSize != IntSize.Zero && items.isNotEmpty()) {
            val marginPx = with(density) { 12.dp.toPx() }
            val gapPx = with(density) { 8.dp.toPx() }
            val finalWidthPx = with(density) { MorphMenuWidth.toPx() }
            val finalHeightPx = with(density) {
                (MorphItemHeight * items.size + 12.dp).toPx()
            }
            val hostW = hostSize.width.toFloat()
            val hostH = hostSize.height.toFloat()
            var finalX = anchor.right - finalWidthPx
            var finalY = anchor.bottom + gapPx
            if (finalY + finalHeightPx > hostH - marginPx) {
                finalY = anchor.top - finalHeightPx - gapPx
            }
            finalX = finalX.coerceIn(
                marginPx,
                (hostW - finalWidthPx - marginPx).coerceAtLeast(marginPx),
            )
            finalY = finalY.coerceIn(
                marginPx,
                (hostH - finalHeightPx - marginPx).coerceAtLeast(marginPx),
            )
            val curX = lerpFloat(anchor.left, finalX, p)
            val curY = lerpFloat(anchor.top, finalY, p)
            val curW = lerpFloat(anchor.width, finalWidthPx, p).coerceAtLeast(1f)
            val curH = lerpFloat(anchor.height, finalHeightPx, p).coerceAtLeast(1f)
            val radiusDp = with(density) {
                lerpFloat(
                    state.anchorCornerRadius.toPx(),
                    MorphPanelRadius.toPx(),
                    p,
                ).toDp()
            }
            val shape = RoundedCornerShape(radiusDp)
            val blurPx = with(density) { 20.dp.toPx() }
            val tint = advancedGlassTint(0.45f)

            // The growing glass panel.
            Box(
                modifier = Modifier
                    .offset(x = with(density) { curX.toDp() }, y = with(density) { curY.toDp() })
                    .size(with(density) { curW.toDp() }, with(density) { curH.toDp() })
                    .shadow((14f * p).dp, shape)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(blurPx)
                        },
                        onDrawSurface = { drawRect(tint) },
                    )
                    .clip(shape),
            ) {
                Column(
                    modifier = Modifier
                        .alpha(contentAlpha)
                        .padding(6.dp),
                ) {
                    items.forEach { item ->
                        MorphMenuRow(item = item) { dismissWithAction(item) }
                    }
                }
            }

            // The trigger's copy: sits on the anchor, morphs and
            // fades as the panel absorbs it (reverse on close).
            val copy = state.triggerContent
            if (controller.showAnchorCopy && state.anchorCopyVisible && copy != null) {
                Box(
                    modifier = Modifier
                        .offset(
                            x = with(density) { anchor.left.toDp() },
                            y = with(density) { anchor.top.toDp() },
                        )
                        .size(
                            with(density) { anchor.width.toDp() },
                            with(density) { anchor.height.toDp() },
                        )
                        .graphicsLayer {
                            alpha = copyAlpha
                            scaleX = 1f + 0.12f * p
                            scaleY = 1f + 0.12f * p
                        },
                ) {
                    copy()
                    // Swallow taps on the copy so it cannot re-trigger.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {},
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphMenuRow(
    item: MorphMenuItem,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val contentColor = glassContentColor()
    val base = if (item.danger) MorphDangerColor else contentColor
    val color = if (item.enabled) base else base.copy(alpha = 0.38f)
    val pressBackground = when {
        !pressed -> Color.Transparent
        contentColor.luminance() > 0.5f -> Color.White.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MorphItemHeight)
            .clip(RoundedCornerShape(14.dp))
            .background(pressBackground)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = item.enabled,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = item.text,
            color = color,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Classic fallback (no glass): a plain Material DropdownMenu under
 * the anchor with its built-in fade/scale. The controller is
 * cleared shortly after close so the menu's own exit can play.
 */
@Composable
private fun ClassicMorphMenu(
    controller: MorphMenuController,
    state: MorphMenuState,
    items: List<MorphMenuItem>,
    onExitFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anchor = state.anchorRect
    LaunchedEffect(state, state.open) {
        if (!state.open) {
            delay(220)
            if (controller.state === state && !state.open) {
                onExitFinished()
                controller.clear()
            }
        }
    }
    if (anchor == null) return
    val density = LocalDensity.current
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.offset(
                x = with(density) { anchor.left.toDp() },
                y = with(density) { anchor.top.toDp() },
            ),
        ) {
            DropdownMenu(
                expanded = state.open,
                onDismissRequest = {
                    state.close()
                    controller.onDismiss?.invoke()
                },
                offset = DpOffset(0.dp, with(density) { anchor.height.toDp() }),
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        onClick = {
                            if (item.enabled) {
                                state.close()
                                controller.onDismiss?.invoke()
                                item.onClick()
                            }
                        },
                        enabled = item.enabled,
                    ) {
                        Text(
                            text = item.text,
                            color = when {
                                !item.enabled -> Color.Unspecified
                                item.danger -> MorphDangerColor
                                else -> Color.Unspecified
                            },
                        )
                    }
                }
            }
        }
    }
}
