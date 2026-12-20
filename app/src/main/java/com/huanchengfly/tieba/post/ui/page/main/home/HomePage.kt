package com.huanchengfly.tieba.post.ui.page.main.home

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.eygraber.compose.placeholder.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.ActionItem
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyVerticalGrid
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TextButton
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InputField as MiuixInputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SearchBar as MiuixSearchBar
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalHapticFeedback
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.accountNavIconIfCompact
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.horizontalFadingEdge
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTopOverlayRevealed
import com.huanchengfly.tieba.post.ui.widgets.compose.TopGlassButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberManualProgressState
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.collections.immutable.persistentListOf
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import androidx.compose.runtime.CompositionLocalProvider
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

private fun getGridCells(
    context: Context,
    listSingle: Boolean = context.appPreferences.listSingle
): GridCells {
    return if (listSingle) {
        GridCells.Fixed(1)
    } else {
        GridCells.Adaptive(180.dp)
    }
}

@Preview("SearchBoxPreview")
@Composable
fun SearchBoxPreview() {
    SearchBox(onClick = {})
}

@Composable
fun SearchBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // HyperOS 4 shell (phase 7): Miuix SearchBar as a navigation entry —
    // the collapsed InputField shows the hint; tapping it fires
    // onExpandedChange(true) from the focus callback, which we turn into
    // navigation to the real search page. Only the InputField's callback
    // is wired (not the SearchBar's) so navigation fires exactly once.
    MiuixSearchBar(
        modifier = modifier,
        expanded = false,
        onExpandedChange = {},
        inputField = {
            MiuixInputField(
                query = "",
                onQueryChange = {},
                onSearch = { onClick() },
                expanded = false,
                onExpandedChange = { if (it) onClick() },
                label = stringResource(id = R.string.hint_search),
            )
        },
    ) {}
}

@Composable
private fun Header(
    text: String,
    modifier: Modifier = Modifier,
    invert: Boolean = false
) {
    Chip(
        text = text,
        modifier = Modifier
            .padding(start = 16.dp)
            .then(modifier),
        invertColor = invert
    )
}

@Composable
private fun ForumItemPlaceholder(
    showAvatar: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (showAvatar) {
            Image(
                painter = rememberDrawablePainter(
                    drawable = ImageUtil.getPlaceHolder(
                        LocalContext.current,
                        0
                    )
                ),
                contentDescription = null,
                modifier = Modifier
                    .clip(CircleShape)
                    .size(40.dp)
                    .align(CenterVertically)
                    .placeholder(visible = true, color = ExtendedTheme.colors.chip),
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Text(
            color = ExtendedTheme.colors.text,
            text = "",
            modifier = Modifier
                .weight(1f)
                .align(CenterVertically)
                .placeholder(visible = true, color = ExtendedTheme.colors.chip),
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .width(54.dp)
                .background(
                    color = ExtendedTheme.colors.chip,
                    shape = RoundedCornerShape(3.dp)
                )
                .padding(vertical = 4.dp)
                .align(CenterVertically)
                .placeholder(visible = true, color = ExtendedTheme.colors.chip)
        ) {
            Text(
                text = "0",
                color = ExtendedTheme.colors.onChip,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Center)
            )
        }
    }
}

@Composable
private fun ForumItemMenuContent(
    menuState: MenuState,
    isTopForum: Boolean,
    onDeleteTopForum: () -> Unit,
    onAddTopForum: () -> Unit,
    onCopyName: () -> Unit,
    onUnfollow: () -> Unit,
) {
    val colors = DropdownDefaults.dropdownColors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
    )
    DropdownImpl(
        text = stringResource(id = if (isTopForum) R.string.menu_top_del else R.string.menu_top),
        optionSize = 3,
        isSelected = false,
        index = 0,
        dropdownColors = colors,
        onSelectedIndexChange = {
            if (isTopForum) onDeleteTopForum() else onAddTopForum()
            menuState.expanded = false
        }
    )
    DropdownImpl(
        text = stringResource(id = R.string.title_copy_forum_name),
        optionSize = 3,
        isSelected = false,
        index = 1,
        dropdownColors = colors,
        onSelectedIndexChange = {
            onCopyName()
            menuState.expanded = false
        }
    )
    DropdownImpl(
        text = stringResource(id = R.string.button_unfollow),
        optionSize = 3,
        isSelected = false,
        index = 2,
        dropdownColors = colors,
        onSelectedIndexChange = {
            onUnfollow()
            menuState.expanded = false
        }
    )
}

