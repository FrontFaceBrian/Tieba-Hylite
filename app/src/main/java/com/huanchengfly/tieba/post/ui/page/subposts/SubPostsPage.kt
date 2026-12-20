package com.huanchengfly.tieba.post.ui.page.subposts

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.g2Rounded
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTextStyle
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import kotlinx.collections.immutable.ImmutableList
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.CopyTextDialogPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyArgs
import com.huanchengfly.tieba.post.ui.page.reply.ReplyComposerHost
import com.huanchengfly.tieba.post.ui.page.reply.ReplyComposerState
import com.huanchengfly.tieba.post.ui.page.thread.PostAgreeBtn
import com.huanchengfly.tieba.post.ui.page.thread.UserNameText
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.PostListSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Destination
@Composable
fun SubPostsPage(
    navigator: DestinationsNavigator,
    threadId: Long,
    forumId: Long = 0L,
    postId: Long = 0L,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    viewModel: SubPostsViewModel = pageViewModel()
) {
    ProvideNavigator(navigator) {
        SubPostsContent(
            viewModel = viewModel,
            forumId = forumId,
            threadId = threadId,
            postId = postId,
            subPostId = subPostId,
            loadFromSubPost = loadFromSubPost,
            onNavigateUp = { navigator.navigateUp() }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SubPostsContent(
    viewModel: SubPostsViewModel,
    forumId: Long,
    threadId: Long,
    postId: Long,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    isSheet: Boolean = false,
    onNavigateUp: () -> Unit = {},
    // Phase 142: when the host page provides this (the
    // thread page does), replies open in its glass
    // editor sheet instead of the local dialog.
    onReplyRequest: ((ReplyArgs) -> Unit)? = null,
) {
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val context = LocalContext.current

    LazyLoad(key = viewModel, loaded = viewModel.initialized) {
        viewModel.send(
            SubPostsUiIntent.Load(
                forumId,
                threadId,
                postId,
                subPostId.takeIf { loadFromSubPost } ?: 0L
            )
        )
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isRefreshing,
        initial = false
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isLoading,
        initial = false
    )
    val anti by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::anti,
        initial = null
    )
    val forum by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::forum,
        initial = null
    )
    val thread by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::thread,
        initial = null
    )
    val post by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::post,
        initial = null
    )
    val postContentRenders by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::postContentRenders,
        initial = persistentListOf()
    )
    val subPosts by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::subPosts,
        initial = persistentListOf()
    )
    // Phase 175: comment style -- flat (original) or
    // Reddit (inferred threading). Persisted; the toggle
    // rides in the top row.
    var redditStyle by remember {
        mutableStateOf(context.appPreferences.subPostsRedditStyle)
    }
    val displayRows = remember(subPosts, redditStyle) {
        buildSubPostRows(subPosts, redditStyle)
    }
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::currentPage,
        initial = 1
    )
    val totalCount by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::totalCount,
        initial = 0
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::hasMore,
        initial = true
    )

    val lazyListState = rememberLazyListState()

    // Phase 186: only the first load positions to the
    // entry target. A pull-to-refresh fires the same Load
    // success event, and the user wants the list back at
    // the very top after a refresh instead of jumping
    // back to the entry position.
    var hasPositionedTarget by remember(subPostId) { mutableStateOf(false) }
    // Phase 336: position from the rows themselves. The
    // load-success event can arrive before the state
    // collector has published the new rows (it runs on
    // IO), so the old handler saw an empty list, marked
    // the target positioned and scrolled to the top --
    // only a pull-to-refresh then landed on the target.
    LaunchedEffect(displayRows, subPostId) {
        if (!hasPositionedTarget && subPostId != 0L) {
            val targetIndex =
                displayRows.indexOfFirst { it.item.id == subPostId }
            if (targetIndex >= 0) {
                hasPositionedTarget = true
                lazyListState.scrollToItem(1 + targetIndex)
            }
        }
    }
    // Phase 338: the sheet ViewModel is keyed by postId
    // and outlives the sheet, so reopening the same
    // floor composes fresh with rows already loaded and
    // no initial Load event. Seed the count from
    // whether a load has actually succeeded (post is
    // only set by Load.Success, even when the floor has
    // no sub-posts) so the first pull-to-refresh after
    // a reopen counts as a refresh and returns to the
    // top, not as the initial load. Phase 339: do not
    // seed from initialized -- it flips when the first
    // Load is sent, so closing/reopening (or rotating)
    // while that load is still in flight made its
    // success count as a refresh and scroll to the top,
    // racing the phase-336 target positioning.
    var loadSuccessCount by remember(subPostId) {
        mutableStateOf(
            if (viewModel.uiState.value.post != null) 1 else 0
        )
    }
    viewModel.onEvent<SubPostsUiEvent.ScrollToSubPosts> {
        // Refresh after the entry positioning returns to
        // the top (phase 186); the first load is handled
        // by the effect above. Count events instead of
        // reading hasPositionedTarget: the first event
        // can land after the effect already positioned.
        loadSuccessCount++
        if (loadSuccessCount > 1) {
            delay(20)
            lazyListState.scrollToItem(0)
        }
    }

    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val pageMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(pageMiuixBackdrop)
    // Phase 392: dialogs sample the page recording for true
    // glass (364 scheme, as settings); the panel is drawn by
    // the root host outside the recording subtree (362/366),
    // so no self-sampling. Inner pages may override.
    ProvideDialogBackdrop(pageMiuixBackdrop) {
    val confirmDeleteDialogState = rememberDialogState()
    var deleteSubPost by remember { mutableStateOf<ImmutableHolder<SubPostList>?>(null) }
    ConfirmDialog(
        dialogState = confirmDeleteDialogState,
        onConfirm = {
            if (deleteSubPost == null) {
                val isSelfPost =
                    if (post?.get { author_id } == 0L) post?.get { author?.id } == account?.uid?.toLongOrNull() else post?.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        deleteMyPost = isSelfPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            } else {
                val isSelfSubPost =
                    if (deleteSubPost!!.get { author_id } == 0L) deleteSubPost!!.get { author?.id } == account?.uid?.toLongOrNull() else
                        deleteSubPost!!.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        subPostId = deleteSubPost!!.get { id },
                        deleteMyPost = isSelfSubPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            }
        }
    ) {
        Text(
            style = MiuixTheme.textStyles.body1,
            text = stringResource(
                id = R.string.message_confirm_delete,
                if (deleteSubPost == null && post != null) stringResource(
                    id = R.string.tip_post_floor,
                    post!!.get { floor })
                else stringResource(id = R.string.this_reply)
            )
        )
    }

    // Phase 156: in standalone mode this page hosts the
    // shared glass composer itself; in sheet mode the
    // replies forward to ThreadPage's host through
    // onReplyRequest and no host is composed here.
    val replyComposerState = remember { ReplyComposerState() }

    fun showReplyDialog(args: ReplyArgs) {
        if (onReplyRequest != null) {
            onReplyRequest(args)
            return
        }
        replyComposerState.requestReply(args)
    }

    // Phase 74: HyperOS 4 shell -- the solid toolbar and bottom
    // bar give way to a floating glass top row and a floating
    // glass reply capsule over a backdrop-recorded list; the
    // sub-posts ride the same real Miuix cards as the thread
    // floors, and pull-to-refresh is the shared Miuix box.
    val topClearance = if (isSheet) 56.dp else WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding() + 64.dp
    val showReplyBar = account != null && !context.appPreferences.hideReply
    val bottomClearance = if (showReplyBar) 88.dp else 24.dp
    val titleText = post?.let {
        stringResource(id = R.string.title_sub_posts, it.get { floor })
    } ?: stringResource(id = R.string.title_sub_posts_default)
    val glassBlurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val glassLensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val glassLensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    val glassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val glassTintStrong = glassTintColor(GlassDefaults.GlassTintAlphaRaised)

    // Phase 82/83: top fade for the scrolling list -- a
    // 24dp DstIn gradient mask so content dissolves at the
    // top instead of cutting off hard. (Phase 82 pinned the
    // root comment outside the list; phase 83 unpinned it
    // again at the user's request.)
    val subFadeHeightPx = with(LocalDensity.current) { 24.dp.toPx() }
    val subListFadeModifier = Modifier
        .graphicsLayer { alpha = 0.99f }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = subFadeHeightPx,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = subPosts.isEmpty(),
        isError = false,
        isLoading = isRefreshing,
        loadingScreen = { PostListSkeleton(topPadding = topClearance) }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HyperPullRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    viewModel.send(
                        SubPostsUiIntent.Load(
                            forumId,
                            threadId,
                            postId,
                            subPostId.takeIf { loadFromSubPost } ?: 0L
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(pageMiuixBackdrop),
                topPadding = topClearance,
            ) {
                LoadMoreLayout(
                    modifier = Modifier.fillMaxSize(),
                    isLoading = isLoading,
                    onLoadMore = {
                        viewModel.send(
                            SubPostsUiIntent.LoadMore(
                                forumId,
                                threadId,
                                postId,
                                page = currentPage + 1,
                            )
                        )
                    },
                    loadEnd = !hasMore,
                    lazyListState = lazyListState,
                    isEmpty = post == null && subPosts.isEmpty(),
                    // Phase 192: Miuix spinner for the
                    // load-more pill, like the rest of the
                    // app (was the Material indicator).
                    indicator = { isLoading, loadEnd, willLoad ->
                        SubPostsLoadMoreIndicator(
                            isLoading = isLoading,
                            loadEnd = loadEnd,
                            willLoad = willLoad,
                        )
                    },
                ) {
                    MyLazyColumn(
                        state = lazyListState,
                        modifier = subListFadeModifier,
                        contentPadding = PaddingValues(
                            top = topClearance,
                            bottom = bottomClearance
                        ),
                    ) {
                        item(key = "Post$postId") {
                            post?.let {
                                ThreadedRail(
                                    segments = if (redditStyle && subPosts.isNotEmpty()) {
                                        listOf(
                                            RailSegment(
                                                level = 0,
                                                connectTop = false,
                                                connectBottom = true
                                            )
                                        )
                                    } else {
                                        emptyList()
                                    }
                                ) {
                                    ParentFloorRow(
                                        postHolder = it,
                                        contentRenders = postContentRenders,
                                        threadAuthorId = thread?.get { author?.id },
                                        canDelete = { p -> p.author_id == account?.uid?.toLongOrNull() || p.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } == account?.uid?.toLongOrNull() },
                                        onUserClick = { user ->
                                            navigator.navigate(UserProfilePageDestination(user.id))
                                        },
                                        onAgree = {
                                            val hasAgreed = it.get { agree?.hasAgree != 0 }
                                            viewModel.send(
                                                SubPostsUiIntent.Agree(
                                                    forumId,
                                                    threadId,
                                                    post?.get { id } ?: postId,
                                                    agree = !hasAgreed
                                                )
                                            )
                                        },
                                        onReplyClick = { p ->
                                            val fid = forum?.get { id } ?: forumId
                                            if (fid != 0L) {
                                                showReplyDialog(
                                                    ReplyArgs(
                                                        forumId = fid,
                                                        forumName = forum?.get { name } ?: "",
                                                        threadId = threadId,
                                                        postId = post?.get { id } ?: postId,
                                                        replyUserId = p.author?.id ?: p.author_id,
                                                        replyUserName = p.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                            ?: p.author?.name,
                                                        replyUserPortrait = p.author?.portrait,
                                                    )
                                                )
                                            }
                                        },
                                        onMenuCopyClick = { text ->
                                            navigator.navigate(CopyTextDialogPageDestination(text))
                                        },
                                        onMenuDeleteClick = {
                                            deleteSubPost = null
                                            confirmDeleteDialogState.show()
                                        },
                                    )
                                }
                            }
                        }
                        itemsIndexed(
                            items = displayRows,
                            key = { _, row -> row.item.id }
                        ) { _, row ->
                            // Phase 175: in Reddit mode the row
                            // carries its inferred depth and
                            // rail segments; in flat mode both
                            // are empty and the list is the
                            // plain server order.
                            ThreadedRail(
                                depth = row.depth,
                                segments = row.segments,
                                branch = row.branch
                            ) {
                                SubPostItem(
                                    item = row.item,
                                    canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } ==  account?.uid?.toLongOrNull() },
                                    threadAuthorId = thread?.get { author?.id },
                                    onUserClick = {
                                        navigator.navigate(UserProfilePageDestination(it.id))
                                    },
                                    onAgree = {
                                        val hasAgreed = it.agree?.hasAgree != 0
                                        viewModel.send(
                                            SubPostsUiIntent.Agree(
                                                forumId,
                                                threadId,
                                                post?.get { id } ?: postId,
                                                subPostId = it.id,
                                                agree = !hasAgreed
                                            )
                                        )
                                    },
                                    onReplyClick = {
                                        val fid = forum?.get { id } ?: forumId
                                        if (fid != 0L) {
                                            showReplyDialog(
                                                ReplyArgs(
                                                    forumId = fid,
                                                    forumName = forum?.get { name } ?: "",
                                                    threadId = threadId,
                                                    postId = post?.get { id } ?: postId,
                                                    subPostId = it.id,
                                                    replyUserId = it.author?.id ?: it.author_id,
                                                    replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                        ?: it.author?.name,
                                                    replyUserPortrait = it.author?.portrait,
                                                )
                                            )
                                        }
                                    },
                                    onMenuCopyClick = {
                                        navigator.navigate(
                                            CopyTextDialogPageDestination(it)
                                        )
                                    },
                                    onMenuDeleteClick = {
                                        deleteSubPost = it.wrapImmutable()
                                        confirmDeleteDialogState.show()
                                    },
                                )
                            }
                        }
                    }
                }
            }
            // Phase 83: the progressive blur band was
            // removed -- the Miuix pipeline renders it
            // black inside the sheet. Phase 98: the user
            // asked for the Miuix edge everywhere it can
            // go, so it returns for the full-page mode
            // only; sheet mode keeps the phase-82 DstIn
            // fade alone.
            if (!isSheet) {
                ProgressiveBlurEdge(
                    backdrop = pageMiuixBackdrop,
                    isTop = true,
                    height = topClearance,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(
                        if (isSheet) Modifier.padding(top = 2.dp)
                        else Modifier.statusBarsPadding().padding(top = 8.dp)
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubPostsGlassButton(backdrop = pageMiuixBackdrop, onClick = onNavigateUp) {
                    Icon(
                        imageVector = if (isSheet) AppIcons.CloseIcon else AppIcons.ArrowBackIcon,
                        contentDescription = stringResource(id = R.string.btn_close),
                        tint = glassContentColor(),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = pageMiuixBackdrop,
                            shape = G2Capsule,
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = titleText,
                        color = glassContentColor(),
                        style = MiuixTheme.textStyles.subtitle,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Phase 76: the reply count rides in the top
                // row as a glass capsule of the same recipe,
                // replacing the old sticky header row.
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = pageMiuixBackdrop,
                            shape = G2Capsule,
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.title_sub_posts_header,
                            totalCount
                        ),
                        color = glassContentColor(),
                        style = MiuixTheme.textStyles.footnote1,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Phase 175: the comment style toggle.
                SubPostsGlassButton(
                    backdrop = pageMiuixBackdrop,
                    onClick = {
                        val newValue = !redditStyle
                        redditStyle = newValue
                        context.appPreferences.subPostsRedditStyle = newValue
                        AppToast.show(
                            context,
                            context.getString(
                                if (newValue) {
                                    R.string.sub_posts_style_reddit
                                } else {
                                    R.string.sub_posts_style_flat
                                }
                            )
                        )
                    },
                ) {
                    Icon(
                        imageVector = if (redditStyle) {
                            AppIcons.AccountTreeIcon
                        } else {
                            AppIcons.FormatListBulletedIcon
                        },
                        contentDescription = stringResource(
                            id = if (redditStyle) {
                                R.string.sub_posts_style_reddit
                            } else {
                                R.string.sub_posts_style_flat
                            }
                        ),
                        tint = glassContentColor(),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!isSheet) {
                    SubPostsGlassButton(
                        backdrop = pageMiuixBackdrop,
                        onClick = {
                            navigator.navigate(
                                ThreadPageDestination(
                                    forumId = forum?.get { id } ?: forumId,
                                    threadId = threadId,
                                    postId = post?.get { id } ?: postId
                                )
                            )
                        },
                    ) {
                        Icon(
                            imageVector = AppIcons.OpenInBrowserIcon,
                            contentDescription = stringResource(id = R.string.btn_open_origin_thread),
                            tint = glassContentColor(),
                        )
                    }
                }
            }
            if (account != null && !context.appPreferences.hideReply) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .padding(bottom = if (context.appPreferences.liftUpBottomBar) 16.dp else 0.dp)
                        .shadow(8.dp, g2Rounded(24.dp), clip = false)
                        .clip(g2Rounded(24.dp))
                        .miuixRecipeGlass(
                            backdrop = pageMiuixBackdrop,
                            shape = g2Rounded(24.dp),
                            cornerRadius = 24.dp,
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(account.portrait),
                        size = Sizes.Tiny,
                        contentDescription = account.name,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .debounceClickable(onClick = {
                                val fid = forum?.get { id } ?: forumId
                                val forumName = forum?.get { name }
                                if (fid != 0L) {
                                    showReplyDialog(
                                        ReplyArgs(
                                            forumId = fid,
                                            forumName = forumName.toString(),
                                            threadId = threadId,
                                            postId = post?.get { id } ?: postId,
                                        )
                                    )
                                }
                            })
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.tip_reply_thread),
                            style = MiuixTheme.textStyles.footnote1,
                            color = glassContentColor().copy(alpha = 0.55f),
                        )
                    }
                }
            }
            // Phase 156: the shared glass composer host
            // (standalone mode only; see the state above).
            if (onReplyRequest == null) {
                ReplyComposerHost(
                    state = replyComposerState,
                    defaultTarget = ReplyArgs(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                    ),
                    backdrop = pageMiuixBackdrop,
                )
            }
        }
    }
    }
}

