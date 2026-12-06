package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MoreSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberElasticCollapseState
import com.huanchengfly.tieba.post.ui.widgets.compose.elasticCollapse
import com.huanchengfly.tieba.post.ui.widgets.compose.LargeTitleSpacer
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.SmallTitle

@Composable
internal fun LeadingIcon(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides ExtendedTheme.colors.primary) {
        content()
        Spacer(modifier = Modifier.width(56.dp))
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NowAccountItem(
    account: Account?,
    modifier: Modifier = Modifier
) {
    val navigator = LocalNavigator.current
    if (account != null) {
        TextPref(
            title = stringResource(id = R.string.title_account_manage),
            summary = stringResource(id = R.string.summary_now_account, account.nameShow ?: account.name),
            enabled = true,
            onClick = { navigator.navigate(AccountManagePageDestination) },
            leadingIcon = {
                LeadingIcon {
                    Avatar(
                        data = StringUtil.getAvatarUrl(account.portrait),
                        size = Sizes.Small,
                        contentDescription = null
                    )
                }
            },
            modifier = modifier,
        )
    } else {
        TextPref(
            title = stringResource(id = R.string.title_account_manage),
            summary = stringResource(id = R.string.summary_not_logged_in),
            enabled = true,
            onClick = { navigator.navigate(LoginPageDestination) },
            leadingIcon = {
                LeadingIcon {
                    AvatarIcon(
                        icon = Icons.Rounded.AccountCircle,
                        size = Sizes.Small,
                        contentDescription = stringResource(id = R.string.title_new_account),
                        color = ExtendedTheme.colors.onChip,
                        backgroundColor = ExtendedTheme.colors.chip,
                    )
                }
            },
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun SettingsPage(
    navigator: DestinationsNavigator,
) {
    ProvideNavigator(navigator = navigator) {
    // Phase 98: the settings hub gets the glass chrome
    // too (it was the last page still on the solid toolbar),
    // so it can carry the Miuix progressive edge like the
    // rest of the app.
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val settingsScrollState = rememberScrollState()
    val collapseState = rememberCollapseScrollState(settingsScrollState)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Phase 125: phase-120 About scheme -- the column is
        // at least viewport + 96dp tall, so it always has
        // real scroll travel; the extra is blank at the
        // bottom (content is top-aligned).
        val settingsViewportH = maxHeight
        Scaffold(
            modifier = Modifier.glassRecord(dualBackdrops),
            backgroundColor = Color.Transparent,
        ) {
            // HyperOS 4 shell: Miuix SmallTitle + Card grouping.
            // This page previously used PrefsScreen, but none of its rows are
            // DataStore-backed widgets (all are navigation TextPrefs), so the
            // grouping is laid out directly. Every row below keeps its original
            // title, summary, icon, and navigation target. The rows themselves
            // are NOT replaced with Miuix ArrowPreference/BasicComponent: they
            // rely on the app's custom LeadingIcon + Avatar/AvatarIcon leading
            // content and the PrefsListItem text styling, which Miuix rows do
            // not reproduce; only the grouping containers are Miuix here.
            Column(
                modifier = Modifier
                    .padding(it)
                    .fillMaxSize()
                    .verticalScroll(settingsScrollState)
                    // Phase 126: heightIn must sit INSIDE the
                    // scrollable (125 had it outside, where the
                    // parent's finite max height clamped it
                    // back to the viewport -- no travel).
                    .heightIn(min = settingsViewportH + 96.dp)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Phase 100: the large title's reserved
                // block; the title itself is foreground
                // chrome in CollapsingTopBar below.
                // Phase 122: full-height scroll viewport --
                // the bar-zone inset lives INSIDE the scroll
                // content, so cards slide under the bar's
                // progressive blur instead of hard-clipping
                // at a viewport edge below it.
                Spacer(modifier = Modifier.height(topClearance))
                LargeTitleSpacer()
                Card(pressFeedbackType = PressFeedbackType.Tilt) {
                    NowAccountItem(account = LocalAccount.current)
                }
                Column {
                    SmallTitle(text = stringResource(id = R.string.title_settings_general))
                    Card(pressFeedbackType = PressFeedbackType.Tilt) {
                        TextPref(
                            title = stringResource(id = R.string.title_block_settings),
                            summary = stringResource(id = R.string.summary_block_settings),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_settings_block),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(BlockSettingsPageDestination) }
                        )
                        TextPref(
                            title = stringResource(id = R.string.title_settings_custom),
                            summary = stringResource(id = R.string.summary_settings_custom),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_brush_black_24dp),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(CustomSettingsPageDestination) }
                        )
                        TextPref(
                            title = stringResource(id = R.string.title_settings_read_habit),
                            summary = stringResource(id = R.string.summary_settings_habit),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_dashboard_customize_black_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(HabitSettingsPageDestination) }
                        )
                        TextPref(
                            title = stringResource(id = R.string.title_oksign),
                            summary = stringResource(id = R.string.summary_settings_oksign),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_rocket_launch_black_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = {
                                navigator.navigate(OKSignSettingsPageDestination)
                            }
                        )
                        TextPref(
                            title = stringResource(id = R.string.title_settings_more),
                            summary = stringResource(id = R.string.summary_settings_more),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_more_horiz_black_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = {
                                navigator.navigate(MoreSettingsPageDestination)
                            }
                        )
                    }
                }
            }
        }
        // Phase 100: scroll-linked collapsing bar
        // (large title + progressive blur + small
        // title + glass-base back button).
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_settings),
            scrollState = collapseState,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
    }
}