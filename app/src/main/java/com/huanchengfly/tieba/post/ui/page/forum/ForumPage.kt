package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.graphicsLayer
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.fade
import com.eygraber.compose.placeholder.material.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.models.ForumHistoryExtra
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListPage
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.ScrollableTabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TabClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.FloatingActionButton as MiuixFloatingActionButton
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.border
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.huanchengfly.tieba.post.ui.common.hyperCardColors


private val LoadDistance = 70.dp

fun getSortType(
    context: Context,
    forumName: String,
): Int {
    val defaultSortType = context.appPreferences.defaultSortType?.toIntOrNull() ?: 0
    return context.dataStore.getInt("${forumName}_sort_type", defaultSortType)
}

suspend fun setSortType(
    context: Context,
    forumName: String,
    sortType: Int,
) {
    context.dataStore.edit {
        it[intPreferencesKey("${forumName}_sort_type")] = sortType
    }
}

@Composable
private fun ForumHeaderPlaceholder(
    forumName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarPlaceholder(size = Sizes.Large)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.title_forum, forumName),
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (LocalAccount.current != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .placeholder(
                            visible = true,
                            color = MaterialTheme.colors.surface,
                            highlight = PlaceholderHighlight.fade(),
                        )
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(text = stringResource(id = R.string.button_sign_in), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ForumHeader(
    forumInfoImmutableHolder: ImmutableHolder<ForumInfo>,
    onOpenForumInfo: () -> Unit,
    onBtnClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (forum) = forumInfoImmutableHolder
    // HyperOS 4 shell (phase 8): the forum header becomes a Miuix card.
    MiuixCard(pressFeedbackType = PressFeedbackType.Tilt, 
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                data = forum.avatar,
                size = Sizes.Large,
                contentDescription = null
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.debounceClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenForumInfo
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.title_forum, forum.name),
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
//                    Icon(
//                        imageVector = Icons.Rounded.KeyboardArrowRight,
//                        contentDescription = null,
//                        modifier = Modifier.size(16.dp)
//                    )
                }
                AnimatedVisibility(visible = forum.is_like == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = max(
                                0F,
                                min(
                                    1F,
                                    forum.cur_score * 1.0F / (max(1.0F, forum.levelup_score * 1.0F))
                                )
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .height(8.dp),
                            color = ExtendedTheme.colors.primary,
                            backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.25f)
                        )
                        Text(
                            text = stringResource(
                                id = R.string.tip_forum_header_liked,
                                forum.user_level.toString(),
                                forum.level_name
                            ),
                            style = MaterialTheme.typography.caption,
                            color = ExtendedTheme.colors.textSecondary,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
            val btnEnabled =
                (forum.is_like != 1) || (forum.sign_in_info?.user_info?.is_sign_in != 1)
            if (LocalAccount.current != null) {
                // Phase 8: Miuix primary pill button (follow / sign-in).
                MiuixButton(
                    onClick = onBtnClick,
                    enabled = btnEnabled,
                    cornerRadius = 100.dp,
                    colors = MiuixButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    val text = when {
                        forum.is_like != 1 -> stringResource(id = R.string.button_follow)
                        forum.sign_in_info?.user_info?.is_sign_in == 1 -> stringResource(
                            id = R.string.button_signed_in,
                            forum.sign_in_info.user_info.cont_sign_num
                        )

                        else -> stringResource(id = R.string.button_sign_in)
                    }
                    Text(text = text, fontSize = 13.sp)
                }
            }
        }
//        Row(
//            modifier = Modifier
//                .clip(RoundedCornerShape(8.dp))
//                .background(color = ExtendedTheme.colors.chip)
//                .padding(vertical = 20.dp),
//            verticalAlignment = Alignment.CenterVertically,
//        ) {
//            StatCardItem(
//                statNum = forum.member_num,
//                statText = stringResource(id = R.string.text_stat_follow)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.thread_num,
//                statText = stringResource(id = R.string.text_stat_threads)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.post_num,
//                statText = stringResource(id = R.string.title_stat_posts_num)
//            )
//        }
    }
}

