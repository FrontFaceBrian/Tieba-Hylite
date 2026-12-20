package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Phase 365: delegates to the stock Miuix Button (squircle
// surface + clickable) instead of the hand-rolled Surface.
// The wrapper API is unchanged for call sites: shape maps to
// cornerRadius, contentPadding to insideMargin, the 500ms
// click debounce and the 14sp medium text style are kept,
// and min sizes are zeroed so small buttons (thread page
// chips) do not grow to the Miuix 58x40dp defaults.
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    elevation: Dp? = 0.dp,
    shape: Shape = RoundedCornerShape(100),
    border: BorderStroke? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        color = ExtendedTheme.colors.primary,
        contentColor = ExtendedTheme.colors.onAccent,
        disabledColor = ExtendedTheme.colors.text.copy(alpha = 0.12f),
        disabledContentColor = ExtendedTheme.colors.text.copy(alpha = 0.38f)
    ),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val density = LocalDensity.current
    val cornerRadius = remember(shape, density) {
        // Percent shapes (the default capsule) resolve against
        // a large reference size and cap at 100dp, matching the
        // cornerRadius the chatroom send button passes directly.
        // Dp-based shapes ignore the reference size.
        val rounded = shape as? RoundedCornerShape
        if (rounded == null) {
            ButtonDefaults.CornerRadius
        } else {
            with(density) {
                rounded.topStart.toPx(Size(400f, 400f), density).toDp()
            }.coerceAtMost(100.dp)
        }
    }
    var lastClickTime by remember { mutableLongStateOf(0L) }
    var buttonModifier = modifier
    if (elevation != null && elevation > 0.dp) {
        buttonModifier = buttonModifier.shadow(elevation, shape)
    }
    if (border != null) {
        buttonModifier = buttonModifier.border(border, shape)
    }
    MiuixButton(
        onClick = {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime >= 500L) {
                onClick()
            }
            lastClickTime = currentTime
        },
        modifier = buttonModifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = 0.dp,
        minHeight = 0.dp,
        colors = colors,
        insideMargin = contentPadding,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
    ) {
        ProvideTextStyle(
            // Phase 367: 14sp medium metrics via the body2 token
            // (the button token is 17sp; copying it down to 14
            // was the drift).
            value = MiuixTheme.textStyles.body2.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.15.sp
            )
        ) {
            content()
        }
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: Shape = RoundedCornerShape(100),
    border: BorderStroke? = null,
    color: Color = ExtendedTheme.colors.text,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        border = border,
        colors = ButtonDefaults.buttonColors(
            color = color.copy(alpha = 0.1f),
            contentColor = color,
            disabledColor = color.copy(alpha = 0.38f * 0.1f),
            disabledContentColor = color.copy(alpha = 0.38f)
        ),
        contentPadding = contentPadding,
        content = content
    )
}
