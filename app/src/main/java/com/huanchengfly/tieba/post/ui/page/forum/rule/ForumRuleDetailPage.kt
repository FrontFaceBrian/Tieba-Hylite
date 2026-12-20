package com.huanchengfly.tieba.post.ui.page.forum.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTextStyle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf


@Destination
@Composable
fun ForumRuleDetailPage(
    forumId: Long,
    navigator: DestinationsNavigator,
    viewModel: ForumRuleDetailViewModel = pageViewModel(),
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumRuleDetailUiIntent.Load(forumId))
        viewModel.initialized = true
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::isLoading,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::error,
        initial = null
    )
    val title by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::title,
        initial = ""
    )
    val publishTime by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::publishTime,
        initial = ""
    )
    val preface by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::preface,
        initial = ""
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::data,
        initial = persistentListOf()
    )
    val author by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::author,
        initial = null
    )

    ProvideNavigator(navigator = navigator) {
        // Phase 97: HyperOS chrome -- floating glass title
        // bar over the recorded content (shared GlassChrome).
        val dualBackdrops = rememberDualGlassBackdrops()
        ProvideTeakMorphBackdrop(dualBackdrops.miuix)
        val topClearance = glassTopClearance()
        val ruleScrollState = rememberScrollState()
        val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Phase 125: phase-120 About scheme -- content at
        // least viewport + 96dp tall; blank at the bottom.
        val ruleViewportH = maxHeight
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = data.isEmpty(),
            isError = error != null,
            isLoading = isLoading,
            onReload = {
                viewModel.send(ForumRuleDetailUiIntent.Load(forumId))
            },
            errorScreen = { ErrorScreen(error = error.getOrNull()) }
        ) {
            MyScaffold(
                backgroundColor = Color.Transparent,
            ) {
                // Phase 366: record only the scroll content; the
                // scaffold popup host stays outside (audit 8).
                Box(modifier = Modifier.fillMaxSize().glassRecord(dualBackdrops)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .nestedScroll(
                            topBarScrollBehavior.nestedScrollConnection,
                        )
                        .verticalScroll(ruleScrollState)
                        // Phase 126: inside the scrollable, see SettingsPage.
                        .heightIn(min = ruleViewportH + 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Phase 122: full-height viewport -- the bar-zone
                    // inset is in-flow, so text slides under the
                    // progressive blur instead of hard-clipping.
                    Spacer(modifier = Modifier.height(topClearance + CollapseChromeDefaults.LargeTitleBlockHeight))
                    Text(text = title, style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Bold))
                    author?.let {
                        UserHeader(
                            avatar = {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(it.get { portrait }),
                                    size = Sizes.Small,
                                    contentDescription = null
                                )
                            },
                            name = {
                                Text(
                                    text = StringUtil.getUsernameAnnotatedString(
                                        LocalContext.current,
                                        it.get { user_name },
                                        it.get { name_show },
                                        LocalContentColor.current
                                    ),
                                    style = MiuixTheme.textStyles.subtitle
                                )
                            },
                            desc = (@Composable {
                                Text(text = publishTime, style = MiuixTheme.textStyles.footnote2)
                            }).takeIf { publishTime.isNotEmpty() }
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProvideTextStyle(value = MiuixTheme.textStyles.body2) {
                            Text(text = preface, style = MiuixTheme.textStyles.body2)
                            data.fastForEach {
                                if (it.title.isNotEmpty()) {
                                    Text(
                                        text = it.title,
                                        style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    it.contentRenders.fastForEach { render ->
                                        render.Render()
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
            GlassCollapsingTopBar(
                backdrop = dualBackdrops.miuix,
                // Phase 442: stock progressive band restored
                // (441 turned it off). The jagged blocks were
                // state-triggered, not content-inherent:
                // continuous scrolling never showed them, but
                // scroll-once-then-tap ends the gesture, the
                // nested-scroll onPostFling settles the bar
                // fully collapsed (collapsedFraction = 1, so
                // band alpha is full) at its shortest band
                // height, compressing the gradient tail into
                // a steep ramp -- dense bare text sitting in
                // that tail downsamples into jagged blocks.
                // A 40dp overhang stretches the tail back out
                // and the alpha cap keeps the settled band
                // from going fully opaque over the text.
                bandOverhang = 40.dp,
                backgroundAlpha = { 0.85f },
                title = stringResource(id = R.string.title_forum_rule),
                scrollBehavior = topBarScrollBehavior,
                onBack = { navigator.navigateUp() },
                modifier = Modifier.align(Alignment.TopCenter),
                isContentScrolled = ruleScrollState.value > 0,
            )
        }
        }
    }
}