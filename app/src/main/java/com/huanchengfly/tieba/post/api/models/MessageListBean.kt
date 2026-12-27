package com.huanchengfly.tieba.post.api.models

import androidx.compose.runtime.Immutable

import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import com.huanchengfly.tieba.post.api.adapters.MessageListAdapter
import com.huanchengfly.tieba.post.api.adapters.PortraitAdapter
import com.huanchengfly.tieba.post.models.BaseBean

class MessageListBean(
    @SerializedName("error_code")
    val errorCode: String? = null,
    val time: Long = 0,

    @JsonAdapter(MessageListAdapter::class)
    @SerializedName("reply_list")
    val replyList: List<MessageInfoBean>? = null,

    @JsonAdapter(MessageListAdapter::class)
    @SerializedName("at_list")
    val atList: List<MessageInfoBean>? = null,

    @SerializedName("agree_list")
    val agreeList: List<AgreeInfoBean>? = null,
    val page: PageInfoBean? = null,
    val message: MessageBean? = null,
) : BaseBean() {

    fun getErrorCode(): Int = errorCode?.toIntOrNull() ?: -1

    @Immutable
    data class UserInfoBean(
        val id: String? = null,
        val name: String? = null,

        @SerializedName("name_show")
        val nameShow: String? = null,

        @JsonAdapter(PortraitAdapter::class)
        val portrait: String? = null,
    )

    @Immutable
    data class ReplyerInfoBean(
        val id: String? = null,
        val name: String? = null,
        @SerializedName("name_show")
        val nameShow: String? = null,
        @JsonAdapter(PortraitAdapter::class)
        val portrait: String? = null,
        @SerializedName("is_friend")
        val isFriend: String? = null,
        @SerializedName("is_fans")
        val isFans: String? = null,
    )

    @Immutable
    data class MessageInfoBean(
        @SerializedName("is_floor")
        val isFloor: String? = null,
        val title: String? = null,
        val content: String? = null,

        @SerializedName("quote_content")
        //有时候会引用的回复楼，有时候引用的楼中楼
        val quoteContent: String? = null,
        val replyer: ReplyerInfoBean? = null,

        @SerializedName("quote_user")
        val quoteUser: UserInfoBean? = null,

        @SerializedName("thread_id")
        val threadId: String? = null,

        @SerializedName("post_id")
        val postId: String? = null,
        val time: String? = null,

        @SerializedName("fname")
        val forumName: String? = null,

        @SerializedName("quote_pid")
        val quotePid: String? = null,

        @SerializedName("thread_type")
        val threadType: String? = null,
        val unread: String? = null,
        // Phase 718: agree-me only -- true when the like targets
        // the thread itself rather than a reply in it.
        val agreeIsThread: Boolean = false,
    )

    // Phase 137.2: the agreeme payload has its own item shape (nested
    // thread_info / post_info / agreeer), unlike replyme/atme. Field
    // names verified against a real response on 2026-12-07.
    @Immutable
    data class AgreeInfoBean(
        @SerializedName("thread_id")
        val threadId: String? = null,

        @SerializedName("post_id")
        val postId: String? = null,

        // 1 = liked a floor post, 2 = liked a sub-post, 3 = liked the thread
        val type: String? = null,
        val time: String? = null,
        val agreeer: ReplyerInfoBean? = null,

        @SerializedName("thread_info")
        val threadInfo: AgreeThreadInfoBean? = null,

        @SerializedName("post_info")
        val postInfo: AgreePostInfoBean? = null,
    ) {
        fun toMessageInfo(): MessageInfoBean = MessageInfoBean(
            isFloor = if (type == "2") "1" else "0",
            title = threadInfo?.title,
            content = postInfo?.content?.joinToString("") { it.text ?: "" },
            quoteContent = null,
            replyer = agreeer,
            quoteUser = null,
            threadId = threadId,
            postId = postId,
            time = time,
            forumName = threadInfo?.forumName,
            quotePid = postInfo?.quoteId,
            threadType = threadInfo?.threadType,
            unread = null,
            // Phase 718: the label used to key on postId == "0",
            // which held for the old JSON stack (type 3 carried
            // post_id=0 and no post_info, verified 137.2) but
            // broke on protobuf (621): a thread like there has
            // no post_info either, so postId maps to null, not
            // "0", and every thread like read as a reply like.
            // Decide from the type instead, with the first-floor
            // case covered in case protobuf reports a thread
            // like as type 1 on floor 1.
            agreeIsThread = type == "3" || postId.isNullOrEmpty() ||
                postId == "0" ||
                (type == "1" && postInfo?.floor == 1),
        )
    }

    @Immutable
    data class AgreeThreadInfoBean(
        val title: String? = null,

        @SerializedName("fname")
        val forumName: String? = null,

        @SerializedName("thread_type")
        val threadType: String? = null,
    )

    @Immutable
    data class AgreePostInfoBean(
        val content: List<AgreeContentBean>? = null,
        val floor: Int? = null,

        @SerializedName("quote_id")
        val quoteId: String? = null,
    )

    @Immutable
    data class AgreeContentBean(
        val text: String? = null,
    )

    @Immutable
    class MessageBean {
        @SerializedName("replyme")
        val replyMe: String? = null

        @SerializedName("atme")
        val atMe: String? = null
        val fans: String? = null
        val recycle: String? = null

        @SerializedName("storethread")
        val storeThread: String? = null

    }

    @Immutable
    class PageInfoBean(
        @SerializedName("current_page")
        val currentPage: String? = null,

        @SerializedName("has_more")
        val hasMore: String? = null,

        @SerializedName("has_prev")
        val hasPrev: String? = null,
    )
}