@Composable
private fun ForumItemContent(
    item: HomeUiState.Forum,
    showAvatar: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = CenterVertically
    ) {
        // 头像在左
        AnimatedVisibility(visible = showAvatar) {
            Row {
                Avatar(
                    data = item.avatar,
                    size = 40.dp,
                    contentDescription = stringResource(R.string.forum_portrait)
                )
                Spacer(modifier = Modifier.width(14.dp))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            // 第二列：贴吧名称
            Text(
                color = ExtendedTheme.colors.text,
                text = item.forumName,
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            AnimatedVisibility(visible = showAvatar) {
                Spacer(modifier = Modifier.height(2.dp))
                // 热度值显示
                Text(
                    text = stringResource(
                        R.string.hot_num,
                        item.hotNum.getShortNumString()
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote2
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))
        // 第三列：等级
        Column(
            modifier = Modifier
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            // 等级显示
            // Phase 13: level badge becomes a Miuix pill.
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .background(
                        color = MiuixTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(100)
                    )
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.align(Center),
                ) {
                    Text(
                        text = "Lv.${item.levelId}",
                        color = MiuixTheme.colorScheme.onSecondaryContainer,
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(CenterVertically)
                    )
                    if (item.isSign) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = AppIcons.CheckIcon,
                            contentDescription = stringResource(id = R.string.tip_signed),
                            modifier = Modifier
                                .size(12.dp)
                                .align(CenterVertically),
                            tint = MiuixTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForumItem(
    item: HomeUiState.Forum,
    showAvatar: Boolean,
    onClick: (HomeUiState.Forum) -> Unit,
    onUnfollow: (HomeUiState.Forum) -> Unit,
    onAddTopForum: (HomeUiState.Forum) -> Unit,
    onDeleteTopForum: (HomeUiState.Forum) -> Unit,
    isTopForum: Boolean = false,
) {
    val context = LocalContext.current
    val menuState = rememberMenuState()
    LongClickMenu(
        // Phase 30.1: no rectangular ripple under the card — the press
        // feedback is the card's own Tilt; clip matches the card corners.
        indication = null,
        shape = RoundedCornerShape(16.dp),
        menuContent = {
            ForumItemMenuContent(
                menuState = menuState,
                isTopForum = isTopForum,
                onDeleteTopForum = { onDeleteTopForum(item) },
                onAddTopForum = { onAddTopForum(item) },
                onCopyName = {
                    TiebaUtil.copyText(context, item.forumName)
                },
                onUnfollow = { onUnfollow(item) }
            )
        },
        menuState = menuState,
        onClick = {
            onClick(item)
        }
    ) {
        // HyperOS 4 shell (phase 13): every forum entry is a Miuix card.
        MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(), 
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            insideMargin = PaddingValues(0.dp),
            colors = hyperCardColors(),
        ) {
            ForumItemContent(item = item, showAvatar = showAvatar)
        }
    }
}


@Composable
fun HomePage(
    viewModel: HomeViewModel = pageViewModel(),
    canOpenExplore: Boolean = false,
    onOpenExplore: () -> Unit = {},
) {
    val account = LocalAccount.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::isLoading,
        initial = false
    )
    val forums by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::forums,
        initial = persistentListOf()
    )
    val topForums by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::topForums,
        initial = persistentListOf()
    )
    val historyForums by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::historyForums,
        initial = persistentListOf()
    )
    val expandHistoryForum by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::expandHistoryForum,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::error,
        initial = null
    )
    val hasLoaded by viewModel.uiState.collectPartialAsState(
        prop1 = HomeUiState::hasLoaded,
        initial = false
    )
    val isLoggedIn = remember(account) { account != null }
    val isEmpty by remember { derivedStateOf { forums.isEmpty() } }
    val showEmptyState by remember {
        derivedStateOf { isEmpty && (!isLoggedIn || hasLoaded) }
    }
    val hasTopForum by remember { derivedStateOf { topForums.isNotEmpty() } }
    val showHistoryForum by remember { derivedStateOf { context.appPreferences.homePageShowHistoryForum && historyForums.isNotEmpty() } }
    var listSingle by remember { mutableStateOf(context.appPreferences.listSingle) }
    val isError by remember { derivedStateOf { error != null } }
    val gridCells by remember { derivedStateOf { getGridCells(context, listSingle) } }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "home" }
    ) {
        if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh)
    }

    var unfollowForum by remember { mutableStateOf<HomeUiState.Forum?>(null) }
    val confirmUnfollowDialog = rememberDialogState()
    ConfirmDialog(
        dialogState = confirmUnfollowDialog,
        onConfirm = {
            unfollowForum?.let {
                viewModel.send(HomeUiIntent.Unfollow(it.forumId, it.forumName))
            }
        },
    ) {
        Text(
            text = stringResource(
                id = R.string.title_dialog_unfollow_forum,
                unfollowForum?.forumName.orEmpty()
            ),
            style = LocalTextStyle.current,
        )
    }

    LaunchedEffect(Unit) {
        if (isLoggedIn && !viewModel.initialized) {
            viewModel.send(HomeUiIntent.RefreshHistory)
            viewModel.send(HomeUiIntent.Refresh)
        }
    }

    // Phase 16: the phase-7 large-title bar and its scroll behaviour
    // are gone; the top is just floating round controls (see topBar).
    // Phase 14: backdrop recorded from the page content, sampled by the
    // round glass top-bar buttons (same glass recipe as the bottom bar).
    val homeBackground = MiuixTheme.colorScheme.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 107 (103 base + the home top change): the
    // Kyant recording went with the old Kyant top buttons;
    // the Miuix recording below is the only top sampler.
    val homeMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(homeBackground, wallpaperSource)
    }

    MyScaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier.fillMaxSize(),
    ) { contentPaddings ->
        // Phase 15: no top padding — the content scrolls under the
        // floating top capsule; the grid/skeleton get the capsule's
        // height as their top content padding instead.
        // Phase 17: no topBar slot anymore — clearance is the status
        // bar inset plus the floating controls row (~64dp) and a gap.
        val topClearance = WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding() + 70.dp
        // Phase 107: the settings-page top scheme -- the grid
        // drives a CollapseScrollState; the top blur band fades
        // in past the small-title threshold and the buttons'
        // glass material reveals with the first scroll, both
        // on the same manual-progress timing as CollapsingTopBar.
        val homeGridState = rememberLazyGridState()
        val collapseRangePx = with(LocalDensity.current) { 56.dp.toPx() }
        val homeCollapseState = remember(homeGridState, collapseRangePx) {
            CollapseScrollState(
                offsetPxProvider = {
                    homeGridState.firstVisibleItemScrollOffset.toFloat()
                },
                pastFirstItemProvider = { homeGridState.firstVisibleItemIndex > 0 },
                collapseRangePx = collapseRangePx,
                firstIndexProvider = { homeGridState.firstVisibleItemIndex },
                itemsCountProvider = { homeGridState.layoutInfo.totalItemsCount },
            )
        }
        val homeCollapse = remember(homeCollapseState) {
            derivedStateOf { homeCollapseState.collapse }
        }
        InsertionSnapEffect(homeGridState)
        val homeBarShownState = rememberManualProgressState(
            target = if (homeCollapse.value > CollapseChromeDefaults.SmallTitleThreshold) 1f else 0f,
            durationMs = CollapseChromeDefaults.SmallTitleRevealDurationMs,
        )
        val homeRevealedState = remember(homeCollapseState) {
            derivedStateOf { homeCollapseState.revealed }
        }
        val homeBarBlurColors = BlurDefaults.blurColors(
            blendColors = listOf(
                BlendColorEntry(
                    color = homeBackground.copy(alpha = GlassDefaults.TopBarTintAlpha)
                ),
            ),
        )
        Box {
            HyperPullRefreshBox(
                // Phase 251: no pull-refresh spinner on the
                // first load -- the skeleton/fade-in covers
                // it; the spinner is for manual refresh.
                isRefreshing = isLoading && !isEmpty,
                onRefresh = { if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh) },
                modifier = Modifier.padding(bottom = contentPaddings.calculateBottomPadding()),
                topPadding = topClearance
            ) {
                Column(
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(homeMiuixBackdrop)
            ) {
                // Phase 10: the in-page search entry is gone — search now
                // lives in the floating glass button beside the bottom
                // bar (see MainPage). The SearchBox composable below is
                // kept unused for now, like SearchTopBar in SearchPage.
                StateScreen(
                    isEmpty = showEmptyState,
                    isError = isError,
                    isLoading = isLoading,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    onReload = {
                        if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh)
                    },
                    emptyScreen = {
                        EmptyScreen(
                            loggedIn = isLoggedIn,
                            canOpenExplore = canOpenExplore,
                            onOpenExplore = onOpenExplore
                        )
                    },
                    loadingScreen = {
                        HomePageSkeletonScreen(
                            listSingle = listSingle,
                            gridCells = gridCells,
                            topPadding = topClearance + 6.dp
                        )
                    },
                    errorScreen = {
                        error?.let { ErrorScreen(error = it) }
                    }
                ) {
                    MyLazyVerticalGrid(
                        columns = gridCells,
                        state = homeGridState,
                        contentPadding = PaddingValues(
                            start = 6.dp,
                            end = 6.dp,
                            top = topClearance + 6.dp,
                            bottom = FloatingBarClearance
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (showHistoryForum) {
                            item(key = "HistoryForums", span = { GridItemSpan(maxLineSpan) }) {
                                val rotate by animateFloatAsState(
                                    targetValue = if (expandHistoryForum) 90f else 0f,
                                    label = "rotate"
                                )
                                Column {
                                    Row(
                                        verticalAlignment = CenterVertically,
                                        modifier = Modifier
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                viewModel.send(
                                                    HomeUiIntent.ToggleHistory(
                                                        expandHistoryForum
                                                    )
                                                )
                                            }
                                            .padding(vertical = 8.dp)
                                            .padding(end = 16.dp)
                                    ) {
                                        MiuixSmallTitle(
                                            text = stringResource(id = R.string.title_history_forum),
                                            insideMargin = PaddingValues(start = 22.dp)
                                        )

                                        Spacer(modifier = Modifier.weight(1f))

                                        Icon(
                                            imageVector = AppIcons.KeyboardArrowRightIcon,
                                            contentDescription = stringResource(id = R.string.desc_show),
                                            modifier = Modifier
                                                .size(24.dp)
                                                .rotate(rotate)
                                        )
                                    }
                                    AnimatedVisibility(visible = expandHistoryForum) {
                                        val historyRowState =
                                            androidx.compose.foundation.lazy.rememberLazyListState()
                                        LazyRow(
                                            state = historyRowState,
                                            modifier = Modifier.horizontalFadingEdge(
                                                fadeStart = historyRowState.canScrollBackward,
                                                fadeEnd = historyRowState.canScrollForward,
                                            ),
                                            contentPadding = PaddingValues(bottom = 8.dp),
                                        ) {
                                            item(key = "Spacer1") {
                                                Spacer(modifier = Modifier.width(12.dp))
                                            }
                                            items(
                                                historyForums,
                                                key = { it.data }
                                            ) {
                                                // Phase 226: history forums drop
                                                // the capsule chips for a round
                                                // avatar with the name under it,
                                                // like home-screen icons.
                                                Column(
                                                    modifier = Modifier
                                                        .width(68.dp)
                                                        .debounceClickable(onClick = {
                                                            navigator.navigate(
                                                                ForumPageDestination(
                                                                    it.data
                                                                )
                                                            )
                                                        })
                                                        .padding(vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Avatar(
                                                        data = it.avatar,
                                                        contentDescription = null,
                                                        size = 48.dp,
                                                        shape = CircleShape
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = it.title,
                                                        style = MiuixTheme.textStyles.footnote2,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                            item(key = "Spacer2") {
                                                Spacer(modifier = Modifier.width(12.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (hasTopForum) {
                            item(key = "TopForumHeader", span = { GridItemSpan(maxLineSpan) }) {
                                MiuixSmallTitle(
                                    text = stringResource(id = R.string.title_top_forum)
                                )
                            }
                            items(
                                items = topForums,
                                key = { "Top${it.forumId}" }
                            ) { item ->
                                ForumItem(
                                    item,
                                    listSingle,
                                    onClick = {
                                        navigator.navigate(ForumPageDestination(it.forumName))
                                    },
                                    onUnfollow = {
                                        unfollowForum = it
                                        confirmUnfollowDialog.show()
                                    },
                                    onAddTopForum = {
                                        viewModel.send(HomeUiIntent.TopForums.Add(it))
                                    },
                                    onDeleteTopForum = {
                                        viewModel.send(HomeUiIntent.TopForums.Delete(it.forumId))
                                    },
                                    isTopForum = true
                                )
                            }
                        }
                        if (showHistoryForum || hasTopForum) {
                            item(key = "ForumHeader", span = { GridItemSpan(maxLineSpan) }) {
                                MiuixSmallTitle(
                                    text = stringResource(id = R.string.forum_list_title)
                                )
                            }
                        }
                        items(
                            items = forums,
                            key = { it.forumId }
                        ) { item ->
                            ForumItem(
                                item,
                                listSingle,
                                onClick = {
                                    navigator.navigate(ForumPageDestination(it.forumName))
                                },
                                onUnfollow = {
                                    unfollowForum = it
                                    confirmUnfollowDialog.show()
                                },
                                onAddTopForum = {
                                    viewModel.send(HomeUiIntent.TopForums.Add(it))
                                },
                                onDeleteTopForum = {
                                    viewModel.send(HomeUiIntent.TopForums.Delete(it.forumId))
                                }
                            )
                        }
                    }
                }
            }
            }


            // Phase 107: settings-style top blur band --
            // progressiveTextureBlur over the bar zone, alpha
            // timed with the scroll (same recipe as
            // CollapsingTopBar's bar layer).
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topClearance)
                    .graphicsLayer { alpha = homeBarShownState.value }
                    .progressiveTextureBlur(
                        backdrop = homeMiuixBackdrop,
                        shape = RectangleShape,
                        blurRadius = GlassDefaults.TopBarBlurRadius,
                        gradient = GlassDefaults.TopBarProgressiveBlur,
                        noiseCoefficient = 0f,
                        colors = homeBarBlurColors,
                    ),
            )

            // Phase 17: the three round controls float as an overlay —
            // no scaffold topBar slot, so no solid band behind them;
            // the content scrolls beneath them to the very top.
            CompositionLocalProvider(
                LocalTopOverlayRevealed provides homeRevealedState.value
            ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                accountNavIconIfCompact()?.invoke()
                Spacer(modifier = Modifier.weight(1f))
                TopGlassButton(
                    backdrop = homeMiuixBackdrop,
                    onClick = { TiebaUtil.startSign(context) }
                ) {
                    Icon(
                        imageVector = AppIcons.OkSignIcon,
                        contentDescription = stringResource(id = R.string.title_oksign),
                        modifier = Modifier.size(20.dp),
                        tint = glassContentColor()
                    )
                }
                Spacer(modifier = Modifier.width(CollapseChromeDefaults.ButtonSpacing))
                TopGlassButton(
                    backdrop = homeMiuixBackdrop,
                    onClick = {
                        context.appPreferences.listSingle = !listSingle
                        listSingle = !listSingle
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.ViewAgendaIcon,
                        contentDescription = stringResource(id = R.string.title_switch_list_single),
                        modifier = Modifier.size(20.dp),
                        tint = glassContentColor()
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun HomePageSkeletonScreen(
    listSingle: Boolean,
    gridCells: GridCells,
    topPadding: Dp = 6.dp
) {
    MyLazyVerticalGrid(
        columns = gridCells,
        contentPadding = PaddingValues(top = topPadding, bottom = 12.dp),
        modifier = Modifier
            .fillMaxSize(),
    ) {
        item(key = "TopForumHeaderPlaceholder", span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Header(
                    text = stringResource(id = R.string.title_top_forum),
                    modifier = Modifier.placeholder(
                        visible = true,
                        color = ExtendedTheme.colors.chip
                    ),
                    invert = true
                )
            }
        }
        items(6, key = { "TopPlaceholder$it" }) {
            ForumItemPlaceholder(listSingle)
        }
        item(
            key = "Spacer",
            span = { GridItemSpan(maxLineSpan) }) {
            Spacer(
                modifier = Modifier.height(
                    16.dp
                )
            )
        }
        item(key = "ForumHeaderPlaceholder", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Header(
                    text = stringResource(id = R.string.forum_list_title),
                    modifier = Modifier.placeholder(
                        visible = true,
                        color = ExtendedTheme.colors.chip
                    ),
                    invert = true
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        items(12, key = { "Placeholder$it" }) {
            ForumItemPlaceholder(listSingle)
        }
    }
}

@Composable
fun EmptyScreen(
    loggedIn: Boolean,
    canOpenExplore: Boolean,
    onOpenExplore: () -> Unit
) {
    val navigator = LocalNavigator.current
    TipScreen(
        title = {
            if (!loggedIn) {
                Text(text = stringResource(id = R.string.title_empty_login), style = LocalTextStyle.current)
            } else {
                Text(text = stringResource(id = R.string.title_empty), style = LocalTextStyle.current)
            }
        },
        image = {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_astronaut))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
            )
        },
        message = {
            if (!loggedIn) {
                Text(
                    text = stringResource(id = R.string.home_empty_login),
                    style = MiuixTheme.textStyles.body1,
                    color = ExtendedTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        },
        actions = {
            if (!loggedIn) {
                Button(
                    onClick = {
                        navigator.navigate(LoginPageDestination)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.button_login), style = LocalTextStyle.current)
                }
            }
            if (canOpenExplore) {
                TextButton(
                    onClick = onOpenExplore,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.button_go_to_explore), style = LocalTextStyle.current)
                }
            }
        },
    )
}
