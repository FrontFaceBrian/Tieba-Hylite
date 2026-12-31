package com.huanchengfly.tieba.post.repository

import com.huanchengfly.tieba.post.utils.AppScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * Phase 776/778: in-flight request merging + short-lived
 * completed cache, shared by the forum/thread page
 * repositories.
 *
 * Why: entering a forum fired the same FrsPage request
 * twice (forum info + thread list), and press-prefetch
 * (phase 778) needs the page load that follows to join
 * the request the press already started instead of
 * issuing a second one.
 *
 * Semantics:
 * - Same key while a request is in flight: every caller
 *   awaits the same [Deferred]; one network request.
 *   This holds even for forceNew callers (a refresh that
 *   lands while an identical request is already running
 *   joins it -- it started moments ago).
 * - Completed results are cached (LRU, [capacity]
 *   entries) for [ttlMillis] when the caller opts in via
 *   cacheCompleted, so a prefetch that finishes before
 *   the page composes is still eaten by the page.
 *   forceNew skips the completed cache.
 * - The request runs in [AppScope]: a collector leaving
 *   (page popped, prefetch mis-tap) does not cancel it,
 *   and a failure is delivered to every awaiter and
 *   never cached, so the next call retries.
 * - Calling [request] starts the request eagerly (the
 *   Deferred is created under the lock, not on collect).
 *   All current callers collect immediately; prefetch
 *   relies on the eager start.
 */
internal class InFlightRequests<T>(
    private val capacity: Int,
    private val ttlMillis: Long,
) {
    private val lock = Any()
    private val inFlight = HashMap<String, Deferred<T>>()

    // Access-order LinkedHashMap as LRU; value is
    // (completedAtMillis, result).
    private val completed =
        object : LinkedHashMap<String, Pair<Long, T>>(16, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, Pair<Long, T>>,
            ): Boolean = size > capacity
        }

    /**
     * Phase 779: peek a completed result without
     * starting a request, for stale-while-revalidate
     * callers that show the cached copy instantly and
     * refresh behind it. Returns (completedAt, result)
     * when present and no older than [maxAgeMillis].
     */
    fun peekCompleted(key: String, maxAgeMillis: Long): Pair<Long, T>? =
        synchronized(lock) {
            val hit = completed[key] ?: return null
            if (System.currentTimeMillis() - hit.first > maxAgeMillis) {
                completed.remove(key)
                null
            } else hit
        }

    fun request(
        key: String,
        forceNew: Boolean,
        cacheCompleted: Boolean,
        create: () -> Flow<T>,
    ): Flow<T> {
        val deferred: Deferred<T>
        synchronized(lock) {
            if (!forceNew && cacheCompleted) {
                val hit = completed[key]
                if (hit != null) {
                    if (System.currentTimeMillis() - hit.first <= ttlMillis) {
                        return flowOf(hit.second)
                    }
                    completed.remove(key)
                }
            }
            val running = inFlight[key]
            if (running != null) {
                deferred = running
            } else {
                val started = AppScope.async { create().first() }
                inFlight[key] = started
                started.invokeOnCompletion { error ->
                    synchronized(lock) {
                        if (inFlight[key] === started) {
                            inFlight.remove(key)
                        }
                        if (error == null && cacheCompleted) {
                            // getCompleted cannot throw here:
                            // error == null means success.
                            completed[key] =
                                System.currentTimeMillis() to started.getCompleted()
                        }
                    }
                }
                deferred = started
            }
        }
        return flow { emit(deferred.await()) }
    }
}
