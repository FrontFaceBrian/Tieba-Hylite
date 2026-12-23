package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.RecommendTopicList
import com.huanchengfly.tieba.post.api.models.web.ForumRankingBean
import com.huanchengfly.tieba.post.api.models.web.ThreadRankingBean
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.wrapImmutable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.zip
import javax.inject.Inject

/** One forum-ranking measure tab: server name + tab_code. */
data class ForumRankTab(val name: String, val tabCode: String)

/**
 * Phase 645/646: fallback measures with the official labels,
 * used until the server tab list self-discovers (and if it
 * never does). Only codes verified from Oolong/official data
 * are listed; 升级吧友最多 arrives via is_need_tab=1
 * discovery, its code is not guessed here. Phase 651:
 * 650's removal of the fifth/sixth measures is reverted
 * at user request; all six official tabs stay.
 */
val ForumRankingFallbackTabs = listOf(
    ForumRankTab("涨粉最多", "forum_like_num"),
    ForumRankTab("贴最受欢迎", "forum_thread_view"),
    ForumRankTab("解答最快", "forum_thread_qa_avg_time"),
    ForumRankTab("发帖飙升", "forum_post_num"),
)

/**
 * Phase 653: the official tab order. The server does not
 * return tab_list in a stable order -- switching measures
 * reshuffled the last tabs on every response -- so
 * discovered tabs are always re-sorted into this order
 * and a refresh can never reorder the strip.
 */
private val ForumRankingOfficialOrder = listOf(
    "涨粉最多",
    "升级吧友最多",
    "贴最受欢迎",
    "解答最快",
    "发帖飙升",
    "最强守护",
)

/** Known tab_codes pinned to their official slot as well. */
private val ForumRankingOfficialCodeOrder = mapOf(
    "forum_like_num" to 0,
    "forum_thread_view" to 2,
    "forum_thread_qa_avg_time" to 3,
    "forum_post_num" to 4,
)

private fun ForumRankTab.officialIndex(): Int =
    ForumRankingOfficialCodeOrder[tabCode]
        ?: ForumRankingOfficialOrder.indexOf(name)
            .takeIf { it >= 0 }
        ?: ForumRankingOfficialOrder.size

/** Server tabs when discovery worked, else the fallback tabs. */
private fun ForumRankingBean.resolvedTabs(): List<ForumRankTab> {
    val discovered = discoveredTabs().map {
        ForumRankTab(it.name.orEmpty(), it.tabCode.orEmpty())
    }
    // sortedBy is stable: unknown tabs keep server order
    // after the six official ones.
    return if (discovered.size >= 2) {
        discovered.sortedBy { it.officialIndex() }
    } else {
        ForumRankingFallbackTabs
    }
}

/**
 * Phase 658: 热贴 measures. Only the two verified codes
 * are listed; 盖楼最多 arrives via is_need_tab=1
 * discovery, its code is not guessed here. Fallback
 * shows the known two until discovery lands.
 */
val ThreadRankingFallbackTabs = listOf(
    ForumRankTab("浏览最多贴", "thread_uv_num"),
    ForumRankTab("点赞最多", "thread_agree_num"),
)

/** Official 热贴 order, pinned like phase 653. */
private val ThreadRankingOfficialOrder = mapOf(
    "浏览最多贴" to 0,
    "浏览最多帖" to 0,
    "点赞最多" to 1,
    "盖楼最多" to 2,
)

private val ThreadRankingOfficialCodeOrder = mapOf(
    "thread_uv_num" to 0,
    "thread_agree_num" to 1,
)

private fun ForumRankTab.threadOfficialIndex(): Int? =
    ThreadRankingOfficialCodeOrder[tabCode]
        ?: ThreadRankingOfficialOrder[name]

/**
 * The three official 热贴 tabs in official order when
 * discovery worked, else the known two. Server tabs
 * outside the three are dropped, as the user asked
 * for exactly these measures in the segmented row.
 */
private fun ThreadRankingBean.resolvedThreadTabs(): List<ForumRankTab> {
    val discovered = discoveredTabs()
        .map { ForumRankTab(it.name.orEmpty(), it.tabCode.orEmpty()) }
        .filter { it.threadOfficialIndex() != null }
        .sortedBy { it.threadOfficialIndex() }
    return if (discovered.size >= 2) {
        discovered
    } else {
        ThreadRankingFallbackTabs
    }
}

