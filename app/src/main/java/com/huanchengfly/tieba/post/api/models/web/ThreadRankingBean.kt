package com.huanchengfly.tieba.post.api.models.web

import androidx.compose.runtime.Immutable

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/**
 * Phase 658: GET c/f/material/threadbang -- the thread
 * ranking of the official informative (有料) page,
 * modelled after Oolong's HotLists.kt (GPL), same shape
 * as ForumRankingBean: tab_code picks the measure
 * (thread_uv_num 浏览最多贴 / thread_agree_num 点赞最多
 * verified; 盖楼最多 self-discovers via is_need_tab=1,
 * its code is not guessed), the response carries every
 * measure tab plus the asked tab's threads and a
 * label_list of per-thread ranking reasons in thread
 * order. Numeric fields are read as String, as in
 * ForumRankingBean.
 */
@Immutable
data class ThreadRankingBean(
    val data: Data? = null,
) {
    @Immutable
    data class Data(
        @SerializedName("tab_list")
        val tabList: List<Tab>? = null,
    )

    @Immutable
    data class Tab(
        val name: String? = null,
        @SerializedName("tab_code")
        val tabCode: String? = null,
        @SerializedName("sort_rule")
        val sortRule: String? = null,
        @SerializedName("label_list")
        val labelList: List<JsonElement>? = null,
        @SerializedName("thread_list")
        val threadList: List<Thread>? = null,
    ) {
        /**
         * Ranking reason per thread, same order as
         * [threadList]. Read defensively: entries may be
         * plain strings or objects carrying the text.
         */
        fun labels(): List<String> =
            labelList.orEmpty().map { element ->
                when {
                    element.isJsonPrimitive ->
                        element.asString.orEmpty()

                    element.isJsonObject -> {
                        val obj = element.asJsonObject
                        listOf("score_desc", "label", "desc", "text")
                            .firstNotNullOfOrNull { key ->
                                obj.get(key)
                                    ?.takeIf { it.isJsonPrimitive }
                                    ?.asString
                                    ?.takeIf { it.isNotBlank() }
                            }
                            .orEmpty()
                    }

                    else -> ""
                }
            }
    }

    @Immutable
    data class Thread(
        val id: String? = null,
        val tid: String? = null,
        val title: String? = null,
        val author: Author? = null,
        val fid: String? = null,
        val fname: String? = null,
        @SerializedName("forum_info")
        val forumInfo: ForumInfo? = null,
        @SerializedName("reply_num")
        val replyNum: String? = null,
        @SerializedName("agree_num")
        val agreeNum: String? = null,
    ) {
        /** Thread id for navigation; tid preferred. */
        fun threadId(): Long? =
            tid?.toLongOrNull() ?: id?.toLongOrNull()

        fun forumName(): String =
            fname?.takeIf { it.isNotBlank() }
                ?: forumInfo?.forumName.orEmpty()
    }

    @Immutable
    data class Author(
        val name: String? = null,
        @SerializedName("name_show")
        val nameShow: String? = null,
        val portrait: String? = null,
    ) {
        fun displayName(): String =
            nameShow?.takeIf { it.isNotBlank() }
                ?: name.orEmpty()
    }

    @Immutable
    data class ForumInfo(
        @SerializedName("forum_name")
        val forumName: String? = null,
    )

    /** The first tab that actually carries threads. */
    fun rankingTab(): Tab? =
        data?.tabList?.firstOrNull { !it.threadList.isNullOrEmpty() }

    /** The tab for [tabCode] if it carries threads, else [rankingTab]. */
    fun rankingTab(tabCode: String): Tab? =
        data?.tabList?.firstOrNull {
            it.tabCode == tabCode && !it.threadList.isNullOrEmpty()
        } ?: rankingTab()

    /** Every measure tab the server lists, in server order. */
    fun discoveredTabs(): List<Tab> =
        data?.tabList.orEmpty()
            .filter { !it.name.isNullOrBlank() && !it.tabCode.isNullOrBlank() }
            .distinctBy { it.tabCode }
}
