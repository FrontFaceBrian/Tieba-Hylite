package com.huanchengfly.tieba.post.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.huanchengfly.tieba.post.ui.page.chatroom.ChatroomListPage
import com.huanchengfly.tieba.post.ui.page.chatroom.ChatroomPage
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AppThemePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ChatroomListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ChatroomPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.EditProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FansListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FontSizePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumRuleDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FullScreenVideoPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HistoryPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MonetTestPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MoreSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.NewThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadStorePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TiebaNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.TiebaRoute
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.WebViewPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.ForumPage
import com.huanchengfly.tieba.post.ui.page.forum.detail.ForumDetailPage
import com.huanchengfly.tieba.post.ui.page.forum.rule.ForumRuleDetailPage
import com.huanchengfly.tieba.post.ui.page.forum.searchpost.ForumSearchPostPage
import com.huanchengfly.tieba.post.ui.page.history.HistoryPage
import com.huanchengfly.tieba.post.ui.page.hottopic.detail.TopicDetailPage
import com.huanchengfly.tieba.post.ui.page.hottopic.list.HotTopicListPage
import com.huanchengfly.tieba.post.ui.page.login.LoginPage
import com.huanchengfly.tieba.post.ui.page.main.MainPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.message.PrivateChatPage
import com.huanchengfly.tieba.post.ui.page.post.NewThreadPage
import com.huanchengfly.tieba.post.ui.page.search.SearchPage
import com.huanchengfly.tieba.post.ui.page.settings.SettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.about.AboutPage
import com.huanchengfly.tieba.post.ui.page.settings.account.AccountManagePage
import com.huanchengfly.tieba.post.ui.page.settings.block.BlockSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.block.blocklist.BlockListPage
import com.huanchengfly.tieba.post.ui.page.settings.custom.CustomSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.custom.FontSizePage
import com.huanchengfly.tieba.post.ui.page.settings.habit.HabitSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.more.MoreSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.oksign.OKSignSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.theme.AppThemePage
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsPage
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPage
import com.huanchengfly.tieba.post.ui.page.threadstore.ThreadStorePage
import com.huanchengfly.tieba.post.ui.page.user.UserProfilePage
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfilePage
import com.huanchengfly.tieba.post.ui.page.user.fanslist.FansListPage
import com.huanchengfly.tieba.post.ui.page.user.followlist.FollowListPage
import com.huanchengfly.tieba.post.ui.page.video.FullScreenVideoPage
import com.huanchengfly.tieba.post.ui.page.webview.WebViewPage
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Phase 466/474: search (and forum search, 470) is the
 * stock GlassSearchOverlay, whose own expand/collapse is
 * the whole transition. The page itself only crossfades
 * under the overlay instead of sliding.
 */
private val SearchFadeTransition: NavTransition = navGraphicsTransition { scope ->
    val d = scope.relativeDepth
    alpha = if (d <= 0f) (1f + d).coerceIn(0f, 1f) else 1f - d.coerceIn(0f, 1f)
}

/**
 * Phase 759: miuix-nav host replacing DestinationsNavHost.
 *
 * The global transition is the stock component expansion:
 * entries whose source card bound itself via
 * `navTransitionSource` (thread cards, forum cards) expand
 * from the card and shrink back to it; everything else
 * falls back to MiuixDefault slide inside the preset.
 * Search keeps its overlay crossfade and the fullscreen
 * video page hard-cuts (717), both per-entry overrides.
 *
 * Each entry gets its own LifecycleOwner/ViewModelStore
 * from the runtime, matching the old per-destination
 * NavBackStackEntry scoping; covered entries stay STARTED
 * with ViewModels retained until popped.
 */
