/*
 * Phase 143: the comment editor redone as a persistent,
 * focus-driven glass composer at the bottom of the
 * thread page (the 142 modal-sheet session model is
 * retired). Structure follows the user's spec, modelled
 * on QxTeak/bdFun's composer (GPL-3.0; this project is
 * GPL-3.0 too):
 *
 *  - Collapsed, the composer is invisible: the page's
 *    own glass reply capsule (46dp) is the trigger.
 *    Tapping it -- or any reply button -- only sets the
 *    reply target and bumps a focus signal. Nothing
 *    flips an "editing" flag directly.
 *  - The host consumes the signal idempotently
 *    (consumed-tick dedupe), waits 60 ms (so a closing
 *    popup cannot steal the focus back), then asks the
 *    field to take focus and raise the keyboard.
 *    `editing` becomes true only from the field's own
 *    focus callback -- if the keyboard never comes up,
 *    the panel never hangs in the air.
 *  - The panel rides the keyboard: keyboardHeight is
 *    remembered from the IME animation target (only
 *    when target > nav + 40dp), progress is
 *    (ime - nav) / (keyboardHeight - nav) clamped to
 *    0..1, and the whole panel shifts with
 *    translationY = editorHeight * (1 - progress).
 *    editorHeight is measured live with onSizeChanged
 *    (field + toolbar + status + auxiliary panel); no
 *    fixed screen ratios anywhere. With an auxiliary
 *    panel open, progress is pinned to 1 and the bottom
 *    inset drops to the navigation bar.
 *  - The grabber (45x4dp, press alpha 0.2 -> 0.35,
 *    scaleY 1.15, width 45 -> 55dp) drags the panel with
 *    the Miuix damping rules; release past velocity
 *    800dp/s or offset 150dp flings it off, otherwise it
 *    springs back. Drag-dismiss is gated by
 *    allowDismiss = !docked && panel != EMOJI, with
 *    docked re-checked from the real IME bottom --
 *    while the keyboard is truly up, the grabber is
 *    visual feedback only.
 *  - Every close path (drag fling, blank tap, back key,
 *    IME dismissed, close button, send success) only
 *    bumps the dismiss signal; one consumer runs exit():
 *    spring out with folmeSpring(0.9, 0.38), then flush
 *    the draft, clear the field focus, hide the
 *    keyboard and reset the target -- one cleanup
 *    sequence, no timing forks, no keyboard popping
 *    back after the panel is gone.
 *  - Drafts stay keyed by the reply target
 *    (thread : post : sub-post, the existing draft
 *    store): switching targets flushes the old draft on
 *    dispose and loads the new one, so coming back to a
 *    target restores its half-written text.
 *
 * The host lives OUTSIDE the page's backdrop recording
 * (same overlay layer as the sub-posts sheet) so the
 * panel's glass can sample the page.
 */
package com.huanchengfly.tieba.post.ui.page.reply

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassUserBlurMultiplier
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.topGlassBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Shared state between the thread page (which owns the
 * reply triggers), this host (which owns the motion and
 * the close sequence) and the editor content (which
 * owns the field). Signals are monotonic ticks consumed
 * idempotently by the host, mirroring bdFun's
 * requestReplyFocus / dismissReply page state.
 */
@Stable
class ReplyComposerState {
    /** Current reply target; null = the thread itself. */
    var target by mutableStateOf<ReplyArgs?>(null)

    /** True only while the field really holds focus. */
    var editing by mutableStateOf(false)

    /** Set by the content while its warning dialog is up. */
    var blockingDialog by mutableStateOf(false)

    var focusSignal by mutableIntStateOf(0)
    var consumedFocus by mutableIntStateOf(0)
    var dismissSignal by mutableIntStateOf(0)
    var consumedDismiss by mutableIntStateOf(0)

    // Hooks registered by the editor content (it owns
    // the AndroidView field); null while it is not
    // composed.
    var focusFieldHook: (() -> Unit)? = null

    // Phase 593: gate in front of the focus request.
    // The content registers it; the host hands it the
    // proceed action (focus + keyboard) and the gate
    // decides when -- or whether -- it runs. With the
    // risk warning on, the warning shows first and the
    // panel only rises after the user chooses to
    // continue; cancelling never raises it at all.
    var warningGateHook: ((proceed: () -> Unit) -> Unit)? = null
    var clearFocusHook: (() -> Unit)? = null
    var flushDraftHook: (() -> Unit)? = null

