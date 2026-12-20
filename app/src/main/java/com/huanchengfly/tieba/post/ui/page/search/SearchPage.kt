package com.huanchengfly.tieba.post.ui.page.search

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.InputField as MiuixInputField
import top.yukonga.miuix.kmp.basic.SearchBar as MiuixSearchBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.SearchHistory
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.search.forum.SearchForumPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadSortType
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadUiEvent
import com.huanchengfly.tieba.post.ui.page.search.user.SearchUserPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.shadow
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchBox
import com.huanchengfly.tieba.post.ui.widgets.compose.TabClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TopAppBarContainer
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

@Immutable
data class SearchPageItem(
    val id: String,
    val text: @Composable (selected: Boolean) -> Unit,
    val content: @Composable () -> Unit,
    val supportSort: Boolean = false,
    val sortTypes: ImmutableMap<String, Int> = persistentMapOf(),
    val selectedSortType: () -> Int = { -1 },
    val onSelectedSortTypeChange: (Int) -> Unit = {},
)

@OptIn(ExperimentalFoundationApi::class, FlowPreview::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://search")
    ]
)
@Composable
fun SearchPage(
    navigator: DestinationsNavigator,
    viewModel: SearchViewModel = pageViewModel<SearchUiIntent, SearchViewModel>(
        listOf(SearchUiIntent.Init)
    ),
) {
    val context = LocalContext.current
    val searchHistories by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::searchHistories,
        initial = persistentListOf()
    )
    val keyword by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::keyword,
        initial = ""
    )

    val isKeywordEmpty by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::isKeywordEmpty,
        initial = true
    )
    val suggestions by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::suggestions,
        initial = persistentListOf()
    )

    val showSuggestions by remember {
        derivedStateOf { suggestions.isNotEmpty() }
    }

    var inputKeyword by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        snapshotFlow { inputKeyword }
            .debounce(500)
            .collect {
                viewModel.send(SearchUiIntent.KeywordInputChanged(it))
            }
    }

    LaunchedEffect(keyword) {
        if (keyword.isNotEmpty() && keyword != inputKeyword) {
            inputKeyword = keyword
        }
    }

    MyBackHandler(
        enabled = !isKeywordEmpty,
        currentScreen = SearchPageDestination
    ) {
        viewModel.send(SearchUiIntent.SubmitKeyword(""))
    }

    var expanded by remember { mutableStateOf(false) }

    val initialSortType = remember { SearchThreadSortType.SORT_TYPE_NEWEST }
    var searchThreadSortType by remember { mutableIntStateOf(initialSortType) }
    LaunchedEffect(searchThreadSortType) {
        emitGlobalEvent(SearchThreadUiEvent.SwitchSortType(searchThreadSortType))
    }
    viewModel.onEvent<SearchUiEvent.KeywordChanged> {
        inputKeyword = it.keyword
        if (it.keyword.isNotBlank()) emitGlobalEventSuspend(it)
    }

    // Phase 199: results lists run full height under
    // the floating search row and tab row; this is the
    // top inset their own content padding carries.
    val resultsTopPadding = glassTopClearance() + 52.dp
    val pages by remember {
        derivedStateOf {
            persistentListOf(
                SearchPageItem(
                    id = "forum",
                    text = { selected ->
                        Text(
                            text = stringResource(id = R.string.title_search_forum),
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    },
                    content = { SearchForumPage(keyword = keyword, topPadding = resultsTopPadding) }
                ),
                SearchPageItem(
                    id = "thread",
                    text = { selected ->
                        Text(
                            text = stringResource(id = R.string.title_search_thread),
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    },
                    content = {
                        SearchThreadPage(
                            keyword = keyword,
                            initialSortType = initialSortType,
                            topPadding = resultsTopPadding
                        )
                    },
                    supportSort = true,
                    sortTypes = persistentMapOf(
                        context.getString(R.string.title_search_order_new) to SearchThreadSortType.SORT_TYPE_NEWEST,
                        context.getString(R.string.title_search_order_old) to SearchThreadSortType.SORT_TYPE_OLDEST,
                        context.getString(R.string.title_search_order_relevant) to SearchThreadSortType.SORT_TYPE_RELATIVE,
                    ),
                    selectedSortType = { searchThreadSortType },
                    onSelectedSortTypeChange = { searchThreadSortType = it }
                ),
                SearchPageItem(
                    id = "user",
                    text = { selected ->
                        Text(
                            text = stringResource(id = R.string.title_search_user),
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    },
                    content = { SearchUserPage(keyword = keyword, topPadding = resultsTopPadding) }
                ),
            )
        }
    }
    val pagerState = rememberPagerState { pages.size }
    // HyperOS 4 shell (phase 7): Miuix search header — a back icon button
    // beside a real Miuix SearchBar. The bar starts collapsed and expands
    // immediately, which makes the InputField request focus and raise
    // the keyboard, like the old page did. Results stay in the page body
    // (the SearchBar's own expanded content is intentionally empty).
    // Phase 97: the Miuix SearchBar header is replaced by a
    // floating glass search row (forum-search pattern); focus is
    // requested on open so the keyboard comes up like before.
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Phase 97: HyperOS chrome -- the page records dual
    // backdrops on its content; the glass search row and the
    // tab capsule float as siblings outside the recorded subtree
    // (phase 89 self-sampling rule). Phase 366: recording moved
    // off the scaffold body (popup host outside, audit 8).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val searchGlassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val searchBlurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val searchLensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val searchLensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { paddingValues ->
        Box(modifier = Modifier
            .fillMaxSize()
            .glassRecord(dualBackdrops)
            .padding(paddingValues)
            .padding(top = if (!isKeywordEmpty) 0.dp else topClearance)) {
            if (!isKeywordEmpty) {
                ProvideNavigator(navigator = navigator) {
                    LazyLoadHorizontalPager(
                        state = pagerState,
                        key = { pages[it].id },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        pages[it].content()
                    }
                }
            } else {
                if (showSuggestions) {
                    SearchSuggestionList(
                        suggestions = suggestions,
                        onItemClick = {
                            inputKeyword = it
                            viewModel.send(SearchUiIntent.SubmitKeyword(it))
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Container {
                            SearchHistoryList(
                                searchHistories = searchHistories,
                                onSearchHistoryClick = {
                                    inputKeyword = it.content
                                    viewModel.send(SearchUiIntent.SubmitKeyword(it.content))
                                },
                                expanded = expanded,
                                onToggleExpand = { expanded = !expanded },
                                onDelete = { viewModel.send(SearchUiIntent.DeleteSearchHistory(it.id)) },
                                onClear = { viewModel.send(SearchUiIntent.ClearSearchHistory) }
                            )
                        }
                    }
                }
            }
        }
    }
        // Phase 416: stock GlassTopAppBar (373 wrapper);
        // its progressiveBlur band replaces the separate
        // ProgressiveBlurEdge. Material pinned (379 pattern)
        // because the search row is always visible. The bar
        // stays a sibling of the recorded content (366), and
        // the tab capsule rides bottomContent like the
        // follow-list tabs (378).
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = "",
            onBack = null,
            expandable = false,
            alwaysShowMaterial = true,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassTopBarIconButton(
                        onClick = {
                            if (isKeywordEmpty) {
                                navigator.navigateUp()
                            } else {
                                viewModel.send(SearchUiIntent.SubmitKeyword(""))
                            }
                        },
                        icon = AppIcons.ArrowBackIcon,
                        contentDescription = stringResource(
                            id = R.string.button_back
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .shadow(6.dp, G2Capsule, clip = false)
                            .clip(G2Capsule)
                            .miuixRecipeGlass(
                                backdrop = dualBackdrops.miuix,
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
                                viewModel.send(SearchUiIntent.SubmitKeyword(it))
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.hint_search),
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
            },
            bottomContent = {
                if (!isKeywordEmpty) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SearchTabCapsule(
                            pagerState = pagerState,
                            pages = pages,
                            backdrop = dualBackdrops.miuix
                        )
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchSuggestionList(
    suggestions: ImmutableList<String>,
    onItemClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth()
    ) {
        items(
            items = suggestions,
            key = { it }
        ) {
            Container(
                modifier = Modifier.animateItem()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .debounceClickable(onClick =  {
                            onItemClick(it)
                        })
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.SearchIcon,
                        contentDescription = stringResource(id = R.string.desc_search_sug, it),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )

                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.body2,
                        modifier = Modifier.weight(1f),
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview("SearchSuggestionList", backgroundColor = 0xFFFFFFFF)
@Composable
private fun SearchSuggestionListPreview() {
    TiebaLiteTheme {
        Box(
            modifier = Modifier.background(ExtendedTheme.colors.topBar)
        ) {
            SearchSuggestionList(
                suggestions = persistentListOf("1", "2", "3"),
                onItemClick = {}
            )
        }
    }
}

@Composable
private fun ColumnScope.SearchTabCapsule(
    pagerState: PagerState,
    pages: ImmutableList<SearchPageItem>,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
) {
    val coroutineScope = rememberCoroutineScope()
    val segmentWidth = 76.dp
    val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
    // The selector rides the pager (page + swipe offset),
    // and can also be dragged, like the follow-list
    // capsule (phase 191).
    val fraction = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val dragFraction = remember { Animatable(0f) }
    val fractionState = rememberUpdatedState(fraction)
    val effectiveFraction = (fraction + dragFraction.value)
        .coerceIn(0f, (pages.size - 1).toFloat())
    Box(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .shadow(6.dp, G2Capsule)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .pointerInput(pages.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = fractionState.value
                        val target = (current + dragFraction.value)
                            .roundToInt()
                            .coerceIn(0, pages.size - 1)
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
                            if (target != pagerState.currentPage) {
                                pagerState.animateScrollToPage(target)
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
                        .coerceIn(-current, (pages.size - 1) - current)
                    coroutineScope.launch { dragFraction.snapTo(next) }
                }
            }
            .padding(2.dp)
            .height(36.dp),
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset((effectiveFraction * segmentWidthPx).roundToInt(), 0)
                }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(G2Capsule)
                .background(MiuixTheme.colorScheme.primary),
        )
        Row {
            pages.fastForEachIndexed { index, item ->
                val selected = pagerState.currentPage == index
                val segmentContent: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .width(segmentWidth)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        item.text(selected)
                    }
                }
                if (item.supportSort) {
                    val menuState = rememberMenuState()
                    ClickMenu(
                        menuContent = {
                            ListSinglePicker(
                                itemTitles = item.sortTypes.keys.toImmutableList(),
                                itemValues = item.sortTypes.values.toImmutableList(),
                                selectedPosition = item.sortTypes.values.indexOf(item.selectedSortType()),
                                onItemSelected = { _, _, value, changed ->
                                    if (changed) {
                                        item.onSelectedSortTypeChange(value)
                                    }
                                    dismiss()
                                }
                            )
                        },
                        menuState = menuState,
                        indication = null,
                    ) {
                        Box(
                            modifier = Modifier.debounceClickable(onClick = {
                                if (selected) {
                                    menuState.toggle()
                                } else {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                            }),
                        ) {
                            segmentContent()
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.debounceClickable(onClick = {
                            if (!selected) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        }),
                    ) {
                        segmentContent()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SearchHistoryList(
    searchHistories: ImmutableList<SearchHistory>,
    onSearchHistoryClick: (SearchHistory) -> Unit,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    onDelete: (SearchHistory) -> Unit = {},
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

@Composable
private fun SearchTopBar(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    onKeywordSubmit: (String) -> Unit = {},
    onBack: () -> Unit = {},
) {
    SearchBox(
        keyword = keyword,
        onKeywordChange = onKeywordChange,
        modifier = Modifier.fillMaxSize(),
        onKeywordSubmit = onKeywordSubmit,
        placeholder = {
            Text(
                text = stringResource(id = R.string.hint_search),
                style = MiuixTheme.textStyles.body2,
                // Material ContentAlpha.medium was 0.6f.
                color = ExtendedTheme.colors.onTopBarSurface.copy(alpha = 0.6f)
            )
        },
        prependIcon = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100))
                    .debounceClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.ArrowBackIcon,
                    contentDescription = stringResource(id = R.string.button_back)
                )
            }
        },
        shape = RoundedCornerShape(6.dp)
    )
}

@Preview("SearchBox")
@Composable
fun PreviewSearchBox() {
    var keyword by remember { mutableStateOf("") }
    TiebaLiteTheme {
        Box(
            modifier = Modifier
                .height(64.dp)
                .background(ExtendedTheme.colors.topBar)
                .padding(vertical = 8.dp, horizontal = 16.dp)
        ) {
            SearchTopBar(
                keyword = keyword,
                onKeywordChange = { keyword = it }
            )
        }
    }
}

@Preview("SearchHistoryList")
@Composable
fun PreviewSearchHistoryList() {
    TiebaLiteTheme {
        var expanded by remember { mutableStateOf(false) }
        Box(modifier = Modifier.background(ExtendedTheme.colors.background)) {
            SearchHistoryList(
                searchHistories = (0..20).map {
                    SearchHistory(content = if (it % 2 == 0) "记录$it" else "搜索记录$it")
                }.toImmutableList(),
                onSearchHistoryClick = {},
                expanded = expanded,
                onToggleExpand = { expanded = !expanded },
            )
        }
    }
}