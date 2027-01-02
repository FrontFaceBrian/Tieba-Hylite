package com.huanchengfly.tieba.post.ui.page.main

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import androidx.compose.ui.graphics.Color
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import com.huanchengfly.tieba.post.ui.common.LocalScrollChromeState
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.animateBottomOffset
import com.huanchengfly.tieba.post.ui.common.chromeFadeModifier
import com.huanchengfly.tieba.post.ui.common.rememberScrollChromeState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount

@Composable
private fun NavigationWrapper(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    onSearch: () -> Unit,
    backdrop: MiuixLayerBackdrop,
    navigationItems: ImmutableList<NavigationItem>,
    navigationType: MainNavigationType,
    navigationContentPosition: MainNavigationContentPosition,
    compactHeight: Boolean,
    content: @Composable () -> Unit,
) {
    // Phase 693: wide/landscape shell. The old icon-only rail
    // and solid 240dp drawer are replaced by the stock Miuix
    // GlassNavigationRail (rc06): a floating glass panel with
    // icon+label rows, search as a secondary destination.
    // Phase 697: the stock collapse toggle is on -- the panel
    // morphs into a top-centre text capsule (the Miuix demo
    // form). The rail is an overlay over the content (its
    // documented contract), outside the pager backdrop
    // recording, sampling it as a sibling; the content makes
    // room for the panel in the layout phase by
    // railState.progress, so it widens smoothly as the panel
    // collapses into the capsule and narrows again on expand.
    // Portrait keeps the floating bottom bar and full-width
    // content exactly as before.
    val wide = navigationType != MainNavigationType.BOTTOM_NAVIGATION
    // Phase 696: a phone in landscape is Expanded by width
    // but Compact by height -- the 238dp tablet panel took a
    // third of the screen. Medium windows and compact-height
    // (phone landscape) get a narrower 168dp panel; true
    // tablet Expanded keeps 238dp. The start safe-area inset
    // is applied to the whole shell and the rail's own insets
    // padding is off: with it on, the display-cutout inset
    // was added inside the fixed slot, pushing the panel
    // past the slot over the content (the overlap and the
    // sampled band at its right edge in the screenshot).
    val narrowRail = navigationType == MainNavigationType.NAVIGATION_RAIL ||
        compactHeight
    val railPanelWidth = if (narrowRail) 168.dp else 238.dp
    // Phase 699: default to the expanded sidebar in every
    // wide window, phone landscape included (the 696
    // 168dp narrow panel stays); the toggle still folds
    // it into the top capsule on demand. Entering a wide
    // window re-applies the expanded default.
    val railState = rememberGlassNavigationRailState(
        initialExpanded = true
    )
    LaunchedEffect(wide, compactHeight) {
        if (wide) railState.expanded = true
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (wide) Modifier.windowInsetsPadding(
                    WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Start)
                ) else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    // Phase 697: documented progress inset --
                    // read in the layout phase so the morph
                    // does not recompose the content per frame.
                    // Phase 699: wider clearance (40dp past
                    // the panel edge instead of 24dp). At
                    // 24dp the content cards sat ~12dp from
                    // the panel's right edge, inside the
                    // glass blur kernel's reach, so a blurred
                    // band of content showed along the
                    // panel's right side.
                    val inset = if (wide) {
                        ((railPanelWidth + 40.dp).toPx() *
                            railState.progress).roundToInt()
                    } else 0
                    // Phase 700 (user picked option 1): the
                    // collapsed top capsule sits centred on
                    // the pages' own top bars and covered
                    // their titles/actions. Shift the whole
                    // content down by the capsule's bottom
                    // edge (CollapsedTop + CollapsedHeight,
                    // rc06 defaults) plus an 8dp gap, scaled
                    // by (1 - progress) so it eases in as
                    // the panel folds and back out on expand.
                    val topInset = if (wide) {
                        ((GlassNavigationRailDefaults.CollapsedTop +
                            GlassNavigationRailDefaults.CollapsedHeight +
                            8.dp).toPx() *
                            (1f - railState.progress)).roundToInt()
                    } else 0
                    val placeable = measurable.measure(
                        constraints.offset(
                            horizontal = -inset,
                            vertical = -topInset,
                        )
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeRelative(inset, topInset)
                    }
                }
        ) {
            // Phase 693: cap and centre the tab content on
            // wide windows instead of stretching cards and
            // top bars across the whole landscape width.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (wide) Modifier.widthIn(max = 760.dp)
                            else Modifier
                        )
                        .fillMaxSize()
                ) {
                    content()
                }
            }
        }
        if (wide) {
            GlassNavigationRail(
                items = navigationItems.mapIndexed { index, item ->
                    GlassNavigationItem(
                        icon = item.icon(),
                        label = item.title(index == currentPosition),
                        contentDescription = item.title(index == currentPosition),
                        badge = if (item.badge) {
                            {
                                if (item.badgeText.isNullOrEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .width(8.dp)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(MiuixTheme.colorScheme.primary)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .height(16.dp)
                                            .widthIn(min = 16.dp)
                                            .clip(CircleShape)
                                            .background(MiuixTheme.colorScheme.primary)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = item.badgeText ?: "",
                                            color = MiuixTheme.colorScheme.onPrimary,
                                            fontSize = 9.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        } else null,
                    )
                },
                selectedIndex = currentPosition,
                onSelect = { index ->
                    when {
                        index >= navigationItems.size -> onSearch()
                        index == currentPosition -> onReselected(index)
                        else -> onChangePosition(index)
                    }
                },
                backdrop = backdrop,
                // Phase 697: top safe area on the rail only
                // (its own insets padding stays off per 696),
                // so the collapsed capsule sits below the
                // status bar without shifting the content.
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .only(WindowInsetsSides.Top)
                    ),
                state = railState,
                secondaryItems = listOf(
                    GlassNavigationItem(
                        icon = AppIcons.SearchIcon,
                        label = stringResource(id = R.string.title_search),
                        contentDescription = stringResource(id = R.string.title_search),
                    )
                ),
                // Phase 697: stock toggle on (was false in
                // 693) -- panel <-> top capsule morph.
                showToggle = true,
                defaultWindowInsetsPadding = false,
                expandedWidth = railPanelWidth,
                // Phase 699: no floating shadow -- its soft
                // falloff landed on the panel's right edge
                // as a blurred band over the content gap.
                shadow = null,
            )
            // Phase 697: secondary items (search) are hidden
            // in the collapsed capsule by the stock rail, so
            // the portrait floating search circle stands in
            // at the bottom end while collapsed.
            AnimatedVisibility(
                visible = !railState.expanded,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                FloatingSearchButton(
                    backdrop = backdrop,
                    onClick = onSearch,
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .only(WindowInsetsSides.Bottom)
                        )
                        .padding(end = 24.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationGraphicsApi::class)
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
    // Phase 693: the backdrop recording is created here so
    // the wide side rail (a sibling of the content) and the
    // portrait bottom bar sample the same pager recording.
    val pageBackground = themeColors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val miuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
    }
    // Phase 727: one scroll-chrome state for the whole
    // shell -- swiping up in any tab retracts the bottom
    // bar, its progressive-blur edge and (via
    // LocalScrollChromeState) that tab's top bar together;
    // one swipe down brings them back. Tab switches
    // recall it so a hidden bar never strands navigation.
    val scrollChromeState = rememberScrollChromeState()
    LaunchedEffect(pagerState.currentPage) {
        scrollChromeState.show()
    }
    val bottomChromeOffset by
        scrollChromeState.animateBottomOffset()
    CompositionLocalProvider(
        LocalScrollChromeState provides scrollChromeState,
    ) {
    ProvideNavigator(navigator = navigator) {
        NavigationWrapper(
            currentPosition = pagerState.currentPage,
            onChangePosition = { coroutineScope.launch { pagerState.animateScrollToPage(it) } },
            onReselected = onReselected,
            onSearch = { navigator.navigate(SearchPageDestination) },
            backdrop = miuixBackdrop,
            navigationItems = navigationItems,
            navigationType = navigationType,
            navigationContentPosition = navigationContentPosition,
            compactHeight = windowHeightSizeClass == WindowHeightSizeClass.Compact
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
            // Phase 61: Miuix-pipeline twin recording for the morph
            // menu, published to the activity-root overlay.
            // (Created above since phase 693; see NavigationWrapper.)
            ProvideTeakMorphBackdrop(miuixBackdrop)
            // Phase 392: tab dialogs (user/explore/notifications)
            // sample the pager recording for true glass (364
            // scheme); panel drawn by the root host outside the
            // recording. HomePage overrides with its own.
            ProvideDialogBackdrop(miuixBackdrop) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .nestedScroll(
                        scrollChromeState
                            .nestedScrollConnection
                    ),
            ) {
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
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = bottomChromeOffset)
                        .then(
                            scrollChromeState
                                .chromeFadeModifier()
                        ),
                )
                AnimatedVisibility(
                    visible = navigationType == MainNavigationType.BOTTOM_NAVIGATION,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = bottomChromeOffset)
                        .then(
                            scrollChromeState
                                .chromeFadeModifier()
                        )
                ) {
                    // Phase 10: bar + standalone glass search circle, the
                    // layout from the user's reference screenshot. The
                    // insets/margins that used to live inside
                    // BottomNavigation are applied here on the Row.
                    // Phase 692: in a narrow small window the
                    // 24dp side margins + 64dp search circle
                    // squeeze the tab bar; halve the margins.
                    val narrowWindow = with(LocalDensity.current) {
                        LocalWindowInfo.current.containerSize.width.toDp() < 360.dp
                    }
                    // Phase 701: in a freeform small window the
                    // system drag handle is drawn over the
                    // window's bottom edge and crossed the
                    // floating bar (user screenshots); the
                    // navigation-bar inset does not cover it.
                    // Lift the bar clear only in multi-window;
                    // fullscreen geometry is unchanged.
                    val inMultiWindow =
                        (LocalContext.current as? Activity)
                            ?.isInMultiWindowMode == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                            )
                            .padding(
                                start = if (narrowWindow) 12.dp else 24.dp,
                                end = if (narrowWindow) 12.dp else 24.dp,
                                bottom = if (inMultiWindow) 28.dp else 10.dp,
                            ),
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
    }
    BackHandler(enabled = pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.scrollToPage(0)
        }
    }
}