    fun requestReply(args: ReplyArgs) {
        target = args
        focusSignal++
    }

    fun requestDismiss() {
        dismissSignal++
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplyComposerHost(
    state: ReplyComposerState,
    defaultTarget: ReplyArgs,
    backdrop: MiuixLayerBackdrop?,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val effectiveTarget = state.target ?: defaultTarget
    val onBack = remember(state) { { state.requestDismiss() } }

    // Focus signal consumer: dedupe, wait 60 ms so a
    // closing popup cannot steal the focus back, then
    // ask the field to focus. Editing flips only from
    // the field's own focus callback.
    LaunchedEffect(state.focusSignal) {
        val tick = state.focusSignal
        if (tick == 0 || tick == state.consumedFocus) {
            return@LaunchedEffect
        }
        state.consumedFocus = tick
        delay(60)
        // Phase 593: through the warning gate first --
        // no focus, no keyboard, no panel until the
        // gate lets the proceed action run.
        val proceed: () -> Unit = { state.focusFieldHook?.invoke() }
        val gate = state.warningGateHook
        if (gate != null) gate(proceed) else proceed()
    }

    // Phase 150: composed only while editing, so the
    // callback registers when the session starts. The
    // old always-composed handler registered at page
    // start, so a sub-posts sheet opened later outranked
    // it (callbacks fire most-recent-first): with an
    // emoji/image panel open, Back closed the sheet and
    // left this composer floating over the thread page.
    if (state.editing) {
        BackHandler {
            state.requestDismiss()
        }
    }

    DisposableEffect(state) {
        onDispose { state.editing = false }
    }

    key(effectiveTarget) {
        val viewModel = pageViewModel<ReplyViewModel>(
            key = "reply-composer-${effectiveTarget.threadId}-" +
                "${effectiveTarget.postId}-${effectiveTarget.subPostId}"
        )
        val panelType by viewModel.uiState.collectPartialAsState(
            prop1 = ReplyUiState::replyPanelType,
            initial = ReplyPanelType.NONE
        )

        val navPx = WindowInsets.navigationBars.getBottom(density)
        val imePx = WindowInsets.ime.getBottom(density)
        val targetPx = WindowInsets.imeAnimationTarget.getBottom(density)
        val docked = imePx > navPx

        // Remember the keyboard height from the animation
        // TARGET (stable), never from the instantaneous
        // inset, and never while an auxiliary panel is
        // open.
        var keyboardHeightPx by remember { mutableIntStateOf(0) }
        val fortyDpPx = with(density) { 40.dp.toPx() }
        SideEffect {
            if (panelType == ReplyPanelType.NONE &&
                targetPx > navPx + fortyDpPx
            ) {
                keyboardHeightPx = targetPx
            }
        }
        val imeProgress = if (keyboardHeightPx > navPx) {
            ((imePx - navPx).toFloat() / (keyboardHeightPx - navPx))
                .coerceIn(0f, 1f)
        } else {
            0f
        }

        val exitProgress = remember { Animatable(1f) }
        var exiting by remember { mutableStateOf(false) }
        val progress = when {
            exiting -> exitProgress.value
            panelType != ReplyPanelType.NONE -> 1f
            else -> imeProgress
        }

        fun exit() {
            if (exiting) return
            exiting = true
            val capturedTarget = effectiveTarget
            keyboardController?.hide()
            scope.launch {
                exitProgress.snapTo(progress)
                exitProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = folmeSpring(
                        damping = 0.9f,
                        response = 0.38f
                    )
                )
                // Phase 146: clean up only if this session
                // is still the current one -- a stale exit
                // (the user already reopened the editor
                // for another target) must not clear the
                // new session's focus or target.
                val stillCurrent =
                    (state.target ?: defaultTarget) == capturedTarget
                if (stillCurrent) {
                    // One cleanup sequence for every close
                    // path: flush the draft, reset the
                    // auxiliary panel, clear the field
                    // focus (editing falls with it), hide
                    // the keyboard, reset the target.
                    //
                    // The panel reset is load-bearing:
                    // for a thread-level session the
                    // target is null before and after, so
                    // this block (and its ViewModel) never
                    // restarts -- without an explicit
                    // SwitchPanel(NONE) the panel type
                    // stayed EMOJI/IMAGE, progress stayed
                    // pinned at 1, and the sheet sprang
                    // back up after sliding down, with
                    // editing already false so the next
                    // back press left the page (the user's
                    // dip-and-rise report).
                    state.flushDraftHook?.invoke()
                    viewModel.send(
                        ReplyUiIntent.SwitchPanel(ReplyPanelType.NONE)
                    )
                    state.clearFocusHook?.invoke()
                    keyboardController?.hide()
                    state.editing = false
                    state.target = null
                }
                exiting = false
            }
        }

        // Dismiss signal consumer: every close path lands
        // here and nowhere else.
        LaunchedEffect(state.dismissSignal) {
            val tick = state.dismissSignal
            if (tick == 0 || tick == state.consumedDismiss) {
                return@LaunchedEffect
            }
            state.consumedDismiss = tick
            exit()
        }

        ComposerImeDismissEffect(
            editing = state.editing && !exiting,
            auxiliary = panelType != ReplyPanelType.NONE ||
                state.blockingDialog,
            dismiss = { state.requestDismiss() }
        )

        val allowDismiss = !docked &&
            panelType != ReplyPanelType.EMOJI && !exiting
        var editorHeightPx by remember { mutableIntStateOf(0) }
        val dragOffsetY = remember { Animatable(0f) }
        val panelTouchActive = progress > 0.05f || state.editing

        val dimColor = MiuixTheme.colorScheme.windowDimming
        val panelShape = RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp
        )
        val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
        val userBlurMultiplier = rememberGlassUserBlurMultiplier()
        val bottomInset = if (panelType != ReplyPanelType.NONE) {
            with(density) { navPx.toDp() }
        } else {
            with(density) { maxOf(imePx, navPx).toDp() }
        }
        // Phase 149: the slide-down distance must cover
        // the bottom inset too. editorHeightPx measures
        // only the inner column (grabber + content); the
        // outer column adds this inset as bottom padding,
        // so shifting by the content height alone left a
        // navigation-bar-tall slice of the collapsed
        // panel visible at the screen's bottom edge -- a
        // pale glass strip that rode over every page
        // (and over the sub-posts sheet, where the user
        // spotted it as an extra white bar).
        val bottomInsetPx = with(density) { bottomInset.toPx() }

        Box(modifier = Modifier.fillMaxSize()) {
            // Scrim: visible and tappable only while
            // editing; a blank tap is one of the unified
            // close paths.
            if (state.editing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val dragFactor =
                                if (editorHeightPx > 0) {
                                    1f - (dragOffsetY.value / editorHeightPx)
                                        .coerceIn(0f, 1f)
                                } else {
                                    1f
                                }
                            drawRect(
                                dimColor.copy(
                                    alpha = dimColor.alpha * dragFactor *
                                        progress
                                )
                            )
                        }
                        .pointerInput(Unit) {
                            detectTapGestures {
                                state.requestDismiss()
                            }
                        }
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY =
                                (editorHeightPx + bottomInsetPx) *
                                    (1f - progress) +
                                    dragOffsetY.value
                        }
                        .clip(panelShape)
                        .then(
                            if (backdrop != null) {
                                Modifier
                                    .topGlassBackdrop(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        userBlurMultiplier = userBlurMultiplier,
                                        shape = panelShape,
                                        performanceMode = rememberGlassPerformanceMode()
                                    )
                                    // Phase 142.3: a surface
                                    // wash over the blur keeps
                                    // the glass readable.
                                    .background(
                                        MiuixTheme.colorScheme
                                            .surfaceContainer
                                            .copy(alpha = 0.6f)
                                    )
                            } else {
                                Modifier.background(
                                    MiuixTheme.colorScheme.surfaceContainer
                                )
                            }
                        )
                        .then(
                            if (panelTouchActive) {
                                Modifier.clickable(
                                    interactionSource = null,
                                    indication = null
                                ) {}
                            } else {
                                Modifier
                            }
                        )
                        .padding(bottom = bottomInset)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged {
                                editorHeightPx = it.height
                            }
                    ) {
                        ReplyComposerGrabber(
                            active = panelTouchActive,
                            allowDismiss = allowDismiss,
                            dragOffsetY = dragOffsetY,
                            editorHeightPx = { editorHeightPx },
                            onFlingDismiss = {
                                state.requestDismiss()
                            }
                        )
                        ReplyPageContent(
                            viewModel = viewModel,
                            onBack = onBack,
                            forumId = effectiveTarget.forumId,
                            forumName = effectiveTarget.forumName,
                            threadId = effectiveTarget.threadId,
                            postId = effectiveTarget.postId,
                            subPostId = effectiveTarget.subPostId,
                            replyUserId = effectiveTarget.replyUserId,
                            replyUserName = effectiveTarget.replyUserName,
                            replyUserPortrait = effectiveTarget.replyUserPortrait,
                            tbs = effectiveTarget.tbs,
                            isSheet = true,
                            composerState = state
                        )
                    }
                }
            }
        }
    }
}

