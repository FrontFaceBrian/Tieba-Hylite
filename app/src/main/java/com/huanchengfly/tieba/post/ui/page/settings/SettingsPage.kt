package com.huanchengfly.tieba.post.ui.page.settings

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalPaneEmbedded
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.settings.block.BlockSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.custom.CustomSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.habit.HabitSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.more.MoreSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.oksign.OKSignSettingsPage
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MoreSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

/**
 * Phase 236: settings hub rebuilt on the Miuix settings kit
 * (SettingsKit.kt). Same entries and destinations as before;
 * the account row became a proper account card.
 */
/**
 * Phase 694: settings entries that can render as the
 * detail pane of the wide two-pane layout. Account manage
 * stays a pushed destination (it is account state, not a
 * settings group).
 */
private enum class SettingsPane {
    Block, Custom, Habit, OKSign, More
}

@Destination
@Composable
fun SettingsPage(
    navigator: DestinationsNavigator,
) {
    ProvideNavigator(navigator = navigator) {
        // Phase 694: tablet two-pane. On Expanded windows
        // (>= 840dp) the hub becomes the list pane and the
        // selected group renders embedded beside it
        // instead of being pushed; narrower windows keep
        // the exact single-column push navigation.
        // Phase 695: the threshold drops to Medium
        // (>= 600dp) with a narrower 300dp hub, so a
        // portrait tablet / folded-open window gets the
        // two-pane layout too; Expanded keeps the 360dp
        // hub and Compact is unchanged.
        val widthSizeClass = LocalWindowSizeClass.current
            .widthSizeClass
        val twoPane = widthSizeClass >= WindowWidthSizeClass.Medium
        if (!twoPane) {
            SettingsHub(
                navigator = navigator,
                onSelect = null,
            )
        } else {
            var selected by rememberSaveable {
                mutableStateOf(SettingsPane.Custom)
            }
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(
                            if (widthSizeClass ==
                                WindowWidthSizeClass.Expanded
                            ) 360.dp else 300.dp
                        )
                        .fillMaxHeight()
                ) {
                    SettingsHub(
                        navigator = navigator,
                        onSelect = { selected = it },
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CompositionLocalProvider(
                        LocalPaneEmbedded provides true
                    ) {
                        when (selected) {
                            SettingsPane.Block ->
                                BlockSettingsPage(navigator)
                            SettingsPane.Custom ->
                                CustomSettingsPage(navigator)
                            SettingsPane.Habit ->
                                HabitSettingsPage(navigator)
                            SettingsPane.OKSign ->
                                OKSignSettingsPage(navigator)
                            SettingsPane.More ->
                                MoreSettingsPage(navigator)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHub(
    navigator: DestinationsNavigator,
    // Null on narrow windows: rows push their destination
    // as before. Non-null in the two-pane layout: rows
    // only switch the detail pane.
    onSelect: ((SettingsPane) -> Unit)?,
) {
        SettingsScaffold(
            title = stringResource(id = R.string.title_settings),
            onBack = { navigator.navigateUp() },
        ) {
            val account = LocalAccount.current
            Card(
                pressFeedbackType = rememberCardPressFeedbackType(),
                insideMargin = PaddingValues(0.dp),
                colors = hyperCardColors(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navigator.navigate(
                                if (account != null) {
                                    AccountManagePageDestination
                                } else {
                                    LoginPageDestination
                                }
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(account?.portrait),
                        size = Sizes.Large,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (account != null) {
                                account.nameShow ?: account.name ?: ""
                            } else {
                                stringResource(id = R.string.title_account_manage)
                            },
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (account != null) {
                                stringResource(
                                    id = R.string.summary_now_account,
                                    account.nameShow ?: account.name ?: ""
                                )
                            } else {
                                stringResource(id = R.string.summary_not_logged_in)
                            },
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ChevronRightIcon,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            SettingsGroup(title = stringResource(id = R.string.title_settings_general)) {
                SettingsArrowRow(
                    title = stringResource(id = R.string.title_block_settings),
                    summary = stringResource(id = R.string.summary_block_settings),
                    onClick = {
                        if (onSelect != null) {
                            onSelect(SettingsPane.Block)
                        } else {
                            navigator.navigate(BlockSettingsPageDestination)
                        }
                    },
                )
                SettingsArrowRow(
                    title = stringResource(id = R.string.title_settings_custom),
                    summary = stringResource(id = R.string.summary_settings_custom),
                    onClick = {
                        if (onSelect != null) {
                            onSelect(SettingsPane.Custom)
                        } else {
                            navigator.navigate(CustomSettingsPageDestination)
                        }
                    },
                )
                SettingsArrowRow(
                    title = stringResource(id = R.string.title_settings_read_habit),
                    summary = stringResource(id = R.string.summary_settings_habit),
                    onClick = {
                        if (onSelect != null) {
                            onSelect(SettingsPane.Habit)
                        } else {
                            navigator.navigate(HabitSettingsPageDestination)
                        }
                    },
                )
                SettingsArrowRow(
                    title = stringResource(id = R.string.title_oksign),
                    summary = stringResource(id = R.string.summary_settings_oksign),
                    onClick = {
                        if (onSelect != null) {
                            onSelect(SettingsPane.OKSign)
                        } else {
                            navigator.navigate(OKSignSettingsPageDestination)
                        }
                    },
                )
                SettingsArrowRow(
                    title = stringResource(id = R.string.title_settings_more),
                    summary = stringResource(id = R.string.summary_settings_more),
                    onClick = {
                        if (onSelect != null) {
                            onSelect(SettingsPane.More)
                        } else {
                            navigator.navigate(MoreSettingsPageDestination)
                        }
                    },
                )
            }
        }
}
