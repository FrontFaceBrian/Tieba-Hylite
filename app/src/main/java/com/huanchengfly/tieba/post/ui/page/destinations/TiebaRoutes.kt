package com.huanchengfly.tieba.post.ui.page.destinations

import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageExtra
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * Phase 758: miuix-nav route hierarchy, replacing the
 * Compose Destinations generated destinations. Class names
 * and constructor shapes deliberately match the generated
 * `*Destination` types they replace, so the ~150 existing
 * `navigator.navigate(XxxDestination(...))` call sites keep
 * compiling unchanged.
 *
 * miuix-nav rejects duplicate contentKeys on the back stack
 * (the route value itself is the key), where androidx
 * NavHost happily stacked the same destination twice
 * (forum -> thread -> same forum via a link). Data routes
 * therefore carry an [instanceId]: the navigator leaves it
 * at 0 for the first instance -- which also keeps it equal
 * to the value bound via `navTransitionSource` for the
 * component-expansion transition -- and re-stamps it only
 * when the same value is already deeper in the stack.
 * Object routes cannot be re-stamped; navigating to one
 * already in the stack pops back to it instead.
 */
@Serializable
sealed interface TiebaRoute : NavKey {
    /**
     * A route that can live in the stack more than once.
     *
     * Phase 769: implementers must ALSO directly implement
     * [TiebaRoute] (`: TiebaRoute, TiebaRoute.InstanceRoute`).
     * This plain (non-sealed, non-@Serializable) marker is
     * not registered in the sealed hierarchy, so a route
     * implementing only InstanceRoute is invisible to the
     * closed-polymorphism serializer: encoding the back
     * stack threw SerializationException in
     * onSaveInstanceState, crashing the app in the
     * background and cold-starting to home on return
     * (object routes, direct implementers, were fine --
     * which is why only expansion pages, the data routes,
     * showed it). Direct implementation registers each
     * data route as a sealed subclass without relying on
     * nested-sealed recursive registration.
     */
    interface InstanceRoute : TiebaRoute {
        val instanceId: Long
        fun withInstanceId(id: Long): TiebaRoute
    }
}

@Serializable
data object MainPageDestination : TiebaRoute

@Serializable
data object MonetTestPageDestination : TiebaRoute

@Serializable
data object HotPageDestination : TiebaRoute

@Serializable
data object LoginPageDestination : TiebaRoute

@Serializable
data object SearchPageDestination : TiebaRoute

@Serializable
data object HistoryPageDestination : TiebaRoute

@Serializable
data object ThreadStorePageDestination : TiebaRoute

@Serializable
data object HotTopicListPageDestination : TiebaRoute

@Serializable
data object SettingsPageDestination : TiebaRoute

@Serializable
data object AboutPageDestination : TiebaRoute

@Serializable
data object AccountManagePageDestination : TiebaRoute

@Serializable
data object BlockSettingsPageDestination : TiebaRoute

@Serializable
data object BlockListPageDestination : TiebaRoute

@Serializable
data object CustomSettingsPageDestination : TiebaRoute

@Serializable
data object FontSizePageDestination : TiebaRoute

@Serializable
data object HabitSettingsPageDestination : TiebaRoute

@Serializable
data object MoreSettingsPageDestination : TiebaRoute

@Serializable
data object OKSignSettingsPageDestination : TiebaRoute

@Serializable
data object AppThemePageDestination : TiebaRoute

@Serializable
data object EditProfilePageDestination : TiebaRoute

@Serializable
data class ForumPageDestination(
    val forumName: String,
    // Phase 766: which bound source card this entry expands
    // from ("" = none, slide in). Part of route equality so
    // a no-source entry never borrows another card's source
    // and duplicate cards (top vs main list, history avatar)
    // each bind a distinct destination value.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ForumDetailPageDestination(
    val forumId: Long,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ForumRuleDetailPageDestination(
    val forumId: Long,
    // Phase 784: see ForumPageDestination.expandSource.
    // The forum-rule row in the pinned section binds
    // "forum-rule"; no other entry exists yet.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ForumSearchPostPageDestination(
    val forumName: String,
    val forumId: Long,
    val forumSeedColor: Long = 0L,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ChatroomListPageDestination(
    val forumId: Long,
    val forumName: String,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ChatroomPageDestination(
    val roomId: Long,
    val roomName: String,
    val forumId: Long,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class TopicDetailPageDestination(
    val topicId: Long,
    val topicName: String,
    // Phase 783: see ForumPageDestination.expandSource.
    // Hot-page topic rows bind "hot-topic"; the topic
    // list page entry stays unmarked and slides in.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class PrivateChatPageDestination(
    val userId: Long,
    val userName: String,
    val portrait: String,
    // Phase 785: see ForumPageDestination.expandSource.
    // The messages-page conversation card binds
    // "msg-private"; the profile-page entry stays
    // unmarked and slides in.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class NewThreadPageDestination(
    val forumId: Long,
    val forumName: String,
    val forumSeedColor: Long = 0L,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class SubPostsPageDestination(
    val threadId: Long,
    val forumId: Long = 0L,
    val postId: Long = 0L,
    val subPostId: Long = 0L,
    val loadFromSubPost: Boolean = false,
    // Phase 785: see ForumPageDestination.expandSource.
    // Floor notification cards bind "msg-reply"/"msg-at"/
    // "msg-agree"; thread-page and search entries stay
    // unmarked and slide in.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class UserProfilePageDestination(
    val uid: Long,
    val initialTab: Int = 0,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class FansListPageDestination(
    val uid: Long = 0L,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class FollowListPageDestination(
    val uid: Long = 0L,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class WebViewPageDestination(
    val initialUrl: String,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class FullScreenVideoPageDestination(
    val videoUrl: String,
    val thumbnailUrl: String,
    val startPositionMs: Long,
    val playWhenReady: Boolean,
    val videoWidth: Float,
    val videoHeight: Float,
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    override fun withInstanceId(id: Long): TiebaRoute = copy(instanceId = id)
}

@Serializable
data class ThreadPageDestination(
    val threadId: Long,
    val forumId: Long? = null,
    val postId: Long = 0L,
    val seeLz: Boolean = false,
    val sortType: Int = 0,
    val from: String = "",
    val extra: ThreadPageExtra? = null,
    val scrollToReply: Boolean = false,
    val forumSeedColor: Long = 0L,
    // Phase 766: see ForumPageDestination.expandSource.
    val expandSource: String = "",
    override val instanceId: Long = 0L,
) : TiebaRoute, TiebaRoute.InstanceRoute {
    /**
     * Preview thread info handed over by list pages so the
     * thread page can render its header before the first
     * response. Not serializable (protobuf model): kept
     * transient, so after process death the page simply
     * loads without the preview -- the old NavTypeSerializer
     * bridge fell back to an empty ThreadInfo in that case.
     */
    @Transient
    var threadInfo: ThreadInfo? = null

    constructor(
        threadId: Long,
        forumId: Long? = null,
        threadInfo: ThreadInfo?,
        forumSeedColor: Long = 0L,
        expandSource: String = "",
    ) : this(
        threadId = threadId,
        forumId = forumId,
        forumSeedColor = forumSeedColor,
        expandSource = expandSource,
    ) {
        this.threadInfo = threadInfo
    }

    override fun withInstanceId(id: Long): TiebaRoute =
        copy(instanceId = id).also { it.threadInfo = threadInfo }
}

