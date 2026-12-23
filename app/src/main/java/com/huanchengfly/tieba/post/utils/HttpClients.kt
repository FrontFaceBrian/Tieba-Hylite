package com.huanchengfly.tieba.post.utils

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Phase 329/681: one shared base client. Every other client derives via
 * [OkHttpClient.newBuilder] so all of them share this connection pool and
 * dispatcher (thread pool); only interceptors/timeouts differ per client.
 * Pool size 32 keeps the old RetrofitTiebaApi pool capacity.
 */
object HttpClients {
    val shared: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(32, 5, TimeUnit.MINUTES))
            .build()
    }
}
