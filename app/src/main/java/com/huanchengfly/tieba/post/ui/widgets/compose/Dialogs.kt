package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.ui.text.input.TextFieldValue
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.TimePicker
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.blur.Backdrop
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.DpSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Phase 364: page backdrop for true-glass dialogs. A page that
 * records its content (glassRecord) provides its backdrop here;
 * BaseDialog samples it so the GlassDialog panel is real glass
 * instead of the opaque fallback. The panel is drawn by the root
 * Scaffold host (362), outside every page recording subtree, so
 * sampling cannot self-record. Explicit backdrop parameters on
 * the dialog APIs win over this local.
 */
val LocalDialogBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun ProvideDialogBackdrop(
    backdrop: Backdrop?,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDialogBackdrop provides backdrop) {
        content()
    }
}

/**
 * Phase 786: bottom extension for GlassBottomSheet panels.
 * The sub-posts sheet stopped ~1mm short of the screen
 * bottom in dark mode, leaving a strip of the page below
 * visible under the panel (user screenshot 2027-01-01).
 * The stock layout anchors the panel BottomCenter in a
 * full-size host with outsideMargin 0, so the shortfall
 * is in the panel's own bottom-edge drawing / resting
 * transform, not an inset we control. Extend the panel
 * layout by 4dp at the bottom and paint that band (plus
 * a further overhang below the layout bounds, clipped
 * wherever an ancestor clips) in the panel tint, so the
 * sheet material reaches the screen edge. The panel
 * content shifts up by the same 4dp; top corners, drag
 * handle and gesture-bar clearance are unchanged in
 * appearance. Pass the sheet's containerColor for
 * opaque (backdrop = null) sheets; glass sheets tint
 * surfaceContainer, which is the default here.
 */
@Composable
fun Modifier.sheetBottomExtension(
    color: Color = MiuixTheme.colorScheme.surfaceContainer,
): Modifier {
    val extension = 4.dp
    return this
        .drawBehind {
            val extensionPx = extension.toPx()
            drawRect(
                color = color,
                topLeft = Offset(0f, size.height - extensionPx - 1f),
                size = Size(size.width, extensionPx + 1f + 8.dp.toPx()),
            )
        }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height + extension.roundToPx()) {
                placeable.placeRelative(0, 0)
            }
        }
}

@Composable
fun DialogScope.DialogPositiveButton(
    text: String,
    onClick: () -> Unit = {}
) {
    MiuixTextButton(
        text = text,
        onClick = {
            onClick()
            dismiss()
        },
        modifier = Modifier
            .fillMaxWidth(),
        cornerRadius = 100.dp,
        colors = ButtonDefaults.textButtonColors(
            // Phase 35: HyperOS confirm pill uses the primary color.
            color = ExtendedTheme.colors.primary,
            textColor = ExtendedTheme.colors.onPrimary,
            disabledColor = Color.Transparent,
            disabledTextColor = ExtendedTheme.colors.text.copy(alpha = 0.38f)
        ),
        textStyle = MiuixTheme.textStyles.body1,
    )
}

@Composable
fun DialogScope.DialogNegativeButton(
    text: String,
    onClick: (() -> Unit)? = null
) {
    MiuixTextButton(
        text = text,
        onClick = {
            dismiss()
            onClick?.invoke()
        },
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 100.dp,
        colors = ButtonDefaults.textButtonColors(
            color = ExtendedTheme.colors.text.copy(
                alpha = 0.1f
            ),
            textColor = ExtendedTheme.colors.text,
            disabledColor = Color.Transparent,
            disabledTextColor = ExtendedTheme.colors.text.copy(alpha = 0.38f)
        ),
        textStyle = MiuixTheme.textStyles.body1,
    )
}

