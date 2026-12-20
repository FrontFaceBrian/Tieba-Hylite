package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextFieldColors as MiuixTextFieldColors
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Phase 365: delegates to the stock Miuix TextField instead
// of a hand-rolled BasicTextField. The wrapper stays bare
// (transparent fill, no focus border, zero inside margin and
// corner radius) because every call site embeds it in its
// own container (search capsule, reply title, profile card);
// the composable placeholder is overlaid as before since
// Miuix only takes a label string. The value overload is
// deprecated upstream in favour of TextFieldState, but it
// keeps the exact onValueChange filtering semantics the
// call sites rely on (title length cap, counter truncation).
@Suppress("DEPRECATION")
@Composable
fun BaseTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current.merge(MiuixTheme.textStyles.body1),
    placeholder: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: TextFieldColors = TextFieldDefaults.textFieldColors(),
) {
    val textColor = textStyle.color.takeOrElse {
        colors.textColor(enabled).value
    }
    val mergedTextStyle = textStyle.merge(TextStyle(color = textColor))

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        PlaceholderDecoration(
            show = value.isEmpty(),
            placeholderColor = colors.placeholderColor(enabled = enabled).value,
            placeholder = placeholder
        )
        MiuixTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            insideMargin = DpSize(0.dp, 0.dp),
            colors = MiuixTextFieldColors(
                backgroundColor = colors.backgroundColor(enabled = enabled).value,
                labelColor = colors.placeholderColor(enabled = enabled).value,
                // No focus border: the bare field never had one,
                // the embedding container shows focus state.
                borderColor = Color.Transparent,
            ),
            cornerRadius = 0.dp,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = mergedTextStyle,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(colors.cursorColor().value),
        )
    }
}

