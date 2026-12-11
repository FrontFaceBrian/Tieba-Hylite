package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class)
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
    val skeletonVisible = data.isEmpty() && isRefreshing
    val contentAlpha by animateFloatAsState(
        targetValue = if (skeletonVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "skeletonContentAlpha",
    )
    HyperPullRefreshBox(
        isRefreshing = isRefreshing && data.isNotEmpty(),
        onRefresh = { viewModel.send(NotificationsListUiIntent.Refresh) },
        topPadding = topPadding
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        LoadMoreLayout(
            modifier = Modifier.graphicsLayer { alpha = contentAlpha },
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
                    Container {
                      // Phase 31: notification rows become Miuix cards, same
                      // recipe as the feed cards (phases 20/21/28/30).
                      MiuixCard(pressFeedbackType = PressFeedbackType.Tilt,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        insideMargin = PaddingValues(0.dp),
                        colors = hyperCardColors(),
                      ) {
                        BlockableContent(
                            blocked = blocked,
                            blockedTip = {
                                BlockTip {
                                    Text(
                                        text = stringResource(id = R.string.tip_blocked_message)
                                    )
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .debounceClickable(onClick =  {
                                        if (info.isFloor == "1") {
                                            navigator.navigate(
                                                SubPostsPageDestination(
                                                    threadId = info.threadId!!.toLong(),
                                                    //postId = if (info.quotePid != null) info.quotePid.toLong() else 0,
                                                    //quotePid引用不确定，可能为postId，也可能未subPostId,导致子楼加载失败或者子回复异常
                                                    //先传0，在子楼页面获取正确的postId
                                                    postId = 0,
                                                    subPostId = info.postId!!.toLong(),
                                                    loadFromSubPost = true
                                                )
                                            )
                                        } else {
                                            navigator.navigate(
                                                ThreadPageDestination(
                                                    threadId = info.threadId!!.toLong(),
                                                    postId = info.postId!!.toLong()
                                                )
                                            )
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
                                                text = info.replyer.nameShow ?: info.replyer.name
                                                ?: ""
                                            )
                                        },
                                        onClick = {
                                            navigator.navigate(UserProfilePageDestination(info.replyer.id!!.toLong()))
                                        },
                                        desc = {
                                            Text(
                                                text = DateTimeUtils.getRelativeTimeString(
                                                    LocalContext.current,
                                                    info.time!!
                                                )
                                            )
                                        },
                                    ) {}
                                }
                                if (type == NotificationsType.AgreeMe) {
                                    Text(
                                        text = stringResource(
                                            id = if (info.postId == "0") {
                                                R.string.text_agree_my_thread
                                            } else {
                                                R.string.text_agree_my_post
                                            }
                                        ),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        fontSize = 13.sp,
                                    )
                                }
                                EmoticonText(text = info.content ?: "")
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
                                    EmoticonText(
                                        text = quoteText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .debounceClickable(onClick =  {
                                                if (info.isFloor == "1") {
                                                    navigator.navigate(
                                                        SubPostsPageDestination(
                                                            threadId = info.threadId!!.toLong(),
                                                            postId = if (info.quotePid != null) info.quotePid.toLong() else 0,
                                                            subPostId = info.postId!!.toLong(),
                                                            loadFromSubPost = true
                                                        )
                                                    )
                                                } else {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            threadId = info.threadId!!.toLong(),
                                                            postId = info.postId!!.toLong()
                                                        )
                                                    )
                                                }
                                            })
                                            .background(
                                                ExtendedTheme.colors.chip,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(8.dp),
                                        color = ExtendedTheme.colors.onChip,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                      }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = data.isEmpty() && isRefreshing,
            enter = fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(durationMillis = 350, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.985f, animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize(),
        ) {
            RowListSkeleton(topPadding = topPadding + 4.dp)
        }
        }

    }
}