package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalPaneEmbedded
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPage
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.collections.immutable.persistentListOf
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource

@Composable
fun NotificationsListPage(
    type: NotificationsType,
    topPadding: Dp = 0.dp,
    viewModel: NotificationsListViewModel = when (type) {
        NotificationsType.ReplyMe -> pageViewModel<NotificationsListUiIntent, ReplyMeListViewModel>()
        NotificationsType.AtMe -> pageViewModel<NotificationsListUiIntent, AtMeListViewModel>()
        NotificationsType.AgreeMe -> pageViewModel<NotificationsListUiIntent, AgreeMeListViewModel>()
    }
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(NotificationsListUiIntent.Refresh)
        viewModel.initialized = true
    }
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::hasMore,
        initial = true
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::data,
        initial = persistentListOf()
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::currentPage,
        initial = 1
    )
    val lazyListState = rememberLazyListState()
    // Phase 748: pull-to-refresh lands new messages at
    // the head of the list, but the keyed LazyColumn
    // anchors the previously first visible item, so the
    // new rows end up above the viewport and the user
    // has to scroll up by hand to see them. Arm a
    // scroll-to-top on the pull itself (recording the
    // head key at that moment) and fire it only when
    // the refreshed data actually has a different head:
    // a refresh with nothing new, a failed refresh,
    // LoadMore appends, tab switches and the first load
    // never move the list. scrollToItem (instant)
    // rather than animate: the new head is already in
    // place while the refresh header retracts, instead
    // of a long animated sweep fighting the retract.
    var pullRefreshArmed by remember { mutableStateOf(false) }
    var pullRefreshHeadKey by remember { mutableStateOf<String?>(null) }
    fun headKey(): String? = data.firstOrNull()?.let {
        "${it.info.postId}_${it.info.replyer?.id}_${it.info.time}"
    }
    LaunchedEffect(data) {
        if (pullRefreshArmed && data.isNotEmpty() &&
            headKey() != pullRefreshHeadKey
        ) {
            pullRefreshArmed = false
            lazyListState.scrollToItem(0)
        }
    }
    val skeletonVisible = data.isEmpty() && isRefreshing
    // Phase 695: notification list-detail two-pane. The
    // list lives inside the main page's 760dp content cap
    // beside the 262dp rail, so the window size class
    // cannot tell whether two panes fit -- measure the
    // actual width handed to this page instead. At
    // >= 720dp the list takes 340dp and the tapped thread
    // renders embedded beside it; below that the layout
    // and push navigation are exactly as before.
    // Selection is per notification type (each tab is its
    // own instance) and survives width changes, so
    // narrowing and widening again keeps the open thread.
    var selected by remember(type) {
        mutableStateOf<Pair<Long, Long>?>(null)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val twoPane = maxWidth >= 720.dp
    // Plain threads switch the detail pane in two-pane
    // mode and push as before otherwise; floor (sub-post)
    // entries keep pushing SubPostsPage in both modes.
    // Phase 785: each sub-tab binds its own expansion
    // source marker (766 mechanism), so a card in one
    // pager page never lends its source to another
    // tab's entry and no-source entries slide in.
    val expandSource = when (type) {
        NotificationsType.ReplyMe -> "msg-reply"
        NotificationsType.AtMe -> "msg-at"
        NotificationsType.AgreeMe -> "msg-agree"
    }
    fun openThread(threadId: Long, postId: Long) {
        if (twoPane) {
            selected = threadId to postId
        } else {
            navigator.navigate(
                ThreadPageDestination(
                    threadId = threadId,
                    postId = postId,
                    expandSource = expandSource
                )
            )
        }
    }
    Row(modifier = Modifier.fillMaxSize()) {
    Box(
        modifier = if (twoPane) {
            Modifier.width(340.dp).fillMaxHeight()
        } else {
            Modifier.fillMaxSize()
        }
    ) {
    SkeletonCrossfade(
        visible = skeletonVisible,
        modifier = Modifier.fillMaxSize(),
        skeleton = { RowListSkeleton(topPadding = topPadding + 4.dp) },
    ) {
        HyperPullRefreshBox(
            isRefreshing = isRefreshing && data.isNotEmpty(),
            onRefresh = {
                // Phase 748: record the head before the
                // refresh replaces the list (see above).
                pullRefreshHeadKey = headKey()
                pullRefreshArmed = true
                viewModel.send(NotificationsListUiIntent.Refresh)
            },
            topPadding = topPadding
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LoadMoreLayout(
                    isLoading = isLoadingMore,
                    onLoadMore = { viewModel.send(NotificationsListUiIntent.LoadMore(currentPage + 1)) },
                    loadEnd = !hasMore,
                    lazyListState = lazyListState,
                ) {
                    MyLazyColumn(
                        contentPadding = PaddingValues(top = 4.dp + topPadding, bottom = FloatingBarClearance),
                        state = lazyListState,
                    ) {
                        items(
                            items = data,
                            key = { "${it.info.postId}_${it.info.replyer?.id}_${it.info.time}" },
                        ) { (info, blocked) ->
                            // Phase 695: in the 340dp list
                            // pane the Container's Expanded
                            // 0.75 fraction would shrink
                            // cards to ~255dp; fluid keeps
                            // them at pane width. Single
                            // column keeps the fraction.
                            // Phase 785: the card is the
                            // expansion source for the page
                            // its main tap pushes -- thread
                            // page, or sub-posts for floor
                            // entries (which push in both
                            // modes). Two-pane plain threads
                            // render embedded, so no source
                            // is bound there; blocked rows
                            // and unparseable thread ids
                            // stay inert as before. The
                            // bound value is field-for-field
                            // the pushed route (766).
                            val cardThreadId =
                                info.threadId?.toLongOrNull()
                            val cardRoute = if (blocked) {
                                null
                            } else {
                                cardThreadId?.let { threadId ->
                                    if (info.isFloor == "1") {
                                        SubPostsPageDestination(
                                            threadId = threadId,
                                            postId = 0,
                                            subPostId = info.postId
                                                ?.toLongOrNull() ?: 0,
                                            loadFromSubPost = true,
                                            expandSource = expandSource
                                        )
                                    } else if (twoPane) {
                                        null
                                    } else {
                                        ThreadPageDestination(
                                            threadId = threadId,
                                            postId = info.postId
                                                ?.toLongOrNull() ?: 0,
                                            expandSource = expandSource
                                        )
                                    }
                                }
                            }
                            Container(fluid = twoPane) {
                      // Phase 31: notification rows become Miuix cards, same
                      // recipe as the feed cards (phases 20/21/28/30).
                      MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            // Phase 785: press-prefetch the
                            // thread first screen (778);
                            // floor entries benefit too --
                            // the sub-posts page loads the
                            // same thread behind it.
                            .onPressPrefetch {
                                if (!blocked && cardThreadId != null) {
                                    PbPageRepository.prefetch(
                                        cardThreadId, null
                                    )
                                }
                            }
                            .then(
                                if (cardRoute != null) {
                                    Modifier.tiebaNavTransitionSource(
                                        route = cardRoute,
                                        cornerRadius = 16.dp,
                                        containerColor = MiuixTheme
                                            .colorScheme.surfaceContainer,
                                        sourceKey = "msg-$expandSource-" +
                                            "${info.postId}_" +
                                            "${info.replyer?.id}_" +
                                            "${info.time}",
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        insideMargin = PaddingValues(0.dp),
                        colors = hyperCardColors(),
                      ) {
                        BlockableContent(
                            blocked = blocked,
                            blockedTip = {
                                BlockTip {
                                    Text(
                                        text = stringResource(id = R.string.tip_blocked_message),
                                        style = LocalTextStyle.current,
                                    )
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .debounceClickable(onClick =  {
                                        // Ids are nullable server
                                        // strings: without a valid
                                        // thread id there is nowhere
                                        // to go; a missing post id
                                        // uses 0, the destinations'
                                        // own unspecified default.
                                        info.threadId?.toLongOrNull()?.let { threadId ->
                                            if (info.isFloor == "1") {
                                                navigator.navigate(
                                                    SubPostsPageDestination(
                                                        threadId = threadId,
                                                        //quotePid引用不确定，可能为postId，也可能未subPostId,导致子楼加载失败或者子回复异常
                                                        //先传0，在子楼页面获取正确的postId
                                                        postId = 0,
                                                        subPostId = info.postId?.toLongOrNull() ?: 0,
                                                        loadFromSubPost = true,
                                                        expandSource = expandSource
                                                    )
                                                )
                                            } else {
                                                openThread(
                                                    threadId,
                                                    info.postId?.toLongOrNull() ?: 0
                                                )
                                            }
                                        }
                                    })
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (info.replyer != null) {
                                    UserHeader(
                                        avatar = {
                                            Avatar(
                                                data = StringUtil.getAvatarUrl(info.replyer.portrait),
                                                size = Sizes.Small,
                                                contentDescription = null
                                            )
                                        },
                                        name = {
                                            Text(
                                                // Phase 624: route
                                                // through the dual-name
                                                // formatter so the
                                                // show-both switch
                                                // applies here too.
                                                text = StringUtil.getUsernameAnnotatedString(
                                                    LocalContext.current,
                                                    info.replyer.name ?: "",
                                                    info.replyer.nameShow
                                                ),
                                                style = LocalTextStyle.current,
                                            )
                                        },
                                        onClick = {
                                            info.replyer.id?.toLongOrNull()?.let { uid ->
                                                navigator.navigate(UserProfilePageDestination(uid))
                                            }
                                        },
                                        desc = {
                                            Text(
                                                // Missing/malformed
                                                // time shows nothing
                                                // rather than crashing
                                                // (or a 1970 date).
                                                text = info.time
                                                    ?.takeIf { it.toLongOrNull() != null }
                                                    ?.let {
                                                        DateTimeUtils.getRelativeTimeString(
                                                            LocalContext.current,
                                                            it
                                                        )
                                                    }.orEmpty(),
                                                style = LocalTextStyle.current,
                                            )
                                        },
                                    ) {}
                                }
                                if (type == NotificationsType.AgreeMe) {
                                    Text(
                                        text = stringResource(
                                            id = if (info.agreeIsThread) {
                                                R.string.text_agree_my_thread
                                            } else {
                                                R.string.text_agree_my_post
                                            }
                                        ),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style = MiuixTheme.textStyles.footnote1,
                                    )
                                }
                                // Phase 510: notification content is a
                                // plain string (no PbContent segments),
                                // so @mentions never got the theme
                                // colour the thread page gives type-4
                                // segments. Highlight them here.
                                val mentionColor = MiuixTheme.colorScheme.primary
                                // Phase 719: a liked thread has no
                                // post content, so rendering the
                                // empty string still reserved a
                                // blank line (plus the column's
                                // 8dp gaps) between the agree text
                                // and the title chip. Skip the row
                                // entirely when there is no content.
                                if (!info.content.isNullOrBlank()) {
                                    val contentText = remember(info.content, mentionColor) {
                                        highlightMentions(info.content ?: "", mentionColor)
                                    }
                                    EmoticonText(text = contentText)
                                }
                                val quoteText = if (type == NotificationsType.ReplyMe) {
                                    if ("1" == info.isFloor) {
                                        info.quoteContent
                                    } else {
                                        stringResource(
                                            id = R.string.text_message_list_item_reply_my_thread,
                                            info.title ?: ""
                                        )
                                    }
                                } else if (type == NotificationsType.AgreeMe) {
                                    // The thread title is the context chip for likes.
                                    info.title
                                } else {
                                    info.title
                                }
                                if (quoteText != null) {
                                    // Phase 510: quote box was
                                    // secondaryContainer/onSecondaryContainer,
                                    // neutral grey since phase 371 retired
                                    // its theme mapping -- the user's own
                                    // quoted comment read all grey. Use
                                    // primaryContainer/onPrimaryContainer
                                    // (theme tint, same fix as chips in
                                    // 377).
                                    val quoteAnnotated = remember(quoteText, mentionColor) {
                                        highlightMentions(quoteText, mentionColor)
                                    }
                                    EmoticonText(
                                        text = quoteAnnotated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .debounceClickable(onClick =  {
                                                info.threadId?.toLongOrNull()?.let { threadId ->
                                                    if (info.isFloor == "1") {
                                                        navigator.navigate(
                                                            SubPostsPageDestination(
                                                                threadId = threadId,
                                                                postId = info.quotePid?.toLongOrNull() ?: 0,
                                                                subPostId = info.postId?.toLongOrNull() ?: 0,
                                                                loadFromSubPost = true,
                                                                // Quote tap
                                                                // carries
                                                                // quotePid,
                                                                // unlike the
                                                                // bound card
                                                                // route, so
                                                                // it slides
                                                                // in instead
                                                                // of borrowing
                                                                // the source.
                                                                expandSource = expandSource
                                                            )
                                                        )
                                                    } else {
                                                        openThread(
                                                            threadId,
                                                            info.postId?.toLongOrNull() ?: 0
                                                        )
                                                    }
                                                }
                                            })
                                            .background(
                                                MiuixTheme.colorScheme.primaryContainer,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(8.dp),
                                        color = MiuixTheme.colorScheme.onPrimaryContainer,
                                        style = MiuixTheme.textStyles.footnote1,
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
    if (twoPane) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val sel = selected
            if (sel == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 120.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = "选择一条通知查看",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme
                            .onBackgroundVariant,
                    )
                }
            } else {
                CompositionLocalProvider(
                    LocalPaneEmbedded provides true
                ) {
                    // Keyed by thread/post so switching
                    // notifications swaps the whole page
                    // state; the keyed view model matters
                    // too -- the default pageViewModel()
                    // would hand back the first thread's
                    // already-initialised instance from
                    // the main page's store and never load
                    // the newly selected thread.
                    key(sel.first, sel.second) {
                        ThreadPage(
                            threadId = sel.first,
                            postId = sel.second,
                            navigator = navigator,
                            viewModel = pageViewModel(
                                key = "notif_thread_${type}_" +
                                    "${sel.first}_${sel.second}"
                            ),
                        )
                    }
                }
            }
        }
    }
    }
    }
}

/**
 * Phase 510: colour @mentions in plain notification text with the
 * theme primary, matching the thread page's type-4 segment colour.
 * A mention runs from '@' to the next whitespace or punctuation.
 */
private val MentionRegex =
    Regex("""@[^\s@：:，,。．.！!？?、；;（）()\[\]【】<>《》"'“”‘’]+""")

private fun highlightMentions(text: String, color: Color): AnnotatedString {
    if (!text.contains('@')) return AnnotatedString(text)
    return buildAnnotatedString {
        var last = 0
        for (match in MentionRegex.findAll(text)) {
            append(text.substring(last, match.range.first))
            withStyle(SpanStyle(color = color)) {
                append(match.value)
            }
            last = match.range.last + 1
        }
        append(text.substring(last))
    }
}
