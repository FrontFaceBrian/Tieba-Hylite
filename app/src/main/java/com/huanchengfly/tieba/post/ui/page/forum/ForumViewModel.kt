package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.LikeForumResultBean
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.api.models.protos.frsPage.FrsPageResponseData
import com.huanchengfly.tieba.post.api.models.protos.frsPage.NavTabInfo
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.repository.FrsPageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

@Stable
@HiltViewModel
class ForumViewModel @Inject constructor() :
    BaseViewModel<ForumUiIntent, ForumPartialChange, ForumUiState, ForumUiEvent>() {
    override fun createInitialState(): ForumUiState = ForumUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<ForumUiIntent, ForumPartialChange, ForumUiState> =
        ForumPartialChangeProducer

    override fun dispatchEvent(partialChange: ForumPartialChange): UiEvent? {
        return when (partialChange) {
            is ForumPartialChange.SignIn.Success -> ForumUiEvent.SignIn.Success(
                partialChange.signBonusPoint,
                partialChange.userSignRank
            )

            is ForumPartialChange.SignIn.Failure -> ForumUiEvent.SignIn.Failure(
                partialChange.error.getErrorCode(),
                partialChange.error.getErrorMessage()
            )

            is ForumPartialChange.Like.Success -> ForumUiEvent.Like.Success(partialChange.data.info.memberSum)
            is ForumPartialChange.Like.Failure -> ForumUiEvent.Like.Failure(
                partialChange.error.getErrorCode(),
                partialChange.error.getErrorMessage()
            )

            is ForumPartialChange.Unlike.Success -> ForumUiEvent.Unlike.Success
            is ForumPartialChange.Unlike.Failure -> ForumUiEvent.Unlike.Failure(
                partialChange.error.getErrorCode(),
                partialChange.error.getErrorMessage()
            )

            else -> null
        }
    }

    private object ForumPartialChangeProducer :
        PartialChangeProducer<ForumUiIntent, ForumPartialChange, ForumUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<ForumUiIntent>): Flow<ForumPartialChange> =
            merge(
                intentFlow.filterIsInstance<ForumUiIntent.Load>()
                    .flatMapConcat { it.produceLoadPartialChange() },
                intentFlow.filterIsInstance<ForumUiIntent.SignIn>()
                    .flatMapConcat { it.produceLoadPartialChange() },
                intentFlow.filterIsInstance<ForumUiIntent.Like>()
                    .flatMapConcat { it.produceLoadPartialChange() },
                intentFlow.filterIsInstance<ForumUiIntent.Unlike>()
                    .flatMapConcat { it.produceLoadPartialChange() },
                intentFlow.filterIsInstance<ForumUiIntent.ToggleShowHeader>()
                    .flatMapConcat { it.produceLoadPartialChange() },
            )

        private fun ForumUiIntent.Load.produceLoadPartialChange() =
            FrsPageRepository.frsPage(forumName, 1, 1, sortType, null, true)
                .map {
                    if (it.data_?.forum != null) ForumPartialChange.Load.Success(
                        it.data_.forum,
                        it.data_.anti?.tbs,
                        it.data_.nav_tab_info,
                        buildHeadDiag(it.data_)
                    )
                    else ForumPartialChange.Load.Failure(NullPointerException("未知错误"))
                }
                .onStart { emit(ForumPartialChange.Load.Start) }
                .catch { emit(ForumPartialChange.Load.Failure(it)) }

        private fun ForumUiIntent.SignIn.produceLoadPartialChange() =
            TiebaApi.getInstance().signFlow("$forumId", forumName, tbs)
                .map { signResultBean ->
                    if (signResultBean.userInfo?.signBonusPoint != null &&
                        signResultBean.userInfo.levelUpScore != null &&
                        signResultBean.userInfo.contSignNum != null &&
                        signResultBean.userInfo.userSignRank != null &&
                        signResultBean.userInfo.isSignIn != null &&
                        signResultBean.userInfo.levelName != null &&
                        signResultBean.userInfo.allLevelInfo.isNotEmpty()
                    ) {
                        val levelUpScore = signResultBean.userInfo.levelUpScore.toInt()
                        ForumPartialChange.SignIn.Success(
                            signResultBean.userInfo.signBonusPoint.toInt(),
                            levelUpScore,
                            signResultBean.userInfo.contSignNum.toInt(),
                            signResultBean.userInfo.userSignRank.toInt(),
                            signResultBean.userInfo.isSignIn.toInt(),
                            signResultBean.userInfo.allLevelInfo.last { it.score.toInt() < levelUpScore }.id.toInt(),
                            signResultBean.userInfo.levelName
                        )
                    } else ForumPartialChange.SignIn.Failure(NullPointerException("未知错误"))
                }
                .catch { emit(ForumPartialChange.SignIn.Failure(it)) }

        private fun ForumUiIntent.Like.produceLoadPartialChange() =
            TiebaApi.getInstance().likeForumFlow("$forumId", forumName, tbs)
                .map<LikeForumResultBean, ForumPartialChange.Like> {
                    ForumPartialChange.Like.Success(it)
                }
                .catch { emit(ForumPartialChange.Like.Failure(it)) }

        private fun ForumUiIntent.Unlike.produceLoadPartialChange() =
            TiebaApi.getInstance().unlikeForumFlow("$forumId", forumName, tbs)
                .map<CommonResponse, ForumPartialChange.Unlike> {
                    ForumPartialChange.Unlike.Success
                }
                .catch { emit(ForumPartialChange.Unlike.Failure(it)) }

        private fun ForumUiIntent.ToggleShowHeader.produceLoadPartialChange() =
            flowOf(ForumPartialChange.ToggleShowHeader(showHeader))
    }
}

