package com.huanchengfly.tieba.post.ui.page.forum.searchpost

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.SearchPostHistory
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.SeedColorThemeOverride
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchThreadList
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.draw.shadow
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.common.SearchGlassOverlay
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadListSkeleton
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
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
@Composable
fun ForumSearchPostPage(
    forumName: String,
    forumId: Long,
    navigator: DestinationsNavigator,
    // Phase 464: forum head-image seed, passed through
    // to the thread page; 0 = no seed. Phase 551: the
    // search page itself now follows it too.
    forumSeedColor: Long = 0L,
    viewModel: ForumSearchPostViewModel = pageViewModel<ForumSearchPostUiIntent, ForumSearchPostViewModel>(
        listOf(ForumSearchPostUiIntent.Init)
    ),
) {
    // Phase 551: same route as the thread page (464) --
    // read the personalization switch read-only (359
    // lesson) and re-seed this page's subtree; switch
    // off or no seed keeps the app theme. The seed is
    // still passed through to opened threads below.
    val context = LocalContext.current
    val forumThemeFromHeadImage by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                "forum_theme_from_head_image"
            ),
            defaultValue = false,
        )
    val seed = if (forumThemeFromHeadImage && forumSeedColor != 0L) {
        Color(forumSeedColor.toInt())
    } else {
        null
    }
    SeedColorThemeOverride(seed = seed) {
        ForumSearchPostContent(
            forumName = forumName,
            forumId = forumId,
            navigator = navigator,
            forumSeedColor = forumSeedColor,
            viewModel = viewModel,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ForumSearchPostContent(
    forumName: String,
    forumId: Long,
    navigator: DestinationsNavigator,
    forumSeedColor: Long,
    viewModel: ForumSearchPostViewModel,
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
    // Phase 470: stock Miuix GlassSearchOverlay, same as the
    // global search page (457/465). The overlay owns the
    // search pill, cancel button, focus/keyboard and the
    // 400ms expand/collapse animation; it clears the query
    // whenever `expanded` flips, so it stays expanded for
    // the page's whole life and only collapses on the way
    // out. The published rc06 overlay has no hoisted
    // queryState (that landed on main after rc06); the
    // query is internal and only handed to the content
    // lambda, mirrored here for submit. The pill text
    // therefore cannot be filled programmatically (history
    // taps submit directly) and clearing it recreates the
    // overlay via overlayResetKey below.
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
    // Phase 528: expand after a 250ms delay, back to
    // phase 500. The collapsed overlay composes
    // nothing at all (rc06 returns early while
    // inactive), so the entry plays as two steps: the
    // forum page fades out over a blank page, then the
    // search pill and content fade in 250ms later.
    // Phase 518 removed the delay entirely to match
    // global search and phase 520 tried 100ms as a
    // compromise, but the keyboard flash (pops up a
    // little, then dismissed) came back on device
    // both times: this page is entered from the heavy
    // forum page (head image, lists, backdrop
    // recording), whose transition churn steals the
    // overlay's early focus request -- global search
    // is entered from the light home page and never
    // hits it. 250ms lands the focus/keyboard request
    // after the root 200ms fade-out, which is what
    // phase 500 proved stable; the user accepted the
    // two-step entry over the flashing keyboard. The
    // safety net below stays as the backstop.
    LaunchedEffect(Unit) {
        delay(250)
        overlayExpanded = true
    }
    LaunchedEffect(closing) {
        if (closing) {
            // Phase 474: same as global search -- pop at 200ms
            // (overlay already ~7% opaque) so the root 200ms
            // crossfade overlaps the collapse tail; waiting
            // 420ms left a near-blank page, then flashed.
            delay(200)
            navigator.navigateUp()
        }
    }
    var overlayQuery by remember { mutableStateOf("") }
    var overlayResetKey by remember { mutableIntStateOf(0) }
    var lastSubmitted by remember { mutableStateOf("") }
    // Cancel/back from results returns to history first
    // (the global search behaviour); the view model has no
    // clear-keyword intent, so history visibility is local.
    var historyVisible by remember { mutableStateOf(false) }
    val showResults = !isKeywordEmpty && !historyVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    fun submitKeyword(raw: String) {
        val target = raw.trim()
        if (target.isEmpty() || target == lastSubmitted) return
        // Phase 614: history taps submit here directly
        // and never went through the overlay's submit()
        // (search button / IME Done), which is the only
        // path that hid the keyboard -- the pill kept
        // focus and the IME stayed up over the results.
        // Hide here so every submit path drops it; the
        // imeVisible effect below then re-enters with
        // overlayQuery == target and the guard above
        // dedupes it.
        keyboardController?.hide()
        lastSubmitted = target
        overlayQuery = target
        historyVisible = false
        viewModel.send(
            ForumSearchPostUiIntent.Refresh(
                target,
                forumName,
                forumId,
                currentSortType,
                currentFilterType
            )
        )
    }

    // The stock overlay has no submit callback (its Done IME
    // action only hides the keyboard), so a keyboard hide
    // with a fresh query is the submit gesture.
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

    // Phase 500 safety net (kept by 518/520/528): if
    // the IME still is not up once the expand
    // animation has settled (250ms delay + 400ms
    // expand; 750ms from entry leaves it finished),
    // show it once
    // more -- the pill keeps focus through the churn,
    // so a plain show()
    // is enough. Keyed on overlayResetKey so the
    // results-cancel recreate gets the same net.
    // Skipped when closing or when results are already
    // showing (the user submitted and dismissed the
    // keyboard on purpose); a stable keyboard makes this
    // a no-op. Phase 614: also skipped once anything
    // has been submitted -- a history tap inside the
    // 750ms window now hides the keyboard itself, and
    // the keyword state may not have landed yet, so
    // showResults alone would let the net re-raise it.
    val imeVisibleNow = rememberUpdatedState(imeVisible)
    val overlayExpandedNow = rememberUpdatedState(overlayExpanded)
    val closingNow = rememberUpdatedState(closing)
    val showResultsNow = rememberUpdatedState(showResults)
    val lastSubmittedNow = rememberUpdatedState(lastSubmitted)
    LaunchedEffect(overlayResetKey) {
        delay(750)
        if (overlayExpandedNow.value && !closingNow.value &&
            !showResultsNow.value && !imeVisibleNow.value &&
            lastSubmittedNow.value.isEmpty()
        ) {
            keyboardController?.show()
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

    // Phase 83: the page records its content so the sort &
    // filter capsule and morph menus sample it; both float
    // outside the recorded subtree. Phase 470: the overlay
    // records its own content for the search pill. The pill
    // sits at status bar + 4dp + 44dp, so content keeps a
    // status bar + 52dp top clearance, like global search.
    val searchPageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val searchMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(searchPageBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(searchMiuixBackdrop)
    // Phase 720: systemBars, not statusBars (701/713/
    // 715 missed search) -- see SearchGlassOverlay.
    val searchTopClearance = WindowInsets.systemBars.asPaddingValues()
        .calculateTopPadding() + 52.dp
    val performanceMode = rememberGlassPerformanceMode()

    // Phase 366: recording sits on the scaffold content Box
    // so the scaffold popup host stays outside the recorded
    // subtree (audit item 8); the sort & filter capsule is a
    // sibling outside the recording (phase 89 self-sampling
    // rule).
    Box(modifier = Modifier.fillMaxSize()) {
    // Phase 606: no black flash on entry. The 528 delay
    // keeps the overlay collapsed for 250ms and a collapsed
    // overlay composes nothing at all, while the forum page
    // fades out over 200ms (474) -- so for a beat the only
    // thing on screen was the root background, pure black
    // in dark mode (user screenshot). The keyboard timing
    // cannot move (518/520), so paint what the overlay
    // will show -- its own surface fill plus the history
    // list at the same clearance -- underneath from the
    // first frame: the forum page crossfades onto the
    // history, then the pill fades in over identical
    // content. Dropped once results show or closing
    // starts; both happen under the opaque overlay, so
    // the removal is invisible, and the collapse still
    // reveals the forum page as before.
    if (!closing && !showResults) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            Box(modifier = Modifier.padding(top = searchTopClearance)) {
                SearchHistoryList(
                    searchHistories = searchHistories,
                    onSearchHistoryClick = {
                        submitKeyword(it.content)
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
    key(overlayResetKey) {
    // Phase 612: SearchGlassOverlay is the rc06 overlay
    // forked in ui/common with the search icon moved to
    // the pill's right end as a tappable search button
    // (stock icon is left/decorative, no submit callback);
    // enter and keyboard-hide submit paths unchanged.
    SearchGlassOverlay(
        expanded = overlayExpanded,
        onDismissRequest = {
            if (showResults) {
                // Back/cancel from results returns to history;
                // a second one leaves. rc06 cannot clear the
                // pill text from outside, so recreate the
                // overlay with a fresh query.
                lastSubmitted = ""
                overlayQuery = ""
                historyVisible = true
                overlayResetKey++
            } else if (!closing) {
                closing = true
                overlayExpanded = false
            }
        },
        onSearch = { submitKeyword(it) },
        label = stringResource(
            id = R.string.hint_search_in_ba,
            forumName
        ),
        blurEnabled = !performanceMode,
        // Phase 614: a history tap inside the 250ms
        // entry delay submits before the overlay
        // expands; don't let the expand effect raise
        // the keyboard over those results.
        autoShowKeyboard = lastSubmitted.isEmpty(),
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
                if (showResults) {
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
                                // Phase 802: one builder for the
                                // bound expansion source and the
                                // click (766) -- the three item
                                // shapes push three different
                                // routes, all marked forum-search.
                                // Inner quote/main-post clicks
                                // below stay unmarked and slide.
                                val forumSearchRoute =
                                    { item: com.huanchengfly.tieba.post.api.models.SearchThreadBean.ThreadInfoBean ->
                                        item.tid.toLongOrNull()?.let { threadId ->
                                            if (item.postInfo != null) {
                                                SubPostsPageDestination(
                                                    threadId = threadId,
                                                    subPostId = item.cid.toLongOrNull() ?: 0L,
                                                    loadFromSubPost = true,
                                                    expandSource = "forum-search",
                                                )
                                            } else if (item.mainPost != null) {
                                                ThreadPageDestination(
                                                    threadId = threadId,
                                                    postId = item.pid.toLongOrNull() ?: 0L,
                                                    scrollToReply = true,
                                                    forumSeedColor = forumSeedColor,
                                                    expandSource = "forum-search",
                                                )
                                            } else {
                                                ThreadPageDestination(
                                                    threadId = threadId,
                                                    forumSeedColor = forumSeedColor,
                                                    expandSource = "forum-search",
                                                )
                                            }
                                        }
                                    }
                                SearchThreadList(
                                    data = data,
                                    lazyListState = lazyListState,
                                    onItemClick = {
                                        forumSearchRoute(it)?.let { route ->
                                            navigator.navigate(route)
                                        }
                                    },
                                    expandSource = "forum-search",
                                    expandRoute = forumSearchRoute,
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
                            submitKeyword(it.content)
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
    // Phase 199: the sort & filter bar floats under the
    // search pill as a real Miuix glass capsule (it was a
    // sticky in-list header wearing a static tint).
    if (showResults) {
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
    }
    }
    }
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
