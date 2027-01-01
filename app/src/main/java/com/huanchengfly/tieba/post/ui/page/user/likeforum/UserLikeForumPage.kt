package com.huanchengfly.tieba.post.ui.page.user.likeforum

import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.api.models.UserLikeForumBean
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultEmptyScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import androidx.compose.ui.platform.LocalContext
import com.huanchengfly.tieba.post.repository.FrsPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.page.forum.getSortType
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource

@Composable
fun UserLikeForumPage(
    uid: Long,
    fluid: Boolean = false,
    enablePullRefresh: Boolean = false,
    // Phase 94: top inset for full-height hosts (profile page).
    topPadding: Dp = 0.dp,
    // Phase 95: hoisted for the profile page's header collapse.
    lazyListState: LazyListState = rememberLazyListState(),
    viewModel: UserLikeForumViewModel = pageViewModel(),
) {
    val navigator = LocalNavigator.current

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(UserLikeForumUiIntent.Refresh(uid))
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::isLoadingMore,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::error,
        initial = null
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::hasMore,
        initial = false
    )
    val forums by viewModel.uiState.collectPartialAsState(
        prop1 = UserLikeForumUiState::forums,
        initial = persistentListOf()
    )

    val isEmpty by remember {
        derivedStateOf { forums.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "user_profile" }
    ) {
        viewModel.send(UserLikeForumUiIntent.Refresh(uid))
    }

    // Phase 189: fill the page -- without fillMaxSize the
    // StateScreen box wrapped the loading indicator and
    // parked it at the top of the pager page instead of
    // centring it on first entry.
    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = isEmpty,
        isError = isError,
        isLoading = isRefreshing,
        onReload = {
            viewModel.send(UserLikeForumUiIntent.Refresh(uid))
        },
        // Phase 245: both states sit below the profile
        // chrome like the list does (topPadding), instead
        // of starting under the collapsing bar.
        errorScreen = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
                contentAlignment = Alignment.Center,
            ) {
                ErrorScreen(error = error.getOrNull())
            }
        },
        loadingScreen = { RowListSkeleton(topPadding = topPadding) },
        emptyScreen = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
                contentAlignment = Alignment.Center,
            ) {
                DefaultEmptyScreen()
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
                    viewModel.send(UserLikeForumUiIntent.LoadMore(uid, currentPage))
                },
                loadEnd = !hasMore,
                lazyListState = lazyListState
            ) {
                UserLikeForumList(
                    data = forums,
                    fluid = fluid,
                    topPadding = topPadding,
                    onClickForum = { forumBean ->
                        forumBean.name?.let {
                            navigator.navigate(ForumPageDestination(it, expandSource = "profile-like-forum"))
                        }
                    },
                    lazyListState = lazyListState
                )
            }

        }
    }
}

@Composable
private fun UserLikeForumList(
    data: ImmutableList<UserLikeForumBean.ForumBean>,
    onClickForum: (UserLikeForumBean.ForumBean) -> Unit,
    fluid: Boolean = false,
    topPadding: Dp = 0.dp,
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    MyLazyColumn(state = lazyListState, contentPadding = PaddingValues(top = topPadding)) {
        items(
            items = data,
            key = { it.id }
        ) {
            Container(fluid = fluid) {
                // Phase 188: forum rows become Miuix cards,
                // same pattern as the feed lists (12/5
                // margins, Tilt press feedback).
                MiuixCard(
                    pressFeedbackType = rememberCardPressFeedbackType(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        // Phase 789: press-prefetch + expansion source,
                        // same pattern as the home forum cards (766/778).
                        .then(
                            it.name?.let { forumName ->
                                Modifier
                                    .onPressPrefetch {
                                        FrsPageRepository.prefetch(
                                            forumName,
                                            getSortType(context, forumName),
                                        )
                                    }
                                    .tiebaNavTransitionSource(
                                        route = ForumPageDestination(
                                            forumName,
                                            expandSource = "profile-like-forum",
                                        ),
                                        cornerRadius = 16.dp,
                                        containerColor = MiuixTheme.colorScheme.surfaceContainer,
                                        sourceKey = "forum-profile-like-${it.id}",
                                    )
                            } ?: Modifier
                        ),
                    insideMargin = PaddingValues(0.dp),
                    colors = hyperCardColors(),
                ) {
                    UserLikeForumItem(
                        item = it,
                        onClick = {
                            onClickForum(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UserLikeForumItem(
    item: UserLikeForumBean.ForumBean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Avatar(
            data = item.avatar,
            size = Sizes.Medium,
            contentDescription = null
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = item.name.orEmpty(), style = MiuixTheme.textStyles.subtitle)
            item.slogan.takeUnless { it.isNullOrEmpty() }?.let {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.body2,
                    color = ExtendedTheme.colors.textSecondary
                )
            }
        }
    }
}