package com.huanchengfly.tieba.post.api.models

import androidx.compose.runtime.Immutable

import com.google.gson.annotations.SerializedName
import com.huanchengfly.tieba.post.models.BaseBean

/**
 * Phase 198: fans list response of POST /c/u/fans/page.
 * Field shapes verified against the live endpoint
 * (2026-12-10): every scalar arrives as a JSON string,
 * which Gson coerces into the numeric types below; the
 * per-user payload is much thinner than the follow
 * list's (no intro in most rows, no bazhu grade).
 */
data class FansListBean(
    @SerializedName("error_code")
    val errorCode: Int = 0,
    @SerializedName("error_msg")
    val errorMsg: String? = null,
    @SerializedName("user_list")
    var userList: List<FanUserBean> = emptyList(),
    val page: PageBean? = null,
    @SerializedName("tips_text")
    val tipsText: String? = null,
) : BaseBean() {

    @Immutable
    data class PageBean(
        @SerializedName("current_page")
        val currentPage: Int = 1,
        @SerializedName("total_count")
        val totalCount: Int = 0,
        @SerializedName("has_more")
        val hasMore: Int = 0,
    )

    @Immutable
    data class FanUserBean(
        val id: Long = 0,
        val name: String? = "",
        @SerializedName("name_show")
        val nameShow: String? = "",
        val portrait: String? = null,
        val intro: String? = null,
        @SerializedName("has_concerned")
        val hasConcerned: Int = 0,
    )
}
