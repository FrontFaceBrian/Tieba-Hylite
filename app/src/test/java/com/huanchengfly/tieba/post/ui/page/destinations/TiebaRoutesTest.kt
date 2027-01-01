package com.huanchengfly.tieba.post.ui.page.destinations

import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFromStoreExtra
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Phase 769: every route must round-trip through the
 * sealed [TiebaRoute] polymorphic serializer -- that is
 * exactly what the back-stack saver in TiebaNavHost does
 * in onSaveInstanceState. The 16 data routes originally
 * implemented only the plain InstanceRoute marker, were
 * never registered as sealed subclasses, and encoding
 * threw SerializationException when backgrounding from
 * a forum/thread page (cold start to home on return).
 * This test pins all routes (20 object + 16 data)
 * so a future route cannot silently miss registration.
 */
class TiebaRoutesTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = serializer<List<TiebaRoute>>()

    private val allRoutes: List<TiebaRoute> = listOf(
        // 20 object routes
        MainPageDestination,
        MonetTestPageDestination,
        HotPageDestination,
        LoginPageDestination,
        SearchPageDestination,
        HistoryPageDestination,
        ThreadStorePageDestination,
        HotTopicListPageDestination,
        SettingsPageDestination,
        AboutPageDestination,
        AccountManagePageDestination,
        BlockSettingsPageDestination,
        BlockListPageDestination,
        CustomSettingsPageDestination,
        FontSizePageDestination,
        HabitSettingsPageDestination,
        MoreSettingsPageDestination,
        OKSignSettingsPageDestination,
        AppThemePageDestination,
        EditProfilePageDestination,
        // 16 data routes
        ForumPageDestination(forumName = "test", expandSource = "home-main"),
        ForumDetailPageDestination(forumId = 1L),
        ForumRuleDetailPageDestination(forumId = 2L, expandSource = "forum-rule"),
        ForumSearchPostPageDestination(
            forumName = "test",
            forumId = 3L,
            forumSeedColor = 4L,
        ),
        ChatroomListPageDestination(forumId = 5L, forumName = "test"),
        ChatroomPageDestination(roomId = 6L, roomName = "room", forumId = 7L),
        TopicDetailPageDestination(topicId = 8L, topicName = "topic", expandSource = "hot-topic"),
        PrivateChatPageDestination(
            userId = 9L,
            userName = "user",
            portrait = "portrait",
            expandSource = "msg-private",
        ),
        NewThreadPageDestination(
            forumId = 10L,
            forumName = "test",
            forumSeedColor = 11L,
        ),
        SubPostsPageDestination(
            threadId = 12L,
            forumId = 13L,
            postId = 14L,
            subPostId = 15L,
            loadFromSubPost = true,
            expandSource = "msg-reply",
        ),
        UserProfilePageDestination(uid = 16L, initialTab = 1),
        FansListPageDestination(uid = 17L),
        FollowListPageDestination(uid = 18L),
        WebViewPageDestination(initialUrl = "https://tieba.baidu.com/"),
        FullScreenVideoPageDestination(
            videoUrl = "https://example.com/video.mp4",
            thumbnailUrl = "https://example.com/thumb.jpg",
            startPositionMs = 19L,
            playWhenReady = true,
            videoWidth = 1920f,
            videoHeight = 1080f,
        ),
        ThreadPageDestination(
            threadId = 20L,
            forumId = 21L,
            postId = 22L,
            seeLz = true,
            sortType = 1,
            from = "store_thread",
            extra = ThreadPageFromStoreExtra(maxPid = 23L, maxFloor = 2),
            scrollToReply = true,
            forumSeedColor = 24L,
            expandSource = "concern",
            instanceId = 25L,
        ),
    )

    @Test
    fun allRoutesRoundTrip() {
        assertEquals(36, allRoutes.size)
        val encoded = json.encodeToString(listSerializer, allRoutes)
        val decoded = json.decodeFromString(listSerializer, encoded)
        assertEquals(allRoutes, decoded)
    }

    @Test
    fun dataRoutesEncodeIndividually() {
        // The saver encodes the whole stack at once, but
        // pin each data route on its own too so a missing
        // registration names the culprit in the failure.
        allRoutes.filterIsInstance<TiebaRoute.InstanceRoute>()
            .forEach { route ->
                val encoded = json.encodeToString(
                    listSerializer,
                    listOf<TiebaRoute>(route),
                )
                val decoded = json.decodeFromString(listSerializer, encoded)
                assertEquals(listOf<TiebaRoute>(route), decoded)
            }
    }
}
