package com.huanchengfly.tieba.post.ui.page.forum.detail

import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.RecommendForumInfo
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.SmallTitle
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.HyperGlassTitleBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import androidx.compose.foundation.ScrollState
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import androidx.compose.foundation.layout.Box
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.ProfileSkeleton

@Destination
@Composable
fun ForumDetailPage(
    forumId: Long,
    navigator: DestinationsNavigator,
    viewModel: ForumDetailViewModel = pageViewModel(),
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumDetailUiIntent.Load(forumId))
        viewModel.initialized = true
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumDetailUiState::isLoading,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ForumDetailUiState::error,
        initial = null
    )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumDetailUiState::forumInfo,
        initial = null
    )

    val isEmpty by remember {
        derivedStateOf { forumInfo == null }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }

        // Phase 97: HyperOS chrome -- floating glass title
        // bar over the recorded content (shared GlassChrome).
        val dualBackdrops = rememberDualGlassBackdrops()
        ProvideTeakMorphBackdrop(dualBackdrops.miuix)
        val topClearance = glassTopClearance()
        val detailScrollState = rememberScrollState()
        val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
        Box(modifier = Modifier.fillMaxSize()) {
    StateScreen(
        isEmpty = isEmpty,
        isError = isError,
        isLoading = isLoading,
        onReload = {
            viewModel.send(ForumDetailUiIntent.Load(forumId))
        },
        errorScreen = {
            ErrorScreen(error = error.getOrNull())
        },
        // Phase 491: skeleton instead of the default
        // spinner (audit item 5), condense via
        // StateScreen's SkeletonCrossfade (490).
        loadingScreen = {
            ProfileSkeleton(
                topPadding = topClearance +
                    CollapseChromeDefaults.LargeTitleBlockHeight
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            // Phase 366: recording on the content container, not
            // the scaffold -- the scaffold's popup host must stay
            // outside the recorded subtree (audit item 8).
            Box(modifier = Modifier.fillMaxSize().glassRecord(dualBackdrops)) {
            Container(modifier = Modifier.padding(paddingValues)) {
                forumInfo?.let {
                    ForumDetailContent(
                        forumInfo = it,
                        scrollState = detailScrollState,
                        scrollBehavior = topBarScrollBehavior,
                        topInset = topClearance,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            }
        }
            GlassCollapsingTopBar(
                backdrop = dualBackdrops.miuix,
                title = stringResource(id = R.string.title_forum_info),
                scrollBehavior = topBarScrollBehavior,
                onBack = { navigator.navigateUp() },
                modifier = Modifier.align(Alignment.TopCenter),
                isContentScrolled = detailScrollState.value > 0,
            )
        }
    }
}

@Composable
private fun ForumDetailContent(
    forumInfo: ImmutableHolder<RecommendForumInfo>,
    scrollState: ScrollState,
    scrollBehavior: ScrollBehavior,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
) {
    val intro = remember(forumInfo) {
        forumInfo.get { content.plainText }
    }
    // HyperOS 4 shell (phase 2): Miuix Card grouping, same layout pattern
    // as the settings page — header + stats in one card, intro under a
    // SmallTitle in its own card.
    BoxWithConstraints {
        // Phase 125: phase-120 About scheme -- content at
        // least viewport + 96dp tall; blank at the bottom.
        val detailViewportH = maxHeight
    Column(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(scrollState)
            // Phase 126: inside the scrollable, see SettingsPage.
            .heightIn(min = detailViewportH + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Phase 122: full-height viewport -- the bar-zone
        // inset is in-flow (see the rules page).
        Spacer(modifier = Modifier.height(topInset + CollapseChromeDefaults.LargeTitleBlockHeight))
        Card(pressFeedbackType = rememberCardPressFeedbackType()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(
                        data = forumInfo.get { avatar },
                        size = Sizes.Medium,
                        contentDescription = null,
                    )
                    Text(
                        text = stringResource(id = R.string.title_forum, forumInfo.get { forum_name }),
                        style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatCardItem(
                        statNum = forumInfo.get { member_count },
                        statText = stringResource(id = R.string.text_stat_follow)
                    )
                    HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                    StatCardItem(
                        statNum = forumInfo.get { thread_count },
                        statText = stringResource(id = R.string.text_stat_threads)
                    )
                }
            }
        }
        Column {
            SmallTitle(text = stringResource(id = R.string.title_forum_intro))
            Card(pressFeedbackType = rememberCardPressFeedbackType()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = forumInfo.get { slogan }, style = MiuixTheme.textStyles.body2)
                    Text(text = intro, style = MiuixTheme.textStyles.body2)
                }
            }
        }
    }
    }
}

@Composable
private fun RowScope.StatCardItem(
    statNum: Int,
    statText: String,
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = statNum.getShortNumString(),
            style = MiuixTheme.textStyles.title3,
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
            style = MiuixTheme.textStyles.footnote1,
            color = ExtendedTheme.colors.textSecondary
        )
    }
}

@Preview("ForumDetailPage", backgroundColor = 0xFFFFFFFF, showBackground = true)
@Composable
fun PreviewForumDetailPage() {
    TiebaLiteTheme {
        ForumDetailContent(
            forumInfo = RecommendForumInfo(
                forum_name = "minecraft",
                slogan = "位于百度贴吧的像素点之家",
                content = listOf(
                    PbContent(
                        type = 0,
                        text = "minecraft……",
                    )
                ),
                member_count = 2520287,
                thread_count = 31531580
            ).wrapImmutable(),
            scrollState = rememberScrollState(),
            scrollBehavior = rememberGlassTopBarScrollBehavior(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}