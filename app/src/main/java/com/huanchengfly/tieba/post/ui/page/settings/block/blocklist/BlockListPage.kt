package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import com.huanchengfly.tieba.post.toastShort
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.state.ToggleableState
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eygraber.compose.placeholder.placeholder
import com.google.gson.reflect.TypeToken
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultEmptyScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.GsonUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination
@Composable
fun BlockListPage(
    viewModel: BlockListViewModel = pageViewModel<BlockListUiIntent, BlockListViewModel>(
        listOf(BlockListUiIntent.Load)
    ),
    navigator: DestinationsNavigator,
) {
    var addBlockCategory by remember { mutableStateOf(Block.CATEGORY_BLACK_LIST) }
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    // Phase 392: dialogs sample the page recording for true
    // glass (364 scheme, as settings); the panel is drawn by
    // the root host outside the recording subtree (362/366),
    // so no self-sampling. Inner pages may override.
    ProvideDialogBackdrop(dualBackdrops.miuix) {
    val dialogState = rememberDialogState()
    var isRegex by remember { mutableStateOf(false) } // 记录是否为正则
    PromptDialog(
        onConfirm = {
            viewModel.send(
                BlockListUiIntent.Add(
                    category = addBlockCategory,
                    keywords =  if (isRegex) listOf(it) else it.split(" "), // 避免正则中的空格导致正则失效
                    isRegex = isRegex // 传递正则状态
                )
            )
            isRegex = false // 重置
        },
        dialogState = dialogState,
        title = {
            Text(
                text = if (addBlockCategory == Block.CATEGORY_WHITE_LIST) stringResource(id = R.string.title_add_white)
                else stringResource(id = R.string.title_add_black),
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold
                ),
            )
        }
    ) {
        Column {
            Text(text = stringResource(id = R.string.tip_add_block), style = MiuixTheme.textStyles.body1)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    state = if (isRegex) ToggleableState.On else ToggleableState.Off,
                    onClick = { isRegex = !isRegex }
                )
                Text(text = "作为正则表达式", style = MiuixTheme.textStyles.body1)
            }
        }
    }

    val context = LocalContext.current
    val pagerState = rememberPagerState { 2 }
    val coroutineScope = rememberCoroutineScope()
    val blackList by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::blackList,
        initial = emptyList()
    )
    val whiteList by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::whiteList,
        initial = emptyList()
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::isLoading,
        initial = false
    )
    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val topClearance = glassTopClearance()
    // Phase 378: stock GlassTopAppBar (batch 2). Each tab
    // keeps its own scroll behavior so the bar's collapse
    // follows whichever tab is in front; the glass tab band
    // is pinned in the bar's bottomContent.
    val blackListState = rememberLazyListState()
    val whiteListState = rememberLazyListState()
    val blackScrollBehavior = rememberGlassTopBarScrollBehavior()
    val whiteScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 451: 关闭模糊 -- as phase 450 on the history
    // page, the stock tab row takes a non-null backdrop
    // and falls back to it when the bar's own backdrop is
    // null (performance mode), so gate the material here:
    // surfaceAlpha 0 keeps the resting track fill and
    // disables the glass layer, shadow goes with it.
    val performanceMode = rememberGlassPerformanceMode()
    InsertionSnapEffect(blackListState)
    InsertionSnapEffect(whiteListState)
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { paddingValues ->
        viewModel.onEvent<BlockListUiEvent.Success> {
            AppToast.showSnackbar(
                when (it) {
                    is BlockListUiEvent.Success.Add -> context.getString(R.string.toast_add_success)
                    is BlockListUiEvent.Success.Delete -> context.getString(R.string.toast_delete_success)
                }
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .glassRecord(dualBackdrops),
            key = { it },
            // Phase 369: no pager contentPadding -- it inset
            // the page viewport below the chrome and cards
            // hard-clipped at that edge instead of sliding
            // under the glass. Clearance lives in each
            // list's own contentPadding (true full-height).
            verticalAlignment = Alignment.Top
        ) { position ->
            val items by remember {
                derivedStateOf {
                    if (position == 0) blackList else whiteList
                }
            }
            // Phase 452: empty (and loading) pages scroll
            // like every other page. All three states share
            // the tab's list state, the bar's nested-scroll
            // connection and the measured bottom padding
            // (phase 125 travel), so an empty tab still
            // slides and collapses the large title instead
            // of sitting in a static Box.
            val pageListState = if (position == 0) blackListState else whiteListState
            val pageScrollBehavior = if (position == 0) {
                blackScrollBehavior
            } else {
                whiteScrollBehavior
            }
            val pageBottomPadding = rememberLazyBottomPadding(pageListState, min = 96.dp)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val pageHeight = maxHeight
            StateScreen(
                isEmpty = items.isEmpty(),
                isError = false,
                isLoading = isLoading,
                loadingScreen = {
                    MyLazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pageScrollBehavior.nestedScrollConnection),
                        state = pageListState,
                        contentPadding = PaddingValues(
                            top = topClearance + 52.dp + CollapseChromeDefaults.LargeTitleBlockHeight,
                            bottom = pageBottomPadding,
                        ),
                    ) {
                        items(4) {
                            BlockItemPlaceholder()
                        }
                    }
                },
                emptyScreen = {
                    // Phase 452: the empty art is the single
                    // item of the same scrollable list, sized
                    // to the old static Box's area (below the
                    // chrome, above the action row) so it
                    // stays centred; the bottom travel
                    // padding gives the slide its range.
                    MyLazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pageScrollBehavior.nestedScrollConnection),
                        state = pageListState,
                        contentPadding = PaddingValues(
                            top = topClearance + 52.dp + CollapseChromeDefaults.LargeTitleBlockHeight,
                            bottom = pageBottomPadding,
                        ),
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(
                                        (
                                            pageHeight - topClearance - 52.dp -
                                                CollapseChromeDefaults.LargeTitleBlockHeight - 96.dp
                                            ).coerceAtLeast(200.dp)
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                DefaultEmptyScreen()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val clipboardManager = LocalClipboardManager.current
                val context = LocalContext.current
                MyLazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(pageScrollBehavior.nestedScrollConnection),
                    state = pageListState,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = topClearance + 52.dp + CollapseChromeDefaults.LargeTitleBlockHeight,
                        bottom = pageBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        val menuState = rememberMenuState()
                        LongClickMenu(menuState = menuState, menuContent = {

                            // 复制功能
                            MorphMenuItem(
                                text = stringResource(id = R.string.title_copy),
                                onClick = {
                                    val keywordsList: List<String> = GsonUtil.getGson().fromJson(
                                        item.keywords ?: "[]",
                                        object : TypeToken<List<String>>() {}.type
                                    )
                                    val merged = if (item.isRegex) {
                                        keywordsList.joinToString(separator = "")
                                    } else {
                                        keywordsList.joinToString(separator = " ")
                                    }

                                    clipboardManager.setText(AnnotatedString(merged))
                                    context.toastShort(R.string.toast_copy_success)
                                    menuState.expanded = false
                                }
                            )
                            MorphMenuItem(
                                text = stringResource(id = R.string.title_delete),
                                onClick = {
                                    viewModel.send(
                                        BlockListUiIntent.Delete(item.id)
                                    )
                                    menuState.expanded = false
                                }
                            )
                        }) {
                            BlockItem(item = item)
                        }
                    }
                }
            }
            }
        }
    }
        // Phase 378: stock glass bar (GlassCollapsingTopBar
        // wraps the stock GlassTopAppBar + GlassIconButton
        // back button, phase 373); black/white switch pinned
        // in bottomContent. Phase 451: the two hand-rolled
        // glass capsules are the stock Miuix
        // GlassSegmentedTabRow now (as phase 450), full
        // width on the 12dp content margin; its default
        // 40dp track plus 4dp above / 8dp below keeps the
        // old 52dp band, so list clearance is unchanged.
        // The pager stays swipeable; selectedIndex reads
        // currentPage, tapping or dragging a tab animates
        // the pager. Phase 369 full-height clearance below
        // is unchanged.
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_block_list),
            scrollBehavior = if (pagerState.currentPage == 0) {
                blackScrollBehavior
            } else {
                whiteScrollBehavior
            },
            onBack = { navigator.navigateUp() },
            isContentScrolled = if (pagerState.currentPage == 0) {
                blackListState.canScrollBackward
            } else {
                whiteListState.canScrollBackward
            },
            modifier = Modifier.align(Alignment.TopCenter),
            bottomContent = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 8.dp,
                        ),
                ) {
                    val tabSwitchHaptic = rememberTabSwitchHaptic()
                    GlassSegmentedTabRow(
                        tabs = listOf(
                            stringResource(id = R.string.title_black_list),
                            stringResource(id = R.string.title_white_list),
                        ),
                        selectedIndex = pagerState.currentPage,
                        onSelect = { page ->
                            if (page != pagerState.currentPage) {
                                tabSwitchHaptic()
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(page)
                                }
                            }
                        },
                        backdrop = dualBackdrops.miuix,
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
                }
            },
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BlockListGlassAction(
                backdrop = dualBackdrops.miuix,
                icon = AppIcons.BlockIcon,
                text = stringResource(id = R.string.title_add_black),
                modifier = Modifier.weight(1f),
                onClick = {
                    addBlockCategory = Block.CATEGORY_BLACK_LIST
                    dialogState.show()
                },
            )
            BlockListGlassAction(
                backdrop = dualBackdrops.miuix,
                icon = AppIcons.CheckCircleIcon,
                text = stringResource(id = R.string.title_add_white),
                modifier = Modifier.weight(1f),
                onClick = {
                    addBlockCategory = Block.CATEGORY_WHITE_LIST
                    dialogState.show()
                },
            )
        }

    }
    }
}

