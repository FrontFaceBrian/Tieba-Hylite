package com.huanchengfly.tieba.post.ui.page.user.post

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.fastForEach
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.PostInfoList
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

@Composable
fun UserPostPage(
    uid: Long,
    isThread: Boolean = true,
    fluid: Boolean = false,
    enablePullRefresh: Boolean = false,
    // Phase 94: top inset for full-height hosts (profile page
    // overlay header); the list and the placeholder screens pad
    // their tops by it while scrolling underneath.
    topPadding: Dp = 0.dp,
    // Phase 95: hoisted so the profile page can drive its header
    // collapse from this list's scroll offset.
    lazyListState: LazyListState = rememberLazyListState(),
    viewModel: UserPostViewModel = pageViewModel(key = if (isThread) "user_thread_$uid" else "user_post_$uid"),
) {
    val navigator = LocalNavigator.current

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(UserPostUiIntent.Refresh(uid, isThread))
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::isLoadingMore,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::error,
        initial = null
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::hasMore,
        initial = false
    )
    val posts by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::posts,
        initial = persistentListOf()
    )
    val hidePost by viewModel.uiState.collectPartialAsState(
        prop1 = UserPostUiState::hidePost,
        initial = false
    )

    val isEmpty by remember {
        derivedStateOf { posts.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "user_profile" }
    ) {
        viewModel.send(UserPostUiIntent.Refresh(uid, isThread))
    }

    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = isEmpty,
        isError = isError,
        isLoading = isRefreshing,
        onReload = {
            viewModel.send(UserPostUiIntent.Refresh(uid, isThread))
        },
        loadingScreen = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(modifier = Modifier.padding(top = topPadding)) {
                    repeat(4) {
                        FeedCardPlaceholder()
                    }
                }
            }
        },
        errorScreen = { ErrorScreen(error = error.getOrNull()) },
        emptyScreen = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = topPadding + 16.dp, bottom = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (hidePost) {
                    TipScreen(
                        title = { Text(text = stringResource(id = R.string.title_user_hide_post), style = LocalTextStyle.current) },
                        image = {
                            val composition by rememberLottieComposition(
                                LottieCompositionSpec.RawRes(
                                    R.raw.lottie_hide
                                )
                            )
                            LottieAnimation(
                                composition = composition,
                                iterations = LottieConstants.IterateForever,
                                modifier = Modifier
                                    .padding(vertical = 16.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(2.5f)
                            )
                        },
                        scrollable = false,
                    )
                } else {
                    TipScreen(
                        title = { Text(text = stringResource(id = R.string.title_empty), style = LocalTextStyle.current) },
                        image = {
                            val composition by rememberLottieComposition(
                                LottieCompositionSpec.RawRes(
                                    R.raw.lottie_empty_box
                                )
                            )
                            LottieAnimation(
                                composition = composition,
                                iterations = LottieConstants.IterateForever,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f)
                            )
                        },
                        actions = {
                            if (canReload) {
                                Button(onClick = { reload() }) {
                                    Text(text = stringResource(id = R.string.btn_refresh), style = LocalTextStyle.current)
                                }
                            }
                        },
                        scrollable = false,
                    )
                }
            }
        },
    ) {

        HyperPullRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = ::reload,
            enabled = enablePullRefresh
        ) {
            LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = {
                    viewModel.send(UserPostUiIntent.LoadMore(uid, isThread, currentPage))
                },
                loadEnd = !hasMore,
                lazyListState = lazyListState
            ) {
                UserPostList(
                    data = posts,
                    fluid = fluid,
                    topPadding = topPadding,
                    lazyListState = lazyListState,
                    onClickItem = { threadId, postId, isSubPost ->
                        // Phase 788: markers match the bound
                        // sources in UserPostList/UserPostItem.
                        if (postId == null) {
                            navigator.navigate(
                                ThreadPageDestination(
                                    threadId,
                                    expandSource = "profile-thread",
                                )
                            )
                        } else {
                            if (isSubPost) {
                                navigator.navigate(
                                    SubPostsPageDestination(
                                        threadId = threadId,
                                        subPostId = postId,
                                        loadFromSubPost = true,
                                        expandSource = "profile-reply-sub",
                                    )
                                )
                            } else {
                                navigator.navigate(
                                    ThreadPageDestination(
                                        threadId,
                                        postId = postId,
                                        scrollToReply = true,
                                        expandSource = "profile-reply",
                                    )
                                )
                            }
                        }
                    },
                    onAgreeItem = {
                        viewModel.send(
                            UserPostUiIntent.Agree(
                                it.thread_id,
                                it.post_id,
                                it.agree?.hasAgree ?: 0
                            )
                        )
                    },
                    onClickReply = {
                        navigator.navigate(
                            ThreadPageDestination(
                                it.thread_id,
                                it.forum_id,
                                scrollToReply = true
                            )
                        )
                    },
                    onClickUser = {
                        navigator.navigate(UserProfilePageDestination(it))
                    },
                    onClickForum = {
                        navigator.navigate(ForumPageDestination(it))
                    },
                    onClickOriginThread = {
                        navigator.navigate(ThreadPageDestination(it))
                    },
                    onClickQuoteThread = {
                        navigator.navigate(
                            ThreadPageDestination(
                                it,
                                expandSource = "profile-quote",
                            )
                        )
                    },
                )
            }

        }
    }
}

