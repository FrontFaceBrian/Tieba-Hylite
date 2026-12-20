package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Material 2清零: [MyScaffold] now wraps the Miuix Scaffold. The state
 * types below replace the Material ones with the same names/shapes so
 * call sites only have to change their imports:
 * `rememberScaffoldState` and the `scaffoldState` parameter type are
 * ours now, and [LocalSnackbarHostState] carries the Miuix
 * [SnackbarHostState] (the same type AppToast already uses).
 */
@Stable
class ScaffoldState(
    val snackbarHostState: SnackbarHostState = SnackbarHostState(),
    val drawerState: DrawerState = DrawerState(),
)

enum class DrawerValue { Closed, Open }

/**
 * Minimal drawer state. Miuix has no drawer component, so [MyScaffold]
 * renders `drawerContent` as a start-aligned overlay panel driven by
 * this state; there is no edge-swipe gesture (scrim tap closes).
 */
@Stable
class DrawerState(initialValue: DrawerValue = DrawerValue.Closed) {
    var currentValue: DrawerValue by mutableStateOf(initialValue)
        internal set

    val isOpen: Boolean get() = currentValue == DrawerValue.Open
    val isClosed: Boolean get() = currentValue == DrawerValue.Closed

    suspend fun open() {
        currentValue = DrawerValue.Open
    }

    suspend fun close() {
        currentValue = DrawerValue.Closed
    }
}

@Composable
fun rememberScaffoldState(
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    drawerState: DrawerState = remember { DrawerState() },
): ScaffoldState = remember(snackbarHostState, drawerState) {
    ScaffoldState(snackbarHostState, drawerState)
}

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> { error("no scaffold here!") }

@Composable
fun MyScaffold(
    modifier: Modifier = Modifier,
    scaffoldState: ScaffoldState = rememberScaffoldState(),
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    // The Miuix SnackbarHost has swipe-to-dismiss built in
    // (canSwipeToDismiss defaults to true), replacing the old
    // Material SwipeToDismiss wrapper.
    snackbarHost: @Composable (SnackbarHostState) -> Unit = { SnackbarHost(state = it) },
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    isFloatingActionButtonDocked: Boolean = false,
    drawerContent: @Composable (ColumnScope.() -> Unit)? = null,
    drawerGesturesEnabled: Boolean = true,
    drawerShape: Shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
    drawerElevation: Dp = 16.dp,
    drawerBackgroundColor: Color = MiuixTheme.colorScheme.surface,
    drawerContentColor: Color = MiuixTheme.colorScheme.onSurface,
    // Miuix's dimming token (black 0.3 light / 0.6 dark),
    // the same scrim dialogs and sheets use.
    drawerScrimColor: Color = MiuixTheme.colorScheme.windowDimming,
    backgroundColor: Color = MiuixTheme.colorScheme.background,
    contentColor: Color = MiuixTheme.colorScheme.onBackground,
    content: @Composable (PaddingValues) -> Unit
) {
    CompositionLocalProvider(
        LocalSnackbarHostState provides scaffoldState.snackbarHostState,
        LocalContentColor provides contentColor,
    ) {
        // ProvideContentColor (TextFields.kt) folds the alpha into
        // the Miuix LocalContentColor for descendants; the Miuix
        // Scaffold's own Surface re-provides onSurface inside.
        ProvideContentColor(color = contentColor) {
            Box(modifier = modifier) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = topBar,
                    bottomBar = bottomBar,
                    floatingActionButton = floatingActionButton,
                    // Miuix has no docked FAB; docked maps to Center.
                    floatingActionButtonPosition = if (isFloatingActionButtonDocked) {
                        FabPosition.Center
                    } else {
                        floatingActionButtonPosition
                    },
                    snackbarHost = { snackbarHost(scaffoldState.snackbarHostState) },
                    containerColor = backgroundColor,
                    // The Material Scaffold only padded content by the
                    // top/bottom bar heights; pages handle system-bar
                    // insets themselves. Keep that contract instead of
                    // the Miuix default (systemBars + displayCutout),
                    // which would double-pad existing pages.
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    content = content,
                )
                if (drawerContent != null) {
                    DrawerOverlay(
                        drawerState = scaffoldState.drawerState,
                        gesturesEnabled = drawerGesturesEnabled,
                        shape = drawerShape,
                        elevation = drawerElevation,
                        backgroundColor = drawerBackgroundColor,
                        contentColor = drawerContentColor,
                        scrimColor = drawerScrimColor,
                        content = drawerContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerOverlay(
    drawerState: DrawerState,
    gesturesEnabled: Boolean,
    shape: Shape,
    elevation: Dp,
    backgroundColor: Color,
    contentColor: Color,
    scrimColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = drawerState.isOpen,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = gesturesEnabled,
                ) {
                    drawerState.currentValue = DrawerValue.Closed
                },
        )
    }
    AnimatedVisibility(
        visible = drawerState.isOpen,
        enter = slideInHorizontally { -it },
        exit = slideOutHorizontally { -it },
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideContentColor(color = contentColor) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .shadow(elevation, shape)
                        .clip(shape)
                        .background(backgroundColor)
                        // Consume taps so they do not fall through to
                        // the scrim and close the drawer.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                    content = content,
                )
            }
        }
    }
}
