package com.huanchengfly.tieba.post.repository

import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.frsPage.FrsPageResponse
import com.huanchengfly.tieba.post.api.models.protos.threadList.ThreadListResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaUnknownException
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object FrsPageRepository {
    // Phase 776: was a single-slot completed cache with
    // no in-flight merging, so entering a forum fired the
    // identical FrsPage request twice (ForumViewModel
    // Load with forceNew + thread-list FirstLoad) and
    // switching between forums always refetched. Now:
    // same-hash callers share one in-flight request, and
    // completed responses live in a 6-entry LRU for 60s
    // (recent forums / press-prefetch results). forceNew
    // (pull refresh, forum Load) skips the completed
    // cache but still joins an identical in-flight one.
    private val requests = InFlightRequests<FrsPageResponse>(
        capacity = 6,
        ttlMillis = 60_000L,
    )

    fun frsPage(
        forumName: String,
        page: Int,
        loadType: Int,
        sortType: Int,
        goodClassifyId: Int? = null,
        forceNew: Boolean = false,
        defaultSortType: Int? = null,
    ): Flow<FrsPageResponse> {
        val hash = "${forumName}_${page}_${loadType}_${sortType}_${goodClassifyId}_${defaultSortType}"
        return requests.request(
            key = hash,
            forceNew = forceNew,
            cacheCompleted = true,
        ) {
            TiebaApi.getInstance()
                .frsPage(forumName, page, loadType, sortType, goodClassifyId, defaultSortType)
                .map { response ->
                    if (response.data_ == null) throw TiebaUnknownException
                    val userList = response.data_.user_list
                    val threadList = response.data_.thread_list
                        .map { threadInfo ->
                            threadInfo.copy(author = userList.find { it.id == threadInfo.authorId })
                        }
                        .filter { !App.INSTANCE.appPreferences.blockVideo || it.videoInfo == null }
                        .filter { it.ala_info == null } // 去他妈的直播
                    response.copy(data_ = response.data_.copy(thread_list = threadList))
                }
        }
    }

    /**
     * Phase 778: press-prefetch for forum cards. Starts
     * the exact request the forum page will issue (page 1,
     * the forum's remembered sort type); the page's Load
     * (forceNew) and thread-list FirstLoad join it
     * in flight or eat the completed cache. A mis-tap
     * costs one request, deduplicated by hash and stale
     * after the 60s TTL.
     */
    fun prefetch(forumName: String, sortType: Int) {
        frsPage(forumName, 1, 1, sortType)
    }

    fun threadList(
        forumId: Long,
        forumName: String,
        page: Int,
        sortType: Int,
        threadIds: String = "",
    ): Flow<ThreadListResponse> =
        TiebaApi.getInstance()
            .threadList(forumId, forumName, page, sortType, threadIds)
            .map { response ->
                if (response.data_ == null) throw TiebaUnknownException
                val userList = response.data_.user_list
                val threadList = response.data_.thread_list
                    .map { threadInfo ->
                        threadInfo.copy(author = userList.find { it.id == threadInfo.authorId })
                    }
                    .filter { !App.INSTANCE.appPreferences.blockVideo || it.videoInfo == null }
                    .filter { it.ala_info == null } // 去他妈的直播
                response.copy(data_ = response.data_.copy(thread_list = threadList))
            }
}
