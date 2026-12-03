package com.huanchengfly.tieba.post.ui.common.prefs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import top.yukonga.miuix.kmp.basic.SmallTitle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun GroupHeader(
    title: String,
    color: Color = MaterialTheme.colors.primary
) {
    // Phase 34: HyperOS section title via Miuix SmallTitle, aligned
    // with the card content inset below it.
    SmallTitle(
        text = title,
        modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp),
        insideMargin = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
    )
}


private val StartPadding = 16.dp
private const val FontSizeMultiplier = 0.85f