@Stable
@HiltViewModel
class HotViewModel @Inject constructor() :
    BaseViewModel<HotUiIntent, HotPartialChange, HotUiState, HotUiEvent>() {
    override fun createInitialState(): HotUiState = HotUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<HotUiIntent, HotPartialChange, HotUiState> =
        HotPartialChangeProducer

    private object HotPartialChangeProducer :
        PartialChangeProducer<HotUiIntent, HotPartialChange, HotUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<HotUiIntent>): Flow<HotPartialChange> =
            merge(
                intentFlow.filterIsInstance<HotUiIntent.Load>()
                    .flatMapConcat { produceLoadPartialChange() },
                intentFlow.filterIsInstance<HotUiIntent.RefreshForumList>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<HotUiIntent.RefreshThreadList>()
                    .flatMapConcat { it.producePartialChange() },
            )

        // Phase 645: the topic ranking still comes from
        // hotThreadList; below it the old category thread
        // list is replaced by the forum ranking
        // (c/f/material/forumbang). A ranking failure must
        // not take the topics down with it, so it degrades
        // to an empty ranking.
        private fun produceLoadPartialChange(): Flow<HotPartialChange.Load> =
            TiebaApi.getInstance().hotThreadListFlow("all")
                .zip(
                    TiebaApi.getInstance()
                        .forumRankingFlow(ForumRankingFallbackTabs.first().tabCode)
                        // Phase 668: carry the failure
                        // instead of silently degrading
                        // to an empty ranking.
                        .map { it to false }
                        .catch { emit(ForumRankingBean() to true) }
                ) { hot, ranking -> hot to ranking }
                // Phase 658: 热贴 ranking in parallel; its
                // failure likewise degrades to empty.
                .zip(
                    TiebaApi.getInstance()
                        .threadRankingFlow(ThreadRankingFallbackTabs.first().tabCode)
                        .map { it to false }
                        .catch { emit(ThreadRankingBean() to true) }
                ) { pair, threadRanking -> pair to threadRanking }
                .map {
                    val (hot, rankingPair) = it.first
                    val (ranking, forumFailed) = rankingPair
                    val (threadRanking, threadFailed) = it.second
                    val asked = ForumRankingFallbackTabs.first().tabCode
                    val tab = ranking.rankingTab(asked)
                    val threadAsked = ThreadRankingFallbackTabs.first().tabCode
                    val threadTab = threadRanking.rankingTab(threadAsked)
                    // Phase 660: widen to Load so onStart/catch
                    // Start/Failure fit the flow type.
                    val success: HotPartialChange.Load =
                        HotPartialChange.Load.Success(
                        hot.data_?.topicList ?: emptyList(),
                        ranking.resolvedTabs(),
                        tab?.tabCode?.takeIf { code -> code.isNotBlank() } ?: asked,
                        tab?.forumList ?: emptyList(),
                        tab?.sortRule.orEmpty(),
                        threadRanking.resolvedThreadTabs(),
                        threadTab?.tabCode
                            ?.takeIf { code -> code.isNotBlank() }
                            ?: threadAsked,
                        threadTab?.threadList ?: emptyList(),
                        threadTab?.labels() ?: emptyList(),
                        forumFailed,
                        threadFailed,
                        )
                    success
                }
                .onStart { emit(HotPartialChange.Load.Start) }
                .catch { emit(HotPartialChange.Load.Failure(it)) }

        private fun HotUiIntent.RefreshForumList.producePartialChange(): Flow<HotPartialChange.RefreshForumList> =
            TiebaApi.getInstance().forumRankingFlow(tabCode)
                .map<ForumRankingBean, HotPartialChange.RefreshForumList> {
                    val tab = it.rankingTab(tabCode)
                    HotPartialChange.RefreshForumList.Success(
                        tabCode,
                        it.resolvedTabs(),
                        tab?.forumList ?: emptyList(),
                        tab?.sortRule.orEmpty(),
                    )
                }
                .onStart { emit(HotPartialChange.RefreshForumList.Start(tabCode)) }
                .catch { emit(HotPartialChange.RefreshForumList.Failure(tabCode, it)) }

        private fun HotUiIntent.RefreshThreadList.producePartialChange(): Flow<HotPartialChange.RefreshThreadList> =
            TiebaApi.getInstance().threadRankingFlow(tabCode)
                .map<ThreadRankingBean, HotPartialChange.RefreshThreadList> {
                    val tab = it.rankingTab(tabCode)
                    HotPartialChange.RefreshThreadList.Success(
                        tabCode,
                        it.resolvedThreadTabs(),
                        tab?.threadList ?: emptyList(),
                        tab?.labels() ?: emptyList(),
                    )
                }
                .onStart { emit(HotPartialChange.RefreshThreadList.Start(tabCode)) }
                .catch { emit(HotPartialChange.RefreshThreadList.Failure(tabCode, it)) }
    }
}

sealed interface HotUiIntent : UiIntent {
    object Load : HotUiIntent

    data class RefreshForumList(val tabCode: String) : HotUiIntent

    data class RefreshThreadList(val tabCode: String) : HotUiIntent
}

sealed interface HotPartialChange : PartialChange<HotUiState> {
    sealed class Load : HotPartialChange {
        override fun reduce(oldState: HotUiState): HotUiState =
            when (this) {
                Start -> oldState.copy(isRefreshing = true)
                is Success -> oldState.copy(
                    isRefreshing = false,
                    forumTabs = forumTabs.wrapImmutable(),
                    currentTabCode = currentTabCode,
                    topicList = topicList.wrapImmutable(),
                    forumList = forumList.wrapImmutable(),
                    forumSortRule = sortRule,
                    threadTabs = threadTabs.wrapImmutable(),
                    currentThreadTabCode = currentThreadTabCode,
                    threadList = threadList.wrapImmutable(),
                    threadLabels = threadLabels.wrapImmutable(),
                    topicFailed = false,
                    forumFailed = forumFailed,
                    threadFailed = threadFailed,
                )

                is Failure -> oldState.copy(
                    isRefreshing = false,
                    topicFailed = true,
                )
            }

