package com.huanchengfly.tieba.post.api.retrofit.exception

import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.Error

fun Throwable.getErrorCode(): Int {
    return if (this is TiebaException) {
        code
    } else {
        Error.ERROR_UNKNOWN
    }
}

/**
 * Phase 728: the server rejected the stored credentials as
 * signed out (its message carries 未登录, e.g. the messages
 * page's "用户未登录或登录失败，请更换账号或重试"). Same
 * test Oolong uses to offer re-login instead of a raw toast.
 */
fun Throwable.isSignedOut(): Boolean =
    this is TiebaApiException && message?.contains("未登录") == true

fun Throwable.getErrorMessage(): String {
    return if (message.isNullOrEmpty()) {
        App.INSTANCE.getString(R.string.error_unknown)
    } else {
        message.orEmpty()
    }
}