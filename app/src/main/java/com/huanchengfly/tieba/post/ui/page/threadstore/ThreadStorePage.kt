package com.huanchengfly.tieba.post.ui.page.threadstore

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.dpToPxFloat
import com.huanchengfly.tieba.post.pxToSp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFromStoreExtra
import com.huanchengfly.tieba.post.ui.page.thread.ThreadSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getUsernameAnnotatedString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource


@OptIn(ExperimentalTextApi::class)
@Composable
fun ThreadStorePage(
    navigator: DestinationsNavigator,
    viewModel: ThreadStoreViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ThreadStoreUiIntent.Refresh)
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::currentPage,
        initial = 0
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::data,
        initial = emptyList()
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::error,
        initial = null
    )
    val isError by remember { derivedStateOf { error != null } }

    val context = LocalContext.current
    val scaffoldState = rememberScaffoldState()
    viewModel.onEvent<ThreadStoreUiEvent.Delete.Failure> {
        AppToast.showSnackbar(
            context.getString(
                R.string.delete_store_failure,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ThreadStoreUiEvent.Delete.Success> {
        AppToast.showSnackbar(context.getString(R.string.delete_store_success))
    }
    // Phase 78: HyperOS pass -- no solid toolbar; a floating
    // glass top row (back button + title capsule) floats over
    // the list, which records the backdrops it samples.
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val storeMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(storeMiuixBackdrop)
    // Phase 715: systemBars, not statusBars (701/713
    // missed this page) -- see UserProfilePage.
    val storeTopClearance = WindowInsets.systemBars
        .asPaddingValues()
        .calculateTopPadding() + 56.dp
    val glassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val glassBlurPx = with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() }
    val glassLensHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    val glassLensAmountPx = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    MyScaffold(
        backgroundColor = Color.Transparent,
        scaffoldState = scaffoldState,
    ) { contentPaddings ->
      Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPaddings)
      ) {
        val lazyListState = rememberLazyListState()
        val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
        val storeBottomPadding = rememberLazyBottomPadding(lazyListState, min = 24.dp)
        StateScreen(
            isEmpty = data.isEmpty(),
            isError = isError,
            isLoading = isRefreshing,
            modifier = Modifier.fillMaxSize(),
            onReload = {
                viewModel.send(ThreadStoreUiIntent.Refresh)
            },
            errorScreen = {
                error?.let {
                    val (e) = it
                    ErrorScreen(error = e)
                }
            },
            loadingScreen = { RowListSkeleton(topPadding = storeTopClearance + CollapseChromeDefaults.LargeTitleBlockHeight) }
        ) {


            HyperPullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.send(ThreadStoreUiIntent.Refresh) },
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(storeMiuixBackdrop),
                topPadding = storeTopClearance,
            ) {
                LoadMoreLayout(
                    isLoading = isLoadingMore,
                    onLoadMore = { viewModel.send(ThreadStoreUiIntent.LoadMore(currentPage + 1)) },
                    loadEnd = !hasMore,
                    lazyListState = lazyListState
                ) {
                    MyLazyColumn(
                        modifier = Modifier.nestedScroll(
                            topBarScrollBehavior.nestedScrollConnection,
                        ),
                        state = lazyListState,
                        contentPadding = PaddingValues(
                            top = storeTopClearance + CollapseChromeDefaults.LargeTitleBlockHeight,
                            bottom = storeBottomPadding
                        )
                    ) {
                        items(
                            items = data,
                            key = { it.threadId }
                        ) { info ->
                            // Phase 802: one destination value
                            // for both the bound expansion
                            // source and the click (766), so
                            // the preference-derived fields
                            // cannot drift between bind and
                            // push. Unparseable ids stay inert.
                            val destination = info.threadId.toLongOrNull()?.let { threadId ->
                                ThreadPageDestination(
                                    threadId = threadId,
                                    postId = info.markPid.toLongOrNull() ?: 0L,
                                    seeLz = context.appPreferences.collectThreadSeeLz,
                                    sortType = if (context.appPreferences.collectThreadDescSort) ThreadSortType.SORT_TYPE_DESC else ThreadSortType.SORT_TYPE_DEFAULT,
                                    from = ThreadPageFrom.FROM_STORE,
                                    extra = ThreadPageFromStoreExtra(
                                        maxPid = info.maxPid.toLongOrNull() ?: 0L,
                                        maxFloor = info.postNo.toIntOrNull() ?: 0
                                    ),
                                    expandSource = "store-thread",
                                )
                            }
                            StoreItem(
                                info = info,
                                destination = destination,
                                onUserClick = {
                                    info.author.lzUid?.let {
                                        navigator.navigate(UserProfilePageDestination(it.toLong()))
                                    }
                                },
                                onClick = {
                                    destination?.let { navigator.navigate(it) }
                                },
                                onDelete = {
                                    viewModel.send(
                                        ThreadStoreUiIntent.Delete(
                                            info.threadId
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

            }
        }
        // Phase 100: scroll-linked collapsing bar
        // replaces the always-on glass row and edge.
        GlassCollapsingTopBar(
            backdrop = storeMiuixBackdrop,
            title = stringResource(id = R.string.title_my_collect),
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = lazyListState.canScrollBackward,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
      }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun StoreItem(
    info: ThreadStoreBean.ThreadStoreInfo,
    destination: ThreadPageDestination?,
    onUserClick: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasUpdate = remember(info) { info.count != "0" && info.postNo != "0" }
    val isDeleted = remember(info) { info.isDeleted == "1" }
    val textMeasurer = rememberTextMeasurer()
    // Phase 78: same real Miuix card as the thread floors.
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            // Phase 802: press-prefetch + expansion source
            // (766/778 recipe).
            .then(
                if (destination != null) {
                    Modifier
                        .onPressPrefetch {
                            PbPageRepository.prefetch(
                                destination.threadId,
                                destination.forumId,
                            )
                        }
                        .navTransitionSource(
                            route = destination,
                            cornerRadius = 16.dp,
                            containerColor = MiuixTheme.colorScheme.surfaceContainer,
                            sourceKey = "store-thread-${info.threadId}",
                        )
                } else {
                    Modifier
                }
            ),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
    val menuState = rememberMenuState()
    LongClickMenu(
        menuContent = {
            MorphMenuItem(
                text = stringResource(id = R.string.title_collect_on),
                onClick = {
                    menuState.expanded = false
                    onDelete()
                }
            )
        },
        menuState = menuState,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UserHeader(
                avatar = {
                    Avatar(
                        data = StringUtil.getAvatarUrl(info.author.userPortrait),
                        size = Sizes.Small,
                        contentDescription = null
                    )
                },
                name = {
                    Text(
                        text = getUsernameAnnotatedString(
                            LocalContext.current,
                            info.author.name ?: "",
                            info.author.nameShow,
                            LocalContentColor.current
                        ),
                        style = MiuixTheme.textStyles.subtitle
                    )
                },
                onClick = onUserClick,
            )
            val title = remember(info, hasUpdate) {
                buildAnnotatedString {
                    append(info.title)
                    if (hasUpdate) {
                        append(" ")
                        appendInlineContent("Update", info.postNo)
                    }
                }
            }
            val updateTip = stringResource(
                id = R.string.tip_thread_store_update,
                info.postNo
            )
            val updateTipStyle = MiuixTheme.textStyles.footnote2.copy(
                fontWeight = FontWeight.Bold
            )
            val result = remember(updateTipStyle) {
                textMeasurer.measure(
                    AnnotatedString(updateTip),
                    style = updateTipStyle
                ).size
            }
            val width = result.width.pxToSp() + 12F.dpToPxFloat().pxToSp() * 2 + 1
            val height = result.height.pxToSp() + 4F.dpToPxFloat().pxToSp() * 2
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline2,
                color = if (isDeleted) ExtendedTheme.colors.textDisabled else ExtendedTheme.colors.text,
                inlineContent = mapOf(
                    "Update" to InlineTextContent(
                        placeholder = Placeholder(
                            width = width.sp,
                            height = height.sp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                        ),
                        children = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = MiuixTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(3.dp)
                                    )
                                    .padding(vertical = 4.dp, horizontal = 12.dp)
                            ) {
                                Text(
                                    text = updateTip,
                                    style = updateTipStyle,
                                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    )
                )
            )
            if (isDeleted) {
                Text(
                    text = stringResource(id = R.string.tip_thread_store_deleted),
                    style = MiuixTheme.textStyles.footnote2,
                    color = ExtendedTheme.colors.textDisabled
                )
            }
        }
    }
    }
}