@Composable
private fun UserPostList(
    data: ImmutableList<PostListItemData>,
    fluid: Boolean = false,
    topPadding: Dp = 0.dp,
    lazyListState: LazyListState = rememberLazyListState(),
    onClickItem: (threadId: Long, postId: Long?, isSubPost: Boolean) -> Unit = { _, _, _ -> },
    onAgreeItem: (PostInfoList) -> Unit = {},
    onClickReply: (PostInfoList) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (threadId: Long) -> Unit = {},
    onClickQuoteThread: (threadId: Long) -> Unit = {},
) {
    MyLazyColumn(state = lazyListState, contentPadding = PaddingValues(top = topPadding)) {
        items(
            items = data,
            key = {
                "${it.data.get { thread_id }}_${it.data.get { post_id }}"
            }
        ) { itemData ->
            Container(fluid = fluid) {
                MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        .then(
                            // Phase 788: thread cards expand
                            // from the whole card; reply cards
                            // bind per reply region inside
                            // UserPostItem instead (one card can
                            // hold several reply targets).
                            if (itemData.isThread) {
                                Modifier
                                    .onPressPrefetch {
                                        PbPageRepository.prefetch(
                                            itemData.data.get { thread_id },
                                            itemData.data.get { forum_id },
                                        )
                                    }
                                    .tiebaNavTransitionSource(
                                        route = ThreadPageDestination(
                                            itemData.data.get { thread_id },
                                            expandSource = "profile-thread",
                                        ),
                                        cornerRadius = 16.dp,
                                        containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                        sourceKey = "profile-thread-${itemData.data.get { thread_id }}-${itemData.data.get { post_id }}",
                                    )
                            } else Modifier
                        ),
                    insideMargin = PaddingValues(0.dp),
                    colors = hyperCardColors(),
                ) {
                UserPostItem(
                    post = itemData,
                    onClick = onClickItem,
                    onAgree = onAgreeItem,
                    onClickReply = onClickReply,
                    onClickUser = onClickUser,
                    onClickForum = onClickForum,
                    onClickOriginThread = onClickOriginThread,
                    onClickQuoteThread = onClickQuoteThread,
                )
                }
            }
        }
    }
}

