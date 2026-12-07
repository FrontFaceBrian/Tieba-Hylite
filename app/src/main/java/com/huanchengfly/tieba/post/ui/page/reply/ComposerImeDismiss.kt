/*
 * Phase 142: ported from QxTeak/bdFun's
 * ComposerImeDismissEffect (GPL-3.0). Fires [dismiss]
 * when the software keyboard goes away while editing:
 * the docked edge (IME bottom dropping back to the
 * navigation bar) is the primary signal, with a fallback
 * for floating keyboards that never report a bottom
 * height and only flip the visibility flag.
 */
package com.huanchengfly.tieba.post.ui.page.reply

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComposerImeDismissEffect(
    editing: Boolean,
    auxiliary: Boolean,
    dismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val docked = WindowInsets.ime.getBottom(density) >
        WindowInsets.navigationBars.getBottom(density)
    val reportedVisible = WindowInsets.isImeVisible
    val onDismiss by rememberUpdatedState(dismiss)
    var wasDocked by remember { mutableStateOf(docked) }
    var hadDockedHeight by remember { mutableStateOf(docked) }
    var wasReportedVisible by remember { mutableStateOf(reportedVisible) }
    LaunchedEffect(docked, reportedVisible, editing, auxiliary) {
        // Some systems update visibility only after the
        // keyboard has fully slid away, and floating
        // keyboards never gain a bottom height at all.
        val floatingClosed = !hadDockedHeight && wasReportedVisible && !reportedVisible
        val closed = !docked && (wasDocked || floatingClosed)
        wasDocked = docked
        hadDockedHeight = docked || (reportedVisible && hadDockedHeight)
        wasReportedVisible = reportedVisible
        if (closed && editing && !auxiliary) onDismiss()
    }
}
