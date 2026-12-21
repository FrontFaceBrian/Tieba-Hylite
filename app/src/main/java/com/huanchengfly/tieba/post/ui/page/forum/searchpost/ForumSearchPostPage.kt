package com.huanchengfly.tieba.post.ui.page.forum.searchpost

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.SearchPostHistory
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchThreadList
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SearchHistoryList(
    searchHistories: ImmutableList<SearchPostHistory>,
    onSearchHistoryClick: (SearchPostHistory) -> Unit,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    onDelete: (SearchPostHistory) -> Unit = {},
    onClear: () -> Unit = {},
) {
    val hasItem = remember(searchHistories) {
        searchHistories.isNotEmpty()
    }
    val hasMore = remember(searchHistories) {
        searchHistories.size > 6
    }
    val showItem = remember(expanded, hasMore, searchHistories) {
        if (!expanded && hasMore) searchHistories.take(6) else searchHistories
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(id = R.string.title_search_history),
                modifier = Modifier
                    .weight(1f),
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface
            )
            if (hasItem) {
                Text(
                    text = stringResource(id = R.string.button_clear_all),
                    modifier = Modifier.debounceClickable(onClick = onClear),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
        FlowRow(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .animateContentSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            showItem.fastForEach { searchHistory ->
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(100))
                        .combinedClickable(
                            onClick = { onSearchHistoryClick(searchHistory) },
                            onLongClick = { onDelete(searchHistory) }
                        )
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = searchHistory.content,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (hasMore) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .debounceClickable(onClick = onToggleExpand)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) AppIcons.ExpandLessIcon else AppIcons.ExpandMoreIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = stringResource(
                            id = if (expanded) R.string.button_expand_less_history else R.string.button_expand_more_history
                        ),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
        if (!hasItem) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = R.string.tip_empty),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Destination
@Composable
fun ForumSearchPostPage(
    forumName: String,
    forumId: Long,
    navigator: DestinationsNavigator,
    // Phase 464: forum head-image seed, passed through
    // to the thread page; 0 = no seed.
    forumSeedColor: Long = 0L,
    viewModel: ForumSearchPostViewModel = pageViewModel<ForumSearchPostUiIntent, ForumSearchPostViewModel>(
        listOf(ForumSearchPostUiIntent.Init)
    ),
) {
    val context = LocalContext.current
    val currentKeyword by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::keyword,
        initial = ""
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::error,
        initial = null
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::data,
        initial = persistentListOf()
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::isLoadingMore,
        initial = false
    )
    val currentSortType by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::sortType,
        initial = ForumSearchPostSortType.NEWEST
    )
    val currentFilterType by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::filterType,
        initial = ForumSearchPostFilterType.ALL
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::hasMore,
        initial = true
    )
    val searchHistories by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::searchHistories,
        initial = persistentListOf()
    )

    val isEmpty by remember {
        derivedStateOf { data.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }
    val isKeywordEmpty by remember {
        derivedStateOf { currentKeyword.isEmpty() }
    }
    var inputKeyword by remember { mutableStateOf("") }

    LaunchedEffect(currentKeyword) {
        if (currentKeyword.isNotEmpty() && currentKeyword != inputKeyword) {
            inputKeyword = currentKeyword
        }
    }

    fun refresh() {
        viewModel.send(
            ForumSearchPostUiIntent.Refresh(
                currentKeyword,
                forumName,
                forumId,
                currentSortType,
                currentFilterType
            )
        )
    }

    val lazyListState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val sortTypeMapping = remember {
        mapOf(
            ForumSearchPostSortType.NEWEST to context.getString(R.string.title_search_post_sort_by_time),
            ForumSearchPostSortType.RELATIVE to context.getString(R.string.title_search_post_sort_by_relevant),
        )
    }
    val filterTypeMapping = remember {
        mapOf(
            ForumSearchPostFilterType.ALL to context.getString(R.string.title_search_filter_all),
            ForumSearchPostFilterType.ONLY_THREAD to context.getString(R.string.title_search_filter_only_thread),
        )
    }
    var expanded by remember { mutableStateOf(false) }

    // Phase 83: HyperOS 4 shell -- the solid top bar is gone;
    // a floating glass search row floats over a recorded
    // backdrop, same recipe as the other redone pages.
    val searchPageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val searchMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(searchPageBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(searchMiuixBackdrop)
    val searchTopClearance = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding() + 56.dp
    val searchGlassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val searchBlurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val searchLensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val searchLensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }

    // Phase 89: the glass search row sits in this outer Box as
    // the scaffold's sibling. Phase 83 recorded the content Box
    // that also contained the row, so the row sampled a layer
    // that contained itself: the RenderNode tree became cyclic
    // and the render thread died in unbounded prepareTreeImpl
    // recursion (native crash on page entry).
    // Phase 366: recording moved from the scaffold body to its
    // content Box so the scaffold popup host stays outside the
    // recorded subtree (audit item 8); the row is still a
    // sibling outside the recording.
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .miuixLayerBackdrop(searchMiuixBackdrop)
                .padding(paddingValues)
        ) {
            ProvideNavigator(navigator = navigator) {
                if (!isKeywordEmpty) {
                    StateScreen(
                        modifier = Modifier.fillMaxSize(),
                        isEmpty = isEmpty,
                        isError = isError,
                        isLoading = isRefreshing,
                        onReload = ::refresh,
                        errorScreen = {
                            error?.item?.let {
                                ErrorScreen(error = it)
                            }
                        }
                    ,
                    loadingScreen = { ThreadListSkeleton(topPadding = searchTopClearance + 52.dp) }) {
                        HyperPullRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = ::refresh,
                            modifier = Modifier
                                .fillMaxSize(),
                            topPadding = searchTopClearance + 52.dp
                        ) {
                            LoadMoreLayout(
                                isLoading = isLoadingMore,
                                onLoadMore = {
                                    viewModel.send(
                                        ForumSearchPostUiIntent.LoadMore(
                                            currentKeyword,
                                            forumName,
                                            forumId,
                                            currentPage,
                                            currentSortType,
                                            currentFilterType
                                        )
                                    )
                                },
                                loadEnd = !hasMore,
                                lazyListState = lazyListState,
                            ) {
                                SearchThreadList(
                                    data = data,
                                    lazyListState = lazyListState,
                                    onItemClick = {
                                        if (it.postInfo != null) {
                                            navigator.navigate(
                                                SubPostsPageDestination(
                                                    threadId = it.tid.toLong(),
                                                    subPostId = it.cid.toLong(),
                                                    loadFromSubPost = true
                                                )
                                            )
                                        } else if (it.mainPost != null) {
                                            navigator.navigate(
                                                ThreadPageDestination(
                                                    threadId = it.tid.toLong(),
                                                    postId = it.pid.toLong(),
                                                    scrollToReply = true,
                                                    forumSeedColor = forumSeedColor,
                                                )
                                            )
                                        } else {
                                            navigator.navigate(
                                                ThreadPageDestination(
                                                    threadId = it.tid.toLong(),
                                                    forumSeedColor = forumSeedColor
                                                )
                                            )
                                        }
                                    },
                                    onItemUserClick = {
                                        if(!it.userId.isNullOrEmpty())navigator.navigate(UserProfilePageDestination(
                                            it.userId.toLong()
                                        ))
                                    },
                                    onItemForumClick = {
                                        navigator.navigate(
                                            ForumPageDestination(
                                                it.forumName
                                            )
                                        )
                                    },
                                    onQuotePostClick = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                threadId = it.tid,
                                                postId = it.pid,
                                                scrollToReply = true,
                                                forumSeedColor = forumSeedColor
                                            )
                                        )
                                    },
                                    onMainPostClick = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                threadId = it.tid,
                                                scrollToReply = true,
                                                forumSeedColor = forumSeedColor
                                            )
                                        )
                                    },
                                    hideForum = true,
                                    searchKeyword = currentKeyword,
                                    contentPadding = PaddingValues(top = searchTopClearance + 52.dp),
                                )
                            }

                        }
                    }
                } else {
                    Box(modifier = Modifier.padding(top = searchTopClearance)) {
                    SearchHistoryList(
                        searchHistories = searchHistories,
                        onSearchHistoryClick = {
                            viewModel.send(
                                ForumSearchPostUiIntent.Refresh(
                                    it.content,
                                    forumName,
                                    forumId,
                                    currentSortType,
                                    currentFilterType
                                )
                            )
                        },
                        expanded = expanded,
                        onToggleExpand = { expanded = !expanded },
                        onDelete = {
                            viewModel.send(ForumSearchPostUiIntent.DeleteHistory(it.id))
                        },
                        onClear = {
                            viewModel.send(ForumSearchPostUiIntent.ClearHistory)
                        }
                    )
                    }
                }
            }
        }
    }
    // Phase 98: Miuix progressive blur edge under the
    // floating search row, like the other glass pages.
    ProgressiveBlurEdge(
        backdrop = searchMiuixBackdrop,
        isTop = true,
        height = searchTopClearance + if (!isKeywordEmpty) 52.dp else 0.dp,
        modifier = Modifier.align(Alignment.TopCenter),
    )
    // Phase 199: the sort & filter bar floats under the
    // search row as a real Miuix glass capsule (it was a
    // sticky in-list header wearing a static tint).
    if (!isKeywordEmpty) {
        ForumSearchSortFilterBar(
            sortTypeMapping = sortTypeMapping,
            currentSortType = currentSortType,
            filterTypeMapping = filterTypeMapping,
            currentFilterType = currentFilterType,
            backdrop = searchMiuixBackdrop,
            onSortSelected = { newSortType ->
                viewModel.send(
                    ForumSearchPostUiIntent.Refresh(
                        currentKeyword,
                        forumName,
                        forumId,
                        newSortType,
                        currentFilterType
                    )
                )
            },
            onFilterSelected = { newFilterType ->
                viewModel.send(
                    ForumSearchPostUiIntent.Refresh(
                        currentKeyword,
                        forumName,
                        forumId,
                        currentSortType,
                        newFilterType
                    )
                )
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = searchTopClearance + 4.dp),
        )
    }
    // Phase 83: floating glass search row -- a glass back
    // button and a glass search pill. Phase 89: the row moved
    // out of the recorded scaffold content (see the note at
    // the scaffold): it samples searchBackdrop and must stay
    // outside the recorded subtree.
    Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ForumSearchGlassButton(
                    backdrop = searchMiuixBackdrop,
                    onClick = { navigator.navigateUp() }
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowBackIcon,
                        contentDescription = stringResource(id = R.string.button_back),
                        tint = glassContentColor(),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = searchMiuixBackdrop,
                            shape = G2Capsule,
                        )
                ) {
                    SearchBox(
                        keyword = inputKeyword,
                        onKeywordChange = { inputKeyword = it },
                        modifier = Modifier.fillMaxSize(),
                        onKeywordSubmit = {
                            focusRequester.freeFocus()
                            keyboardController?.hide()
                            viewModel.send(
                                ForumSearchPostUiIntent.Refresh(
                                    it,
                                    forumName,
                                    forumId,
                                    currentSortType,
                                    currentFilterType
                                )
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(
                                    id = R.string.hint_search_in_ba,
                                    forumName
                                ),
                                style = MiuixTheme.textStyles.body2,
                                color = glassContentColor().copy(alpha = 0.55f)
                            )
                        },
                        prependIcon = {
                            Icon(
                                imageVector = AppIcons.SearchIcon,
                                contentDescription = null,
                                tint = glassContentColor().copy(alpha = 0.55f),
                            )
                        },
                        focusRequester = focusRequester,
                        shape = RectangleShape,
                        color = Color.Transparent,
                        contentColor = glassContentColor(),
                    )
                }
            }
    }
}