/**
 * The 45x4dp grabber strip. Press feedback: alpha
 * 0.2 -> 0.35, scaleY 1.15, width 45 -> 55dp. The
 * draggable supplies the fling velocity (its internal
 * velocity tracker); damping follows the Miuix sheet
 * (upward always damped, downward damped while dismiss
 * is not allowed, so a docked keyboard turns the
 * handle into pure visual feedback). On release:
 * velocity > 800dp/s or offset > 150dp flings the panel
 * off through the unified dismiss signal, otherwise it
 * springs back.
 */
@Composable
private fun ReplyComposerGrabber(
    active: Boolean,
    allowDismiss: Boolean,
    dragOffsetY: Animatable<Float, *>,
    editorHeightPx: () -> Int,
    onFlingDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val allowDismissState = rememberUpdatedState(allowDismiss)
    val pressWidth = remember { Animatable(45f) }
    val pressScale = remember { Animatable(1f) }
    val pressAlpha = remember { Animatable(0.2f) }

    fun pressDown() {
        scope.launch {
            pressWidth.animateTo(55f, tween(durationMillis = 100))
        }
        scope.launch {
            pressScale.animateTo(1.15f, tween(durationMillis = 100))
        }
        scope.launch {
            pressAlpha.animateTo(0.35f, tween(durationMillis = 100))
        }
    }

    fun pressUp() {
        scope.launch {
            pressWidth.animateTo(45f, tween(durationMillis = 150))
        }
        scope.launch {
            pressScale.animateTo(1f, tween(durationMillis = 150))
        }
        scope.launch {
            pressAlpha.animateTo(0.2f, tween(durationMillis = 150))
        }
    }

    var grabberModifier = Modifier
        .fillMaxWidth()
        .height(24.dp)
    if (active) {
        grabberModifier = grabberModifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressDown()
                        tryAwaitRelease()
                        pressUp()
                    }
                )
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    val current = dragOffsetY.value
                    val next = current + delta
                    val final = when {
                        next < 0f ->
                            (current + delta * 0.1f).coerceAtMost(0f)
                        !allowDismissState.value -> {
                            val damped =
                                if (delta > 0) delta * 0.1f else delta
                            (current + damped).coerceAtLeast(0f)
                        }
                        else -> next
                    }
                    scope.launch { dragOffsetY.snapTo(final) }
                },
                onDragStarted = { pressDown() },
                onDragStopped = { velocity ->
                    pressUp()
                    scope.launch {
                        val dismissThresholdPx =
                            with(density) { 150.dp.toPx() }
                        val velocityThresholdPx =
                            with(density) { 800.dp.toPx() }
                        val height = editorHeightPx().toFloat()
                        val shouldDismiss = allowDismissState.value && (
                            velocity > velocityThresholdPx ||
                                (dragOffsetY.value > dismissThresholdPx &&
                                    velocity > -velocityThresholdPx)
                            )
                        if (shouldDismiss && height > 0f) {
                            dragOffsetY.animateTo(
                                targetValue = height,
                                animationSpec = folmeSpring(
                                    damping = 0.85f,
                                    response = 0.4f
                                ),
                                initialVelocity = velocity
                            )
                            onFlingDismiss()
                        } else {
                            val effectiveVelocity =
                                if (!allowDismissState.value &&
                                    velocity > 0
                                ) {
                                    0f
                                } else {
                                    velocity
                                }
                            dragOffsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = folmeSpring(
                                    damping = 0.85f,
                                    response = 0.4f
                                ),
                                initialVelocity = effectiveVelocity
                            )
                        }
                    }
                }
            )
    }

    Box(
        modifier = grabberModifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { scaleY = pressScale.value }
                .width(pressWidth.value.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                        .copy(alpha = pressAlpha.value)
                )
        )
    }
}
