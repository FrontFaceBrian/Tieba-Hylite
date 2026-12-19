package com.huanchengfly.tieba.post.ui.common.prefs

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun GroupHeader(
    title: String,
    // Kept for source compatibility with existing callers; the current
    // HyperOS look intentionally uses SmallTitle's default text color.
    @Suppress("UNUSED_PARAMETER") color: Color = MiuixTheme.colorScheme.primary
) {
    // Phase 34: HyperOS section title via Miuix SmallTitle, aligned
    // with the card content inset below it.
    SmallTitle(
        text = title,
        modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp),
        insideMargin = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
    )
}
