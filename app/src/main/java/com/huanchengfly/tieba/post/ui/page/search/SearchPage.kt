package com.huanchengfly.tieba.post.ui.page.search

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.SearchGlassOverlay
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.search.forum.SearchForumPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadSortType
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadUiEvent
import com.huanchengfly.tieba.post.ui.page.search.user.SearchUserPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchBox
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class SearchPageItem(
    val id: String,
    val titleRes: Int,
    val content: @Composable () -> Unit,
    val supportSort: Boolean = false,
    val sortTypes: ImmutableMap<String, Int> = persistentMapOf(),
    val selectedSortType: () -> Int = { -1 },
    val onSelectedSortTypeChange: (Int) -> Unit = {},
)

@OptIn(ExperimentalFoundationApi::class, FlowPreview::class)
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

    // Phase 457: stock Miuix GlassSearchOverlay replaces the
    // self-built glass search row + GlassTopAppBar shell. The
    // overlay owns the search pill, cancel button, focus/keyboard
    // and the 400ms expand/collapse animation; it clears the
    // query whenever `expanded` flips, so it stays expanded for
    // the page's whole life and only collapses on the way out.
    var overlayExpanded by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    // Phase 772: rapid exit + re-enter can resurrect this
    // same entry (object route, still leaving) with
    // closing=true / overlayExpanded=false, which renders
    // a blank page. If the entry becomes RESUMED again
    // while closing, it is back on top: reset to the
    // expanded state. Idempotent -- a normal first entry
    // has closing=false and this is a no-op.
    val closingForResume = rememberUpdatedState(closing)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                closingForResume.value
            ) {
                closing = false
                overlayExpanded = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(Unit) { overlayExpanded = true }
    LaunchedEffect(closing) {
        if (closing) {
            // Phase 474: the stock 400ms collapse easing has
            // already faded the overlay to ~7% by 200ms; waiting
            // the full 420ms left a near-blank page, then the
            // no-animation pop flashed the previous page in.
            // Pop at 200ms so the root 200ms crossfade overlaps
            // the collapse tail instead.
            delay(200)
            navigator.navigateUp()
        }
    }
    // Phase 465: the published Miuix 0.9.5-rc06
    // GlassSearchOverlay has no hoisted queryState parameter
    // (that landed on main after rc06); the query is internal
    // and only handed to the content lambda. Mirror it here
    // for submit/suggestions. The pill text therefore cannot
    // be filled programmatically (history/suggestion taps
    // submit directly) and clearing it recreates the overlay
    // via overlayResetKey below.
    var overlayQuery by remember { mutableStateOf("") }
    var overlayResetKey by remember { mutableIntStateOf(0) }
    var lastSubmitted by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    fun submitKeyword(raw: String) {
        val target = raw.trim()
        if (target.isEmpty() || target == lastSubmitted) return
        // Phase 614: history/suggestion taps submit here
        // directly and never went through the overlay's
        // submit() (search button / IME Done), which is
        // the only path that hid the keyboard -- the pill
        // kept focus and the IME stayed up over the
        // results. Hide here so every submit path drops
        // it; the imeVisible effect below then re-enters
        // with overlayQuery == target and the guard above
        // dedupes it.
        keyboardController?.hide()
        lastSubmitted = target
        overlayQuery = target
        viewModel.send(SearchUiIntent.SubmitKeyword(target))
    }

    LaunchedEffect(overlayQuery) {
        delay(500)
        viewModel.send(SearchUiIntent.KeywordInputChanged(overlayQuery))
    }

    // The stock overlay has no submit callback (its Done IME
    // action only hides the keyboard), so a keyboard hide with a
    // fresh query is the submit gesture, like pressing search.
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            if (!closing) submitKeyword(overlayQuery)
        }
    }

    var expanded by remember { mutableStateOf(false) }

    val initialSortType = remember { SearchThreadSortType.SORT_TYPE_NEWEST }
    var searchThreadSortType by remember { mutableIntStateOf(initialSortType) }
    LaunchedEffect(searchThreadSortType) {
        emitGlobalEvent(SearchThreadUiEvent.SwitchSortType(searchThreadSortType))
    }
    viewModel.onEvent<SearchUiEvent.KeywordChanged> {
        if (it.keyword.isNotBlank()) emitGlobalEventSuspend(it)
    }

    // Phase 457: the overlay search pill sits at status bar +
    // 4dp + 44dp; the segmented tabs float just under it and the
    // result lists keep running full height underneath both.
    // Phase 720: systemBars, not statusBars -- see
    // SearchGlassOverlay (small-window caption bar).
    val statusTop = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val contentTopPadding = statusTop + 52.dp
    val resultsTopPadding = statusTop + 108.dp
    val pages by remember {
        derivedStateOf {
            persistentListOf(
                SearchPageItem(
                    id = "forum",
                    titleRes = R.string.title_search_forum,
                    content = { SearchForumPage(keyword = keyword, topPadding = resultsTopPadding) }
                ),
                SearchPageItem(
                    id = "thread",
                    titleRes = R.string.title_search_thread,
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
                    titleRes = R.string.title_search_user,
                    content = { SearchUserPage(keyword = keyword, topPadding = resultsTopPadding) }
                ),
            )
        }
    }
    val pagerState = rememberPagerState { pages.size }
    // Phase 97/366: the page records its content so the tabs
    // and morph menus sample it; both float as siblings
    // outside the recorded subtree (phase 89 self-sampling rule).
    // The overlay records its own content for the search pill.
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val performanceMode = rememberGlassPerformanceMode()
    key(overlayResetKey) {
    // Phase 612: SearchGlassOverlay is the rc06 overlay
    // forked in ui/common with the search icon moved to
    // the pill's right end as a tappable search button
    // (stock icon is left/decorative, no submit callback);
    // enter and keyboard-hide submit paths unchanged.
    SearchGlassOverlay(
        expanded = overlayExpanded,
        onDismissRequest = {
            if (!isKeywordEmpty) {
                // Back/cancel from results returns to history,
                // like the old back button; a second one leaves.
                // rc06 cannot clear the pill text from outside,
                // so recreate the overlay with a fresh query.
                lastSubmitted = ""
                overlayQuery = ""
                overlayResetKey++
                viewModel.send(SearchUiIntent.SubmitKeyword(""))
            } else if (!closing) {
                closing = true
                overlayExpanded = false
            }
        },
        onSearch = { submitKeyword(it) },
        label = stringResource(id = R.string.hint_search),
        blurEnabled = !performanceMode,
        modifier = Modifier.onPreviewKeyEvent {
            if ((it.key == Key.Enter || it.key == Key.NumPadEnter) &&
                it.type == KeyEventType.KeyUp
            ) {
                submitKeyword(overlayQuery)
                true
            } else {
                false
            }
        },
    ) { query ->
        LaunchedEffect(query) {
            overlayQuery = query
            // Phase 612: editing away from the submitted
            // keyword re-arms submit, so retyping the same
            // keyword and tapping the search button (or
            // enter) searches again instead of hitting
            // the lastSubmitted dedupe guard.
            if (query.trim() != lastSubmitted) lastSubmitted = ""
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
                    .padding(top = if (!isKeywordEmpty) 0.dp else contentTopPadding)
            ) {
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
                                submitKeyword(it)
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
                                        submitKeyword(it.content)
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
            if (!isKeywordEmpty) {
                SearchSegmentedTabs(
                    pagerState = pagerState,
                    pages = pages,
                    backdrop = dualBackdrops.miuix,
                    performanceMode = performanceMode,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = contentTopPadding + 4.dp),
                )
            }
        }
    }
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
private fun SearchSegmentedTabs(
    pagerState: PagerState,
    pages: ImmutableList<SearchPageItem>,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
    performanceMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val sortPageIndex = pages.indexOfFirst { it.supportSort }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        // Phase 458: stock Miuix segmented tabs replace the
        // self-built capsule, matching history/block-list
        // (phases 450/451). The pager stays swipeable; the
        // stock indicator springs over once a swipe passes
        // halfway instead of tracking the finger per frame.
        val tabSwitchHaptic = rememberTabSwitchHaptic()
        GlassSegmentedTabRow(
            tabs = pages.map { stringResource(id = it.titleRes) },
            selectedIndex = pagerState.currentPage,
            onSelect = { page ->
                if (page != pagerState.currentPage) {
                    tabSwitchHaptic()
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(page)
                    }
                }
            },
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            surfaceAlpha = if (performanceMode) 0f else 1f,
            // Phase 459: themed indicator (stock default is a
            // near-grey 13%/6% tint); selected label unchanged.
            indicatorColor = segmentedIndicatorColor(),
            // Phase 460: no material colour layers --
            // the stock puredThinGlass layers (plus the
            // top bar's actionBarMask underlay inside
            // bottomContent) flattened the sampled
            // content into a solid-looking track; null
            // keeps only the style blur so content
            // scrolling under the track stays visible.
            material = null,
            shadow = if (performanceMode) {
                null
            } else {
                GlassShadows.Float
            },
        )
        if (sortPageIndex >= 0 && pagerState.currentPage == sortPageIndex) {
            val sortPage = pages[sortPageIndex]
            // The stock row has no re-tap hook, so a transparent
            // anchor over the selected sort segment keeps the
            // old re-tap-to-sort menu. It mirrors the stock
            // geometry (3dp track padding, 8dp gaps); dragging
            // the indicator still works from the other segments
            // and by swiping the pager.
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pages.fastForEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        if (index == sortPageIndex) {
                            ClickMenu(
                                menuContent = {
                                    ListSinglePicker(
                                        itemTitles = sortPage.sortTypes.keys.toImmutableList(),
                                        itemValues = sortPage.sortTypes.values.toImmutableList(),
                                        selectedPosition = sortPage.sortTypes.values.indexOf(
                                            sortPage.selectedSortType()
                                        ),
                                        onItemSelected = { _, _, value, changed ->
                                            if (changed) {
                                                sortPage.onSelectedSortTypeChange(value)
                                            }
                                            dismiss()
                                        }
                                    )
                                },
                                indication = null,
                            ) {
                                Box(modifier = Modifier.fillMaxSize())
                            }
                        }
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