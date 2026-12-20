package com.huanchengfly.tieba.post.ui.page.settings.block

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.page.destinations.BlockListPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * Phase 238: rebuilt on the Miuix settings kit. Keys,
 * defaults and summaries carried over unchanged.
 */
@Destination
@Composable
fun BlockSettingsPage(
    navigator: DestinationsNavigator
) {
    SettingsScaffold(
        title = stringResource(id = R.string.title_block_settings),
        onBack = { navigator.navigateUp() },
    ) {
        val blockVideoSummary =
            stringResource(id = R.string.settings_block_video_summary)
        val showFollowedOnlySummary =
            stringResource(id = R.string.settings_show_followed_only_summary)
        SettingsGroup {
            SettingsArrowRow(
                icon = AppIcons.BlockIcon,
                title = stringResource(id = R.string.title_block_list),
                onClick = { navigator.navigate(BlockListPageDestination) },
            )
            SettingsSwitchRow(
                key = "hideBlockedContent",
                icon = AppIcons.HideSourceIcon,
                title = stringResource(id = R.string.settings_hide_blocked_content),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "blockVideo",
                icon = AppIcons.VideocamOffIcon,
                title = stringResource(id = R.string.settings_block_video),
                summary = { blockVideoSummary },
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "showFollowedOnly",
                icon = AppIcons.FollowedOnlyIcon,
                title = stringResource(id = R.string.settings_show_followed_only),
                summary = { showFollowedOnlySummary },
                defaultChecked = false,
            )
        }
    }
}