@Composable
fun TimePickerDialog(
    title: @Composable (DialogScope.() -> Unit),
    currentTime: String,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    dialogState: DialogState = rememberDialogState(),
    onValueChange: ((String) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    is24TimeFormat: Boolean = true,
    confirmText: String = stringResource(id = R.string.button_sure_default),
    cancelText: String = stringResource(id = R.string.button_cancel),
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit) = {},
) {
    var timeVal by remember { mutableStateOf(currentTime) }
    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onCancel,
        backdrop = backdrop,
        title = title,
        buttons = {
            DialogPositiveButton(text = confirmText, onClick = { onConfirm.invoke(timeVal) })
            DialogNegativeButton(text = cancelText, onClick = onCancel)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body1) {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    content()
                }
            }
            TimePicker(
                currentTime = timeVal,
                onTimeChanged = {
                    timeVal = it
                    onValueChange?.invoke(it)
                },
                is24TimeFormat = is24TimeFormat,
                modifier = Modifier.height(150.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AlertDialog(
    dialogState: DialogState,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    confirmText: String = stringResource(id = R.string.button_ok),
    title: @Composable (DialogScope.() -> Unit) = {},
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit) = {},
) {
    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onDismiss,
        backdrop = backdrop,
        title = title,
        buttons = {
            DialogPositiveButton(text = confirmText)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body1) {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    content()
                }
            }
        }
    }
}

@Composable
fun AlertDialog(
    dialogState: DialogState,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    title: @Composable (DialogScope.() -> Unit) = {},
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit) = {},
    buttons: @Composable (DialogScope.() -> Unit) = {},
) {
    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onDismiss,
        backdrop = backdrop,
        title = title,
        buttons = buttons,
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body1) {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    dialogState: DialogState,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    confirmText: String = stringResource(id = R.string.button_sure_default),
    cancelText: String = stringResource(id = R.string.button_cancel),
    title: @Composable (DialogScope.() -> Unit)? = null,
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit) = {},
) {
    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onDismiss,
        backdrop = backdrop,
        title = title,
        buttons = {
            DialogPositiveButton(text = confirmText, onClick = onConfirm)
            DialogNegativeButton(text = cancelText, onClick = onCancel)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body1) {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    content()
                }
            }
        }
    }
}

/**
 * 带输入框的对话框
 *
 * @param onValueChange 输入框内容变化时的回调，返回true表示允许变化，false表示不允许变化
 */
@Composable
fun PromptDialog(
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    dialogState: DialogState = rememberDialogState(),
    initialValue: String = "",
    onValueChange: (newVal: String, oldVal: String) -> Boolean = { _, _ -> true },
    onCancel: (() -> Unit)? = null,
    confirmText: String = stringResource(id = R.string.button_sure_default),
    cancelText: String = stringResource(id = R.string.button_cancel),
    title: @Composable (DialogScope.() -> Unit)? = null,
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit) = {},
) {
    // Phase 35: the prompt field is the Miuix (HyperOS) text field.
    var textFieldValue by remember { mutableStateOf(TextFieldValue(initialValue)) }
    // 每次显示时重置输入框内容
    LaunchedEffect(dialogState.show) {
        textFieldValue = TextFieldValue(initialValue)
    }
    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onCancel,
        backdrop = backdrop,
        title = title,
        buttons = {
            DialogPositiveButton(text = confirmText, onClick = { onConfirm.invoke(textFieldValue.text) })
            DialogNegativeButton(text = cancelText, onClick = onCancel)
        },
    ) {
        val focusRequester = remember { FocusRequester() }
        val softwareKeyboardController = LocalSoftwareKeyboardController.current
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body1) {
                ProvideContentColor(color = ExtendedTheme.colors.text) {
                    content()
                }
            }
            MiuixTextField(
                value = textFieldValue,
                onValueChange = {
                    if (onValueChange.invoke(it.text, textFieldValue.text)) textFieldValue = it
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { softwareKeyboardController?.hide() }
                ),
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .fillMaxWidth(),
            )
            LaunchedEffect(focusRequester) {
                focusRequester.requestFocus()
                launch {
                    delay(300)
                    softwareKeyboardController?.show()
                }
            }
        }
    }
}

