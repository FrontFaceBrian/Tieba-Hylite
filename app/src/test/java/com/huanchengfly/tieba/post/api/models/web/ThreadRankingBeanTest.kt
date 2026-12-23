package com.huanchengfly.tieba.post.api.models.web

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Phase 674: threadbang parsing (phase 658). Labels
 * may be plain strings or objects; thread id prefers
 * tid over id; author display prefers name_show.
 */
class ThreadRankingBeanTest {

    private val gson = Gson()

    private fun parse(json: String): ThreadRankingBean =
        gson.fromJson(json, ThreadRankingBean::class.java)

    @Test
    fun parsesThreadsAndStringLabels() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"浏览最多贴","tab_code":"thread_uv_num",
               "label_list":["浏览 10万","浏览 9万"],
               "thread_list":[
                 {"tid":"111","id":"222","title":"帖一",
                  "fname":"甲吧",
                  "author":{"name":"user1","name_show":"昵称一"}},
                 {"id":"333","title":"帖二",
                  "forum_info":{"forum_name":"乙吧"},
                  "author":{"name":"user2","name_show":""}}
               ]}
            ]}}
            """.trimIndent()
        )
        val tab = bean.rankingTab("thread_uv_num")
        assertEquals(listOf("浏览 10万", "浏览 9万"), tab?.labels())
        val first = tab?.threadList?.get(0)
        val second = tab?.threadList?.get(1)
        // tid preferred over id.
        assertEquals(111L, first?.threadId())
        assertEquals(333L, second?.threadId())
        assertEquals("甲吧", first?.forumName())
        // fname blank/absent falls back to forum_info.
        assertEquals("乙吧", second?.forumName())
        assertEquals("昵称一", first?.author?.displayName())
        // Blank name_show falls back to username.
        assertEquals("user2", second?.author?.displayName())
    }

    @Test
    fun objectLabelsReadDefensively() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"点赞最多","tab_code":"thread_agree_num",
               "label_list":[
                 {"score_desc":"点赞 5万"},
                 {"label":"点赞 4万"},
                 {"unknown":"x"},
                 42
               ],
               "thread_list":[{"tid":"1","title":"帖"}]}
            ]}}
            """.trimIndent()
        )
        assertEquals(
            listOf("点赞 5万", "点赞 4万", "", "42"),
            bean.rankingTab()?.labels()
        )
    }

    @Test
    fun nonNumericThreadIdIsNull() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"浏览最多贴","tab_code":"thread_uv_num",
               "thread_list":[{"tid":"abc","title":"帖"}]}
            ]}}
            """.trimIndent()
        )
        assertNull(bean.rankingTab()?.threadList?.first()?.threadId())
    }

    @Test
    fun discoveredTabsSkipsBlanksAndDedupes() {
        val bean = parse(
            """
            {"data":{"tab_list":[
              {"name":"浏览最多贴","tab_code":"thread_uv_num"},
              {"name":"点赞最多","tab_code":"thread_agree_num"},
              {"name":"浏览最多贴2","tab_code":"thread_uv_num"},
              {"name":"","tab_code":"blank"}
            ]}}
            """.trimIndent()
        )
        assertEquals(
            listOf("thread_uv_num", "thread_agree_num"),
            bean.discoveredTabs().map { it.tabCode }
        )
    }

    @Test
    fun emptyResponseIsSafe() {
        val bean = parse("{}")
        assertNull(bean.rankingTab())
        assertEquals(emptyList<ThreadRankingBean.Tab>(), bean.discoveredTabs())
    }
}
