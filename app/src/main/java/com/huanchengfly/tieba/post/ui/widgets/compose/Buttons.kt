package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    Surface(
        modifier = Modifier
            .clip(shape)
            .debounceClickable(
                onClick = onClick,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            )
            .then(modifier),
        shape = shape,
        color = if (enabled) colors.color else colors.disabledColor,
        // Alpha stays in the color: Miuix has no LocalContentAlpha,
        // Surface provides it as LocalContentColor for the content.
        contentColor = contentColor,
        border = border,
        shadowElevation = elevation ?: 0.dp,
    ) {
        ProvideTextStyle(
            // Old Material button style was 14sp medium; keep those
            // metrics on the Miuix button style.
            value = MiuixTheme.textStyles.button.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.15.sp
            )
        ) {
            Row(
                Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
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