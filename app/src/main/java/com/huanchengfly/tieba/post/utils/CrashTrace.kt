package com.huanchengfly.tieba.post.utils

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Phase 590: last-resort evidence for the edit-profile
 * avatar pick crash. 561 guessed at the picker alpha
 * layer, 567 instrumented the return chain with stage
 * toasts, and the user still crashes with no toast --
 * so the failure is either an Error/native crash the
 * Exception guards cannot see, or it happens in a
 * different activity (UCrop) after launch. Per the
 * house stop-loss rule, stop guessing and record:
 * breadcrumbs mark each stage of the pick -> copy ->
 * crop chain, and an uncaught-exception handler (see
 * App.onCreate) appends the stack before delegating.
 * EditProfilePage consumes the trace on entry and
 * toasts the last stage + exception head, so one more
 * reproduction names the failing stage instead of
 * another blind fix. Remove once the crash is found.
 */
object CrashTrace {
    private fun file(context: Context): File =
        File(context.filesDir, "avatar_crash_trace.txt")

    /** Overwrite the trace with the current stage. */
    fun mark(context: Context, stage: String) {
        runCatching { file(context).writeText("stage=$stage\n") }
    }

    /** Append a crash stack under the last stage mark. */
    fun recordCrash(context: Context, throwable: Throwable) {
        runCatching {
            val stack = StringWriter().also {
                throwable.printStackTrace(PrintWriter(it))
            }.toString()
            file(context).appendText("crash:\n$stack")
        }
    }

    /**
     * Read and clear the trace. Returns a short summary
     * (stage + first crash line) only when a crash was
     * recorded; a bare stage mark from a completed or
     * abandoned flow is cleared silently.
     */
    fun consumeSummary(context: Context): String? {
        val trace = file(context)
        val text = runCatching {
            if (trace.exists()) trace.readText() else ""
        }.getOrDefault("")
        runCatching { trace.delete() }
        if (!text.contains("crash:")) return null
        val stage = text.lineSequence()
            .firstOrNull { it.startsWith("stage=") }
            ?.removePrefix("stage=")
            ?: "?"
        val head = text.substringAfter("crash:\n")
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.take(160)
            ?: "?"
        return "590 stage=$stage $head"
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