@Composable
private fun BlockItemPlaceholder() {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = AppIcons.BlockIcon,
            contentDescription = null,
            modifier = Modifier.placeholder(visible = true, color = MiuixTheme.colorScheme.surface)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(id = R.string.title_block_settings),
            style = MiuixTheme.textStyles.body2,
            modifier = Modifier.placeholder(visible = true, color = MiuixTheme.colorScheme.surface)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockItem(
    item: Block,
) {
    // Phase 284: settings-style Miuix card row, matching
    // the rebuilt settings pages (theme-colour icon, no
    // border, colour-separated layers).
    Card(
        pressFeedbackType = rememberCardPressFeedbackType(),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.type == Block.TYPE_USER) AppIcons.AccountCircleIcon else AppIcons.ReplyIcon,
            contentDescription = if (item.type == Block.TYPE_USER) stringResource(
                id = R.string.block_type_user
            ) else stringResource(
                id = R.string.block_type_keywords
            ),
            tint = if (item.isRegex)
                MiuixTheme.colorScheme.primary
            else
                MiuixTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (item.type == Block.TYPE_USER) {
                Text(
                    text = "${item.username}",
                    style = MiuixTheme.textStyles.subtitle
                )
                Text(
                    text = "UID: ${item.uid}",
                    style = MiuixTheme.textStyles.footnote2
                )
            } else {
                val keywordsList: List<String> = runCatching {
                    GsonUtil.getGson()
                        .fromJson<List<String>>(
                            item.keywords ?: "[]",
                            object : TypeToken<List<String>>() {}.type
                        )
                }.getOrDefault(emptyList())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = keywordsList.joinToString(" "),
                        style = MiuixTheme.textStyles.body2,
                        color = if (item.isRegex)
                            MiuixTheme.colorScheme.primary
                        else
                            MiuixTheme.colorScheme.onSurface,
                        maxLines = Int.MAX_VALUE, // 支持多行
                        overflow = TextOverflow.Visible
                    )
                    if (item.isRegex) {
                        Text(
                            text = "正则",
                            color = MiuixTheme.colorScheme.primary,
                            style = MiuixTheme.textStyles.footnote2,
                            modifier = Modifier
                                .background(
                                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.13f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

// Phase 97: glass capsule action for the block list page,
// following the shared glass recipe (Kyant backdrop sampling).
// Phase 451: the capsule tab is gone -- the category strip
// is the stock GlassSegmentedTabRow in the bar above.
@Composable
private fun BlockListGlassAction(
    backdrop: MiuixLayerBackdrop,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    Row(
        modifier = modifier
            .height(48.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = glassContentColor(),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = glassContentColor(),
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