private fun shareForum(context: Context, forumName: String) {
    TiebaUtil.shareText(
        context,
        "https://tieba.baidu.com/f?kw=$forumName",
        context.getString(R.string.title_forum, forumName)
    )
}

private suspend fun sendToDesktop(
    context: Context,
    forum: ForumInfo,
    onSuccess: () -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    requestPinShortcut(
        context,
        "forum_${forum.id}",
        forum.avatar,
        context.getString(R.string.title_forum, forum.name),
        Intent(Intent.ACTION_VIEW).setData(Uri.parse("tblite://forum/${forum.name}")),
        onSuccess = onSuccess,
        onFailure = onFailure
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://forum/{forumName}")
    ]
)
@Composable
fun ForumPage(
    forumName: String,
    viewModel: ForumViewModel = pageViewModel(),
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumUiIntent.Load(forumName, getSortType(context, forumName)))
        viewModel.initialized = true
    }

    val scaffoldState = rememberScaffoldState()
    val snackbarHostState = scaffoldState.snackbarHostState
    viewModel.onEvent<ForumUiEvent.SignIn.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_success,
                "${it.signBonusPoint}",
                "${it.userSignRank}"
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.SignIn.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_success,
                it.memberSum,
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_success
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_failed,
                it.errorMsg
            )
        )
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isLoading,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isError,
        initial = false
    )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::forum,
        initial = null
    )
    val tbs by viewModel.uiState.collectPartialAsState(prop1 = ForumUiState::tbs, initial = null)
    val navTabInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::navTabInfo,
        initial = null
    )
    val generalTabs by remember {
        derivedStateOf {
            navTabInfo?.tab?.filter { it.isGeneralTab == 1 }?.filter { it.tabType == 15 } ?: emptyList()
        }
    }

    val account = LocalAccount.current
    val pagerState = rememberPagerState(pageCount = { 2 + generalTabs.size })
    // Phase 37: record the pager for the bottom progressive blur edge.
    val forumPageBackground = MiuixTheme.colorScheme.background
    val forumBackdrop = rememberLayerBackdrop {
        drawRect(forumPageBackground)
        drawContent()
    }
    // Phase 38: a second recording of the whole content column
    // (header + tabs + pager) for the top progressive blur edge
    // behind the floating forum toolbar.
    val forumTopBackdrop = rememberLayerBackdrop {
        drawRect(forumPageBackground)
        drawContent()
    }
    val latestListState = rememberLazyListState()
    val goodListState = rememberLazyListState()
    // Phase 40: general tabs keep their own list states here so the
    // header choreography can follow whichever list is on screen.
    val generalListStates = remember { mutableStateMapOf<Int, LazyListState>() }

    val currentPage by remember {
        derivedStateOf {
            pagerState.currentPage
        }
    }

    val currentListState by remember {
        derivedStateOf {
            when (currentPage) {
                0 -> latestListState
                1 -> goodListState
                else -> generalListStates[currentPage] ?: goodListState
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }

    // Phase 40: the collapse follows the current list's own scroll
    // offset, so the header, the tab bar and the content move
    // together in one motion instead of two stages.
    LaunchedEffect(currentListState) {
        // Phase 41.4: back to the original scroll source — the
        // layoutInfo geometry tried in 41.3 reported a large
        // scrolled distance while the list was still at rest,
        // which collapsed the header the moment the page opened.
        // The 41.3 rendering fix (inline progress) stays.
        snapshotFlow {
            currentListState.firstVisibleItemIndex to
                currentListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            val scrolled =
                if (index == 0) offset.toFloat() else Float.POSITIVE_INFINITY
            heightOffset = -scrolled.coerceIn(0f, headerHeight)
        }
    }

    val isListAtTop by remember {
        derivedStateOf {
            currentListState.firstVisibleItemIndex == 0 && currentListState.firstVisibleItemScrollOffset == 0
        }
    }

    val isHeaderExpanded by remember {
        derivedStateOf { heightOffset == 0f }
    }

    val enablePullToRefresh by remember {
        derivedStateOf { currentPage < 2 && isListAtTop && isHeaderExpanded }
    }

    val isShowTopBarArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    val unlikeDialogState = rememberDialogState()

    LaunchedEffect(forumInfo) {
        if (forumInfo != null && !context.appPreferences.incognitoMode) {
            val (forum) = forumInfo as ImmutableHolder<ForumInfo>
            HistoryUtil.saveHistory(
                History(
                    title = context.getString(R.string.title_forum, forum.name),
                    timestamp = System.currentTimeMillis(),
                    avatar = forum.avatar,
                    type = HistoryUtil.TYPE_FORUM,
                    data = forum.name,
                    extras = Json.encodeToString(ForumHistoryExtra(forum.id))
                )
            )
        }
    }

    if (account != null && forumInfo != null) {
        ConfirmDialog(
            dialogState = unlikeDialogState,
            onConfirm = {
                viewModel.send(
                    ForumUiIntent.Unlike(forumInfo!!.get { id }, forumName, tbs ?: account.tbs)
                )
            },
            title = {
                Text(
                    text = stringResource(
                        id = R.string.title_dialog_unfollow_forum,
                        forumName
                    )
                )
            }
        )
    }

    onGlobalEvent<GlobalEvent.AddThreadSuccess>() {
        coroutineScope.launch {
            if (currentPage >= 2) {
                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
            } else {
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.BackToTop(
                        currentPage == 1
                    )
                )
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.Refresh(
                        currentPage == 1,
                        getSortType(
                            context,
                            forumName
                        )
                    )
                )
            }
        }
    }

    onGlobalEvent<ForumThreadListUiEvent.AddThread>(
        filter = { it.forumName == forumName },
    ) {
        if (account == null) {
            context.toastShort(R.string.title_not_logged_in)
        } else if (forumInfo != null) {
            navigator.navigate(
                ReplyPageDestination(
                    forumId = forumInfo!!.get { id },
                    forumName = forumName,
                    threadId = 0L,
                )
            )
        } else context.toastShort(R.string.toast_add_thread_failed)
    }

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = forumInfo == null,
            isError = isError,
            isLoading = isLoading,
            onReload = {
                viewModel.send(
                    ForumUiIntent.Load(
                        forumName,
                        getSortType(context, forumName)
                    )
                )
            },
            loadingScreen = {
                LoadingPlaceholder(forumName)
            }
        ) {
            MyScaffold(
                scaffoldState = scaffoldState,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                floatingActionButton = {
                    if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                        ForumGlassButton(
                            backdrop = forumBackdrop,
                            size = 56.dp,
                            onClick = {
                                when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= 2) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                                            } else {
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentPage == 1
                                                    )
                                                )
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.Refresh(
                                                        currentPage == 1,
                                                        getSortType(
                                                            context,
                                                            forumName
                                                        )
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    "back_to_top" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= 2) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                            } else {
                                                emitGlobalEvent(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentPage == 1
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        coroutineScope.launch {
                                            emitGlobalEvent(
                                                ForumThreadListUiEvent.AddThread(forumName)
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            Icon(
                                imageVector = when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> Icons.Rounded.Refresh
                                    "back_to_top" -> Icons.Rounded.VerticalAlignTop
                                    else -> Icons.Rounded.Add
                                },
                                contentDescription = null,
                                tint = glassContentColor()
                            )
                        }
                    }
                }
            ) { contentPadding ->
                // Phase 38: the forum toolbar floats over the content;
                // this clearance (status bar + bar height) sizes the
                // top blur strip and the collapsed-header rest stop.
                val forumTopClearance =
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp
                var isFakeLoading by remember { mutableStateOf(false) }
                LaunchedEffect(isFakeLoading) {
                    if (isFakeLoading) {
                        delay(1000)
                        isFakeLoading = false
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                PullToRefreshLayout(
                    refreshing = isFakeLoading,
                    enabled = enablePullToRefresh,
                    indicator = { isRefreshing, willLoad ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = forumTopClearance)
                        ) {
                            Text(
                                text = if (isRefreshing || willLoad)
                                    stringResource(id = R.string.release_to_refresh)
                                else stringResource(id = R.string.pull_down_to_refresh),
                                modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.caption,
                            )
                        }
                    },
                    onRefresh = {
                        coroutineScope.emitGlobalEvent(
                            ForumThreadListUiEvent.Refresh(
                                currentPage == 1,
                                getSortType(
                                    context,
                                    forumName
                                )
                            )
                        )
                        isFakeLoading = true
                    }
                ) {

                    Box(
                        modifier = Modifier
                            .padding(contentPadding)
                            .layerBackdrop(forumTopBackdrop)
                    ) {


                            if (forumInfo != null) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                LazyLoadHorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize().layerBackdrop(forumBackdrop),
                                    key = { it },
                                    verticalAlignment = Alignment.Top,
                                    userScrollEnabled = true,
                                ) { pageIndex ->
                                    when (pageIndex) {
                                        0, 1 -> ForumThreadListPage(
                                            forumId = forumInfo!!.get { id },
                                            forumName = forumInfo!!.get { name },
                                            isGood = pageIndex == 1,
                                            lazyListState = if (pageIndex == 0) latestListState else goodListState,
                                            topPadding = forumTopClearance + with(density) { headerHeight.toDp() } + 64.dp
                                        )
                                        else -> {
                                            val tabIndex = pageIndex - 2
                                            if (tabIndex < generalTabs.size) {
                                                val pageListState =
                                                    rememberLazyListState()
                                                LaunchedEffect(pageListState) {
                                                    generalListStates[pageIndex] =
                                                        pageListState
                                                }
                                                GeneralTabListPage(
                                                    lazyListState = pageListState,
                                                    forumId = forumInfo!!.get { id },
                                                    forumName = forumInfo!!.get { name },
                                                    navTabInfo = generalTabs[tabIndex],
                                                    viewModel = pageViewModel(key = "general_tab_$tabIndex"),
                                                    topPadding = forumTopClearance + with(density) { headerHeight.toDp() } + 64.dp,
                                                )
                                            }
                                        }
                                    }
                                }
                                // Phase 37: progressive blur edge at the
                                // bottom of the forum thread lists.
                                ProgressiveBlurEdge(
                                    backdrop = forumBackdrop,
                                    isTop = false,
                                    height = 96.dp,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                                }
                            }
                            // Phase 41: the header is a glass card that
                            // morphs into a capsule in the top row as it
                            // collapses: height, corner radius and side
                            // inset interpolate with the collapse progress
                            // while the full content fades out and the
                            // capsule content (avatar + name) fades in.
                            // Phase 41.3: the morph progress is computed
                            // inline from the raw states inside the
                            // layout/draw lambdas below — the pattern
                            // the Backdrop catalog demos use: one
                            // continuous value, applied in the layout
                            // and draw phases. Reading a derivedStateOf
                            // only in those phases let it go stale, so
                            // the morph snapped instead of tracking.
                            val morphP = {
                                if (headerHeight > 0f) {
                                    (-heightOffset / headerHeight)
                                        .coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            }
                            val showCapsule by remember {
                                derivedStateOf {
                                    headerHeight > 0f &&
                                        -heightOffset >= headerHeight * 0.45f
                                }
                            }
                            val morphTint = glassTintColor(0.65f)
                            val morphBlurPx = with(density) { 20.dp.toPx() }
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val p = morphP()
                                        with(density) {
                                            IntOffset(
                                                x = (16.dp + 44.dp * p)
                                                    .toPx()
                                                    .roundToInt(),
                                                y = (forumTopClearance -
                                                    48.dp * p)
                                                    .toPx()
                                                    .roundToInt(),
                                            )
                                        }
                                    }
                                    .layout { measurable, constraints ->
                                        val p = morphP()
                                        val width = constraints.maxWidth -
                                            with(density) {
                                                (32.dp + 136.dp * p)
                                                    .toPx()
                                                    .roundToInt()
                                            }
                                        val height = with(density) {
                                            (headerHeight * (1f - p) +
                                                40.dp.toPx() * p)
                                                .roundToInt()
                                        }
                                        val placeable = measurable.measure(
                                            constraints.copy(
                                                minWidth =
                                                    width.coerceAtLeast(0),
                                                maxWidth =
                                                    width.coerceAtLeast(0),
                                                minHeight = height,
                                                maxHeight = height,
                                            )
                                        )
                                        layout(
                                            width.coerceAtLeast(0),
                                            height
                                        ) {
                                            placeable.place(0, 0)
                                        }
                                    }
                                    .shadow(
                                        10.dp,
                                        RoundedCornerShape(24.dp),
                                        clip = false
                                    )
                                    .graphicsLayer {
                                        clip = true
                                        shape = RoundedCornerShape(
                                            (24f - 4f * morphP()).dp
                                        )
                                    }
                                    .drawBackdrop(
                                        backdrop = forumBackdrop,
                                        shape = {
                                            RoundedCornerShape(
                                                (24f - 4f * morphP()).dp
                                            )
                                        },
                                        effects = {
                                            vibrancy()
                                            blur(morphBlurPx)
                                        },
                                        onDrawSurface = {
                                            drawRect(morphTint)
                                        },
                                    )
                                    .clip(RoundedCornerShape(24.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            alpha = (1f - morphP() / 0.6f)
                                                .coerceIn(0f, 1f)
                                        }
                                        .wrapContentHeight(
                                            align = Alignment.Bottom,
                                            unbounded = true
                                        )
                                        .onSizeChanged {
                                            headerHeight = it.height.toFloat()
                                        }
                                ) {
                                    forumInfo?.let { holder ->
                                        ForumHeader(
                                            forumInfoImmutableHolder = holder,
                                            onOpenForumInfo = {
                                                navigator.navigate(
                                                    ForumDetailPageDestination(
                                                        forumId = holder.get { this.id })
                                                )
                                            },
                                            onBtnClick = {
                                                val (forum) = holder
                                                when {
                                                    forum.is_like != 1 -> viewModel.send(
                                                        ForumUiIntent.Like(
                                                            forum.id,
                                                            forum.name,
                                                            tbs ?: account!!.tbs
                                                        )
                                                    )

                                                    forum.sign_in_info?.user_info?.is_sign_in != 1 -> {
                                                        viewModel.send(
                                                            ForumUiIntent.SignIn(
                                                                forum.id,
                                                                forum.name,
                                                                tbs ?: account!!.tbs
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                if (showCapsule) {
                                    forumInfo?.let { holder ->
                                        val (forum) = holder
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha =
                                                        ((morphP() - 0.55f) / 0.45f)
                                                            .coerceIn(0f, 1f)
                                                }
                                                .debounceClickable(
                                                    interactionSource =
                                                        remember {
                                                            MutableInteractionSource()
                                                        },
                                                    indication = null,
                                                    onClick = {
                                                        navigator.navigate(
                                                            ForumDetailPageDestination(
                                                                forumId =
                                                                    holder.get { id }
                                                            )
                                                        )
                                                    },
                                                )
                                                .padding(horizontal = 12.dp),
                                            horizontalArrangement =
                                                Arrangement.Center,
                                            verticalAlignment =
                                                Alignment.CenterVertically,
                                        ) {
                                            Avatar(
                                                data = forum.avatar,
                                                size = 24.dp,
                                                contentDescription = null
                                            )
                                            Spacer(
                                                modifier = Modifier.width(8.dp)
                                            )
                                            Text(
                                                text = stringResource(
                                                    id = R.string.title_forum,
                                                    forum.name
                                                ),
                                                style =
                                                    MaterialTheme.typography
                                                        .subtitle1
                                                        .copy(
                                                            fontWeight =
                                                                FontWeight.Medium,
                                                            fontSize = 14.sp,
                                                        ),
                                                color = glassContentColor(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                    }
                    // Phase 39: floating glass controls. Round glass
                    // buttons (back / search / more), a forum-name glass
                    // capsule that fades in as the header card collapses
                    // into it, and a glass tab bar that rides the
                    // collapse up under the buttons. No permanent blur
                    // band across the top.
                    val forumNavigator = LocalNavigator.current
                    val forumDensity = LocalDensity.current
                    val forumBlurPx = with(forumDensity) { 20.dp.toPx() }
                    val forumGlassTint = glassTintColor(0.65f)
                    val collapseProgress = if (headerHeight > 0f) {
                        (-heightOffset / headerHeight).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // Phase 39.3: the progressive blur behind the top
                    // row fades in only as the header collapses, so it
                    // is not a permanent band; the list now scrolls
                    // all the way up underneath it.
                    if (collapseProgress > 0.01f) {
                        ProgressiveBlurEdge(
                            backdrop = forumTopBackdrop,
                            isTop = true,
                            height = forumTopClearance,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .graphicsLayer { alpha = collapseProgress },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ForumGlassButton(
                            backdrop = forumTopBackdrop,
                            onClick = { forumNavigator.navigateUp() },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBack,
                                contentDescription = stringResource(id = R.string.button_back),
                                tint = glassContentColor(),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        val overlayForumId = forumInfo?.get { id }
                        if (overlayForumId != null) {
                            var lastSearchClickTime by remember {
                                mutableLongStateOf(0L)
                            }
                            ForumGlassButton(
                                backdrop = forumTopBackdrop,
                                onClick = {
                                    val currentTime = System.currentTimeMillis()
                                    if (currentTime - lastSearchClickTime >= 500L) {
                                        forumNavigator.navigate(
                                            ForumSearchPostPageDestination(
                                                forumName,
                                                overlayForumId
                                            )
                                        )
                                    }
                                    lastSearchClickTime = currentTime
                                },
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(
                                        id = R.string.btn_search_in_forum
                                    ),
                                    tint = glassContentColor(),
                                )
                            }
                        }
                        Box(modifier = Modifier.padding(start = 8.dp)) {
                            val forumMenuState = rememberMenuState()
                            ClickMenu(
                                                        menuContent = {
                            DropdownMenuItem(
                                onClick = {
                                    shareForum(context, forumName)
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_share))
                            }
                            DropdownMenuItem(
                                onClick = {
                                    if (forumInfo != null) {
                                        val (forum) = forumInfo!!
                                        coroutineScope.launch {
                                            sendToDesktop(
                                                context,
                                                forum,
                                                onSuccess = {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = context.getString(
                                                                R.string.toast_send_to_desktop_success
                                                            )
                                                        )
                                                    }
                                                },
                                                onFailure = {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = context.getString(
                                                                R.string.toast_send_to_desktop_failed,
                                                                it
                                                            )
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_send_to_desktop))
                            }
                            DropdownMenuItem(
                                onClick = {
                                    unlikeDialogState.show()
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_unfollow))
                            }
                        },
                                menuState = forumMenuState,
                                triggerShape = CircleShape,
                            ) {
                                ForumGlassCircle(backdrop = forumTopBackdrop) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(
                                            id = R.string.btn_more
                                        ),
                                        tint = glassContentColor(),
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = 0,
                                    y = with(forumDensity) {
                                        (forumTopClearance +
                                            (headerHeight + heightOffset).toDp() +
                                            8.dp).toPx().roundToInt()
                                    },
                                )
                            }
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                            // Phase 36: HyperOS pill tabs.
                            val tabTextStyle = MaterialTheme.typography.button.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                letterSpacing = 0.sp
                            )

                            val plateTint = glassTintColor(0.65f)
                            Box(
                                modifier = Modifier
                                    .shadow(8.dp, RoundedCornerShape(24.dp), clip = false)
                                    .clip(RoundedCornerShape(24.dp))
                                    .drawBackdrop(
                                        backdrop = forumTopBackdrop,
                                        shape = { RoundedCornerShape(24.dp) },
                                        effects = {
                                            blur(20.dp.toPx())
                                            vibrancy()
                                        },
                                        onDrawSurface = { drawRect(plateTint) },
                                    )
                                    .padding(6.dp)
                            ) {
                            ScrollableTabRow(
                                selectedTabIndex = currentPage,
                                indicator = {},
                                divider = {},
                                backgroundColor = Color.Transparent,
                                contentColor = ExtendedTheme.colors.primary,
                                edgePadding = 0.dp,
                                modifier = Modifier
                                    .wrapContentWidth(align = Alignment.Start)
                            ) {
                                var currentSortType by remember {
                                    mutableIntStateOf(
                                        getSortType(
                                            context,
                                            forumName
                                        )
                                    )
                                }
                                TabClickMenu(
                                    selected = currentPage == 0,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(0)
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.tab_forum_latest),
                                            style = tabTextStyle
                                        )
                                    },
                                    menuContent = {
                                        ListSinglePicker(
                                            itemTitles = persistentListOf(
                                                stringResource(id = R.string.title_sort_by_reply),
                                                stringResource(id = R.string.title_sort_by_send)
                                            ),
                                            itemValues = persistentListOf(0, 1),
                                            selectedPosition = currentSortType,
                                            onItemSelected = { _, _, value, changed ->
                                                if (changed) {
                                                    currentSortType = value
                                                    coroutineScope.launch {
                                                        setSortType(context, forumName, value)
                                                        emitGlobalEvent(
                                                            ForumThreadListUiEvent.Refresh(
                                                                currentPage == 1,
                                                                value
                                                            )
                                                        )
                                                    }
                                                }
                                                dismiss()
                                            }
                                        )
                                    },
                                    selectedContentColor = MaterialTheme.colors.onPrimary,
                                    unselectedContentColor = ExtendedTheme.colors.text
                                )
                                Tab(
                                    selected = currentPage == 1,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(1)
                                        }
                                    },
                                    selectedContentColor = MaterialTheme.colors.onPrimary,
                                    unselectedContentColor = ExtendedTheme.colors.text
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp, vertical = 7.dp)
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(
                                                if (currentPage == 1) ExtendedTheme.colors.primary
                                                else MiuixTheme.colorScheme.surfaceContainer
                                            )
                                            .padding(horizontal = 16.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.tab_forum_good),
                                            style = tabTextStyle
                                        )
                                    }
                                }
                                generalTabs.forEach { tab ->
                                    val tabIndex = 2 + generalTabs.indexOf(tab)
                                    var currentSortIndex by remember(tab.tabId) {
                                        mutableIntStateOf(0)
                                    }
                                    if (tab.sort_menu.isNotEmpty()) {
                                        TabClickMenu(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            text = {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            },
                                            menuContent = {
                                                ListSinglePicker(
                                                    itemTitles = tab.sort_menu.map { it.text }.toImmutableList(),
                                                    itemValues = tab.sort_menu.map { it.source_id }.toImmutableList(),
                                                    selectedPosition = currentSortIndex,
                                                    onItemSelected = { position, _, value, changed ->
                                                        if (changed) {
                                                            currentSortIndex = position
                                                            coroutineScope.launch {
                                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh(sortType = value))
                                                            }
                                                        }
                                                        dismiss()
                                                    }
                                                )
                                            },
                                            selectedContentColor = MaterialTheme.colors.onPrimary,
                                            unselectedContentColor = ExtendedTheme.colors.text
                                        )
                                    } else {
                                        Tab(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            selectedContentColor = MaterialTheme.colors.onPrimary,
                                            unselectedContentColor = ExtendedTheme.colors.text
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .padding(horizontal = 3.dp, vertical = 7.dp)
                                                    .clip(RoundedCornerShape(percent = 50))
                                                    .background(
                                                        if (currentPage == tabIndex) ExtendedTheme.colors.primary
                                                        else MiuixTheme.colorScheme.surfaceContainer
                                                    )
                                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            }
                    }
                }
                }
            }
        }
    }
}

