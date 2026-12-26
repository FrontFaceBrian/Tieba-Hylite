package com.huanchengfly.tieba.post.ui.widgets.compose.video

import androidx.compose.runtime.mutableStateOf

/**
 * Phase 717: playback state handed back from the
 * standalone fullscreen video page to the inline player
 * it was opened from.
 *
 * The fullscreen page is a separate navigation
 * destination with its own controller (the inline
 * controller is released when its card leaves the
 * composition, and may or may not still be composed
 * under the fullscreen page). Position and playing
 * state therefore travel through this process-level
 * holder instead of a shared ExoPlayer: the page
 * stores its final state before popping, and the
 * inline player observes [pendingReturn] and resumes
 * from it. Observing state (rather than checking once
 * on composition) covers both cases -- inline kept
 * composed under the page, and inline recreated on
 * return.
 */
object FullScreenVideoHandoff {
    data class Return(
        val videoUrl: String,
        val positionMs: Long,
        val isPlaying: Boolean,
    )

    val pendingReturn = mutableStateOf<Return?>(null)

    fun storeReturn(videoUrl: String, positionMs: Long, isPlaying: Boolean) {
        pendingReturn.value = Return(videoUrl, positionMs, isPlaying)
    }

    /** Returns and clears the pending state for [videoUrl], if any. */
    fun consumeReturn(videoUrl: String): Return? {
        val pending = pendingReturn.value ?: return null
        if (pending.videoUrl != videoUrl) return null
        pendingReturn.value = null
        return pending
    }
}
