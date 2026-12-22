package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.SeedColorThemeOverride
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor

/**
 * Glass morph popup menu, ported from QxTeak/bdFun's TeakUI
 * (TeakMorphMenu.kt / TeakMorphMenuRegistry.kt, GPL-3.0, same
 * license as this project) and adapted to this codebase:
 *
 *  - The backdrop is passed in as a parameter instead of bdFun's
 *    LocalTeakBackdrop / TeakUiStyle classic switch; passing null
 *    is the classic (no-glass) branch.
 *  - bdFun's top-bar material CompositionLocals (progressive
 *    top-bar hosting / shadow hosting) have no counterpart here
 *    and are dropped; the anchor copy is the plain trigger content.
 *  - Miuix 0.9.5-rc02's GlassTransformPopup has no onExitFinished
 *    or fadeShadowOnDismiss parameter (bdFun's build used an API
 *    that had them), so the overlay clears the controller with
 *    bdFun's own release delay below, exactly as upstream ships.
 *
 * The host must live outside the page's backdrop recording layers,
 * or the popup would sample a recording that contains itself.
 */

/** 一条玻璃形变菜单项（与具体业务无关）。 */
data class TeakMorphMenuItem(
    val text: String,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

/** 收起弹簧要等它真正落回锚点后再卸载；提前拆宿主会让超出回弹瞬间卡回原位。 */
private const val OverlayReleaseDelayMillis = 1200L

/**
 * 全 Activity 共用的形变菜单控制器：任意页面的省略号/长按只需要自己的
 * [TeakMorphMenuState]（每行一个），菜单内容和宿主统一由 Activity 根部渲染。
 *
 * 宿主必须挂在主壳玻璃采样树之外，否则会 RenderNode 自采样递归闪退。
 */
@Stable
class TeakMorphMenuController {
    var state by mutableStateOf<TeakMorphMenuState?>(null)
        private set
    var items by mutableStateOf<List<TeakMorphMenuItem>>(emptyList())
        private set
    var onDismiss by mutableStateOf<(() -> Unit)?>(null)
        private set

    /** 长按时的锚点（手指位置）；null 表示从按钮图标展开。 */
    var point by mutableStateOf<Offset?>(null)
        private set
    var showAnchorCopy by mutableStateOf(true)
        private set

    /** 每次打开加一：同一个按钮复用 state 时也要重新播入场动画。 */
    var generation by mutableIntStateOf(0)
        private set

    /**
     * Phase 61 extension (not in bdFun): an arbitrary-content
     * channel so the app's existing ClickMenu/LongClickMenu DSL can
     * ride the morph host without rewriting every call site. When
     * set, the overlay renders this instead of [items].
     */
    var customContent by mutableStateOf<
        (@Composable ColumnScope.(dismiss: (after: () -> Unit) -> Unit) -> Unit)?
        >(null)
        private set

    /**
     * Phase 61 extension: the current page's Miuix backdrop, handed
     * over via [ProvideTeakMorphBackdrop]. The overlay lives at the
     * activity root (outside every page), so it cannot read a
     * page-local CompositionLocal; pages publish theirs here.
     */
    var backdrop by mutableStateOf<Backdrop?>(null)

    /**
     * Phase 482: optional seed colour for the panel's theme.
     * The overlay renders at the activity root, outside any
     * page-local theme override (e.g. the forum page's
     * head-image seed, 462), so a page that wants its menu
     * recoloured hands the seed over here, the same way it
     * publishes its backdrop. Null keeps the app theme.
     */
    var themeSeed by mutableStateOf<Color?>(null)
        private set

    fun showContent(
        state: TeakMorphMenuState,
        onDismiss: () -> Unit = {},
        showAnchorCopy: Boolean = true,
        point: Offset? = null,
        themeSeed: Color? = null,
        content: @Composable ColumnScope.(dismiss: (after: () -> Unit) -> Unit) -> Unit,
    ) {
        this.state = state
        this.items = emptyList()
        this.onDismiss = onDismiss
        this.showAnchorCopy = showAnchorCopy
        this.point = point
        this.themeSeed = themeSeed
        this.customContent = content
        generation += 1
    }

    fun show(
        state: TeakMorphMenuState,
        items: List<TeakMorphMenuItem>,
        onDismiss: () -> Unit,
        showAnchorCopy: Boolean = true,
        point: Offset? = null,
        themeSeed: Color? = null,
    ) {
        this.state = state
        this.items = items
        this.onDismiss = onDismiss
        this.showAnchorCopy = showAnchorCopy
        this.point = point
        this.themeSeed = themeSeed
        this.customContent = null
        generation += 1
    }

    /** 只触发收起；内容留到动画结束由宿主清理。 */
    fun hide() {
        state?.close()
    }

    internal fun clear() {
        state = null
        items = emptyList()
        onDismiss = null
        point = null
        themeSeed = null
        customContent = null
    }
}

val LocalTeakMorphMenu = staticCompositionLocalOf<TeakMorphMenuController?> { null }

/**
 * Activity 根部只提供控制器；真正的宿主由页面骨架的 menuOverlay 槽渲染，
 * 这样玻璃能采样到同一页面的 Backdrop，又不会被页面自己的录制层包含。
 */
@Composable
fun TeakMorphMenuProvider(content: @Composable () -> Unit) {
    val controller = remember { TeakMorphMenuController() }
    CompositionLocalProvider(LocalTeakMorphMenu provides controller) {
        Box(Modifier.fillMaxSize()) { content() }
    }
}

/** Activity 根部的宿主：先以关闭态组合一帧，再张开，Miuix 才会播入场动画。 */
@Composable
fun TeakMorphMenuOverlay(
    controller: TeakMorphMenuController,
    backdrop: Backdrop?,
) {
    val state = controller.state ?: return
    val items = controller.items
    val dismiss = controller.onDismiss
    val point = controller.point
    val generation = controller.generation

    if (point != null) {
        TeakMorphPointAnchor(state, point)
    }
    LaunchedEffect(generation) {
        // 首帧以未展开状态组合，下一帧再打开，Miuix 的形变才有起点可插值。
        withFrameNanos { }
        // Phase 456: never open on a zero anchor. The panel morphs
        // out of the top-left corner, and the next tap (dismiss)
        // crashed the app in that state.
        // Anchors that report their bounds (TeakMorphMenuAnchor /
        // TeakMorphPointAnchor) get a few frames to register --
        // e.g. a lazy-list card tapped in its first frame -- and
        // the open is dropped if they never do (card recycled
        // before the open frame). Untracked anchors (forum tab
        // pills registering glassPopupAnchor directly) open as
        // before; the synchronous anchor assignment in
        // rememberTeakMorphMenuState fixed their registration.
        var frames = 0
        while (
            controller.state === state && !state.open &&
            state.anchorBoundsTracked && state.anchorBounds.isEmpty &&
            frames < 30
        ) {
            withFrameNanos { }
            frames++
        }
        if (controller.state !== state) return@LaunchedEffect
        if (state.anchorBoundsTracked && state.anchorBounds.isEmpty) {
            controller.clear()
            return@LaunchedEffect
        }
        state.openWithAnchorCopy(controller.showAnchorCopy)
    }
    LaunchedEffect(state, state.open) {
        if (!state.open && controller.state === state) {
            delay(OverlayReleaseDelayMillis)
            if (controller.state === state && !state.open) controller.clear()
        }
    }
    val customContent = controller.customContent
    // Phase 482: wrap the whole host, not just the content
    // rows -- the panel's glass tint (GlassPopupDefaults
    // visuals, surfaceContainer) is resolved inside
    // GlassTransformPopup at this root composition, so
    // re-theming only the rows would leave the panel itself
    // on the app theme. A null seed serves the ambient
    // theme unchanged (462), so unseeded menus are as before.
    SeedColorThemeOverride(seed = controller.themeSeed) {
        TeakMorphMenuHost(
            state = state,
            backdrop = backdrop,
            onDismiss = {
                dismiss?.invoke()
                controller.hide()
            },
        ) { close ->
            if (customContent != null) {
                customContent(close)
            } else items.forEach { item ->
                GlassPopupItem(
                    text = item.text,
                    enabled = item.enabled,
                    // Phase 74: do NOT pass Color.Unspecified here --
                    // it overrides GlassPopupItem's theme default and
                    // falls back to LocalContentColor, which at the
                    // activity root is the M2 light palette's black:
                    // black text on the dark glass in dark mode.
                    contentColor = if (item.danger) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.onSurfaceContainer,
                    onClick = {
                        if (!item.enabled) return@GlassPopupItem
                        close { item.onClick() }
                        dismiss?.invoke()
                        controller.hide()
                    },
                )
            }
        }
    }
}

/**
 * 顶栏“省略号 / 更多”这类按钮弹出二级菜单的状态。
 *
 * 动画由 Miuix 的玻璃形变弹层负责（[GlassTransformPopup]）：面板从按钮自身的矩形和圆角
 * 长成菜单，按钮副本参与形变并淡出/淡入。按钮的玻璃材质保持原样，
 * 这里只记录按钮副本与几何锚点，不接管按钮外观。
 */
@Stable
class TeakMorphMenuState {
    internal var open by mutableStateOf(false)

    /** 宿主窗口可据此在收起动画一开始就释放输入，而不必等面板卸载。 */
    val isOpen: Boolean get() = open

    /** 是否绘制按钮副本：省略号点击时显示；长按卡片时同一套动画但不画省略号。 */
    internal var anchorCopyVisible by mutableStateOf(true)

    /** 代码触发打开（长按用）：同一套形变，可选择不画按钮副本。 */
    fun openWithAnchorCopy(showAnchorCopy: Boolean) {
        anchorCopyVisible = showAnchorCopy
        open = true
    }

    /** 由外部控制器收起。 */
    fun close() {
        open = false
    }

    /**
     * Phase 419: must come from [rememberGlassPopupAnchor] (see
     * [rememberTeakMorphMenuState]) -- only that factory wires the
     * anchor's internal coroutine scope, which the popup needs to
     * run the close rebound (the spring tail past the pill) on
     * the anchor after the panel unmounts. A bare GlassPopupAnchor
     * silently drops that tail, so the pill popped back at full
     * size mid-collapse and the exit looked incoherent.
     */
    internal var anchor: GlassPopupAnchor = GlassPopupAnchor()
        internal set

    /**
     * Phase 456: last bounds reported by [TeakMorphMenuAnchor] /
     * [TeakMorphPointAnchor], mirroring what the Miuix anchor node
     * registered (its own bounds are internal to the library).
     * [anchorBoundsTracked] stays true once an anchor composable
     * has reported, so the overlay can tell "not registered yet"
     * (wait, then drop the open) from anchors that never report
     * here (forum tab pills).
     */
    internal var anchorBounds by mutableStateOf(Rect.Zero)
        private set
    internal var anchorBoundsTracked by mutableStateOf(false)
        private set

    internal fun reportAnchorBounds(bounds: Rect) {
        anchorBoundsTracked = true
        if (anchorBounds != bounds) anchorBounds = bounds
    }

    internal fun clearAnchorBounds(bounds: Rect) {
        // Only clear our own registration: a recycled anchor may
        // already have reported newer bounds for this state.
        if (anchorBounds == bounds) anchorBounds = Rect.Zero
    }

    /** Register a trigger copy for anchors not using [TeakMorphMenuAnchor]. */
    internal fun registerTriggerContent(content: @Composable () -> Unit) {
        if (triggerContent !== content) triggerContent = content
    }

    /** 触发按钮的可复用副本；形变起点由 Miuix 使用。 */
    internal var triggerContent by mutableStateOf<(@Composable () -> Unit)?>(null)
}

/** Phase 419: the only supported way to create a [TeakMorphMenuState]. */
@Composable
fun rememberTeakMorphMenuState(): TeakMorphMenuState {
    val anchor = rememberGlassPopupAnchor()
    // Phase 456: assign the anchor synchronously, before any
    // caller reads state.anchor in this same composition. The
    // old SideEffect assignment ran after the first composition
    // had already bound glassPopupAnchor to the state's bare
    // GlassPopupAnchor(), and since anchor is a plain var the
    // assignment triggered no recomposition -- the node stayed
    // registered on the bare anchor (Rect.Zero) until something
    // unrelated recomposed the trigger. Tapping before that
    // (a static lazy-list card, e.g. the explore page's dislike
    // arrow) opened the menu from the top-left corner, and the
    // next tap crashed in that zero-anchor state. Busy pages
    // (forum tabs) recompose
    // constantly, which is why it only showed up intermittently.
    return remember(anchor) {
        TeakMorphMenuState().also { it.anchor = anchor }
    }
}

/** 菜单收起后等待形变回落完再执行的动作延迟。 */
private const val DismissActionDelayMillis = 240L

/**
 * 把触发按钮登记为菜单锚点。
 *
 * [content] 只负责画按钮外观；点击事件由本组件注入，所以可以是玻璃圆钮、纯图标或任意自定义触发器。
 */
@Composable
fun TeakMorphMenuAnchor(
    state: TeakMorphMenuState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    /** false 时只上报锚点并由 onClick 自行打开菜单（注册表模式），不在这里直接 open。 */
    autoOpen: Boolean = true,
    content: @Composable (onClick: () -> Unit) -> Unit,
) {
    val currentContent by rememberUpdatedState(content)
    val copy = remember(state) {
        @Composable {
            currentContent {}
        }
    }
    SideEffect {
        if (state.triggerContent !== copy) state.triggerContent = copy
    }
    // Phase 456: mirror the registered bounds into the state so
    // the overlay can refuse a zero-anchor open (see overlay).
    val lastBounds = remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(state, lastBounds) {
        onDispose { state.clearAnchorBounds(lastBounds.value) }
    }

    Box(
        modifier = modifier
            .glassPopupAnchor(state.anchor, cornerRadius = cornerRadius)
            .onGloballyPositioned {
                val bounds = it.boundsInWindow()
                lastBounds.value = bounds
                state.reportAnchorBounds(bounds)
            },
    ) {
        val scope = rememberCoroutineScope()
        content {
            onClick?.invoke()
            if (autoOpen) {
                // 首次打开时宿主可能还没组合：先让关闭态画一帧，再张开，
                // 否则第一次点省略号会直接出现在全展开位置、没有形变入场。
                scope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    state.anchorCopyVisible = true
                    state.open = true
                }
            }
        }
    }
}