@Composable
fun LoadingPlaceholder(
    forumName: String
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    // Phase 41.1: the loading page mirrors the loaded forum page —
    // floating glass buttons, a glass header card skeleton and a
    // glass tab plate skeleton in the same positions, so entering
    // a forum no longer flashes a differently styled page. The
    // glass here uses the solid fallback tint: over the plain
    // loading background there is nothing to blur yet.
    val skeletonGlass = glassTintColor(0.78f)
    val topClearance =
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
            56.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(topClearance))
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(skeletonGlass)
            ) {
                ForumHeaderPlaceholder(
                    forumName = forumName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .shadow(8.dp, RoundedCornerShape(24.dp), clip = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(skeletonGlass)
                    .padding(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(ExtendedTheme.colors.primary)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.tab_forum_latest),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.tab_forum_good),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = glassContentColor(),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            repeat(4) {
                FeedCardPlaceholder()
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ForumGlassButton(
                backdrop = null,
                onClick = { navigator.navigateUp() },
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.button_back),
                    tint = glassContentColor(),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            val placeholderMenuState = rememberMenuState()
            ClickMenu(
                menuContent = {
                    DropdownMenuItem(
                        onClick = {
                            shareForum(context, forumName)
                            dismiss()
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_share))
                    }
                },
                menuState = placeholderMenuState,
                triggerShape = CircleShape,
            ) {
                ForumGlassCircle(backdrop = null) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(id = R.string.btn_more),
                        tint = glassContentColor(),
                    )
                }
            }
        }
    }
}

