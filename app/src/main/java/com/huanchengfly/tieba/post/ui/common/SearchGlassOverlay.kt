package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.TAU
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// Phase 612: fork of the stock Miuix GlassSearchOverlay
// (0.9.5-rc06, GlassSearchOverlay.kt) with one change the
// stock component cannot express: the search icon moves
// from the pill's left (decorative, no callback in rc06)
// to the right end as a tappable search button, so search
// is not enter-only. Geometry, the 400ms expand/collapse
// transition, cancel button, focus/keyboard handling and
// glass material are the stock ones; the unused rc06
// scroll-threshold material path and the progressive
// header band (both inert at the call sites, which never
// pass scrollOffset) are dropped. Defaults still come
// from the stock GlassSearchOverlayDefaults.
// Phase 613: the clear (x) button moves to the pill's
// left end, ahead of the text; the search button stays
// at the right end.
// Phase 614: autoShowKeyboard lets a page that already
// submitted before the overlay expanded (forum search
// history tap inside its 250ms entry delay) keep the
// keyboard down instead of the expand effect raising
// it over the results.

// Map one second of spring motion onto the 400ms search
// transition (stock SearchModeEasing, verbatim).
private val SearchModeEasing: Easing = run {
    val omega = TAU / 0.75f
    val stiffness = (omega * omega).toFloat()
    val damping = (0.98f * 2.0 * omega).toFloat()
    val decay = -damping / 2f
    val frequency = sqrt(-(damping.toDouble() * damping - stiffness.toDouble() * 4)).toFloat() / 2f
    val sineCoefficient = decay / frequency
    Easing { fraction ->
        (
            1.0 + exp((decay * fraction).toDouble()) *
                (-cos((frequency * fraction).toDouble()) + sineCoefficient * sin((frequency * fraction).toDouble()))
            ).toFloat()
    }
}

@Composable
fun SearchGlassOverlay(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Search",
    blurEnabled: Boolean = true,
    autoShowKeyboard: Boolean = true,
    content: @Composable ColumnScope.(String) -> Unit = {},
) {
    val transition = updateTransition(expanded, label = "glassSearch")
    val progress = transition.animateFloat(
        transitionSpec = { tween(400, easing = SearchModeEasing) },
        label = "glassSearchGeometry",
    ) { if (it) 1f else 0f }
    val cancelAlpha = transition.animateFloat(
        transitionSpec = { tween(150, delayMillis = if (targetState) 100 else 0, easing = LinearEasing) },
        label = "glassSearchCancelMaterial",
    ) { if (it) 1f else 0f }
    val queryState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val direction = LocalLayoutDirection.current
    val active by remember(expanded, progress) {
        computedStateOf { expanded || progress.value > 1f / 255f }
    }
    LaunchedEffect(expanded) {
        queryState.clearText()
        if (expanded) {
            focusRequester.requestFocus()
            if (autoShowKeyboard) keyboard?.show()
        } else if (active) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    if (!active) return
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = expanded,
        onBackCompleted = onDismissRequest,
    )
    val colors = MiuixTheme.colorScheme
    val hintColor = colors.onSurfaceContainerHigh
    fun submit() {
        val query = queryState.text.toString()
        if (query.isBlank()) return
        keyboard?.hide()
        onSearch(query)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyUp) {
                    onDismissRequest()
                    true
                } else {
                    false
                }
            },
    ) {
        // Block input through the faded bar and its padding
        // until exit completes (stock).
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind { drawRect(colors.surface.copy(alpha = progress.value.coerceIn(0f, 1f))) }
                .clickable(interactionSource = null, indication = null) { keyboard?.hide() },
        )
        val blurActive = blurEnabled && isRuntimeShaderSupported()
        val contentBackdrop = if (blurActive) rememberLayerBackdrop() else null
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (contentBackdrop != null) Modifier.layerBackdrop(contentBackdrop) else Modifier)
                    .background(colors.surface),
            ) {
                content(queryState.text.toString())
            }
            val pillShape = remember { GlassShape(GlassSearchOverlayDefaults.BarHeight / 2) }
            val glassPillModifier = if (contentBackdrop != null) {
                Modifier
                    .glassShadow(pillShape, GlassSearchOverlayDefaults.shadow(), 1f)
                    .glass(
                        backdrop = contentBackdrop,
                        shape = pillShape,
                        style = GlassDefaults.Style,
                        material = GlassSearchOverlayDefaults.material(),
                        stroke = GlassSearchOverlayDefaults.stroke(),
                        shading = false,
                    )
            } else {
                Modifier.background(colors.surfaceContainerHigh, CircleShape)
            }
            val topInsets = WindowInsets.statusBars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(topInsets)
                    .padding(
                        horizontal = GlassSearchOverlayDefaults.HorizontalPadding,
                        vertical = GlassSearchOverlayDefaults.VerticalPadding,
                    )
                    .graphicsLayer { translationY = -topInsets.getTop(this) * (1f - progress.value) },
            ) {
                BasicTextField(
                    state = queryState,
                    enabled = expanded,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = {
                        // Stock only hid the keyboard and the
                        // pages inferred submit from the IME
                        // hiding; submit explicitly, the pages'
                        // lastSubmitted guard dedupes the IME
                        // path. Blank keeps the stock hide.
                        if (queryState.text.isBlank()) keyboard?.hide() else submit()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val endSpace = (54.dp.toPx() * progress.value).toInt()
                            val width = (constraints.maxWidth - endSpace).coerceAtLeast(0)
                            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                            layout(constraints.maxWidth, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .height(GlassSearchOverlayDefaults.BarHeight)
                        .focusRequester(focusRequester),
                    decorator = { field ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(glassPillModifier),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    // Phase 613: the clear (x)
                                    // button sits at the left
                                    // end, so the start inset
                                    // tightens to match the
                                    // search button's end inset
                                    // while it is showing.
                                    .padding(
                                        start = if (queryState.text.isNotEmpty()) 8.dp else 16.dp,
                                        end = 8.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (queryState.text.isNotEmpty()) {
                                    SearchClearButton(
                                        onClick = {
                                            queryState.clearText()
                                            focusRequester.requestFocus()
                                        },
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    if (queryState.text.isEmpty()) {
                                        Text(label, color = hintColor, style = MiuixTheme.textStyles.body1)
                                    }
                                    field()
                                }
                                // Phase 612: the stock left
                                // search icon, moved to the
                                // right end and tappable.
                                // Blank query is a no-op (the
                                // keyboard stays up); tint
                                // lifts from hint to onSurface
                                // once there is something to
                                // search.
                                IconButton(
                                    onClick = { submit() },
                                    enabled = expanded,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        AppIcons.SearchIcon,
                                        contentDescription = "Search",
                                        modifier = Modifier.size(28.dp),
                                        tint = if (queryState.text.isBlank()) hintColor else colors.onSurface,
                                    )
                                }
                            }
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            val fraction = progress.value
                            translationX = 66.dp.toPx() * (1f - fraction) * if (direction == LayoutDirection.Ltr) 1f else -1f
                            scaleX = fraction
                            scaleY = fraction
                            alpha = cancelAlpha.value
                            val blur = 50f * (1f - cancelAlpha.value)
                            renderEffect = if (blurActive && blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
                        },
                ) {
                    IconButton(
                        onClick = onDismissRequest,
                        enabled = expanded,
                        modifier = Modifier
                            .size(GlassSearchOverlayDefaults.BarHeight)
                            .then(glassPillModifier),
                    ) {
                        Icon(
                            AppIcons.CloseIcon,
                            contentDescription = "Cancel",
                            modifier = Modifier.size(28.dp),
                            tint = colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}