@Composable
fun TiebaNavHost(
    modifier: Modifier = Modifier,
    onNavigatorReady: (TiebaNavigator) -> Unit = {},
) {
    val backStack = rememberNavBackStack<TiebaRoute>(MainPageDestination)
    val navigator = remember(backStack) { TiebaNavigator(backStack) }
    LaunchedEffect(navigator) { onNavigatorReady(navigator) }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { navigator.navigateUp() },
        transition = NavTransitions.expansion(
            containerColor = MiuixTheme.colorScheme.background,
        ),
    ) {
        entry<MainPageDestination> { MainPage(navigator = navigator) }
        entry<MonetTestPageDestination> { MonetTestPage() }
        entry<HotPageDestination> { HotPage() }
        entry<LoginPageDestination> { LoginPage(navigator = navigator) }
        entry<SearchPageDestination>(transition = SearchFadeTransition) {
            SearchPage(navigator = navigator)
        }
        entry<HistoryPageDestination> { HistoryPage(navigator = navigator) }
        entry<ThreadStorePageDestination> { ThreadStorePage(navigator = navigator) }
        entry<HotTopicListPageDestination> { HotTopicListPage(navigator = navigator) }
        entry<SettingsPageDestination> { SettingsPage(navigator = navigator) }
        entry<AboutPageDestination> { AboutPage(navigator = navigator) }
        entry<AccountManagePageDestination> { AccountManagePage(navigator = navigator) }
        entry<BlockSettingsPageDestination> { BlockSettingsPage(navigator = navigator) }
        entry<BlockListPageDestination> { BlockListPage(navigator = navigator) }
        entry<CustomSettingsPageDestination> { CustomSettingsPage(navigator = navigator) }
        entry<FontSizePageDestination> { FontSizePage(navigator = navigator) }
        entry<HabitSettingsPageDestination> { HabitSettingsPage(navigator = navigator) }
        entry<MoreSettingsPageDestination> { MoreSettingsPage(navigator = navigator) }
        entry<OKSignSettingsPageDestination> { OKSignSettingsPage(navigator = navigator) }
        entry<AppThemePageDestination> { AppThemePage(navigator = navigator) }
        entry<EditProfilePageDestination> { EditProfilePage(navigator = navigator) }

        entry<ForumPageDestination> { route ->
            ForumPage(forumName = route.forumName, navigator = navigator)
        }
        entry<ForumDetailPageDestination> { route ->
            ForumDetailPage(forumId = route.forumId, navigator = navigator)
        }
        entry<ForumRuleDetailPageDestination> { route ->
            ForumRuleDetailPage(forumId = route.forumId, navigator = navigator)
        }
        entry<ForumSearchPostPageDestination>(transition = SearchFadeTransition) { route ->
            ForumSearchPostPage(
                forumName = route.forumName,
                forumId = route.forumId,
                navigator = navigator,
                forumSeedColor = route.forumSeedColor,
            )
        }
        entry<ChatroomListPageDestination> { route ->
            ChatroomListPage(
                forumId = route.forumId,
                forumName = route.forumName,
                navigator = navigator,
            )
        }
        entry<ChatroomPageDestination> { route ->
            ChatroomPage(
                roomId = route.roomId,
                roomName = route.roomName,
                forumId = route.forumId,
                navigator = navigator,
            )
        }
        entry<TopicDetailPageDestination> { route ->
            TopicDetailPage(
                topicId = route.topicId,
                topicName = route.topicName,
                navigator = navigator,
            )
        }
        entry<PrivateChatPageDestination> { route ->
            PrivateChatPage(
                userId = route.userId,
                userName = route.userName,
                portrait = route.portrait,
                navigator = navigator,
            )
        }
        entry<NewThreadPageDestination> { route ->
            NewThreadPage(
                navigator = navigator,
                forumId = route.forumId,
                forumName = route.forumName,
                forumSeedColor = route.forumSeedColor,
            )
        }
        entry<SubPostsPageDestination> { route ->
            SubPostsPage(
                navigator = navigator,
                threadId = route.threadId,
                forumId = route.forumId,
                postId = route.postId,
                subPostId = route.subPostId,
                loadFromSubPost = route.loadFromSubPost,
            )
        }
        entry<UserProfilePageDestination> { route ->
            UserProfilePage(
                uid = route.uid,
                initialTab = route.initialTab,
                navigator = navigator,
            )
        }
        entry<FansListPageDestination> { route ->
            FansListPage(uid = route.uid, navigator = navigator)
        }
        entry<FollowListPageDestination> { route ->
            FollowListPage(uid = route.uid, navigator = navigator)
        }
        entry<WebViewPageDestination> { route ->
            WebViewPage(initialUrl = route.initialUrl, navigator = navigator)
        }
        entry<FullScreenVideoPageDestination>(transition = NavTransitions.None) { route ->
            FullScreenVideoPage(
                videoUrl = route.videoUrl,
                thumbnailUrl = route.thumbnailUrl,
                startPositionMs = route.startPositionMs,
                playWhenReady = route.playWhenReady,
                videoWidth = route.videoWidth,
                videoHeight = route.videoHeight,
                navigator = navigator,
            )
        }
        entry<ThreadPageDestination> { route ->
            ThreadPage(
                threadId = route.threadId,
                navigator = navigator,
                forumId = route.forumId,
                postId = route.postId,
                seeLz = route.seeLz,
                sortType = route.sortType,
                from = route.from,
                extra = route.extra,
                threadInfo = route.threadInfo,
                scrollToReply = route.scrollToReply,
                forumSeedColor = route.forumSeedColor,
            )
        }
    }
}
