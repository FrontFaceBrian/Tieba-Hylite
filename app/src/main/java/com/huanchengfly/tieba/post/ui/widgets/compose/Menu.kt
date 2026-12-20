package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import kotlinx.coroutines.flow.filterIsInstance
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlinx.coroutines.launch

/**
 * Phase 420: long-press menu row on the original GlassPopupItem
 * spacing (10dp vertical / 20dp horizontal, 44dp min height --
 * the same item metrics as the glass popup menus), replacing
 * DropdownImpl rows whose first/last 20dp + middle 12dp padding
 * left noticeably more blank space in the morph panel.
 */
@Composable
fun MorphMenuItem(
    text: String,
    onClick: () -> Unit,
) {
    GlassPopupItem(
        text = text,
        // Phase 74: explicit theme color, see TeakMorphMenuOverlay.
        contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
        onClick = onClick,
    )
}

class MenuScope(
    private val menuState: MenuState,
    private val onDismiss: (() -> Unit)? = null,
) {
    /**
     * Phase 61: when the morph bridge renders this menu, dismiss()
     * routes to the morph host instead of the legacy popup state.
     */
    internal var morphDismiss: (() -> Unit)? = null

    fun dismiss() {
        val morph = morphDismiss
        if (morph != null) {
            morph()
            return
        }
        onDismiss?.invoke()
        menuState.expanded = false
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClickMenu(
    menuContent: @Composable MenuScope.() -> Unit,
    modifier: Modifier = Modifier,
    menuState: MenuState = rememberMenuState(),
    menuShape: Shape = RoundedCornerShape(14.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    indication: Indication? = LocalIndication.current,
    triggerShape: Shape? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val menuScope = MenuScope(menuState, onDismiss)
    var lastClickTime by remember { mutableLongStateOf(0L) }
    val clickableInterval = 500L
    LaunchedEffect(key1 = null) {
        launch {
            interactionSource.interactions
                .filterIsInstance<PressInteraction.Press>()
                .collect {
                    menuState.offset = it.pressPosition
                }
        }
    }
    // Phase 61: when the activity-root morph controller is in scope,
    // this menu rides the glass morph host; the legacy WindowListPopup
    // below remains as the fallback when it is not.
    val morphController = LocalTeakMorphMenu.current
    if (morphController != null) {
        val morphState = rememberTeakMorphMenuState()
        DisposableEffect(morphController, morphState) {
            onDispose {
                menuState.morphDismissHook = null
                if (morphController.state === morphState) morphController.hide()
            }
        }
        val openMorph: () -> Unit = {
            morphController.showContent(
                state = morphState,
                onDismiss = { onDismiss?.invoke() },
            ) { dismiss ->
                SideEffect { menuState.morphDismissHook = { dismiss {} } }
                val scope = MenuScope(menuState, onDismiss)
                scope.morphDismiss = { dismiss {} }
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    scope.menuContent()
                }
            }
        }
        // Sites that open via the menu state itself (TabClickMenu's
        // toggle on the selected tab) bridge through here too.
        LaunchedEffect(menuState.expanded) {
            if (menuState.expanded) {
                menuState.expanded = false
                openMorph()
            }
        }
        TeakMorphMenuAnchor(
            state = morphState,
            cornerRadius = 20.dp,
            autoOpen = false,
            onClick = {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastClickTime >= clickableInterval) {
                    openMorph()
                }
                lastClickTime = currentTime
            },
        ) { injectedOnClick ->
            Box(
                modifier = (if (triggerShape != null) Modifier.clip(triggerShape) else Modifier)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = indication,
                        onClick = injectedOnClick,
                    )
            ) {
                content()
            }
        }
        return
    }
    Box {
        val triggerModifier = if (triggerShape != null) Modifier.clip(triggerShape) else Modifier
        Box(
            modifier = triggerModifier
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    onClick = {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastClickTime >= clickableInterval) {
                            menuState.expanded = true
                        }
                        lastClickTime = currentTime
                    }
                )
        ) {
            content()
        }
        // Phase 30: Miuix WindowListPopup (HyperOS popup shell + animation)
        // instead of the M2 DropdownMenu; anchored at the trigger.
        WindowListPopup(
            show = menuState.expanded,
            onDismissRequest = { menuScope.dismiss() },
            popupModifier = modifier,
        ) {
            ListPopupColumn {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    menuScope.menuContent()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LongClickMenu(
    menuContent: @Composable (ColumnScope.() -> Unit),
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menuState: MenuState = rememberMenuState(),
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(0.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    indication: Indication? = LocalIndication.current,
    content: @Composable () -> Unit,
) {
    var lastClickTime by remember { mutableLongStateOf(0L) }
    val clickableInterval = 500L
    LaunchedEffect(Unit) {
        launch {
            interactionSource.interactions
                .filterIsInstance<PressInteraction.Press>()
                .collect {
                    menuState.offset = it.pressPosition
                }
        }
    }
    // Phase 61: morph bridge, same idea as ClickMenu -- the menu
    // grows out of the finger position, with no anchor copy.
    val morphController = LocalTeakMorphMenu.current
    if (morphController != null) {
        val morphState = rememberTeakMorphMenuState()
        var windowOffset by remember { mutableStateOf(Offset.Zero) }
        DisposableEffect(morphController, morphState) {
            onDispose {
                menuState.morphDismissHook = null
                if (morphController.state === morphState) morphController.hide()
            }
        }
        Box(
            modifier = modifier
                .clip(shape)
                .onGloballyPositioned { windowOffset = it.positionInWindow() }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    enabled = enabled,
                    onLongClick = {
                        morphController.showContent(
                            state = morphState,
                            showAnchorCopy = false,
                            point = windowOffset + menuState.offset,
                        ) { close ->
                            // Phase 74: hand the host's dismiss to
                            // the menu state, so an item's legacy
                            // "expanded = false" closes this popup
                            // in the same frame it is tapped.
                            SideEffect { menuState.morphDismissHook = { close {} } }
                            ProvideContentColor(color = ExtendedTheme.colors.text) {
                                menuContent()
                            }
                        }
                    }
                ) {
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastClickTime >= clickableInterval) {
                        onClick?.invoke()
                    }
                    lastClickTime = currentTime
                }
        ) {
            content()
        }
        return
    }
    Box(
        modifier = modifier
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = indication,
                enabled = enabled,
                onLongClick = {
                    menuState.expanded = true
                }
            ) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastClickTime >= clickableInterval) {
                    onClick?.invoke()
                }
                lastClickTime = currentTime
            }
    ) {
        content()
        // Phase 30: same HyperOS popup treatment as ClickMenu.
        WindowListPopup(
            show = menuState.expanded,
            onDismissRequest = { menuState.expanded = false },
        ) {
            ListPopupColumn {
                Column {
                    ProvideContentColor(color = ExtendedTheme.colors.text) {
                        menuContent()
                    }
                }
            }
        }
    }
}

