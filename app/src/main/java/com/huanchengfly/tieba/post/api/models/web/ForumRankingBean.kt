package com.huanchengfly.tieba.post.api.models.web

import androidx.compose.runtime.Immutable

import com.google.gson.annotations.SerializedName

/**
 * Phase 645: GET c/f/material/forumbang -- the official
 * "most informative forums" ranking the in-app informative
 * (有料) page shows, modelled after Oolong's HotLists.kt
 * (GPL). tab_code picks the measure; is_need_tab=1 makes
 * the response carry every measure tab (name/tab_code)
 * plus the asked tab's forums, so measures beyond the
 * known codes self-discover (phase 646).
 * Numeric fields are read as String: Gson accepts JSON
 * numbers for String fields, and the server is not
 * consistent about quoting (same call as FrsBottomBean).
 */
@Immutable
data class ForumRankingBean(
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
        @SerializedName("forum_list")
        val forumList: List<Forum>? = null,
    )

    @Immutable
    data class Forum(
        @SerializedName("forum_id")
        val forumId: String? = null,
        @SerializedName("forum_name")
        val forumName: String? = null,
        val avatar: String? = null,
        @SerializedName("member_count")
        val memberCount: String? = null,
        @SerializedName("is_like")
        val isLike: String? = null,
        /** Why the forum is on the ranking, e.g. new followers. */
        @SerializedName("score_desc")
        val scoreDesc: String? = null,
    )

    /** The first tab that actually carries forums. */
    fun rankingTab(): Tab? =
        data?.tabList?.firstOrNull { !it.forumList.isNullOrEmpty() }

    /** The tab for [tabCode] if it carries forums, else [rankingTab]. */
    fun rankingTab(tabCode: String): Tab? =
        data?.tabList?.firstOrNull {
            it.tabCode == tabCode && !it.forumList.isNullOrEmpty()
        } ?: rankingTab()

    /** Every measure tab the server lists, in server order. */
    fun discoveredTabs(): List<Tab> =
        data?.tabList.orEmpty()
            .filter { !it.name.isNullOrBlank() && !it.tabCode.isNullOrBlank() }
            .distinctBy { it.tabCode }
}
