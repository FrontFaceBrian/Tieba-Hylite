package com.huanchengfly.tieba.post.ui.page.main.user

import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.api.models.protos.profile.ProfileResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.utils.AccountUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.huanchengfly.tieba.post.utils.AppLog

@Stable
@HiltViewModel
class UserViewModel @Inject constructor() : BaseViewModel<UserUiIntent, UserPartialChange, UserUiState, UserUiEvent>() {
    override fun createInitialState(): UserUiState =
        UserUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<UserUiIntent, UserPartialChange, UserUiState> =
        UserPartialChangeProducer

    override fun dispatchEvent(partialChange: UserPartialChange): UiEvent? =
        when (partialChange) {
            is UserPartialChange.Refresh.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            else -> null
        }

    object UserPartialChangeProducer :PartialChangeProducer<UserUiIntent, UserPartialChange, UserUiState> {
        override fun toPartialChangeFlow(intentFlow: Flow<UserUiIntent>): Flow<UserPartialChange> =
            channelFlow {
                // Phase 626/627: the first pull spun for
                // two serial profile requests. The page
                // auto-refreshes on first entry, and
                // because account.loadSuccess is persisted,
                // onStart immediately re-emits the cached
                // account -- the page LOOKS loaded while
                // the auto request is still in flight
                // (627: the user confirmed the slow first
                // pull happens after the page looks
                // loaded). flatMapConcat queued the pull
                // behind that hidden request; 626's
                // flatMapLatest cancelled it and restarted
                // from zero. Better: a pull while a
                // refresh is already running just attaches
                // to it (Start keeps isLoading up, the
                // in-flight Success/Failure ends the pull)
                // -- one request total, none wasted. A
                // refresh stuck over 15s is treated as
                // dead and restarted.
                var refreshJob: Job? = null
                var refreshStartedAt = 0L
                intentFlow.filterIsInstance<UserUiIntent.Refresh>().collect { intent ->
                    val now = System.currentTimeMillis()
                    if (refreshJob?.isActive == true && now - refreshStartedAt < 15_000L) {
                        send(UserPartialChange.Refresh.Start)
                    } else {
                        refreshJob?.cancel()
                        refreshStartedAt = now
                        refreshJob = launch {
                            intent.toPartialChangeFlow().collect { send(it) }
                        }
                    }
                }
            }

        private fun UserUiIntent.Refresh.toPartialChangeFlow(): Flow<UserPartialChange> {
            val account = AccountUtil.currentAccount
            return if (account == null) {
                listOf(UserPartialChange.Refresh.NotLogin).asFlow()
            } else {
                        TiebaApi.getInstance()
                            .userProfileFlow(account.uid.toLong())
                            .map<ProfileResponse, UserPartialChange> { profile ->
                                val user = checkNotNull(profile.data_?.user)
                                account.apply {
                                    nameShow = user.nameShow
                                    portrait = user.portrait
                                    intro = user.intro
                                    sex = user.sex.toString()
                                    fansNum = user.fans_num.toString()
                                    postNum = user.post_num.toString()
                                    threadNum = user.thread_num.toString()
                                    concernNum = user.concern_num.toString()
                                    tbAge = user.tb_age
                                    age = user.birthday_info?.age?.toString()
                                    birthdayShowStatus =
                                        user.birthday_info?.birthday_show_status?.toString()
                                    birthdayTime = user.birthday_info?.birthday_time?.toString()
                                    constellation = user.birthday_info?.constellation
                                    tiebaUid = user.tieba_uid
                                    loadSuccess = true
                                }
                                DatabaseUtil.updateAccount(account)
                                UserPartialChange.Refresh.Success(account = account)
                            }
                    .onStart {
                        emit(UserPartialChange.Refresh.Start)
                        if (account.loadSuccess) {
                            emit(
                                UserPartialChange.Refresh.Success(
                                    account = account,
                                    isLocal = true
                                )
                            )
                        }
                    }
                    .catch {
                        AppLog.e("UserViewModel", it)
                        emit(UserPartialChange.Refresh.Failure(errorMessage = it.getErrorMessage()))
                    }
            }
        }
    }
}

sealed interface UserUiIntent : UiIntent {
    data object Refresh : UserUiIntent
}

sealed interface UserPartialChange : PartialChange<UserUiState> {
    sealed class Refresh : UserPartialChange {
        override fun reduce(oldState: UserUiState): UserUiState =
            when (this) {
                Start -> oldState.copy(isLoading = true)
                NotLogin -> oldState.copy(isLoading = false, account = null)
                is Success -> {
                    if (isLocal) {
                        oldState.copy(account = account)
                    } else {
                        oldState.copy(isLoading = false, account = account)
                    }
                }
                is Failure -> oldState.copy(isLoading = false)
            }

        data object Start : Refresh()

        data object NotLogin : Refresh()

        data class Success(val account: Account, val isLocal: Boolean = false) : Refresh()

        data class Failure(val errorMessage: String) : Refresh()
    }
}

data class UserUiState(
    val isLoading: Boolean = false,
    val account: Account? = null
) : UiState

sealed interface UserUiEvent : UiEvent