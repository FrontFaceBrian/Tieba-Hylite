package com.huanchengfly.tieba.post.ui.page

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import com.huanchengfly.tieba.post.ui.common.LocalNavChromeAlphaFactor
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.AppLog
import com.huanchengfly.tieba.post.utils.ThemeUtil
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
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.NavKey
import kotlin.reflect.KClass
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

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
 * Entries whose source card bound itself via
 * `navTransitionSource` (thread cards, forum cards) expand
 * from the card and shrink back to it. Search keeps its
 * overlay crossfade and the fullscreen video page
 * hard-cuts (717), both per-entry overrides.
 *
 * Phase 765: expansion is scoped to the routes with
 * bound source cards (thread page, forum page; topic
 * detail joined in 783 for the hot page) as a
 * per-entry override; the global transition is the
 * MiuixDefault slide. With expansion global, every
 * non-card page entered looking like a shrunk container
 * stacked over the previous page on device (764), so no
 * other entry inherits it.
 *
 * Phase 767: every entry paints its own opaque background
 * (see [EntryBackground]); miuix-nav keeps the entry below
 * composed at rest, so transparent pages showed it through.
 *
 * Phase 771: pass the device screen corner radius as the
 * effects cornerClipRadius, as the Miuix example app does.
 * It is also the expansion transition's target corner
 * radius (NavExpansionPreset reads effects.cornerClipRadius);
 * left at the 0.dp default, an expanding card's corners
 * shrank to square as it reached full screen. Multi-window
 * has no outer screen corner, so 0.dp there. Side effect:
 * the slide transition's leading-edge corner clip, inert
 * at radius 0, now rounds the entering page's leading
 * corners to the screen radius while it crosses.
 */
