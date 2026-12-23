package com.huanchengfly.tieba.post.api.models.web

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Phase 674: forumbang parsing (phase 645/646).
 * Numeric fields arrive quoted or not; tab discovery
 * must skip blanks and dedupe by tab_code; the
 * ranking tab falls back to the first tab that
 * actually carries forums.
 */
class ForumRankingBeanTest {

    private val gson = Gson()

    private fun parse(json: String): ForumRankingBean =
        gson.fromJson(json, ForumRankingBean::class.java)

    @Test
    fun parsesTabsAndForums() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"涨粉最多","tab_code":"forum_like_num",
               "sort_rule":"24h内关注量上涨最快的吧",
               "forum_list":[
                 {"forum_id":123,"forum_name":"测试吧",
                  "member_count":"4567","score_desc":"+100"}]}
            ]}}
            """.trimIndent()
        )
        val tab = bean.rankingTab()
        assertEquals("forum_like_num", tab?.tabCode)
        assertEquals("测试吧", tab?.forumList?.first()?.forumName)
        // JSON number read into a String field.
        assertEquals("123", tab?.forumList?.first()?.forumId)
        assertEquals("+100", tab?.forumList?.first()?.scoreDesc)
    }

    @Test
    fun rankingTabByCodeFallsBackToFirstWithForums() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"空栏","tab_code":"empty","forum_list":[]},
              {"name":"涨粉最多","tab_code":"forum_like_num",
               "forum_list":[{"forum_name":"甲吧"}]}
            ]}}
            """.trimIndent()
        )
        assertEquals(
            "forum_like_num",
            bean.rankingTab("no_such_code")?.tabCode
        )
        assertEquals(
            "forum_like_num",
            bean.rankingTab("empty")?.tabCode
        )
    }

    @Test
    fun discoveredTabsSkipsBlanksAndDedupes() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"涨粉最多","tab_code":"forum_like_num"},
              {"name":"","tab_code":"blank_name"},
              {"name":"无码","tab_code":""},
              {"name":"涨粉最多2","tab_code":"forum_like_num"},
              {"name":"最强守护","tab_code":"guard"}
            ]}}
            """.trimIndent()
        )
        assertEquals(
            listOf("forum_like_num", "guard"),
            bean.discoveredTabs().map { it.tabCode }
        )
    }

    @Test
    fun emptyResponseIsSafe() {
        val bean = parse("{}")
        assertNull(bean.rankingTab())
        assertEquals(emptyList<ForumRankingBean.Tab>(), bean.discoveredTabs())
    }
}