@Composable
fun CounterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLength: Int = Int.MAX_VALUE,
    countWhitespace: Boolean = true,
    onLengthBeyondRestrict: ((String) -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current.merge(MiuixTheme.textStyles.body1),
    placeholder: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: CounterTextFieldColors = TextFieldDefaults.counterTextFieldColors(),
) {
    val maxLengthRestrictEnable = maxLength < Int.MAX_VALUE
    Column(modifier = modifier) {
        BaseTextField(
            value = value,
            onValueChange = {
                val count = it.count(countWhitespace)
                if (!maxLengthRestrictEnable || count <= maxLength) {
                    onValueChange(it)
                } else {
                    onValueChange(it.substring(0 until maxLength))
                    onLengthBeyondRestrict?.invoke(it)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle,
            placeholder = placeholder,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            singleLine = singleLine,
            maxLines = maxLines,
            colors = colors,
        )
        Text(
            text = "${value.count(countWhitespace)}${if (maxLengthRestrictEnable) "/$maxLength" else ""}",
            color = colors.counterColor(enabled = enabled).value,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 8.dp, end = 4.dp),
        )
    }
}

private fun String.count(countWhitespace: Boolean = true): Int {
    return count { !it.isWhitespace() || countWhitespace }
}

@Composable
fun PlaceholderDecoration(
    show: Boolean,
    placeholderColor: Color,
    placeholder: @Composable (() -> Unit)? = null,
) {
    if (placeholder != null && show) {
        ProvideContentColor(color = placeholderColor) {
            placeholder()
        }
    }
}

@Composable
fun ProvideContentColor(
    color: Color,
    alpha: Float = color.alpha,
    content: @Composable () -> Unit
) {
    // Miuix has no LocalContentAlpha: fold the alpha into the
    // provided content color so Miuix Text/Icon pick it up.
    CompositionLocalProvider(
        LocalContentColor provides color.copy(alpha = alpha)
    ) {
        content()
    }
}

@Stable
interface TextFieldColors {
    @Composable
    fun textColor(enabled: Boolean): State<Color>

    @Composable
    fun backgroundColor(enabled: Boolean): State<Color>

    @Composable
    fun placeholderColor(enabled: Boolean): State<Color>

    @Composable
    fun cursorColor(): State<Color>
}

@Stable
interface CounterTextFieldColors : TextFieldColors {
    @Composable
    fun counterColor(enabled: Boolean): State<Color>
}

@Immutable
private open class DefaultTextFieldColors(
    private val textColor: Color,
    private val disabledTextColor: Color,
    private val cursorColor: Color,
    private val backgroundColor: Color,
    private val placeholderColor: Color,
    private val disabledPlaceholderColor: Color,
) : TextFieldColors {
    @Composable
    override fun textColor(enabled: Boolean): State<Color> =
        rememberUpdatedState(newValue = if (enabled) textColor else disabledTextColor)

    @Composable
    override fun backgroundColor(enabled: Boolean): State<Color> =
        rememberUpdatedState(newValue = backgroundColor)

    @Composable
    override fun placeholderColor(enabled: Boolean): State<Color> =
        rememberUpdatedState(newValue = if (enabled) placeholderColor else disabledPlaceholderColor)

    @Composable
    override fun cursorColor(): State<Color> =
        rememberUpdatedState(newValue = cursorColor)

}

@Immutable
private class DefaultCounterTextFieldColors(
    textColor: Color,
    disabledTextColor: Color,
    cursorColor: Color,
    backgroundColor: Color,
    placeholderColor: Color,
    disabledPlaceholderColor: Color,
    private val counterColor: Color,
    private val disabledCounterColor: Color
) : DefaultTextFieldColors(
    textColor = textColor,
    disabledTextColor = disabledTextColor,
    cursorColor = cursorColor,
    backgroundColor = backgroundColor,
    placeholderColor = placeholderColor,
    disabledPlaceholderColor = disabledPlaceholderColor,
), CounterTextFieldColors {
    @Composable
    override fun counterColor(enabled: Boolean): State<Color> =
        rememberUpdatedState(newValue = if (enabled) counterColor else disabledCounterColor)
}

object TextFieldDefaults {
    @Composable
    fun textFieldColors(
        textColor: Color = ExtendedTheme.colors.text,
        disabledTextColor: Color = textColor.copy(alpha = 0.38f),
        backgroundColor: Color = Color.Transparent,
        cursorColor: Color = ExtendedTheme.colors.accent,
        placeholderColor: Color = ExtendedTheme.colors.textSecondary.copy(alpha = 0.6f),
        disabledPlaceholderColor: Color = placeholderColor.copy(alpha = 0.38f),
    ): TextFieldColors =
        DefaultTextFieldColors(
            textColor = textColor,
            disabledTextColor = disabledTextColor,
            cursorColor = cursorColor,
            backgroundColor = backgroundColor,
            placeholderColor = placeholderColor,
            disabledPlaceholderColor = disabledPlaceholderColor,
        )

    @Composable
    fun counterTextFieldColors(
        textColor: Color = ExtendedTheme.colors.text,
        disabledTextColor: Color = textColor.copy(alpha = 0.38f),
        backgroundColor: Color = Color.Transparent,
        cursorColor: Color = ExtendedTheme.colors.accent,
        placeholderColor: Color = ExtendedTheme.colors.text.copy(alpha = 0.6f),
        disabledPlaceholderColor: Color = placeholderColor.copy(alpha = 0.38f),
        counterColor: Color = ExtendedTheme.colors.text.copy(alpha = 0.6f),
        disabledCounterColor: Color = counterColor.copy(alpha = 0.38f)
    ): CounterTextFieldColors =
        DefaultCounterTextFieldColors(
            textColor = textColor,
            disabledTextColor = disabledTextColor,
            cursorColor = cursorColor,
            backgroundColor = backgroundColor,
            placeholderColor = placeholderColor,
            disabledPlaceholderColor = disabledPlaceholderColor,
            counterColor = counterColor,
            disabledCounterColor = disabledCounterColor,
        )
}