package com.huanchengfly.tieba.post.utils

import okhttp3.OkHttpClient

/** Phase 329: one shared client/pool for ad-hoc requests. */
object HttpClients {
    val shared: OkHttpClient by lazy { OkHttpClient() }
}
