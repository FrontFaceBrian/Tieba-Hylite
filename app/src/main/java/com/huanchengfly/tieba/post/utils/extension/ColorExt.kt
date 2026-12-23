package com.huanchengfly.tieba.post.utils.extension

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

fun Color.toHexString(): String {
    return "#${Integer.toHexString(toArgb()).substring(2)}"
}

/**
 * Phase 671: "#AARRGGBB" hex, moved verbatim from the
 * deleted CustomThemeDialog companion (the dialog itself
 * was unreachable -- only this formatter was still used,
 * and its layout was the last gridlayout consumer).
 * Keep the format: it is persisted as custom_primary_color
 * and parsed back with Color.parseColor.
 */
fun Color.toArgbHexString(): String {
    val argb = toArgb()
    fun channel(value: Int): String =
        Integer.toHexString(value).let { hex ->
            when {
                hex.isEmpty() -> "00"
                hex.length == 1 -> "0$hex"
                hex.length > 2 -> hex.substring(0, 2)
                else -> hex
            }
        }
    return "#" + channel(android.graphics.Color.alpha(argb)) +
        channel(android.graphics.Color.red(argb)) +
        channel(android.graphics.Color.green(argb)) +
        channel(android.graphics.Color.blue(argb))
}
