package com.huanchengfly.tieba.post.utils

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Phase 670: application-level scope replacing GlobalScope.
 * Same lifetime as the process (the work it carries --
 * account switch IM invalidation, block inserts, success
 * events -- must outlive any single screen), but owned:
 * a SupervisorJob so one failure cannot cancel siblings,
 * and an exception handler so failures land in AppLog
 * instead of the default uncaught path. Default dispatcher
 * matches GlobalScope.launch's old behaviour; callers that
 * need IO still pass Dispatchers.IO explicitly.
 */
val AppScope: CoroutineScope = CoroutineScope(
    SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, throwable ->
        AppLog.e("AppScope", throwable)
    }
)