sealed interface ForumUiIntent : UiIntent {
    data class Load(
        val forumName: String,
        val sortType: Int = -1
    ) : ForumUiIntent

    data class SignIn(
        val forumId: Long,
        val forumName: String,
        val tbs: String
    ) : ForumUiIntent

    data class Like(
        val forumId: Long,
        val forumName: String,
        val tbs: String
    ) : ForumUiIntent

    data class Unlike(
        val forumId: Long,
        val forumName: String,
        val tbs: String
    ) : ForumUiIntent

    data class ToggleShowHeader(
        val showHeader: Boolean
    ) : ForumUiIntent
}

sealed interface ForumPartialChange : PartialChange<ForumUiState> {
    sealed class Load : ForumPartialChange {
        override fun reduce(oldState: ForumUiState): ForumUiState = when (this) {
            Start -> oldState.copy(isLoading = true)
            is Success -> oldState.copy(
                isLoading = true,
                isError = false,
                forum = forum.wrapImmutable(),
                tbs = tbs,
                navTabInfo = navTabInfo,
                headDiag = headDiag
            )

            is Failure -> oldState.copy(isLoading = false, isError = true)
        }

        object Start : Load()

        data class Success(
            val forum: ForumInfo,
            val tbs: String?,
            val navTabInfo: NavTabInfo? = null,
            val headDiag: String = "",
        ) : Load()

        data class Failure(
            val error: Throwable
        ) : Load()
    }

    sealed class SignIn : ForumPartialChange {
        override fun reduce(oldState: ForumUiState): ForumUiState = when (this) {
            is Failure -> oldState
            is Success -> oldState.copy(
                forum = oldState.forum?.getImmutable {
                    copy(
                        user_level = level,
                        level_name = levelName,
                        cur_score = oldState.forum.get { cur_score } + signBonusPoint,
                        levelup_score = levelUpScore,
                        sign_in_info = oldState.forum.get { sign_in_info }?.copy(
                            user_info = oldState.forum.get { sign_in_info }?.user_info?.copy(
                                is_sign_in = isSignIn,
                                user_sign_rank = userSignRank,
                                cont_sign_num = contSignNum
                            )
                        )
                    )
                }
            )
        }

        data class Success(
            val signBonusPoint: Int,
            val levelUpScore: Int,
            val contSignNum: Int,
            val userSignRank: Int,
            val isSignIn: Int,
            val level: Int,
            val levelName: String
        ) : SignIn()

        data class Failure(
            val error: Throwable
        ) : SignIn()
    }

    sealed class Like : ForumPartialChange {
        override fun reduce(oldState: ForumUiState): ForumUiState = when (this) {
            is Failure -> oldState
            is Success -> oldState.copy(
                forum = oldState.forum?.getImmutable {
                    copy(
                        is_like = 1,
                        cur_score = data.info.curScore.toInt(),
                        levelup_score = data.info.levelUpScore.toInt(),
                        user_level = data.info.levelId.toInt(),
                        level_name = data.info.levelName,
                        member_num = data.info.memberSum.toInt()
                    )
                }
            )
        }

        data class Success(val data: LikeForumResultBean) : Like()

        data class Failure(val error: Throwable) : Like()
    }

    sealed class Unlike : ForumPartialChange {
        override fun reduce(oldState: ForumUiState): ForumUiState = when (this) {
            is Failure -> oldState
            is Success -> oldState.copy(
                forum = oldState.forum?.getImmutable { copy(is_like = 0) }
            )
        }

        object Success : Unlike()

        data class Failure(val error: Throwable) : Unlike()
    }

    data class ToggleShowHeader(val showHeader: Boolean) : ForumPartialChange {
        override fun reduce(oldState: ForumUiState): ForumUiState =
            oldState.copy(showForumHeader = showHeader)
    }
}

data class ForumUiState(
    val isLoading: Boolean = false,
    val isError: Boolean = false,
    val forum: ImmutableHolder<ForumInfo>? = null,
    val tbs: String? = null,
    val showForumHeader: Boolean = true,
    val navTabInfo: NavTabInfo? = null,
    val headDiag: String = "",
) : UiState

sealed interface ForumUiEvent : UiEvent {
    sealed interface SignIn : ForumUiEvent {
        data class Success(
            val signBonusPoint: Int,
            val userSignRank: Int,
        ) : SignIn

        data class Failure(
            val errorCode: Int,
            val errorMsg: String,
        ) : SignIn
    }

    sealed interface Like : ForumUiEvent {
        data class Success(
            val memberSum: String
        ) : Like

