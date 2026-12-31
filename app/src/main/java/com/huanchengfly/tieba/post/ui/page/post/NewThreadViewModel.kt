package com.huanchengfly.tieba.post.ui.page.post

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaUnknownException
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.repository.AddPostRepository
import com.huanchengfly.tieba.post.utils.FileUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Phase 536: the new-thread editor is rewritten from
 * scratch (user: 不要用之前的旧东西) -- this ViewModel
 * and NewThreadPage replace the 531 full-page mode of
 * the old reply editor for posting. Thread/sub-post
 * replies keep the old composer untouched.
 *
 * Only the wire layer is shared, by design: sending
 * goes through AddPostRepository.addThread (AddThread
 * proto, topic_id field 17, is_hide field 29) and
 * image upload through ImageUploader, exactly the
 * protocol the old editor used.
 */
data class NewThreadTopic(
    val id: Long,
    val name: String,
    val discussNum: String,
)

data class NewThreadUiState(
    val sending: Boolean = false,
    val uploading: Boolean = false,
    val images: List<String> = emptyList(),
    val originImage: Boolean = false,
    val topics: List<NewThreadTopic> = emptyList(),
    val topicsLoaded: Boolean = false,
) {
    val busy: Boolean get() = sending || uploading
}

sealed interface NewThreadEvent {
    data class Success(val expInc: String) : NewThreadEvent
    data class Failure(val code: Int, val message: String) : NewThreadEvent
    data class UploadFailure(val message: String) : NewThreadEvent
}

@HiltViewModel
class NewThreadViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(NewThreadUiState())
    val state: StateFlow<NewThreadUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<NewThreadEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<NewThreadEvent> = _events.asSharedFlow()

    init {
        loadTopics()
    }

    private fun loadTopics() {
        viewModelScope.launch {
            runCatching {
                TiebaApi.getInstance().topicListFlow().first()
            }.onSuccess { response ->
                val topics = response.data_?.topic_list.orEmpty().map {
                    NewThreadTopic(
                        id = it.topic_id,
                        name = it.topic_name,
                        discussNum = it.discuss_num.toString(),
                    )
                }
                _state.update { it.copy(topics = topics, topicsLoaded = true) }
            }.onFailure {
                _state.update { it.copy(topicsLoaded = true) }
            }
        }
    }

    fun addImages(uris: List<String>) {
        _state.update { state ->
            state.copy(images = (state.images + uris).distinct().take(9))
        }
    }

    fun removeImage(index: Int) {
        _state.update { state ->
            if (index !in state.images.indices) state
            else state.copy(images = state.images.filterIndexed { i, _ -> i != index })
        }
    }

    fun setOriginImage(origin: Boolean) {
        _state.update { it.copy(originImage = origin) }
    }

    /**
     * Uploads attached images first (when any), appends
     * the #(pic,...) markup to the body, then sends the
     * thread. Phase 747: is_hide=0 (visible on the
     * profile). The pre-533 hardcoded 1 meant hidden
     * from profile -- every Hylite thread carried the
     * official "主页不可见" label. Oolong sends "0"
     * unless hiddenFromProfile, aiotieba setPrivacy
     * is_hide=True hides / False publishes.
     */
    fun send(
        forumId: Long,
        forumName: String,
        title: String,
        content: String,
        topicId: Long?,
    ) {
        if (_state.value.busy) return
        viewModelScope.launch {
            var body = content
            val images = _state.value.images
            if (images.isNotEmpty()) {
                _state.update { it.copy(uploading = true) }
                val uploaded = runCatching {
                    ImageUploader(forumName).uploadImages(
                        images.map {
                            FileUtil.getRealPathFromUri(App.INSTANCE, Uri.parse(it))
                        },
                        _state.value.originImage,
                    ).first()
                }
                _state.update { it.copy(uploading = false) }
                val results = uploaded.getOrElse { error ->
                    _events.emit(NewThreadEvent.UploadFailure(error.getErrorMessage()))
                    return@launch
                }
                val markup = results.joinToString("\n") { image ->
                    "#(pic,${image.picId ?: 0}," +
                        "${image.picInfo?.originPic?.width ?: 0}," +
                        "${image.picInfo?.originPic?.height ?: 0})"
                }
                body = if (body.isBlank()) markup else "$body\n$markup"
            }

            _state.update { it.copy(sending = true) }
            runCatching {
                AddPostRepository.addThread(
                    content = body,
                    forumId = forumId,
                    forumName = forumName,
                    title = title,
                    isHide = 0,
                    isTitle = if (title.isBlank()) 1 else 0,
                    topicId = topicId,
                ).first()
            }.onSuccess { response ->
                _state.update { it.copy(sending = false) }
                val data = response.data_
                // Phase 540: data != null is NOT success.
                // The old ReplyViewModel judged the same
                // way, but a rejected/held thread (anti /
                // vcode / review) can still return a data
                // payload with empty tid/pid -- the page
                // then toasted 发帖成功, deleted the draft
                // and left, while nothing was posted
                // (user实测 536). Only a real tid+pid
                // counts; anything else is a failure and
                // the draft/editor stay put. The failure
                // message carries the server msg and the
                // raw tid/pid so a screenshot shows which
                // case it was.
                val tid = data?.tid?.toLongOrNull() ?: 0L
                val pid = data?.pid?.toLongOrNull() ?: 0L
                if (data == null || tid <= 0L || pid <= 0L) {
                    val serverMsg = listOf(
                        data?.msg,
                        data?.pre_msg,
                        data?.ext_msg,
                        data?.toast?.content
                            ?.joinToString("") { it.text },
                    ).firstOrNull { !it.isNullOrBlank() }
                    _events.emit(
                        NewThreadEvent.Failure(
                            TiebaUnknownException.getErrorCode(),
                            listOfNotNull(
                                serverMsg,
                                "服务器未返回帖子ID" +
                                    "(tid=${data?.tid}, pid=${data?.pid})",
                            ).joinToString(" "),
                        )
                    )
                } else {
                    _events.emit(
                        NewThreadEvent.Success(data.exp?.inc.orEmpty())
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(sending = false) }
                _events.emit(
                    NewThreadEvent.Failure(
                        error.getErrorCode(),
                        error.getErrorMessage(),
                    )
                )
            }
        }
    }
}
