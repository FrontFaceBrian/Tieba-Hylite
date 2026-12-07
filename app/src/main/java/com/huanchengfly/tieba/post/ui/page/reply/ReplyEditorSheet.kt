/*
 * Phase 142: the comment editor as a HyperOS-style
 * pull-down-to-dismiss glass bottom sheet.
 *
 * The shell mirrors the sub-posts sheet (Miuix's bottom
 * sheet layout, phases 75+): glass panel, 45x4dp grabber
 * with press feedback, drag-follow with a synced dim,
 * fling-off at velocity > 800dp/s or offset > 150dp,
 * folmeSpring(damping = 0.9, response = 0.38) show/hide,
 * and onDismissFinished only after the close animation
 * so the host unmounts a fully-gone sheet.
 *
 * Editor specialisations (after QxTeak/bdFun's
 * CommentEditorSheet / ComposerImeDismissEffect,
 * GPL-3.0):
 *  - the panel height is measured live (onSizeChanged)
 *    and every displacement / drag distance derives
 *    from it, never from a fixed screen ratio;
 *  - the panel rides the IME: progress is
 *    (ime - nav) / (keyboardHeight - nav), with
 *    keyboardHeight remembered from the IME animation
 *    target; with an auxiliary panel open progress is
 *    pinned to 1;
 *  - drag-dismiss is gated by
 *    allowDismiss = !docked && panel != EMOJI, where
 *    docked is re-checked from the real IME bottom
 *    (floating keyboards / some ROMs misreport
 *    isImeVisible);
 *  - both close paths (keyboard dismissed, drag
 *    fling, close button, send success) funnel into
 *    one close(): exit animation, then
 *    onDismissFinished, focus cleared and the draft
 *    flushed -- so the keyboard never pops back after
 *    the sheet is gone.
 *
 * The host must live OUTSIDE the page's backdrop
 * recording (same overlay layer as the sub-posts
 * sheet) so the panel's glass can sample the page.
 */
