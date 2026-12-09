package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult

/**
 * Phase 166: every in-app toast goes through Miuix's Snackbar.
 *
 * [BaseComposeActivity] hosts one [AppToastHost] at its content root, so
 * any page can raise a toast through [show] (usually via the
 * `Context.toastShort` extensions). When no host is composed -- e.g. a
 * background service with no UI alive -- [show] falls back to a system
 * Toast so the message is not silently lost.
 */
object AppToast {
    val hostState = SnackbarHostState()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var attachedHosts = 0

    fun show(context: Context, message: CharSequence, long: Boolean = false) {
        if (attachedHosts > 0) {
            val text = message.toString()
            scope.launch {
                hostState.showSnackbar(
                    message = text,
                    duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short,
                )
            }
        } else {
            val appContext = context.applicationContext
            val text = message.toString()
            val length = if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            mainHandler.post {
                runCatching { Toast.makeText(appContext, text, length).show() }
            }
        }
    }

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
    ): SnackbarResult = hostState.showSnackbar(
        message = message,
        actionLabel = actionLabel,
        withDismissAction = false,
        duration = duration,
    )

    suspend fun dismissCurrent() {
        hostState.oldestSnackbarData()?.dismiss()
    }

    internal fun attach() {
        attachedHosts++
    }

    internal fun detach() {
        if (attachedHosts > 0) attachedHosts--
    }
}

@Composable
fun BoxScope.AppToastHost() {
    DisposableEffect(Unit) {
        AppToast.attach()
        onDispose { AppToast.detach() }
    }
    SnackbarHost(
        state = AppToast.hostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            // Float above the glass bottom bar instead of covering it.
            .padding(bottom = 72.dp),
    )
}