        data class Failure(
            val errorCode: Int,
            val errorMsg: String,
        ) : Like
    }

    sealed interface Unlike : ForumUiEvent {
        object Success : Like

        data class Failure(
            val errorCode: Int,
            val errorMsg: String,
        ) : Like
    }
}
// TEMP diagnostic (phase 395/396/401): find the forum head/banner image field.
// Round 3: FrsPage switched to the V22 channel (see MixedTiebaApiImpl);
// keep the round-2 unseen-image scan, plus activity_head values and the
// data unknown field-number list to compare against the V12 response.
// Remove after report.
private val HEAD_DIAG_NOISE = listOf(
    "w%3d120",            // avatar thumbnails
    "tieba-ares",         // /mis/ operation images
    "frsshare",
    "xpage",
    "celebrity",
    "56128243ad4bd113e709d84a55afa40f4afb050d", // forum#73 transparent 1080x600, not head
    "77094b36acaf2eddbc876ec5cb1001e9390193a3", // f_share_img 238x238
)

private fun buildHeadDiag(data: FrsPageResponseData): String {
    // url -> first field path, deduped
    val found = linkedMapOf<String, String>()
    scanUnknown("data", data.unknownFields.toByteArray(), 0, found)
    data.forum?.let { scanUnknown("forum", it.unknownFields.toByteArray(), 0, found) }
    val head = data.activity_head
    val lines = mutableListOf(
        "头图诊断3 V22 未看过图片候选=${found.size}（长按可复制）",
        "activity_head type=${head?.activity_type} title=${head?.activity_title} " +
            "imgs=${head?.head_imgs?.size ?: 0} pull_down_pic_android=${head?.pull_down_pic_android}",
    )
    head?.head_imgs?.forEachIndexed { i, img ->
        lines += "head_imgs[$i] img_url=${img.img_url} cover_url=${img.cover_url} pc_url=${img.pc_url}"
    }
    lines += "data unknown字段号=${unknownFieldNos(data.unknownFields.toByteArray())}"
    found.forEach { (url, path) -> lines += "$path=$url" }
    return lines.joinToString("\n")
}

// TEMP diagnostic (phase 401): top-level unknown field numbers, in order.
private fun unknownFieldNos(bytes: ByteArray): String {
    val nos = mutableListOf<Int>()
    var pos = 0
    fun varint(): Long? {
        var result = 0L
        var shift = 0
        while (pos < bytes.size && shift < 64) {
            val b = bytes[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
        return null
    }
    while (pos < bytes.size) {
        val tag = varint() ?: break
        val fieldNo = (tag ushr 3).toInt()
        if (fieldNo <= 0) break
        nos += fieldNo
        when ((tag and 7).toInt()) {
            0 -> varint() ?: break
            1 -> pos += 8
            5 -> pos += 4
            2 -> {
                val len = varint()?.toInt() ?: break
                if (len < 0) break
                pos += len
            }
            else -> break
        }
        if (pos > bytes.size) break
    }
    return nos.joinToString(",")
}

private fun scanUnknown(
    path: String,
    bytes: ByteArray,
    depth: Int,
    out: MutableMap<String, String>,
) {
    if (bytes.isEmpty() || depth > 6) return
    var pos = 0
    fun varint(): Long? {
        var result = 0L
        var shift = 0
        while (pos < bytes.size && shift < 64) {
            val b = bytes[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
        return null
    }
    while (pos < bytes.size) {
        val tag = varint() ?: return
        val fieldNo = (tag ushr 3).toInt()
        if (fieldNo <= 0) return
        when ((tag and 7).toInt()) {
            0 -> varint() ?: return
            1 -> pos += 8
            5 -> pos += 4
            2 -> {
                val len = varint()?.toInt() ?: return
                if (len < 0 || pos + len > bytes.size) return
                val payload = bytes.copyOfRange(pos, pos + len)
                pos += len
                val text = runCatching { String(payload, Charsets.UTF_8) }.getOrNull()
                val printable = text != null && text.isNotEmpty() &&
                    text.all { it.code in 32..126 }
                if (text != null && text.contains("http")) {
                    // Extract every URL in the string (may be JSON-embedded,
                    // possibly with escaped slashes or surrounding CJK text).
                    Regex("https?://[^\\s\"'<>\\\\]+")
                        .findAll(text.replace("\\/", "/")).forEach { m ->
                        val url = m.value.trimEnd(')', ']', '}', ',')
                        val lower = url.lowercase()
                        val isImage = lower.contains("imgsrc.baidu.com") ||
                            lower.contains("tiebapic.baidu.com") ||
                            listOf(".jpg", ".jpeg", ".png", ".webp", ".gif")
                                .any { lower.contains(it) }
                        if (isImage && HEAD_DIAG_NOISE.none { lower.contains(it) }) {
                            out.putIfAbsent(url, "$path#$fieldNo")
                        }
                    }
                } else if (!printable && len > 2) {
                    scanUnknown("$path#$fieldNo", payload, depth + 1, out)
                }
            }
            else -> return
        }
        if (pos > bytes.size) return
    }
}