        object Start : Load()

        data class Success(
            val topicList: List<RecommendTopicList>,
            val forumTabs: List<ForumRankTab>,
            val currentTabCode: String,
            val forumList: List<ForumRankingBean.Forum>,
            val sortRule: String,
            val threadTabs: List<ForumRankTab>,
            val currentThreadTabCode: String,
            val threadList: List<ThreadRankingBean.Thread>,
            val threadLabels: List<String>,
            val forumFailed: Boolean,
            val threadFailed: Boolean,
        ) : Load()

        data class Failure(
            val error: Throwable
        ) : Load()
    }

    sealed class RefreshForumList : HotPartialChange {
        override fun reduce(oldState: HotUiState): HotUiState =
            when (this) {
                is Start -> oldState.copy(
                    isLoadingForumList = true,
                    currentTabCode = tabCode,
                    forumFailed = false,
                )
                is Success -> oldState.copy(
                    isLoadingForumList = false,
                    // Keep the fuller tab list: a refresh that
                    // only echoes one tab must not shrink the
                    // discovered tabs back to the fallback.
                    forumTabs = if (forumTabs.size >= oldState.forumTabs.size) {
                        forumTabs.wrapImmutable()
                    } else {
                        oldState.forumTabs
                    },
                    currentTabCode = tabCode,
                    forumList = forumList.wrapImmutable(),
                    forumSortRule = sortRule,
                    forumFailed = false,
                )

                is Failure -> oldState.copy(
                    isLoadingForumList = false,
                    forumFailed = true,
                )
            }

        data class Start(val tabCode: String) : RefreshForumList()

        data class Success(
            val tabCode: String,
            val forumTabs: List<ForumRankTab>,
            val forumList: List<ForumRankingBean.Forum>,
            val sortRule: String,
        ) : RefreshForumList()

        data class Failure(
            val tabCode: String,
            val error: Throwable
        ) : RefreshForumList()
    }

    sealed class RefreshThreadList : HotPartialChange {
        override fun reduce(oldState: HotUiState): HotUiState =
            when (this) {
                is Start -> oldState.copy(
                    isLoadingThreadList = true,
                    currentThreadTabCode = tabCode,
                    threadFailed = false,
                )

                is Success -> oldState.copy(
                    isLoadingThreadList = false,
                    // Keep the fuller tab list, as with
                    // the forum ranking above.
                    threadTabs = if (threadTabs.size >= oldState.threadTabs.size) {
                        threadTabs.wrapImmutable()
                    } else {
                        oldState.threadTabs
                    },
                    currentThreadTabCode = tabCode,
                    threadList = threadList.wrapImmutable(),
                    threadLabels = threadLabels.wrapImmutable(),
                    threadFailed = false,
                )

                is Failure -> oldState.copy(
                    isLoadingThreadList = false,
                    threadFailed = true,
                )
            }

        data class Start(val tabCode: String) : RefreshThreadList()

        data class Success(
            val tabCode: String,
            val threadTabs: List<ForumRankTab>,
            val threadList: List<ThreadRankingBean.Thread>,
            val threadLabels: List<String>,
        ) : RefreshThreadList()

        data class Failure(
            val tabCode: String,
            val error: Throwable
        ) : RefreshThreadList()
    }
}

data class HotUiState(
    val isRefreshing: Boolean = true,
    val forumTabs: ImmutableList<ImmutableHolder<ForumRankTab>> =
        ForumRankingFallbackTabs.wrapImmutable(),
    val currentTabCode: String = ForumRankingFallbackTabs.first().tabCode,
    val isLoadingForumList: Boolean = false,
    val topicList: ImmutableList<ImmutableHolder<RecommendTopicList>> = persistentListOf(),
    val forumList: ImmutableList<ImmutableHolder<ForumRankingBean.Forum>> = persistentListOf(),
    val forumSortRule: String = "",
    val threadTabs: ImmutableList<ImmutableHolder<ForumRankTab>> =
        ThreadRankingFallbackTabs.wrapImmutable(),
    val currentThreadTabCode: String = ThreadRankingFallbackTabs.first().tabCode,
    val isLoadingThreadList: Boolean = false,
    val threadList: ImmutableList<ImmutableHolder<ThreadRankingBean.Thread>> =
        persistentListOf(),
    val threadLabels: ImmutableList<ImmutableHolder<String>> = persistentListOf(),
    // Phase 668: per-section failure flags; a failed
    // section shows a retry row instead of silent empty.
    val topicFailed: Boolean = false,
    val forumFailed: Boolean = false,
    val threadFailed: Boolean = false,
) : UiState

sealed interface HotUiEvent : UiEvent
