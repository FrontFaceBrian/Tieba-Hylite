package com.huanchengfly.tieba.post.api.im

import com.huanchengfly.tieba.post.api.ClientVersion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Phase 132: the one app-wide IM connection. The chat page
 * and the conversation list used to create (and log in) a
 * fresh [ImClient] on every visit; now they share this
 * singleton, created on first use, kept warm by a 25s ping,
 * and recreated only when it dies or the account changes.
 */
object ImSession {

    /** (groupId, msgId) of every CMD 202006 server push. */
    val pushes = MutableSharedFlow<Pair<Long, Long>>(
        extraBufferCapacity = 32,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var client: ImClient? = null
    private var clientBduss: String? = null
    private var keeper: Job? = null

    /**
     * The shared client, connected and logged in. Reuses the
     * live connection when the account matches; otherwise
     * closes the old one and logs in fresh.
     */
    suspend fun acquire(bduss: String): ImClient {
        mutex.withLock {
            val current = client
            if (current != null && clientBduss == bduss &&
                current.isConnected
            ) {
                return current
            }
            current?.close()
            val fresh = ImClient(bduss, ClientVersion.TIEBA_V12.version)
            fresh.onPushNotify = { gid, mid -> pushes.tryEmit(gid to mid) }
            fresh.connect()
            client = fresh
            clientBduss = bduss
            startKeeper(fresh)
            return fresh
        }
    }

    /** Drop the shared connection (it died, or a page gave up). */
    suspend fun invalidate() {
        mutex.withLock {
            keeper?.cancel()
            keeper = null
            client?.close()
            client = null
            clientBduss = null
        }
    }

    private fun startKeeper(target: ImClient) {
        keeper?.cancel()
        keeper = scope.launch {
            while (isActive) {
                delay(25_000)
                if (!target.isConnected) break
                target.ping()
            }
        }
    }
}