@Composable
fun BaseDialog(
    modifier: Modifier = Modifier,
    dialogState: DialogState = rememberDialogState(),
    onDismiss: (() -> Unit)? = null,
    onDismissRequest: (() -> Unit)? = null,
    direction: DirectionState = DirectionState.BOTTOM,
    cancelable: Boolean = true,
    cancelableOnTouchOutside: Boolean = true,
    imePadding: Boolean = true,
    insideMargin: DpSize = DpSize(0.dp, 24.dp),
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit),
) {
    // Phase 357: the hand-rolled AnyPopDialog shell is replaced by
    // Miuix GlassDialog (spec section 4). Phase 364: backdrop (explicit
    // parameter, else LocalDialogBackdrop) makes the panel true glass;
    // null keeps GlassDialog's opaque containerColor fallback. direction is retained for API compatibility; GlassDialog
    // picks bottom-sheet vs centered presentation from window size.
    // Phase 362: no self-hosted Scaffold here. The 357 self-host
    // (fillMaxSize MiuixScaffold) crashed wherever the dialog was
    // composed inside a scrolling column (little-tail / app-icon
    // settings rows live in SettingsScaffold's verticalScroll
    // Column: infinite max height), and 358's
    // renderInRootScaffold=false rendered it in that same nested
    // host. GlassDialog only registers its state with the nearest
    // Scaffold host (DialogLayout); the panel itself is drawn by
    // the host, so composition location does not matter. Render in
    // the root Scaffold (default), provided once per activity in
    // BaseComposeActivity -- the same contract the working
    // GlassBottomSheet usages rely on.
    var hostActive by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(dialogState.show) {
        if (dialogState.show) {
            hostActive = true
            visible = true
        } else if (visible) {
            visible = false
        }
    }
    if (hostActive) {
        val dialogScope = DialogScope(onDismiss = { visible = false })
        GlassDialog(
            show = visible,
            // Phase 572: 关闭模糊 -- opaque panel, no sampling.
            backdrop = rememberBlurGatedBackdrop(
                backdrop ?: LocalDialogBackdrop.current
            ),
            onDismissRequest = {
                if (cancelable && cancelableOnTouchOutside) {
                    visible = false
                    // Phase 592: notify at request time, not
                    // only after the exit animation, so a
                    // surface paired with the dialog (the
                    // reply composer under its warning) can
                    // leave together with it on back/outside.
                    onDismissRequest?.invoke()
                }
            },
            onDismissFinished = {
                hostActive = false
                dialogState.show = false
                onDismiss?.invoke()
            },
            defaultWindowInsetsPadding = imePadding,
            insideMargin = insideMargin,
            modifier = modifier,
        ) {
            ProvideContentColor(color = ExtendedTheme.colors.text) {
                dialogScope.content()
            }
        }
    }
}

@Composable
fun Dialog(
    modifier: Modifier = Modifier,
    dialogState: DialogState = rememberDialogState(),
    onDismiss: (() -> Unit)? = null,
    onDismissRequest: (() -> Unit)? = null,
    cancelable: Boolean = true,
    cancelableOnTouchOutside: Boolean = true,
    title: @Composable (DialogScope.() -> Unit)? = null,
    buttons: @Composable (DialogScope.() -> Unit) = {},
    backdrop: Backdrop? = null,
    content: @Composable (DialogScope.() -> Unit),
) {
    // Phase 357: the solid rounded box is gone -- GlassDialog's panel
    // is the surface now; this only stacks title/content/buttons.
    BaseDialog(
        modifier = modifier,
        dialogState = dialogState,
        onDismiss = onDismiss,
        onDismissRequest = onDismissRequest,
        cancelable = cancelable,
        cancelableOnTouchOutside = cancelableOnTouchOutside,
        backdrop = backdrop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (title != null) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .align(Alignment.CenterHorizontally)
                ) {
                    ProvideTextStyle(
                        value = MiuixTheme.textStyles.title3.copy(
                            color = ExtendedTheme.colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        ProvideContentColor(color = ExtendedTheme.colors.text) {
                            title()
                        }
                    }
                }
            }
            content()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                buttons()
            }
        }
    }
}

@Composable
fun rememberDialogState(): DialogState {
    return rememberSaveable(saver = DialogState.Saver) {
        DialogState()
    }
}

@Stable
class DialogState private constructor(
    show: Boolean
) {
    constructor() : this(show = false)

    var show by mutableStateOf(show)

    fun show() {
        show = true
    }

    companion object {
        val Saver: Saver<DialogState, *> = listSaver(
            save = {
                listOf<Any>(
                    it.show,
                )
            },
            restore = {
                DialogState(
                    show = it[0] as Boolean
                )
            }
        )
    }
}

class DialogScope(
    private val onDismiss: () -> Unit,
) {
    fun dismiss() {
        onDismiss()
    }
}
/** Retained for BaseDialog API compatibility (Phase 357). */
enum class DirectionState { TOP, BOTTOM, LEFT, RIGHT, CENTER }
