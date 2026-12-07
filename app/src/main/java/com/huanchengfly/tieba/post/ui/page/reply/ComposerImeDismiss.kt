/*
 * Phase 142: ported from QxTeak/bdFun's
 * ComposerImeDismissEffect (GPL-3.0). Fires [dismiss]
 * when the software keyboard goes away while editing:
 * the docked edge (IME bottom dropping back to the
 * navigation bar) is the primary signal, with a fallback
 * for floating keyboards that never report a bottom
 * height and only flip the visibility flag.
 *
 * Phase 142.2: a detected close is confirmed 300 ms
 * later against the live insets before dismissing. On
 * HyperOS the visibility flag can flicker false for a
 * frame or two while the keyboard is still rising;
 * without the confirmation that flicker killed the
 * editor session right after it opened (user report:
 * "tap reply, it flickers once, then nothing").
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComposerImeDismissEffect(
    editing: Boolean,
    auxiliary: Boolean,
    dismiss: () -> Unit,
) {
    val density = LocalDensity.current
    // Captured in composition scope so the confirmation
    // pass below can re-read the live values from the
    // coroutine (the properties themselves are
    // @Composable and cannot be read there).
    val imeInsets = WindowInsets.ime
    val navInsets = WindowInsets.navigationBars
    val docked = imeInsets.getBottom(density) > navInsets.getBottom(density)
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
        if (closed && editing && !auxiliary) {
            delay(300)
            val stillClosed = imeInsets.getBottom(density) <=
                navInsets.getBottom(density)
            if (stillClosed) onDismiss()
        }
    }
}