private fun getDescText(
    time: Long?,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { DateTimeUtils.getRelativeTimeString(App.INSTANCE, it) },
        // Phase 193: skip blanks -- an empty ip used to
        // render a dangling location label.
        ipAddress?.takeIf { it.isNotBlank() }?.let {
            App.INSTANCE.getString(R.string.text_ip_location, it)
        }
    )
    if (texts.isEmpty()) return ""
    return texts.joinToString(" ")
}

/**
 * Phase 174/175: the Reddit thread lines for one row of
 * the sub-posts list, drawn behind the row. Each segment
 * runs on the avatar centre line of its depth level; the
 * avatar slot paints a page-background disc under the
 * avatar, so a line reads as stringing the avatars
 * together. [depth] indents the row's content and
 * [segments] says which levels' lines pass through this
 * row and where each of them starts and stops.
 */
@Composable
private fun ThreadedRail(
    depth: Int = 0,
    segments: List<RailSegment> = emptyList(),
    branch: Boolean = false,
    content: @Composable () -> Unit,
) {
    val lineColor = ExtendedTheme.colors.divider
    Box(
        modifier = Modifier.drawBehind {
            // Phase 180: the avatar's centre is NOT at
            // 16 + 18 dp. The header's text column (name
            // over time, ~46 dp) is taller than the 36 dp
            // avatar and the header row centres the avatar
            // against it, so the centre sits near 40 dp
            // from the row top -- measured on the user's
            // screenshots, where the rail ran ~6 dp high
            // and its ends poked out beside the avatar.
            val centreY = 40.dp.toPx()
            val elbowRadius = if (branch && depth > 0) {
                (ThreadIndentStep - Sizes.Small / 2).toPx()
            } else {
                0f
            }
            for (segment in segments) {
                val centreX = (16.dp + Sizes.Small / 2 + ThreadIndentStep * segment.level).toPx()
                val top = if (segment.connectTop) 0f else centreY
                var bottom = if (segment.connectBottom) size.height else centreY
                // Phase 180: when this row branches off the
                // parent level and that level's line ends
                // here, end the line where the elbow arc
                // leaves it, so the end flows into the
                // curve instead of poking past it.
                if (elbowRadius > 0f && segment.level == depth - 1 && !segment.connectBottom) {
                    bottom = centreY - elbowRadius
                }
                if (bottom > top) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centreX, top),
                        end = Offset(centreX, bottom),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            // Phase 177: the Reddit elbow -- a curve that
            // leaves the parent level's line and bends
            // into this row's avatar.
            if (branch && depth > 0) {
                val parentCentreX = (16.dp + Sizes.Small / 2 + ThreadIndentStep * (depth - 1)).toPx()
                val childCentreX = (16.dp + Sizes.Small / 2 + ThreadIndentStep * depth).toPx()
                val radius = elbowRadius
                if (radius > 0f) {
                    val elbow = Path().apply {
                        moveTo(parentCentreX, centreY - radius)
                        quadraticBezierTo(
                            parentCentreX,
                            centreY,
                            parentCentreX + radius,
                            centreY
                        )
                        lineTo(childCentreX, centreY)
                    }
                    drawPath(
                        path = elbow,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.padding(start = ThreadIndentStep * depth)) {
            content()
        }
    }
}

private const val MAX_THREAD_DEPTH = 4
private val ThreadIndentStep = 28.dp

private data class RailSegment(
    val level: Int,
    val connectTop: Boolean,
    val connectBottom: Boolean,
)

private class SubPostRow(
    val item: SubPostItemData,
    val depth: Int,
    val segments: List<RailSegment>,
    val branch: Boolean = false,
)

/**
 * Phase 175: the reply target of a sub-post, read from
 * its content. A sub-post that replies to another one
 * opens with an optional "回复" text segment followed by
 * an @ segment (type 4) whose uid names the target user;
 * anything else counts as a reply to the floor itself.
 */
private class ReplyTarget(val uid: Long, val name: String?)

private fun leadingReplyTarget(content: List<PbContent>): ReplyTarget? {
    for (segment in content) {
        when (segment.type) {
            4 -> return ReplyTarget(
                uid = segment.uid,
                name = segment.text.trim().removePrefix("@").takeIf { it.isNotEmpty() },
            )
            0, 9, 27, 35, 40 -> {
                val text = segment.text.trim()
                if (text.isEmpty() || text == "回复" || text == "回复：" || text == "回复:") {
                    continue
                }
                // "回复 某人：" baked into a single text segment
                val baked = Regex("^回复\\s+@?([^：:\\s]+)[：:]?$").find(text)
                if (baked != null) {
                    return ReplyTarget(0L, baked.groupValues[1])
                }
                return null
            }
            else -> return null
        }
    }
    return null
}

/**
 * Phase 175: lay the flat sub-post list out for display.
 * In Reddit mode, a sub-post that opens with an @ is
 * hung under the most recent earlier sub-post by that
 * user (the server data carries no parent id, so the
 * tree is inferred), the rows come out depth-first, and
 * each row carries the rail segments to draw. In flat
 * mode the server order stands and no rail is drawn.
 */
private fun buildSubPostRows(
    items: List<SubPostItemData>,
    threaded: Boolean,
): List<SubPostRow> {
    if (!threaded) {
        return items.map { SubPostRow(it, depth = 0, segments = emptyList()) }
    }
    class Node(val item: SubPostItemData) {
        var parent: Node? = null
        var depth: Int = 0
        val children = mutableListOf<Node>()
    }
    val nodes = items.map { Node(it) }
    val lastByAuthor = HashMap<Long, Node>()
    val lastByName = HashMap<String, Node>()
    for (node in nodes) {
        val target = leadingReplyTarget(node.item.subPost.get { content })
        val parent = target?.let { t ->
            lastByAuthor[t.uid] ?: t.name?.let { lastByName[it] }
        }
        if (parent != null) {
            node.parent = parent
            node.depth = minOf(parent.depth + 1, MAX_THREAD_DEPTH - 1)
            parent.children.add(node)
        }
        // Phase 179: key by the author object's id -- the
        // flat author_id field is not always populated --
        // and register names so an @ whose uid does not
        // resolve can still hang by name.
        val sub = node.item.subPost
        val authorId = sub.get { author?.id }?.takeIf { it != 0L }
            ?: sub.get { author_id }.takeIf { it != 0L }
        if (authorId != null) {
            lastByAuthor[authorId] = node
        }
        sub.get { author?.name }?.takeIf { it.isNotEmpty() }?.let { lastByName[it] = node }
        sub.get { author?.nameShow }?.takeIf { it.isNotEmpty() }?.let { lastByName[it] = node }
    }
    // Phase 179: spines are per-thread, not per-level.
    // A level's line exists only inside the subtree of
    // the comment it belongs to: it leaves that
    // comment's avatar and ends at its last descendant's
    // avatar. Comments with no replies carry no line of
    // their own, so unrelated siblings are never strung
    // together (the Phase 176 toucher rule did exactly
    // that, which the user flagged). Only the floor's
    // level-0 line runs the whole list.
    val subtreeEnd = HashMap<Node, Int>()
    val rows = mutableListOf<Pair<Node, List<Node>>>()
    fun dfs(node: Node, path: List<Node>) {
        val myPath = path + node
        rows.add(node to myPath)
        for (child in node.children) {
            dfs(child, myPath)
        }
        subtreeEnd[node] = rows.size - 1
    }
    for (node in nodes) {
        if (node.parent == null) {
            dfs(node, emptyList())
        }
    }
    return rows.mapIndexed { index, (node, path) ->
        val displayDepth = node.depth + 1
        val segments = (0..displayDepth).mapNotNull { level ->
            if (level == 0) {
                RailSegment(
                    level = 0,
                    connectTop = true,
                    connectBottom = index != rows.size - 1,
                )
            } else {
                // Phase 182: the spine belongs to the
                // FIRST path node that reached this level,
                // not the nearest one. With the depth cap,
                // several nodes on the path share the
                // deepest level; picking the nearest made
                // every capped row restart its own line at
                // its avatar (connectTop = false), so the
                // column broke at every row boundary. The
                // first node's subtree spans the whole
                // capped run, so its line now runs through.
                val spine = path.firstOrNull { it.depth + 1 == level }
                    ?: return@mapNotNull null
                if (spine.children.isEmpty()) {
                    return@mapNotNull null
                }
                RailSegment(
                    level = level,
                    connectTop = spine !== node,
                    connectBottom = index != subtreeEnd[spine],
                )
            }
        }
        SubPostRow(
            item = node.item,
            depth = displayDepth,
            segments = segments,
            branch = displayDepth > (node.parent?.depth?.plus(1) ?: 0),
        )
    }
}

@Composable
private fun ParentFloorRow(
    postHolder: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    threadAuthorId: Long? = null,
    canDelete: (Post) -> Boolean = { false },
    onUserClick: (User) -> Unit = {},
    onAgree: () -> Unit = {},
    onReplyClick: (Post) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuDeleteClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val post = remember(postHolder) { postHolder.get() }
    val author = remember(postHolder) { postHolder.get { author }?.wrapImmutable() }
    val hasAgreed = remember(postHolder) {
        postHolder.get { agree?.hasAgree == 1 }
    }
    val agreeNum = remember(postHolder) {
        postHolder.get { agree?.diffAgreeNum ?: 0L }
    }
    val menuState = rememberMenuState()
    // Phase 173: the parent floor stays on this page as a
    // plain row in the sub-post layout -- phase 172 removed
    // the whole comment along with its card, but the user
    // only asked for the card to go.
    LongClickMenu(
        menuState = menuState,
        indication = null,
        menuContent = {
            val showCopy = onMenuCopyClick != null
            val showReply = account != null && !context.appPreferences.hideReply
            val showReport = account != null
            val showDelete = canDelete(post) && onMenuDeleteClick != null
            val replyIndex = if (showCopy) 1 else 0
            val reportIndex = replyIndex + if (showReply) 1 else 0
            val deleteIndex = reportIndex + if (showReport) 1 else 0
            val menuItemCount = deleteIndex + if (showDelete) 1 else 0
            val menuColors = DropdownDefaults.dropdownColors(
                containerColor = Color.Transparent,
                selectedContainerColor = Color.Transparent,
            )
            if (showCopy) {
                DropdownImpl(
                    text = stringResource(id = R.string.menu_copy),
                    optionSize = menuItemCount,
                    isSelected = false,
                    index = 0,
                    dropdownColors = menuColors,
                    onSelectedIndexChange = {
                        onMenuCopyClick!!(contentRenders.joinToString("\n") { it.toString() })
                        menuState.expanded = false
                    }
                )
            }
            if (showReply) {
                DropdownImpl(
                    text = stringResource(id = R.string.btn_reply),
                    optionSize = menuItemCount,
                    isSelected = false,
                    index = replyIndex,
                    dropdownColors = menuColors,
                    onSelectedIndexChange = {
                        onReplyClick(post)
                        menuState.expanded = false
                    }
                )
            }
            if (showReport) {
                DropdownImpl(
                    text = stringResource(id = R.string.title_report),
                    optionSize = menuItemCount,
                    isSelected = false,
                    index = reportIndex,
                    dropdownColors = menuColors,
                    onSelectedIndexChange = {
                        coroutineScope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                post.id.toString()
                            )
                        }
                        menuState.expanded = false
                    }
                )
            }
            if (showDelete) {
                DropdownImpl(
                    text = stringResource(id = R.string.title_delete),
                    optionSize = menuItemCount,
                    isSelected = false,
                    index = deleteIndex,
                    dropdownColors = menuColors,
                    onSelectedIndexChange = {
                        onMenuDeleteClick!!()
                        menuState.expanded = false
                    }
                )
            }
        },
        onClick = { onReplyClick(post) }.takeUnless { context.appPreferences.hideReply || account == null }
    ) {
        Card(
            header = {
                if (author != null) {
                    UserHeader(
                        avatar = {
                            // Phase 174: a page-background disc
                            // under the avatar, so the thread
                            // line passes behind it.
                            Box(
                                modifier = Modifier.background(
                                    ExtendedTheme.colors.background,
                                    CircleShape
                                )
                            ) {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(author.get { portrait }),
                                    size = Sizes.Small,
                                    contentDescription = null
                                )
                            }
                        },
                        name = {
                            ProvideTextStyle(value = MiuixTheme.textStyles.subtitle) {
                                UserNameText(
                                    userName = StringUtil.getUsernameAnnotatedString(
                                        LocalContext.current,
                                        author.get { name },
                                        author.get { nameShow }
                                    ),
                                    userLevel = author.get { level_id },
                                    isLz = author.get { id } == threadAuthorId,
                                    bawuType = author.get { bawuType },
                                )
                            }
                        },
                        desc = {
                            Text(
                                text = getDescText(
                                    postHolder.get { time }.toLong(),
                                    author.get { ip_address }.ifEmpty { author.get { ip } }),
                                style = MiuixTheme.textStyles.footnote2
                            )
                        },
                        onClick = {
                            onUserClick(author.get())
                        }
                    ) {
                        PostAgreeBtn(
                            hasAgreed = hasAgreed,
                            agreeNum = agreeNum,
                            onClick = { onAgree() }
                        )
                    }
                }
            },
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(start = Sizes.Small + 8.dp)
                        .fillMaxWidth()
                ) {
                    contentRenders.fastForEach { it.Render() }
                }
            }
        )
    }
}