/** 长按：把形变起点放在手指位置，不画按钮副本。 */
@Composable
fun TeakMorphPointAnchor(
    state: TeakMorphMenuState,
    position: Offset,
) {
    // Phase 456: same bounds reporting as TeakMorphMenuAnchor.
    val lastBounds = remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(state, lastBounds) {
        onDispose { state.clearAnchorBounds(lastBounds.value) }
    }
    Box(
        Modifier
            .offset { IntOffset(position.x.toInt(), position.y.toInt()) }
            .size(1.dp)
            .glassPopupAnchor(state.anchor, cornerRadius = 1.dp)
            .onGloballyPositioned {
                val bounds = it.boundsInWindow()
                lastBounds.value = bounds
                state.reportAnchorBounds(bounds)
            },
    )
}

/**
 * 玻璃形变菜单宿主，必须和 [TeakMorphMenuAnchor] 放在同一个根 Box 里（根坐标一致）。
 *
 * [content] 里的行通过传入的 `dismiss(after)` 收起菜单，并在回落动画结束后执行 `after`，
 * 保持旧实现“先收菜单再执行动作”的时序。
 */
@Composable
fun TeakMorphMenuHost(
    state: TeakMorphMenuState,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    minWidth: Dp = GlassPopupDefaults.MinWidth,
    maxWidth: Dp = GlassPopupDefaults.MaxWidth,
    maxHeight: Dp = GlassPopupDefaults.MaxHeight,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.(dismiss: (after: () -> Unit) -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()

    val dismiss: (after: () -> Unit) -> Unit = remember(scope) {
        { after ->
            if (state.open) {
                state.open = false
                scope.launch {
                    delay(DismissActionDelayMillis)
                    // 回落期间又被重新打开时，不再执行过期动作。
                    if (!state.open) after()
                }
            } else {
                after()
            }
        }
    }

    BackHandler(enabled = state.open) {
        state.open = false
        onDismiss?.invoke()
    }

    Box(modifier = modifier.fillMaxSize()) {
        GlassTransformPopup(
            show = state.open,
            onDismissRequest = {
                state.open = false
                onDismiss?.invoke()
            },
            anchor = state.anchor,
            // Phase 572: 关闭模糊 -- opaque popup, no sampling.
            backdrop = rememberBlurGatedBackdrop(backdrop),
            anchorContent = {
                val copy = state.triggerContent
                Box(Modifier.fillMaxSize()) {
                    if (copy != null && state.anchorCopyVisible) copy()
                }
            },
            cornerRadius = GlassPopupDefaults.CornerRadius,
            sizing = GlassPopupSizing(minWidth = minWidth, maxWidth = maxWidth, maxHeight = maxHeight),
        ) {
            content(dismiss)
        }
    }
}

/**
 * Phase 61: a page publishes its Miuix backdrop to the root
 * overlay through the controller (see [TeakMorphMenuController.backdrop]).
 * Leaving the page withdraws the backdrop and closes any open
 * menu, so a menu can never outlive its page holding a stale anchor.
 */
@Composable
fun ProvideTeakMorphBackdrop(backdrop: Backdrop?) {
    val controller = LocalTeakMorphMenu.current ?: return
    DisposableEffect(controller, backdrop) {
        val previous = controller.backdrop
        controller.backdrop = backdrop
        onDispose {
            if (controller.backdrop === backdrop) {
                // Phase 75: restore whoever published before us
                // (e.g. the thread page under a sheet) instead of
                // leaving the slot empty when an overlay page
                // that published its own backdrop goes away.
                controller.backdrop = previous
            }
            controller.hide()
        }
    }
}
