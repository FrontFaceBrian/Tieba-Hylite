package com.huanchengfly.tieba.post.ui.page.main

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.LocalNotificationCountFlow
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.main.explore.ExplorePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomeUiIntent
import com.huanchengfly.tieba.post.ui.page.main.home.HomeViewModel
import com.huanchengfly.tieba.post.ui.page.main.notifications.NotificationDeepLinkState
import com.huanchengfly.tieba.post.ui.page.main.notifications.NotificationsPage
import com.huanchengfly.tieba.post.ui.page.main.user.UserPage
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.utils.MainNavigationType
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootNavGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount

@Composable
private fun NavigationWrapper(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationType: MainNavigationType,
    navigationContentPosition: MainNavigationContentPosition,
    content: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = navigationType == MainNavigationType.PERMANENT_NAVIGATION_DRAWER) {
            NavigationDrawerContent(
                currentPosition = currentPosition,
                onChangePosition = onChangePosition,
                onReselected = onReselected,
                navigationItems = navigationItems,
                navigationContentPosition = navigationContentPosition
            )
        }
        AnimatedVisibility(visible = navigationType == MainNavigationType.NAVIGATION_RAIL) {
            NavigationRail(
                currentPosition = currentPosition,
                onChangePosition = onChangePosition,
                onReselected = onReselected,
                navigationItems = navigationItems,
                navigationContentPosition = navigationContentPosition
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationGraphicsApi::class)
@RootNavGraph(start = true)
@Destination
@Composable
fun MainPage(
    navigator: DestinationsNavigator,
    viewModel: MainViewModel = pageViewModel<MainUiIntent, MainViewModel>(emptyList()),
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val account = LocalAccount.current
    val windowHeightSizeClass by rememberUpdatedState(newValue = windowSizeClass.heightSizeClass)
    val windowWidthSizeClass by rememberUpdatedState(newValue = windowSizeClass.widthSizeClass)
    val foldingDevicePosture by LocalDevicePosture.current

    val messageCount by viewModel.uiState.collectPartialAsState(
        prop1 = MainUiState::messageCount,
        initial = 0
    )

    val notificationCountFlow = LocalNotificationCountFlow.current
    LaunchedEffect(null) {
        viewModel.send(
            MainUiIntent.NewMessage.Receive(
                com.huanchengfly.tieba.post.services.MessageBadgeStore.total()
            )
        )
        notificationCountFlow.collect {
            viewModel.send(MainUiIntent.NewMessage.Receive(it))
        }
    }

    val hideExplore by LocalContext.current.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("hideExplore"),
        defaultValue = LocalContext.current.appPreferences.hideExplore
    )
    val defaultStart by LocalContext.current.dataStore.collectPreferenceAsState(
        key = intPreferencesKey("defaultStart"),
        defaultValue = LocalContext.current.appPreferences.defaultStart
    )
    val pageCount by remember {
        derivedStateOf {
            if (hideExplore) 3 else 4
        }
    }
    // Phase 663: a cold start from a notification parks
    // the requested messages sub-tab before composition;
    // start on the bottom-bar messages tab directly.
    val pendingNotificationTab by NotificationDeepLinkState.pendingTab
    val notificationTabIndex = if (hideExplore) 1 else 2
    val pagerState = rememberPagerState(
        pageCount = { pageCount },
        initialPage = if (pendingNotificationTab != null) notificationTabIndex
        else if (hideExplore && defaultStart > 0) defaultStart - 1 else defaultStart
    )

    // Phase 663: warm notification tap -- switch the
    // bottom bar to messages; NotificationsPage consumes
    // and clears the parked sub-tab itself.
    LaunchedEffect(pendingNotificationTab, hideExplore) {
        if (pendingNotificationTab != null &&
            pagerState.currentPage != notificationTabIndex
        ) {
            pagerState.scrollToPage(notificationTabIndex)
        }
    }

    LaunchedEffect(hideExplore) {
        if (pagerState.currentPage == 3 && hideExplore) {
            pagerState.scrollToPage(2)
        }
    }

    val homeViewModel = if (account != null) {
        pageViewModel<HomeUiIntent, HomeViewModel>(listOf(HomeUiIntent.Refresh))
    } else pageViewModel()

    val coroutineScope = rememberCoroutineScope()
    val themeColors = ExtendedTheme.colors
    val navigationItems by remember {
        derivedStateOf {
            listOfNotNull(
                NavigationItem(
                    id = "home",
                    icon = { AppIcons.HomeIcon },
                    title = { stringResource(id = R.string.title_main) },
                    content = {
                        HomePage(
                            viewModel = homeViewModel,
                            canOpenExplore = !LocalContext.current.appPreferences.hideExplore
                        ) {
                            coroutineScope.launch {
                                pagerState.scrollToPage(1)
                            }
                        }
                    }
                ),
                if (hideExplore) null
                else NavigationItem(
                    id = "explore",
                    icon = { AppIcons.CommunityIcon },
                    title = { stringResource(id = R.string.title_explore) },
                    content = {
                        ExplorePage()
                    }
                ),
                NavigationItem(
                    id = "notification",
                    icon = { AppIcons.MessagesIcon },
                    title = { stringResource(id = R.string.title_notifications) },
                    badge = messageCount > 0,
                    // Phase 234: the badge carries the total
                    // unread count; it clears per category as
                    // each message tab is opened, not on tap.
                    badgeText = if (messageCount > 99) "99+"
                    else messageCount.toString(),
                    content = {
                        NotificationsPage()
                    }
                ),
                NavigationItem(
                    id = "user",
                    icon = { AppIcons.ContactsCircleIcon },
                    title = { stringResource(id = R.string.title_user) },
                    content = {
                        UserPage()
                    }
                ),
            ).toImmutableList()
        }
    }
    val navigationType by remember {
        derivedStateOf {
            when (windowWidthSizeClass) {
                WindowWidthSizeClass.Compact -> {
                    MainNavigationType.BOTTOM_NAVIGATION
                }

                WindowWidthSizeClass.Medium -> {
                    MainNavigationType.NAVIGATION_RAIL
                }

                WindowWidthSizeClass.Expanded -> {
                    if (foldingDevicePosture is DevicePosture.BookPosture) {
                        MainNavigationType.NAVIGATION_RAIL
                    } else {
                        MainNavigationType.PERMANENT_NAVIGATION_DRAWER
                    }
                }

                else -> {
                    MainNavigationType.BOTTOM_NAVIGATION
                }
            }
        }
    }

    /**
     * Content inside Navigation Rail/Drawer can also be positioned at top, bottom or center for
     * ergonomics and reachability depending upon the height of the device.
     */
    val navigationContentPosition by remember {
        derivedStateOf {
            when (windowHeightSizeClass) {
                WindowHeightSizeClass.Compact -> {
                    MainNavigationContentPosition.TOP
                }

                WindowHeightSizeClass.Medium,
                WindowHeightSizeClass.Expanded -> {
                    MainNavigationContentPosition.CENTER
                }

                else -> {
                    MainNavigationContentPosition.TOP
                }
            }
        }
    }
    val onReselected: (Int) -> Unit = {
        coroutineScope.emitGlobalEvent(
            GlobalEvent.Refresh(key = navigationItems[it].id)
        )
    }
    ProvideNavigator(navigator = navigator) {
        NavigationWrapper(
            currentPosition = pagerState.currentPage,
            onChangePosition = { coroutineScope.launch { pagerState.animateScrollToPage(it) } },
            onReselected = onReselected,
            navigationItems = navigationItems,
            navigationType = navigationType,
            navigationContentPosition = navigationContentPosition
        ) {
            // HyperOS 4 shell (phase 3): true floating bottom bar. The bar is
            // an overlay on top of the pager instead of a scaffold slot, so
            // tab content extends to the real screen bottom and scrolls
            // under the capsule; each tab's list adds FloatingBarClearance
            // as bottom content padding so its last item can scroll clear.
            // Phase 5: the pager layer is recorded as a backdrop so the bar
            // can render real frosted glass over it (Kyant Backdrop). The
            // layer is seeded with the theme background so regions the
            // pager does not paint never sample transparent pixels.
            val pageBackground = themeColors.background
            val wallpaperSource = rememberWallpaperBackdropSource()
            // Phase 61: Miuix-pipeline twin recording for the morph
            // menu, published to the activity-root overlay.
            val miuixBackdrop = rememberMiuixLayerBackdrop {
                drawBackdropBase(pageBackground, wallpaperSource)
            }
            ProvideTeakMorphBackdrop(miuixBackdrop)
            // Phase 392: tab dialogs (user/explore/notifications)
            // sample the pager recording for true glass (364
            // scheme); panel drawn by the root host outside the
            // recording. HomePage overrides with its own.
            ProvideDialogBackdrop(miuixBackdrop) {
            Box(modifier = Modifier.fillMaxSize()) {
                MyScaffold(
                    backgroundColor = Color.Transparent,
                    modifier = Modifier.fillMaxSize(),
                ) { paddingValues ->
                    // Phase 366: record the pager, not the scaffold
                    // body -- popup host outside the recording
                    // (audit 8). Tab pages keep their own recordings
                    // nested as before; not merged.
                    LazyLoadHorizontalPager(
                        contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                        state = pagerState,
                        key = { navigationItems[it].id },
                        modifier = Modifier.fillMaxSize()
                            .miuixLayerBackdrop(miuixBackdrop),
                        verticalAlignment = Alignment.Top,
                        userScrollEnabled = false
                    ) {
                        navigationItems[it].content()
                    }
                }
                // Phase 37: progressive blur edge under the floating bar.
                ProgressiveBlurEdge(
                    backdrop = miuixBackdrop,
                    isTop = false,
                    height = 124.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                AnimatedVisibility(
                    visible = navigationType == MainNavigationType.BOTTOM_NAVIGATION,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    // Phase 10: bar + standalone glass search circle, the
                    // layout from the user's reference screenshot. The
                    // insets/margins that used to live inside
                    // BottomNavigation are applied here on the Row.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                            )
                            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BottomNavigation(
                                currentPosition = pagerState.currentPage,
                                onChangePosition = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(it) }
                                },
                                onReselected = onReselected,
                                navigationItems = navigationItems,
                                themeColors = themeColors,
                                backdrop = miuixBackdrop,
                            )
                        }
                        FloatingSearchButton(
                            backdrop = miuixBackdrop,
                            onClick = { navigator.navigate(SearchPageDestination) },
                        )
                    }
                }
            }
            }
        }
    }
    BackHandler(enabled = pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.scrollToPage(0)
        }
    }
}