@Composable
private fun SubPostItem(
    item: SubPostItemData,
    threadAuthorId: Long? = null,
    canDelete: (SubPostList) -> Boolean = { false },
    onUserClick: (User) -> Unit = {},
    onAgree: (SubPostList) -> Unit = {},
    onReplyClick: (SubPostList) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuDeleteClick: ((SubPostList) -> Unit)? = null,
) {
    val (subPost, contentRenders, blocked) = item
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val author = remember(subPost) { subPost.get { author }?.wrapImmutable() }
    val hasAgreed = remember(subPost) {
        subPost.get { agree?.hasAgree == 1 }
    }
    val agreeNum = remember(subPost) {
        subPost.get { agree?.diffAgreeNum ?: 0L }
    }
    val menuState = rememberMenuState()
    BlockableContent(
        blocked = blocked,
        blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_sub_post), style = MiuixTheme.textStyles.footnote1) }) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Phase 76: no card around sub-post items (the user's
        // call) -- plain rows again, as before phase 74.
        LongClickMenu(
            menuState = menuState,
            indication = null,
            menuContent = {
                val showCopy = onMenuCopyClick != null
                val showReply = account != null && !context.appPreferences.hideReply
                val showReport = account != null
                val showDelete = canDelete(subPost.get()) && onMenuDeleteClick != null
                val replyIndex = if (showCopy) 1 else 0
                val reportIndex = replyIndex + if (showReply) 1 else 0
                val deleteIndex = reportIndex + if (showReport) 1 else 0
                val menuItemCount = deleteIndex + if (showDelete) 1 else 0
                val menuColors = DropdownDefaults.dropdownColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = Color.Transparent,
                )
                if (showCopy) {
                    DropdownImpl(
                        text = stringResource(id = R.string.menu_copy),
                        optionSize = menuItemCount,
                        isSelected = false,
                        index = 0,
                        dropdownColors = menuColors,
                        onSelectedIndexChange = {
                            onMenuCopyClick!!(contentRenders.joinToString("\n") { it.toString() })
                            menuState.expanded = false
                        }
                    )
                }
                if (showReply) {
                    DropdownImpl(
                        text = stringResource(id = R.string.btn_reply),
                        optionSize = menuItemCount,
                        isSelected = false,
                        index = replyIndex,
                        dropdownColors = menuColors,
                        onSelectedIndexChange = {
                            onReplyClick(subPost.get())
                            menuState.expanded = false
                        }
                    )
                }
                if (showReport) {
                    DropdownImpl(
                        text = stringResource(id = R.string.title_report),
                        optionSize = menuItemCount,
                        isSelected = false,
                        index = reportIndex,
                        dropdownColors = menuColors,
                        onSelectedIndexChange = {
                            coroutineScope.launch {
                                TiebaUtil.reportPost(
                                    context,
                                    navigator,
                                    subPost.get { id }.toString()
                                )
                            }
                            menuState.expanded = false
                        }
                    )
                }
                if (showDelete) {
                    DropdownImpl(
                        text = stringResource(id = R.string.title_delete),
                        optionSize = menuItemCount,
                        isSelected = false,
                        index = deleteIndex,
                        dropdownColors = menuColors,
                        onSelectedIndexChange = {
                            onMenuDeleteClick!!(subPost.get())
                            menuState.expanded = false
                        }
                    )
                }
            },
            onClick = { onReplyClick(subPost.get()) }.takeUnless { context.appPreferences.hideReply || account == null }
        ) {
            Card(
                header = {
                    if (author != null) {
                        UserHeader(
                            avatar = {
                                // Phase 174: a page-background
                                // disc under the avatar, so the
                                // thread line passes behind it.
                                Box(
                                    modifier = Modifier.background(
                                        ExtendedTheme.colors.background,
                                        CircleShape
                                    )
                                ) {
                                    Avatar(
                                        data = StringUtil.getAvatarUrl(author.get { portrait }),
                                        size = Sizes.Small,
                                        contentDescription = null
                                    )
                                }
                            },
                            name = {
                                ProvideTextStyle(value = MiuixTheme.textStyles.subtitle) {
                                    UserNameText(
                                        userName = StringUtil.getUsernameAnnotatedString(
                                            LocalContext.current,
                                            author.get { name },
                                            author.get { nameShow }
                                        ),
                                        userLevel = author.get { level_id },
                                        isLz = author.get { id } == threadAuthorId,
                                        bawuType = author.get { bawuType },
                                    )
                                }
                            },
                            desc = {
                                Text(
                                    // No IP location on sub-posts
                                    // (user's call); the parent
                                    // post above keeps its own.
                                    text = getDescText(
                                        subPost.get { time }.toLong(),
                                        null),
                                    style = MiuixTheme.textStyles.footnote2
                                )
                            },
                            onClick = {
                                onUserClick(author.get())
                            }
                        ) {
                            PostAgreeBtn(
                                hasAgreed = hasAgreed,
                                agreeNum = agreeNum,
                                onClick = { onAgree(subPost.get()) }
                            )
                        }
                    }
                },
                content = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(start = Sizes.Small + 8.dp)
                            .fillMaxWidth()
                    ) {
                        contentRenders.fastForEach { it.Render() }
                    }
                }
            )
        }
    }
}
/**
 * Phase 74: the thread page's floating glass circle button,
 * same recipe (Kyant backdrop, 20dp blur + vibrancy + lens,
 * 65% tint, G2 capsule).
 */
@Composable
private fun SubPostsGlassButton(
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
 * Phase 192: the sub-posts load-more pill with Miuix's
 * stock spinner (the shared DefaultIndicator still uses
 * the Material one). Same pill shape and texts as the
 * default; only the loading animation changes.
 */
@Composable
private fun SubPostsLoadMoreIndicator(
    isLoading: Boolean,
    loadEnd: Boolean,
    willLoad: Boolean,
) {
    Surface(
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(100),
        color = ExtendedTheme.colors.loadMoreIndicator,
        contentColor = ExtendedTheme.colors.text
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(10.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                InfiniteProgressIndicator()
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.text_loading),
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            } else if (loadEnd) {
                Text(
                    text = stringResource(id = R.string.no_more),
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            } else {
                Text(
                    text = if (willLoad) {
                        stringResource(id = R.string.release_to_load)
                    } else {
                        stringResource(id = R.string.pull_to_load)
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
