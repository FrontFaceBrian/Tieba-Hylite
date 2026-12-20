package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionSnapEffect
import com.huanchengfly.tieba.post.toastShort
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.BottomNavigationDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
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
import com.huanchengfly.tieba.post.ui.widgets.compose.HyperGlassTitleBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalDensity
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseScrollState
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import androidx.compose.foundation.layout.Box
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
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
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    // Phase 119: per-tab list states drive the collapsing
    // bar (history-page pattern); the glass tab band becomes
    // the bar's extra chrome.
    val blackListState = rememberLazyListState()
    val whiteListState = rememberLazyListState()
    val collapseRangePx = with(LocalDensity.current) {
        CollapseChromeDefaults.LargeTitleBlockHeight.toPx()
    }
    val collapseState = remember {
        CollapseScrollState(
            offsetPxProvider = {
                val state = if (pagerState.currentPage == 0) blackListState else whiteListState
                state.firstVisibleItemScrollOffset.toFloat()
            },
            pastFirstItemProvider = {
                val state = if (pagerState.currentPage == 0) blackListState else whiteListState
                state.firstVisibleItemIndex > 0
            },
            collapseRangePx = collapseRangePx,
            firstIndexProvider = {
                val state = if (pagerState.currentPage == 0) blackListState else whiteListState
                state.firstVisibleItemIndex
            },
            itemsCountProvider = {
                val state = if (pagerState.currentPage == 0) blackListState else whiteListState
                state.layoutInfo.totalItemsCount
            },
        )
    }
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
            StateScreen(
                isEmpty = items.isEmpty(),
                isError = false,
                isLoading = isLoading,
                loadingScreen = {
                    MyLazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = topClearance + 52.dp + CollapseChromeDefaults.LargeTitleBlockHeight,
                            bottom = 96.dp,
                        ),
                    ) {
                        items(4) {
                            BlockItemPlaceholder()
                        }
                    }
                },
                emptyScreen = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topClearance + 52.dp + CollapseChromeDefaults.LargeTitleBlockHeight, bottom = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DefaultEmptyScreen()
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val clipboardManager = LocalClipboardManager.current
                val context = LocalContext.current
                val pageListState = if (position == 0) blackListState else whiteListState
                val pageBottomPadding = rememberLazyBottomPadding(pageListState, min = 96.dp)
                MyLazyColumn(
                    modifier = Modifier.fillMaxSize(),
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
                            val menuColors = DropdownDefaults.dropdownColors(
                                containerColor = Color.Transparent,
                                selectedContainerColor = Color.Transparent,
                            )
                            DropdownImpl(
                                text = stringResource(id = R.string.title_copy),
                                optionSize = 2,
                                isSelected = false,
                                index = 0,
                                dropdownColors = menuColors,
                                onSelectedIndexChange = {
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
                            DropdownImpl(
                                text = stringResource(id = R.string.title_delete),
                                optionSize = 2,
                                isSelected = false,
                                index = 1,
                                dropdownColors = menuColors,
                                onSelectedIndexChange = {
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
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_block_list),
            scrollState = collapseState,
            extraChromeHeight = 52.dp,
            // Phase 160: below-title order like the history
            // page -- with the default order the bar parked
            // the large title in the capsule band and the
            // page's capsules landed on top of the title.
            extraChromeBelowTitle = true,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
        // Phase 97: black/white list switch as two glass
        // capsules under the title bar; the add actions float
        // at the bottom as glass capsules.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Phase 160: ride the collapse like the history
                // page's capsule -- rest below the large title,
                // pin under the bar once it has collapsed away.
                .graphicsLayer {
                    translationY = -collapseState.collapse *
                        collapseState.collapseRangePx
                }
                .padding(top = topClearance + CollapseChromeDefaults.LargeTitleBlockHeight + 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BlockListGlassTab(
                backdrop = dualBackdrops.miuix,
                text = stringResource(id = R.string.title_black_list),
                selected = pagerState.currentPage == 0,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
            )
            BlockListGlassTab(
                backdrop = dualBackdrops.miuix,
                text = stringResource(id = R.string.title_white_list),
                selected = pagerState.currentPage == 1,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
            )
        }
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

// Phase 97: glass capsule tab / action for the block list page,
// following the shared glass recipe (Kyant backdrop sampling).
@Composable
private fun BlockListGlassTab(
    backdrop: MiuixLayerBackdrop,
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = glassTintColor(if (selected) GlassDefaults.TabTintAlphaSelected else GlassDefaults.TabTintAlphaUnselected)
    val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = Modifier
            .height(36.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = glassContentColor(),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
        )
    }
}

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
