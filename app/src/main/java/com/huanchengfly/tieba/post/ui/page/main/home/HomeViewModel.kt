package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.GlobalEventFlow
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.zip

@Stable
class HomeViewModel : BaseViewModel<HomeUiIntent, HomePartialChange, HomeUiState, HomeUiEvent>() {
    override fun createInitialState(): HomeUiState = HomeUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<HomeUiIntent, HomePartialChange, HomeUiState> =
        HomePartialChangeProducer

    override fun dispatchEvent(partialChange: HomePartialChange): UiEvent? =
        when (partialChange) {
            is HomePartialChange.TopForums.Delete.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            is HomePartialChange.TopForums.Add.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            else -> null
        }

    object HomePartialChangeProducer :
        PartialChangeProducer<HomeUiIntent, HomePartialChange, HomeUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<HomeUiIntent>): Flow<HomePartialChange> {
            return merge(
                intentFlow.filterIsInstance<HomeUiIntent.Refresh>()
                    .flatMapConcat { produceRefreshPartialChangeFlow() },
                intentFlow.filterIsInstance<HomeUiIntent.RefreshHistory>()
                    .flatMapConcat { produceRefreshHistoryPartialChangeFlow() },
                intentFlow.filterIsInstance<HomeUiIntent.TopForums.Delete>()
                    .flatMapConcat { it.toPartialChangeFlow() },
                intentFlow.filterIsInstance<HomeUiIntent.TopForums.Add>()
                    .flatMapConcat { it.toPartialChangeFlow() },
                intentFlow.filterIsInstance<HomeUiIntent.Unfollow>()
                    .flatMapConcat { it.toPartialChangeFlow() },
                intentFlow.filterIsInstance<HomeUiIntent.ToggleHistory>()
                    .flatMapConcat { it.toPartialChangeFlow() },
                // Phase 729: same account-switch reload as the
                // notifications lists. HomeViewModel survives
                // exit + re-login and the page's LaunchedEffect
                // only refreshes once (initialized), so the
                // followed-forum grid kept the old account's
                // failure/data. Clear first, reload if logged
                // in, stay cleared (login entry) if logged out.
                GlobalEventFlow.filterIsInstance<GlobalEvent.AccountSwitched>()
                    .flatMapConcat {
                        flow<HomePartialChange> {
                            emit(HomePartialChange.AccountChanged)
                            if (AccountUtil.isLoggedIn()) {
                                emitAll(produceRefreshPartialChangeFlow())
                            }
                        }
                    }
            )
        }

        @Suppress("USELESS_CAST")
        private fun produceRefreshPartialChangeFlow(): Flow<HomePartialChange.Refresh> {
            // Phase 731: a refresh while logged out must land
            // on the logged-out home (empty + login entry),
            // not spin. The page used to swallow the pull
            // (onRefresh guarded by isLoggedIn) while the
            // pull-refresh box had already entered its
            // optimistic refreshing state, so the header sat
            // in "刷新中" until the 5s watchdog and the stale
            // forums never cleared. Emit the cleared state
            // directly -- no Start, no request (forumGuide is
            // FORCE_LOGIN and would only fail), no error.
            if (!AccountUtil.isLoggedIn()) {
                return flowOf(
                    HomePartialChange.Refresh.Success(
                        emptyList(),
                        emptyList(),
                        emptyList()
                    )
                )
            }
            return HistoryUtil.getFlow(HistoryUtil.TYPE_FORUM, 0).zip(
                TiebaApi.getInstance().allForumGuideFlow()
            ) { historyForums, forumGuideBean ->
                val allLikeForums = forumGuideBean.likeForum

                // 转换 UI 实体
                val forums = allLikeForums.map {
                    HomeUiState.Forum(
                        it.avatar,
                        it.forumId.toString(),
                        it.forumName,
                        it.isSign == 1,
                        it.levelId.toString(),
                        it.hotNum
                    )
                }

                // 全局缓存更新
                FollowedForumsCache.updateAll(allLikeForums)

                val topForumsDB = DatabaseUtil.getTopForums().map { it.forumId }.toSet()
                val topForums = forums.filter { it.forumId in topForumsDB }
                HomePartialChange.Refresh.Success(
                    forums,
                    topForums,
                    historyForums
                ) as HomePartialChange.Refresh
            }
                .onStart { emit(HomePartialChange.Refresh.Start) }
                // Phase 729: one automatic retry, same
                // re-login race as notifications.
                .retry(1) {
                    delay(1000)
                    AccountUtil.isLoggedIn()
                }
                .catch {
                    // Phase 731: a refresh that was in flight
                    // across exit fails after AccountChanged
                    // already cleared the page; surfacing it
                    // as Failure would replace the logged-out
                    // home with an error screen. Logged out
                    // by now means the cleared state wins.
                    if (AccountUtil.isLoggedIn()) {
                        emit(HomePartialChange.Refresh.Failure(it))
                    } else {
                        emit(
                            HomePartialChange.Refresh.Success(
                                emptyList(),
                                emptyList(),
                                emptyList()
                            )
                        )
                    }
                }
        }

        @Suppress("USELESS_CAST")
        private fun produceRefreshHistoryPartialChangeFlow(): Flow<HomePartialChange.RefreshHistory> =
            HistoryUtil.getFlow(HistoryUtil.TYPE_FORUM, 0)
                .map { HomePartialChange.RefreshHistory.Success(it) as HomePartialChange.RefreshHistory }
                .catch { emit(HomePartialChange.RefreshHistory.Failure(it)) }

        private fun HomeUiIntent.TopForums.Delete.toPartialChangeFlow() =
            flow<HomePartialChange.TopForums.Delete> {
                DatabaseUtil.deleteTopForum(forumId)
                emit(HomePartialChange.TopForums.Delete.Success(forumId))
            }.flowOn(Dispatchers.IO)
                .catch { emit(HomePartialChange.TopForums.Delete.Failure(it.getErrorMessage())) }

        private fun HomeUiIntent.TopForums.Add.toPartialChangeFlow() =
            flow<HomePartialChange.TopForums.Add> {
                DatabaseUtil.addTopForum(forum.forumId)
                emit(HomePartialChange.TopForums.Add.Success(forum))
            }.flowOn(Dispatchers.IO)
                .catch { emit(HomePartialChange.TopForums.Add.Failure(it.getErrorMessage())) }

        private fun HomeUiIntent.Unfollow.toPartialChangeFlow():
            Flow<HomePartialChange.Unfollow> {
            // Unlike requires a logged-in tbs; surface the
            // logged-out case as a Failure instead of crashing
            // or sending a request with a fake tbs.
            val tbs = AccountUtil.getLoginInfo()?.tbs
                ?: return flowOf(
                    HomePartialChange.Unfollow.Failure(
                        IllegalStateException("未登录，无法取关").getErrorMessage()
                    )
                )
            return TiebaApi.getInstance()
                .unlikeForumFlow(forumId, forumName, tbs)
                .map<CommonResponse, HomePartialChange.Unfollow> {
                    HomePartialChange.Unfollow.Success(forumId)
                }
                .catch { emit(HomePartialChange.Unfollow.Failure(it.getErrorMessage())) }
        }

        private fun HomeUiIntent.ToggleHistory.toPartialChangeFlow() =
            flowOf(HomePartialChange.ToggleHistory(!currentExpand))
    }
}