package com.huanchengfly.tieba.post.ui.page.reply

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassUserBlurMultiplier
import com.huanchengfly.tieba.post.ui.widgets.compose.topGlassBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class ReplySheetMode { FollowIme, Animated, Closing }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplyEditorSheet(
    target: ReplyArgs,
    show: Boolean,
    backdrop: MiuixLayerBackdrop?,
    onDismissFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val viewModel = pageViewModel<ReplyViewModel>(
        key = "reply-sheet-${target.threadId}-${target.postId}-${target.subPostId}"
    )
    val panelType by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replyPanelType,
        initial = ReplyPanelType.NONE
    )
    val panelTypeState = rememberUpdatedState(panelType)

    // Docked = the IME really occupies height above the
    // navigation bar (never trust isImeVisible alone).
    // The insets objects are captured here, in
    // composition scope: the WindowInsets.ime /
    // imeAnimationTarget / navigationBars properties are
    // @Composable and cannot be read inside snapshotFlow.
    val imeInsets = WindowInsets.ime
    val imeTargetInsets = WindowInsets.imeAnimationTarget
    val navInsets = WindowInsets.navigationBars
    val navBottomPx = navInsets.getBottom(density)
    val imeBottomPx = imeInsets.getBottom(density)
    val docked = imeBottomPx > navBottomPx

    // Remembered keyboard height from the IME animation
    // target (spec: only when target clears nav + 40dp,
    // and never while an auxiliary panel is open).
    var keyboardHeightPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val fortyDpPx = with(density) { 40.dp.toPx() }
        snapshotFlow { imeTargetInsets.getBottom(density) }
            .collect { targetBottom ->
                val nav = navInsets.getBottom(density)
                if (panelTypeState.value == ReplyPanelType.NONE &&
                    targetBottom > nav + fortyDpPx
                ) {
                    keyboardHeightPx = targetBottom
                }
            }
    }

    val panelProgress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var panelHeightPx by remember { mutableIntStateOf(0) }
    var closing by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(ReplySheetMode.FollowIme) }
    val currentOnDismissFinished by rememberUpdatedState(onDismissFinished)
    val draftFlushRef = remember {
        mutableStateOf<(() -> Unit)?>(null)
    }

    fun finish() {
        draftFlushRef.value?.invoke()
        focusManager.clearFocus()
        keyboardController?.hide()
        currentOnDismissFinished()
    }

    fun close() {
        if (closing) return
        closing = true
        mode = ReplySheetMode.Closing
        keyboardController?.hide()
        scope.launch {
            panelProgress.animateTo(
                targetValue = 0f,
                animationSpec = folmeSpring(damping = 0.9f, response = 0.38f)
            )
            finish()
        }
    }

    // Open choreography: follow the IME up; if no docked
    // keyboard ever rises (floating / hardware), spring
    // the panel in on its own so it is never stuck hidden.
    LaunchedEffect(show) {
        if (show) {
            closing = false
            mode = ReplySheetMode.FollowIme
            delay(400)
            if (!closing && panelProgress.value < 0.05f &&
                panelTypeState.value == ReplyPanelType.NONE
            ) {
                mode = ReplySheetMode.Animated
                panelProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = folmeSpring(damping = 0.9f, response = 0.38f)
                )
            }
        }
    }

    // IME following: progress = (ime - nav) /
    // (keyboardHeight - nav), snapped per IME frame.
    LaunchedEffect(mode) {
        if (mode != ReplySheetMode.FollowIme) return@LaunchedEffect
        snapshotFlow { imeInsets.getBottom(density) }
            .collect { imeBottom ->
                val nav = navInsets.getBottom(density)
                val kh = keyboardHeightPx
                val p = if (kh > nav) {
                    ((imeBottom - nav).toFloat() / (kh - nav)).coerceIn(0f, 1f)
                } else {
                    0f
                }
                if (!closing) panelProgress.snapTo(p)
            }
    }

    // Auxiliary panel open: pin progress to 1 with the
    // sheet spring. Back to NONE: resume IME following
    // (the content re-shows the keyboard itself).
    LaunchedEffect(panelType) {
        if (closing) return@LaunchedEffect
        if (panelType != ReplyPanelType.NONE) {
            mode = ReplySheetMode.Animated
            panelProgress.animateTo(
                targetValue = 1f,
                animationSpec = folmeSpring(damping = 0.9f, response = 0.38f)
            )
        } else if (mode == ReplySheetMode.Animated) {
            mode = ReplySheetMode.FollowIme
        }
    }

    ComposerImeDismissEffect(
        editing = show && !closing,
        auxiliary = panelType != ReplyPanelType.NONE,
        dismiss = { close() }
    )

    MyBackHandler(
        enabled = show && !closing &&
            panelType == ReplyPanelType.NONE && !docked
    ) { close() }

    val allowDismiss = !docked && panelType != ReplyPanelType.EMOJI && !closing

    val dimColor = MiuixTheme.colorScheme.windowDimming
    val panelShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val isDark = ExtendedTheme.colors.text.luminance() > 0.5f
    val userBlurMultiplier = rememberGlassUserBlurMultiplier()
    val bottomInset = if (panelType != ReplyPanelType.NONE) {
        with(density) { navBottomPx.toDp() }
    } else {
        with(density) { maxOf(imeBottomPx, navBottomPx).toDp() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dim layer; its alpha follows the panel progress
        // and the drag offset, like the Miuix sheet.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFactor = if (allowDismiss && panelHeightPx > 0) {
                        1f - (dragOffsetY.value / panelHeightPx).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    drawRect(
                        dimColor.copy(
                            alpha = dimColor.alpha * dragFactor * panelProgress.value
                        )
                    )
                }
                .pointerInput(allowDismiss) {
                    detectTapGestures {
                        // Phase 142.2: only a fully-open
                        // sheet can be tap-dismissed; a tap
                        // landing while the panel is still
                        // rising must not kill the session.
                        if (allowDismiss && panelProgress.value > 0.9f) {
                            close()
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { panelHeightPx = it.height }
                    .graphicsLayer {
                        translationY = panelHeightPx * (1f - panelProgress.value) +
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
                                    shape = panelShape
                                )
                                // Phase 142.3: the bare top-bar
                                // glass read too transparent for
                                // a big editor panel (user
                                // report); a surface wash over
                                // the blur keeps the glass feel
                                // but restores readability.
                                .background(
                                    MiuixTheme.colorScheme.surfaceContainer
                                        .copy(alpha = 0.6f)
                                )
                        } else {
                            Modifier.background(
                                MiuixTheme.colorScheme.surfaceContainer
                            )
                        }
                    )
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) {}
                    .padding(bottom = bottomInset)
            ) {
                ReplySheetGrabber(
                    allowDismiss = allowDismiss,
                    dragOffsetY = dragOffsetY,
                    panelHeightPx = { panelHeightPx },
                    onFlingDismiss = {
                        // The drag itself was the exit
                        // animation; finish through the
                        // same close() as every other path.
                        close()
                    }
                )
                ReplyPageContent(
                    viewModel = viewModel,
                    onBack = { close() },
                    forumId = target.forumId,
                    forumName = target.forumName,
                    threadId = target.threadId,
                    postId = target.postId,
                    subPostId = target.subPostId,
                    replyUserId = target.replyUserId,
                    replyUserName = target.replyUserName,
                    replyUserPortrait = target.replyUserPortrait,
                    tbs = target.tbs,
                    isSheet = true,
                    draftFlushRef = draftFlushRef
                )
            }
        }
    }
}

/**
 * The 45x4dp grabber strip. Press feedback: alpha
 * 0.2 -> 0.35, scaleY 1.15, width 45 -> 55dp (the Miuix
 * sheet's numbers). Dragging follows the finger with
 * the Miuix damping rules (upward always damped; down-
 * ward damped while dismiss is not allowed, so a docked
 * keyboard turns the handle into pure visual feedback).
 * On release: velocity > 800dp/s or offset > 150dp
 * flings the panel off with inertia, otherwise it
 * springs back.
 */
@Composable
private fun ReplySheetGrabber(
    allowDismiss: Boolean,
    dragOffsetY: Animatable<Float, *>,
    panelHeightPx: () -> Int,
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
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
                            val damped = if (delta > 0) delta * 0.1f else delta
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
                        val dismissThresholdPx = with(density) { 150.dp.toPx() }
                        val velocityThresholdPx = with(density) { 800.dp.toPx() }
                        val height = panelHeightPx().toFloat()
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
                                if (!allowDismissState.value && velocity > 0) {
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
            ),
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
