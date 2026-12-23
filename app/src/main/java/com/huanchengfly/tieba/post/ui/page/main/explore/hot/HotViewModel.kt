package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.RecommendTopicList
import com.huanchengfly.tieba.post.api.models.protos.hotThreadList.HotThreadListResponse
import com.huanchengfly.tieba.post.api.models.web.ForumRankingBean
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
                        .catch { emit(ForumRankingBean()) }
                ) { hot, ranking -> hot to ranking }
                .map<Pair<HotThreadListResponse, ForumRankingBean>, HotPartialChange.Load> {
                    val asked = ForumRankingFallbackTabs.first().tabCode
                    val tab = it.second.rankingTab(asked)
                    HotPartialChange.Load.Success(
                        it.first.data_?.topicList ?: emptyList(),
                        it.second.resolvedTabs(),
                        tab?.tabCode?.takeIf { code -> code.isNotBlank() } ?: asked,
                        tab?.forumList ?: emptyList(),
                        tab?.sortRule.orEmpty(),
                    )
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
    }
}

sealed interface HotUiIntent : UiIntent {
    object Load : HotUiIntent

    data class RefreshForumList(val tabCode: String) : HotUiIntent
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
                )

                is Failure -> oldState.copy(isRefreshing = false)
            }

        object Start : Load()

        data class Success(
            val topicList: List<RecommendTopicList>,
            val forumTabs: List<ForumRankTab>,
            val currentTabCode: String,
            val forumList: List<ForumRankingBean.Forum>,
            val sortRule: String,
        ) : Load()

        data class Failure(
            val error: Throwable
        ) : Load()
    }

    sealed class RefreshForumList : HotPartialChange {
        override fun reduce(oldState: HotUiState): HotUiState =
            when (this) {
                is Start -> oldState.copy(isLoadingForumList = true, currentTabCode = tabCode)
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
                )

                is Failure -> oldState.copy(isLoadingForumList = false)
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
) : UiState

sealed interface HotUiEvent : UiEvent