@Composable
private fun ForumSearchGlassButton(
    backdrop: MiuixLayerBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val blurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .debounceClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Phase 199: the forum search sort & filter bar as a
 * floating Miuix glass capsule. Until now it was a
 * sticky header inside the results list wearing a
 * static tint, because in-list content cannot sample
 * the page backdrop (the phase 89 self-reference
 * crash); as floating chrome it uses the real glass
 * recipe. The filter half is a sliding-selector
 * segmented capsule, the follow-list filter pattern.
 */
@Composable
private fun ForumSearchSortFilterBar(
    sortTypeMapping: Map<Int, String>,
    currentSortType: Int,
    filterTypeMapping: Map<Int, String>,
    currentFilterType: Int,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
    onSortSelected: (Int) -> Unit,
    onFilterSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .shadow(6.dp, G2Capsule)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        val menuState = rememberMenuState()
        val rotate by animateFloatAsState(
            targetValue = if (menuState.expanded) 180f else 0f,
            label = "ArrowIndicatorRotate"
        )
        ClickMenu(
            menuContent = {
                ListSinglePicker(
                    itemTitles = sortTypeMapping.values.toImmutableList(),
                    itemValues = sortTypeMapping.keys.toImmutableList(),
                    selectedPosition = sortTypeMapping.keys.indexOf(currentSortType),
                    onItemSelected = { _, _, newSortType, changed ->
                        if (changed) {
                            onSortSelected(newSortType)
                        }
                        dismiss()
                    }
                )
            },
            menuState = menuState,
            indication = LocalIndication.current
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sortTypeMapping[currentSortType] ?: "",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = AppIcons.ArrowDropDownIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(rotate)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        ForumSearchFilterSegments(
            filterTypeMapping = filterTypeMapping,
            currentFilterType = currentFilterType,
            onFilterSelected = onFilterSelected,
        )
    }
}

@Composable
private fun ForumSearchFilterSegments(
    filterTypeMapping: Map<Int, String>,
    currentFilterType: Int,
    onFilterSelected: (Int) -> Unit,
) {
    val entries = remember(filterTypeMapping) { filterTypeMapping.keys.toList() }
    val selectedIndex = entries.indexOf(currentFilterType).coerceAtLeast(0)
    val segmentWidth = 72.dp
    val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
    val fraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        label = "forumSearchFilterCapsule",
    )
    // The selector can be dragged between the two
    // filters, like the follow-list capsule (phase 191).
    val coroutineScope = rememberCoroutineScope()
    val dragFraction = remember { Animatable(0f) }
    val fractionState = rememberUpdatedState(fraction)
    val effectiveFraction = (fraction + dragFraction.value)
        .coerceIn(0f, (entries.size - 1).toFloat())
    Box(
        modifier = Modifier
            .height(32.dp)
            .pointerInput(entries.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = fractionState.value
                        val target = (current + dragFraction.value)
                            .roundToInt()
                            .coerceIn(0, entries.size - 1)
                        coroutineScope.launch {
                            launch {
                                dragFraction.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                            val targetFilter = entries[target]
                            if (targetFilter != currentFilterType) {
                                onFilterSelected(targetFilter)
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch { dragFraction.animateTo(0f) }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    val current = fractionState.value
                    val next = (dragFraction.value + dragAmount / segmentWidthPx)
                        .coerceIn(-current, (entries.size - 1) - current)
                    coroutineScope.launch { dragFraction.snapTo(next) }
                }
            }
            .padding(2.dp),
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset((effectiveFraction * segmentWidthPx).roundToInt(), 0)
                }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(G2Capsule)
                .background(ExtendedTheme.colors.primary),
        )
        Row {
            entries.forEach { type ->
                val isSelected = type == currentFilterType
                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .debounceClickable(onClick = {
                            if (!isSelected) {
                                onFilterSelected(type)
                            }
                        }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = filterTypeMapping[type] ?: "",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (isSelected) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                        color = if (isSelected) {
                            MiuixTheme.colorScheme.onPrimary
                        } else {
                            glassContentColor().copy(alpha = 0.6f)
                        },
                    )
                }
            }
        }
    }
}