@Composable
fun UserPostItem(
    post: PostListItemData,
    onAgree: (PostInfoList) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (threadId: Long, postId: Long?, isSubPost: Boolean) -> Unit = { _, _, _ -> },
    onClickReply: (PostInfoList) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (threadId: Long) -> Unit = {},
    onClickQuoteThread: (threadId: Long) -> Unit = {},
) {
    val item = post.data
    if (post.isThread) {
        FeedCard(
            item = item,
            onClick = { onClick(it.thread_id, null, false) },
            onAgree = onAgree,
            modifier = modifier,
            onClickReply = onClickReply,
            onClickUser = onClickUser,
            onClickForum = onClickForum,
            onClickOriginThread = { onClickOriginThread(it.tid.toLong()) },
        )
    } else {
        Card(
            header = {
                UserHeader(
                    nameProvider = { item.get { user_name } },
                    nameShowProvider = { item.get { name_show } },
                    portraitProvider = { item.get { user_portrait } },
                    onClick = {
                        onClickUser(item.get { user_id })
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            },
            content = {
                Column {
                    post.contents.fastForEach {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                // Phase 788: each reply region
                                // is its own expansion source;
                                // route value equals the pushed
                                // destination in onClickItem.
                                .onPressPrefetch {
                                    PbPageRepository.prefetch(
                                        item.get { thread_id },
                                        item.get { forum_id },
                                    )
                                }
                                .tiebaNavTransitionSource(
                                    route = if (it.isSubPost) {
                                        SubPostsPageDestination(
                                            threadId = item.get { thread_id },
                                            subPostId = it.postId,
                                            loadFromSubPost = true,
                                            expandSource = "profile-reply-sub",
                                        )
                                    } else {
                                        ThreadPageDestination(
                                            item.get { thread_id },
                                            postId = it.postId,
                                            scrollToReply = true,
                                            expandSource = "profile-reply",
                                        )
                                    },
                                    cornerRadius = 12.dp,
                                    containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                    sourceKey = "profile-reply-${item.get { thread_id }}-${it.postId}",
                                )
                                .clickable {
                                    onClick(
                                        item.get { thread_id },
                                        it.postId,
                                        it.isSubPost
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            // Phase 615: colour the @mention
                            // (reply target) with the theme
                            // primary, like the thread page's
                            // type-4 segments and phase 510's
                            // notification mentions.
                            val mentionColor = MiuixTheme.colorScheme.primary
                            Text(
                                text = if (it.mentionRanges.isEmpty()) {
                                    AnnotatedString(it.contentText)
                                } else {
                                    buildAnnotatedString {
                                        append(it.contentText)
                                        it.mentionRanges.fastForEach { range ->
                                            addStyle(
                                                SpanStyle(color = mentionColor),
                                                range.first,
                                                range.last + 1,
                                            )
                                        }
                                    }
                                },
                                style = MiuixTheme.textStyles.body2,
                                color = ExtendedTheme.colors.text,
                            )

                            Text(
                                text = DateTimeUtils.getRelativeTimeString(
                                    LocalContext.current,
                                    it.createTime
                                ),
                                style = MiuixTheme.textStyles.footnote2,
                                color = ExtendedTheme.colors.textSecondary,
                            )
                        }
                    }
                }

                // Phase 623: the reply-target quote ("回复：…",
                // carried in title) was a neutral floorCard box,
                // while the same quote in 回复我的 (phase 510) is
                // primaryContainer/onPrimaryContainer. Match it:
                // theme-tinted box, @mentions inside in primary.
                val quoteMentionColor = MiuixTheme.colorScheme.primary
                Text(
                    text = highlightReplyMentions(
                        item.get { title },
                        quoteMentionColor,
                    ),
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.primaryContainer)
                        // Phase 788: quote box expands into
                        // the origin thread.
                        .onPressPrefetch {
                            PbPageRepository.prefetch(
                                item.get { thread_id },
                                item.get { forum_id },
                            )
                        }
                        .tiebaNavTransitionSource(
                            route = ThreadPageDestination(
                                item.get { thread_id },
                                expandSource = "profile-quote",
                            ),
                            cornerRadius = 6.dp,
                            containerColor = MiuixTheme.colorScheme.primaryContainer,
                            sourceKey = "profile-quote-${item.get { thread_id }}-${item.get { post_id }}",
                        )
                        .clickable {
                            onClickQuoteThread(item.get { thread_id })
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onPrimaryContainer,
                )
            },
            modifier = modifier,
            contentPadding = PaddingValues(0.dp),
        )
    }
}
/**
* Phase 623: colour @mentions in the plain reply-target quote
* with the theme primary, same rule as phase 510's notification
* highlightMentions (a mention runs from '@' to the next
* whitespace or punctuation).
*/
private val ReplyMentionRegex =
Regex("""@[^\s@：:，,。．.！!？?、；;（）()\[\]<>《》"'“”‘’]+""")

private fun highlightReplyMentions(text: String, color: Color): AnnotatedString {
if (!text.contains('@')) return AnnotatedString(text)
return buildAnnotatedString {
append(text)
ReplyMentionRegex.findAll(text).forEach { match ->
addStyle(
SpanStyle(color = color),
match.range.first,
match.range.last + 1,
)
}
}
}