sealed interface HomeUiIntent : UiIntent {
    data object Refresh : HomeUiIntent

    data object RefreshHistory : HomeUiIntent

    data class Unfollow(val forumId: String, val forumName: String) : HomeUiIntent

    sealed interface TopForums : HomeUiIntent {
        data class Delete(val forumId: String) : TopForums

        data class Add(val forum: HomeUiState.Forum) : TopForums
    }

    data class ToggleHistory(val currentExpand: Boolean) : HomeUiIntent
}

sealed interface HomePartialChange : PartialChange<HomeUiState> {
    // Phase 729: account switched/logged out -- drop the
    // previous account's forums/history/error before reload.
    data object AccountChanged : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            oldState.copy(
                isLoading = false,
                hasLoaded = false,
                forums = persistentListOf(),
                topForums = persistentListOf(),
                historyForums = persistentListOf(),
                error = null,
            )
    }

    sealed class Unfollow : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            when (this) {
                is Success -> {
                    oldState.copy(
                        forums = oldState.forums.filterNot { it.forumId == forumId }
                            .toImmutableList(),
                        topForums = oldState.topForums.filterNot { it.forumId == forumId }
                            .toImmutableList(),
                    )
                }

                is Failure -> oldState
            }

        data class Success(val forumId: String) : Unfollow()

        data class Failure(val errorMessage: String) : Unfollow()
    }

    sealed class Refresh : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            when (this) {
                is Success -> oldState.copy(
                    isLoading = false,
                    hasLoaded = true,
                    forums = forums.toImmutableList(),
                    topForums = topForums.toImmutableList(),
                    historyForums = historyForums.toImmutableList(),
                    error = null
                )

                is Failure -> oldState.copy(isLoading = false, hasLoaded = true, error = error)
                Start -> oldState.copy(isLoading = true)
            }

        data object Start : Refresh()

        data class Success(
            val forums: List<HomeUiState.Forum>,
            val topForums: List<HomeUiState.Forum>,
            val historyForums: List<History>,
        ) : Refresh()

        data class Failure(
            val error: Throwable,
        ) : Refresh()
    }

    sealed class RefreshHistory : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            when (this) {
                is Success -> oldState.copy(
                    historyForums = historyForums.toImmutableList(),
                )

                else -> oldState
            }

        data class Success(
            val historyForums: List<History>,
        ) : RefreshHistory()

        data class Failure(
            val error: Throwable,
        ) : RefreshHistory()
    }

    sealed interface TopForums : HomePartialChange {
        sealed interface Delete : HomePartialChange {
            override fun reduce(oldState: HomeUiState): HomeUiState =
                when (this) {
                    is Success -> oldState.copy(topForums = oldState.topForums.filterNot { it.forumId == forumId }
                        .toImmutableList())

                    is Failure -> oldState
                }

            data class Success(val forumId: String) : Delete

            data class Failure(val errorMessage: String) : Delete
        }

        sealed interface Add : HomePartialChange {
            override fun reduce(oldState: HomeUiState): HomeUiState =
                when (this) {
                    is Success -> {
                        val topForumsId = oldState.topForums.map { it.forumId }.toMutableList()
                        topForumsId.add(forum.forumId)
                        oldState.copy(
                            topForums = oldState.forums.filter { topForumsId.contains(it.forumId) }
                                .toImmutableList()
                        )
                    }

                    is Failure -> oldState
                }

            data class Success(val forum: HomeUiState.Forum) : Add

            data class Failure(val errorMessage: String) : Add
        }
    }

    data class ToggleHistory(val expand: Boolean) : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            oldState.copy(expandHistoryForum = expand)
    }
}

@Immutable
data class HomeUiState(
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val forums: ImmutableList<Forum> = persistentListOf(),
    val topForums: ImmutableList<Forum> = persistentListOf(),
    val historyForums: ImmutableList<History> = persistentListOf(),
    val expandHistoryForum: Boolean = true,
    val error: Throwable? = null,
) : UiState {
    @Immutable
    data class Forum(
        val avatar: String,
        val forumId: String,
        val forumName: String,
        val isSign: Boolean,
        val levelId: String,
        val hotNum: Int,
    )
}

sealed interface HomeUiEvent : UiEvent