@Composable
fun rememberMenuState(): MenuState {
    return rememberSaveable(
        saver = MenuState.Saver,
        init = { MenuState() }
    )
}

@Stable
class MenuState internal constructor() {
    private var _expanded by mutableStateOf(false)

    fun toggle() {
        expanded = !expanded
    }

    fun show() {
        expanded = true
    }

    fun dismiss() {
        expanded = false
    }

    /**
     * Phase 74: registered by the morph-menu bridge while a morph
     * popup shows this state's menu. Items signal "close" the
     * legacy way (expanded = false / dismiss()); on the morph path
     * that alone changed nothing the host could see, so the popup
     * lingered until something else tore it down. The hook routes
     * the signal to the host's dismiss. Null on the legacy path.
     */
    internal var morphDismissHook: (() -> Unit)? = null

    var expanded: Boolean
        get() = _expanded
        set(value) {
            if (!value) morphDismissHook?.invoke()
            if (value != _expanded) {
                _expanded = value
            }
        }

    private var _offset by mutableStateOf(Offset(0f, 0f))

    var offset: Offset
        get() = _offset
        set(value) {
            if (value != _offset) {
                _offset = value
            }
        }

    companion object {
        val Saver: Saver<MenuState, *> = listSaver(
            save = {
                listOf<Any>(
                    it.expanded,
                    it.offset.x,
                    it.offset.y
                )
            },
            restore = {
                MenuState().apply {
                    expanded = it[0] as Boolean
                    offset = Offset(it[1] as Float, it[2] as Float)
                }
            }
        )
    }
}