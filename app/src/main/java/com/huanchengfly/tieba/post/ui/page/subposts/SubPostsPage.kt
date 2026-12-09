package com.huanchengfly.tieba.post.ui.page.subposts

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
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.LIQUID_GLASS_ENABLED
import com.huanchengfly.tieba.post.ui.common.g2Rounded
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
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
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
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

    viewModel.onEvent<SubPostsUiEvent.ScrollToSubPosts> {
        delay(20)
        lazyListState.scrollToItem(1 + subPosts.indexOfFirst { it.id == subPostId })
    }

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
    val pageBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val pageMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(pageBackground, wallpaperSource)
        drawContent()
    }
    ProvideTeakMorphBackdrop(pageMiuixBackdrop)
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
    val glassTint = glassTintColor(0.65f)
    val glassTintStrong = glassTintColor(0.7f)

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
        isLoading = isRefreshing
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
                                    connectTop = false,
                                    connectBottom = subPosts.isNotEmpty()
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
                            items = subPosts,
                            key = { _, subPost -> subPost.id }
                        ) { index, item ->
                            // Phase 174: each row draws its own
                            // thread-line segment behind its avatar
                            // (see ThreadedRail); the 172 side rail
                            // that ran beside the replies is gone.
                            ThreadedRail(
                                connectBottom = index < subPosts.lastIndex
                            ) {
                                SubPostItem(
                                    item = item,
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
                        imageVector = if (isSheet) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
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
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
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
                        fontSize = 13.sp,
                        maxLines = 1,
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
                            imageVector = Icons.Rounded.OpenInBrowser,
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
                            fontSize = 13.sp,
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

private fun getDescText(
    time: Long?,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { DateTimeUtils.getRelativeTimeString(App.INSTANCE, it) },
        ipAddress?.let { App.INSTANCE.getString(R.string.text_ip_location, it) }
    )
    if (texts.isEmpty()) return ""
    return texts.joinToString(" ")
}

/**
 * Phase 174: the Reddit thread line for one row of the
 * sub-posts list, drawn behind the row on the avatar
 * column's centre line. The avatar slot paints a
 * page-background disc under the avatar, so the line
 * reads as stringing the avatars together; neighbouring
 * rows' segments join into one continuous line.
 * [connectTop] / [connectBottom] trim this row's segment
 * at the ends of the chain.
 */
@Composable
private fun ThreadedRail(
    connectTop: Boolean = true,
    connectBottom: Boolean = true,
    content: @Composable () -> Unit,
) {
    val lineColor = ExtendedTheme.colors.divider
    Box(
        modifier = Modifier.drawBehind {
            val centreX = (16.dp + Sizes.Small / 2).toPx()
            val centreY = (16.dp + Sizes.Small / 2).toPx()
            val top = if (connectTop) 0f else centreY
            val bottom = if (connectBottom) size.height else centreY
            if (bottom > top) {
                drawLine(
                    color = lineColor,
                    start = Offset(centreX, top),
                    end = Offset(centreX, bottom),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }
    ) {
        content()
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
            if (onMenuCopyClick != null) {
                DropdownMenuItem(
                    onClick = {
                        onMenuCopyClick(contentRenders.joinToString("\n") { it.toString() })
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.menu_copy))
                }
            }
            if (account != null) {
                if (!context.appPreferences.hideReply) {
                    DropdownMenuItem(
                        onClick = {
                            onReplyClick(post)
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.btn_reply))
                    }
                }
                DropdownMenuItem(
                    onClick = {
                        coroutineScope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                post.id.toString()
                            )
                        }
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.title_report))
                }
            }
            if (canDelete(post) && onMenuDeleteClick != null) {
                DropdownMenuItem(
                    onClick = {
                        onMenuDeleteClick()
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.title_delete))
                }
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
                        },
                        desc = {
                            Text(
                                text = getDescText(
                                    postHolder.get { time }.toLong(),
                                    author.get { ip_address })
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
        blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_sub_post)) }) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Phase 76: no card around sub-post items (the user's
        // call) -- plain rows again, as before phase 74.
        LongClickMenu(
            menuState = menuState,
            indication = null,
            menuContent = {
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuCopyClick(contentRenders.joinToString("\n") { it.toString() })
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.menu_copy))
                    }
                }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(subPost.get())
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = R.string.btn_reply))
                        }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                TiebaUtil.reportPost(
                                    context,
                                    navigator,
                                    subPost.get { id }.toString()
                                )
                            }
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_report))
                    }
                }
                if (canDelete(subPost.get()) && onMenuDeleteClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuDeleteClick(subPost.get())
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_delete))
                    }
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
                            },
                            desc = {
                                Text(
                                    text = getDescText(
                                        subPost.get { time }.toLong(),
                                        author.get { ip_address })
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
    val tint = glassTintColor(0.65f)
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
