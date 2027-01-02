package com.huanchengfly.tieba.post.ui.page.search.forum

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.SearchForumBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.search.SearchUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalShouldLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.RowListSkeleton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import kotlinx.collections.immutable.persistentListOf
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import androidx.compose.ui.platform.LocalContext
import com.huanchengfly.tieba.post.repository.FrsPageRepository
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.page.forum.getSortType
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchForumPage(
    keyword: String,
    topPadding: Dp = 0.dp,
    viewModel: SearchForumViewModel = pageViewModel(),
) {
    val navigator = LocalNavigator.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(SearchForumUiIntent.Refresh(keyword))
        viewModel.initialized = true
    }
    val currentKeyword by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::keyword,
        initial = ""
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::isRefreshing,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::error,
        initial = null
    )
    val exactMatchForum by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::exactMatchForum,
        initial = null
    )
    val fuzzyMatchForumList by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::fuzzyMatchForumList,
        initial = persistentListOf()
    )

    val showExactMatchResult by remember {
        derivedStateOf { exactMatchForum != null }
    }
    val showFuzzyMatchResult by remember {
        derivedStateOf { fuzzyMatchForumList.isNotEmpty() }
    }


    val isEmpty by remember {
        derivedStateOf { !showExactMatchResult && !showFuzzyMatchResult }
    }

    onGlobalEvent<SearchUiEvent.KeywordChanged> {
        viewModel.send(SearchForumUiIntent.Refresh(it.keyword))
    }
    val shouldLoad = LocalShouldLoad.current
    LaunchedEffect(currentKeyword) {
        if (currentKeyword.isNotEmpty() && keyword != currentKeyword) {
            if (shouldLoad) {
                viewModel.send(SearchForumUiIntent.Refresh(keyword))
            } else {
                viewModel.initialized = false
            }
        }
    }

    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = isEmpty,
        isError = error != null,
        isLoading = isRefreshing,
        onReload = { viewModel.send(SearchForumUiIntent.Refresh(keyword)) },
        errorScreen = {
            error?.let {
                val (e) = it
                ErrorScreen(error = e)
            }
        }
    ,
        loadingScreen = { RowListSkeleton(topPadding = topPadding) }) {
        HyperPullRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.send(SearchForumUiIntent.Refresh(keyword)) },
            topPadding = topPadding,
            modifier = Modifier
                .fillMaxSize()
        ) {
            MyLazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = topPadding)) {
                exactMatchForum?.let { forum ->
                    item(key = "ExactMatchHeader") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ExtendedTheme.colors.background)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            MiuixText(
                                text = stringResource(id = R.string.title_exact_match),
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                    item(key = "ExactMatch") {
                        SearchForumItem(
                            item = forum,
                            // Phase 802: exact and fuzzy rows
                            // can hold the same forum, so each
                            // section binds its own marker.
                            expandSource = "search-forum-exact",
                            onClick = {
                                navigator.navigate(
                                    ForumPageDestination(
                                        forum.forumName.orEmpty(),
                                        expandSource = "search-forum-exact",
                                    )
                                )
                            }
                        )
                    }
                }
                if (showFuzzyMatchResult) {
                    item(key = "FuzzyMatchHeader") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ExtendedTheme.colors.background)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            MiuixText(
                                text = stringResource(id = R.string.title_fuzzy_match),
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                    items(fuzzyMatchForumList) {
                        SearchForumItem(
                            item = it,
                            expandSource = "search-forum-fuzzy",
                            onClick = {
                                navigator.navigate(
                                    ForumPageDestination(
                                        it.forumName.orEmpty(),
                                        expandSource = "search-forum-fuzzy",
                                    )
                                )
                            }
                        )
                    }
                }
            }

        }
    }

}

@Composable
private fun SearchForumItem(
    item: SearchForumBean.ForumInfoBean,
    expandSource: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val forumName = item.forumName.orEmpty()
    // Phase 111: Miuix card row -- avatar, name, one meta
    // line (followers / posts) and the slogan, in Miuix
    // type and tones. The app Chips are gone.
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            // Phase 802: press-prefetch + expansion source
            // (766/778 recipe); an empty forum name binds
            // nothing, matching the inert click target.
            .then(
                if (forumName.isNotEmpty()) {
                    Modifier
                        .onPressPrefetch {
                            FrsPageRepository.prefetch(
                                forumName,
                                getSortType(context, forumName),
                            )
                        }
                        .navTransitionSource(
                            route = ForumPageDestination(
                                forumName,
                                expandSource = expandSource,
                            ),
                            cornerRadius = 16.dp,
                            containerColor = MiuixTheme.colorScheme.surfaceContainer,
                            sourceKey = "forum-$expandSource-${item.forumId ?: forumName}",
                        )
                } else {
                    Modifier
                }
            ),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Avatar(
                data = item.avatar,
                size = Sizes.Medium,
                contentDescription = item.forumNameShow
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MiuixText(
                    text = stringResource(id = R.string.title_forum, item.forumNameShow.orEmpty()),
                    style = MiuixTheme.textStyles.headline2,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                MiuixText(
                    text = stringResource(id = R.string.forum_concern_num, item.concernNum) +
                        " \u00b7 " +
                        stringResource(id = R.string.forum_post_num, item.postNum),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                )
                if (!item.intro.isNullOrEmpty()) {
                    MiuixText(
                        text = item.slogan.orEmpty(),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