@Composable
private fun BackNavigationIconPlaceholder() {
    IconButton(
        onClick = {},
        enabled = false,
        modifier = Modifier.alpha(0f)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null
        )
    }
}

// Phase 39: 40dp glass circle (visual only) and its clickable
// variant with the HyperOS press-scale, mirroring the home page's
// glass top-bar buttons but recording the forum backdrop.
@Composable
private fun ForumGlassCircle(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassTint = glassTintColor(0.65f)
    val blurRadiusPx = with(LocalDensity.current) { 20.dp.toPx() }
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .then(
                if (backdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            vibrancy()
                            blur(blurRadiusPx)
                        },
                        onDrawSurface = { drawRect(glassTint) },
                    )
                } else {
                    Modifier.background(glassTintColor(0.78f))
                }
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun ForumGlassButton(
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "forumGlassButtonScale"
    )
    val haptic = LocalHapticFeedback.current
    ForumGlassCircle(
        backdrop = backdrop,
        size = size,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        content = content,
    )
}

@Composable
private fun ForumToolbar(
    forumName: String,
    showTitle: Boolean,
    menuContent: @Composable (MenuScope.() -> Unit)? = null,
    forumId: Long? = null,
) {
    val navigator = LocalNavigator.current
    // HyperOS 4 shell (phase 8): Miuix small top bar; the title appears
    // once the header card has scrolled away (showTitle), as before.
    MiuixSmallTopAppBar(
        color = Color.Transparent,
        title = if (showTitle) {
            stringResource(id = R.string.title_forum, forumName)
        } else {
            ""
        },
        navigationIcon = {
            BackNavigationIcon(onBackPressed = {
                val navigateUp =
                    navigator.navigateUp()
            })
        },
        actions = {
            if (forumId != null) {
                var lastClickTime by remember { mutableLongStateOf(0L) }
                MiuixIconButton(
                    onClick = {
                        val currentTime = System.currentTimeMillis()
                        val delayMillis = 500L
                        if (currentTime - lastClickTime >= delayMillis) {
                            navigator.navigate(ForumSearchPostPageDestination(forumName, forumId))
                        }
                        lastClickTime = currentTime
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(id = R.string.btn_search_in_forum)
                    )
                }
            }
            Box {
                if (menuContent != null) {
                    val menuState = rememberMenuState()
                    ClickMenu(
                        menuContent = menuContent,
                        menuState = menuState,
                        triggerShape = CircleShape
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(id = R.string.btn_more)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun RowScope.StatCardItem(
    statNum: Int,
    statText: String
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = statNum.getShortNumString(),
            fontSize = 20.sp,
            fontFamily = FontFamily(
                Typeface.createFromAsset(
                    LocalContext.current.assets,
                    "bebas.ttf"
                )
            ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statText,
            fontSize = 12.sp,
            color = ExtendedTheme.colors.textSecondary
        )
    }
}