@Composable
fun TiebaNavHost(
    modifier: Modifier = Modifier,
    onNavigatorReady: (TiebaNavigator) -> Unit = {},
) {
    val backStack = rememberTiebaBackStack()
    val navigator = remember(backStack) { TiebaNavigator(backStack) }
    LaunchedEffect(navigator) { onNavigatorReady(navigator) }

    val background = ExtendedTheme.colors.background
    val expansionTransition = remember(background) {
        NavTransitions.expansion(containerColor = background)
    }
    // Phase 771: screen corner radius for the effects clip
    // (and the expansion target radius); 0.dp in
    // multi-window, mirroring the example app. The radius
    // is read unconditionally so toggling multi-window
    // does not shift composition slots.
    val systemCornerRadius = rememberNavSystemCornerRadius()
    val navCornerRadius = if (isInMultiWindowMode()) 0.dp else systemCornerRadius
    val effects = remember(navCornerRadius) {
        NavDisplayEffects(cornerClipRadius = navCornerRadius)
    }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { navigator.navigateUp() },
        transition = NavTransitions.MiuixDefault,
        effects = effects,
    ) {
        entryOf(MainPageDestination::class) { MainPage(navigator = navigator) }
        entryOf(MonetTestPageDestination::class) { MonetTestPage() }
        entryOf(HotPageDestination::class) { HotPage() }
        entryOf(LoginPageDestination::class) { LoginPage(navigator = navigator) }
        entryOf(SearchPageDestination::class, transition = SearchFadeTransition) {
            SearchPage(navigator = navigator)
        }
        entryOf(HistoryPageDestination::class) { HistoryPage(navigator = navigator) }
        entryOf(ThreadStorePageDestination::class) { ThreadStorePage(navigator = navigator) }
        entryOf(HotTopicListPageDestination::class) { HotTopicListPage(navigator = navigator) }
        entryOf(SettingsPageDestination::class) { SettingsPage(navigator = navigator) }
        entryOf(AboutPageDestination::class) { AboutPage(navigator = navigator) }
        entryOf(AccountManagePageDestination::class) { AccountManagePage(navigator = navigator) }
        entryOf(BlockSettingsPageDestination::class) { BlockSettingsPage(navigator = navigator) }
        entryOf(BlockListPageDestination::class) { BlockListPage(navigator = navigator) }
        entryOf(CustomSettingsPageDestination::class) { CustomSettingsPage(navigator = navigator) }
        entryOf(FontSizePageDestination::class) { FontSizePage(navigator = navigator) }
        entryOf(HabitSettingsPageDestination::class) { HabitSettingsPage(navigator = navigator) }
        entryOf(MoreSettingsPageDestination::class) { MoreSettingsPage(navigator = navigator) }
        entryOf(OKSignSettingsPageDestination::class) { OKSignSettingsPage(navigator = navigator) }
        entryOf(AppThemePageDestination::class) { AppThemePage(navigator = navigator) }
        entryOf(EditProfilePageDestination::class) { EditProfilePage(navigator = navigator) }

        entryOf(ForumPageDestination::class, transition = expansionTransition) { route ->
            ForumPage(forumName = route.forumName, navigator = navigator)
        }
        entryOf(ForumDetailPageDestination::class) { route ->
            ForumDetailPage(forumId = route.forumId, navigator = navigator)
        }
        // Phase 784: forum-rule row binds an expansion source.
        entryOf(ForumRuleDetailPageDestination::class, transition = expansionTransition) { route ->
            ForumRuleDetailPage(forumId = route.forumId, navigator = navigator)
        }
        entryOf(ForumSearchPostPageDestination::class, transition = SearchFadeTransition) { route ->
            ForumSearchPostPage(
                forumName = route.forumName,
                forumId = route.forumId,
                navigator = navigator,
                forumSeedColor = route.forumSeedColor,
            )
        }
        entryOf(ChatroomListPageDestination::class) { route ->
            ChatroomListPage(
                forumId = route.forumId,
                forumName = route.forumName,
                navigator = navigator,
            )
        }
        entryOf(ChatroomPageDestination::class) { route ->
            ChatroomPage(
                roomId = route.roomId,
                roomName = route.roomName,
                forumId = route.forumId,
                navigator = navigator,
            )
        }
        // Phase 783: hot-page topic rows bind expansion sources.
        entryOf(TopicDetailPageDestination::class, transition = expansionTransition) { route ->
            TopicDetailPage(
                topicId = route.topicId,
                topicName = route.topicName,
                navigator = navigator,
            )
        }
        // Phase 785: conversation cards bind expansion sources.
        entryOf(PrivateChatPageDestination::class, transition = expansionTransition) { route ->
            PrivateChatPage(
                userId = route.userId,
                userName = route.userName,
                portrait = route.portrait,
                navigator = navigator,
            )
        }
        entryOf(NewThreadPageDestination::class) { route ->
            NewThreadPage(
                navigator = navigator,
                forumId = route.forumId,
                forumName = route.forumName,
                forumSeedColor = route.forumSeedColor,
            )
        }
        // Phase 785: floor notification cards bind sources.
        entryOf(SubPostsPageDestination::class, transition = expansionTransition) { route ->
            SubPostsPage(
                navigator = navigator,
                threadId = route.threadId,
                forumId = route.forumId,
                postId = route.postId,
                subPostId = route.subPostId,
                loadFromSubPost = route.loadFromSubPost,
            )
        }
        entryOf(UserProfilePageDestination::class) { route ->
            UserProfilePage(
                uid = route.uid,
                initialTab = route.initialTab,
                navigator = navigator,
            )
        }
        entryOf(FansListPageDestination::class) { route ->
            FansListPage(uid = route.uid, navigator = navigator)
        }
        entryOf(FollowListPageDestination::class) { route ->
            FollowListPage(uid = route.uid, navigator = navigator)
        }
        entryOf(WebViewPageDestination::class) { route ->
            WebViewPage(initialUrl = route.initialUrl, navigator = navigator)
        }
        entryOf(FullScreenVideoPageDestination::class, transition = NavTransitions.None) { route ->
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
        entryOf(ThreadPageDestination::class, transition = expansionTransition) { route ->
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

/**
 * Phase 764: miuix-nav is compiled with a JDK 21 toolchain
 * (BuildConfig.JDK_VERSION = 21 in the miuix repo), so its
 * two public inline functions -- `rememberNavBackStack`
 * and `NavEntryBuilder.entry` -- cannot inline into this
 * JVM 17 module ("Cannot inline bytecode built with JVM
 * target 21 into bytecode that is being built with JVM
 * target 17"), and CI runs JDK 17 so raising jvmTarget
 * is not an option. Both are re-implemented here without
 * inlining, replicating the rc07 source semantics:
 *
 * - [rememberTiebaBackStack] mirrors rememberNavBackStack:
 *   rememberSaveable with a Json saver over the sealed
 *   [TiebaRoute] hierarchy (ignoreUnknownKeys, same as
 *   the library's NavBackStackJson).
 * - [entryOf] mirrors NavEntryBuilder.entry with default
 *   contentKey (the route value itself) and no swipe
 *   dismiss override. The low-level `register` hook and
 *   the `NavEntry` constructor are @PublishedApi internal,
 *   so they are reached reflectively; proguard-rules.pro
 *   keeps both classes unrenamed for this lookup.
 */
@Composable
private fun rememberTiebaBackStack(): NavBackStack {
    val saver = remember {
        val json = Json { ignoreUnknownKeys = true }
        val listSerializer = serializer<List<TiebaRoute>>()
        // Phase 768: explicit saveable key (below) plus
        // fault-tolerant saver with NavStackRestore logs.
        // Backgrounding for ~1 min on MIUI kills the
        // process; on return the stack silently reset to
        // home. The auto-generated rememberSaveable key
        // depends on composition position, and conditional
        // branches above this host (translucent background,
        // morph overlay) can shift it between save and
        // restore, dropping the saved stack. Encode/decode
        // failures likewise must not crash onSaveInstanceState.
        Saver<NavBackStack, String>(
            save = { stack ->
                val routes = stack.filterIsInstance<TiebaRoute>()
                try {
                    json.encodeToString(listSerializer, routes)
                        .also {
                            AppLog.w(
                                "NavStackRestore",
                                "save size=${routes.size} " +
                                    "routes=${routes.map { r -> r::class.simpleName }}",
                                null,
                            )
                        }
                } catch (e: Exception) {
                    AppLog.e(
                        "NavStackRestore",
                        "save failed size=${routes.size} " +
                            "routes=${routes.map { r -> r::class.simpleName }}",
                        e,
                    )
                    json.encodeToString(
                        listSerializer,
                        listOf<TiebaRoute>(MainPageDestination),
                    )
                }
            },
            restore = { encoded ->
                try {
                    json.decodeFromString(listSerializer, encoded)
                        .also { routes ->
                            AppLog.w(
                                "NavStackRestore",
                                "restore size=${routes.size} " +
                                    "routes=${routes.map { r -> r::class.simpleName }}",
                                null,
                            )
                        }
                        .toMutableStateList()
                } catch (e: Exception) {
                    AppLog.e(
                        "NavStackRestore",
                        "restore failed, fallback to root",
                        e,
                    )
                    mutableStateListOf<NavKey>(MainPageDestination)
                }
            },
        )
    }
    return rememberSaveable(
        key = "tieba-nav-back-stack",
        saver = saver,
    ) {
        AppLog.w(
            "NavStackRestore",
            "init root (no saved stack restored)",
            null,
        )
        mutableStateListOf<NavKey>(MainPageDestination)
    }
}

private val navEntryConstructor by lazy {
    Class.forName("top.yukonga.miuix.kmp.nav.core.NavEntry")
        .declaredConstructors
        .single { it.parameterCount == 4 }
        .apply { isAccessible = true }
}

private val navRegisterMethod by lazy {
    NavEntryBuilder::class.java.declaredMethods
        .single {
            it.parameterCount == 3 &&
                it.parameterTypes[0] == KClass::class.java
        }
        .apply { isAccessible = true }
}

private fun <T : TiebaRoute> NavEntryBuilder.entryOf(
    clazz: KClass<T>,
    transition: NavTransition? = null,
    content: @Composable (T) -> Unit,
) {
    val metadata: Map<String, Any> = if (transition != null) {
        mapOf("top.yukonga.miuix.kmp.nav.transition" to transition)
    } else {
        emptyMap()
    }
    val wrappedContent: @Composable (NavKey) -> Unit = { key ->
        @Suppress("UNCHECKED_CAST")
        EntryBackground { content(key as T) }
    }
    val factory: (NavKey) -> Any = { key ->
        navEntryConstructor.newInstance(key, key, metadata, wrappedContent)
    }
    navRegisterMethod.invoke(this, clazz, transition, factory)
}

/**
 * Phase 767: opaque per-entry background, the host-side
 * equivalent of the Miuix example app's per-page Scaffold
 * default containerColor. miuix-nav keeps the entry below
 * the top one composed and drawn at rest (opaqueDepth 1),
 * and most of our pages are transparent by design (they
 * relied on the root Surface in MainActivityV2), so the
 * page below showed through. Painting the same token the
 * root Surface uses -- ExtendedTheme.colors.background,
 * also the expansion containerColor -- occludes the lower
 * entry with no colour change, pure-black included.
 *
 * Translucent theme: the root draws the user's background
 * image over that Surface; replicate the same image here
 * so the entry occludes the page below without covering
 * the wallpaper. The layer sits under the page content
 * and outside every glass backdrop recording subtree, so
 * sampling is unaffected; the wide-window cap applies to
 * the NavDisplay modifier, so this fills the capped column
 * and the root Surface (same colour) shows outside it.
 */
@Composable
private fun EntryBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ExtendedTheme.colors.background),
    ) {
        if (ThemeUtil.isTranslucentTheme(ExtendedTheme.colors.theme)) {
            val backgroundPath by rememberPreferenceAsMutableState(
                key = stringPreferencesKey("translucent_theme_background_path"),
                defaultValue = "",
            )
            val backgroundUri by remember {
                derivedStateOf { newFileUri(backgroundPath) }
            }
            AsyncImage(
                imageUri = backgroundUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        // Phase 800: publish the chrome fade factor
        // for this entry (see ScrollChrome.kt). The
        // scope object is live; relativeDepth is read
        // only inside the bars' graphicsLayer blocks,
        // never in composition, so this does not
        // recompose per transition frame.
        val navScope = LocalNavTransitionScope.current
        val chromeAlphaFactor = remember(navScope) {
            {
                (1f - kotlin.math.abs(navScope.relativeDepth))
                    .coerceIn(0f, 1f)
            }
        }
        CompositionLocalProvider(
            LocalNavChromeAlphaFactor provides chromeAlphaFactor,
        ) {
            content()
        }
    }
}

/**
 * Phase 771: multi-window check for the screen-corner
 * radius, mirroring the Miuix example app's
 * isInMultiWindowMode. Reading [LocalConfiguration]
 * recomposes the host when the window mode changes, so
 * entering/leaving multi-window re-evaluates the radius.
 * Activity.isInMultiWindowMode is API 24+; minSdk is
 * above that, so no version guard is needed.
 */
@Composable
private fun isInMultiWindowMode(): Boolean {
    LocalConfiguration.current
    return LocalContext.current.findActivity()?.isInMultiWindowMode == true
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
