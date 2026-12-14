package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPref
import com.huanchengfly.tieba.post.ui.page.destinations.FontSizePageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconChip
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * Phase 236: rebuilt on the Miuix settings kit. Every key,
 * default and entry set is carried over unchanged.
 */
@Destination
@Composable
fun CustomSettingsPage(
    navigator: DestinationsNavigator
) {
    SettingsScaffold(
        title = stringResource(id = R.string.title_settings_custom),
        onBack = { navigator.navigateUp() },
    ) { backdrop ->
        SettingsGroup {
            SettingsArrowRow(
                icon = Icons.Outlined.FontDownload,
                iconColor = SettingsIconColors.Blue,
                title = stringResource(id = R.string.title_custom_font_size),
                onClick = { navigator.navigate(FontSizePageDestination()) },
            )
            // Phase 275: launcher icon picker restored as a
            // Miuix glass dropdown.
            GlassDropDownPref(
                key = AppIconUtil.PREF_KEY_APP_ICON,
                backdrop = backdrop,
                title = stringResource(id = R.string.settings_app_icon),
                defaultValue = LauncherIcons.DEFAULT_ICON,
                onValueChange = { AppIconUtil.setIcon(it) },
                leadingIcon = {
                    Row {
                        SettingsIconChip(
                            icon = Icons.Outlined.Apps,
                            color = SettingsIconColors.Pink,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
                entries = mapOf(
                    LauncherIcons.BEAR_ICON to "小熊图标",
                    LauncherIcons.NEW_ICON to "新图标",
                    LauncherIcons.NEW_ICON_INVERT to "新图标（反色）",
                    LauncherIcons.OLD_ICON to "旧图标",
                ),
            )
            GlassDropDownPref(
                key = "frame_rate",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_frame_rate),
                defaultValue = "system",
                leadingIcon = {
                    Row {
                        SettingsIconChip(
                            icon = Icons.Outlined.Speed,
                            color = SettingsIconColors.Orange,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
                entries = mapOf(
                    "system" to stringResource(id = R.string.frame_rate_system),
                    "60" to "60 Hz",
                    "90" to "90 Hz",
                    "120" to "120 Hz",
                    "max" to stringResource(id = R.string.frame_rate_max),
                ),
            )
            // Phase 101: user factor of the glass recipe's
            // three-factor blur radius.
            GlassDropDownPref(
                key = "glass_blur_multiplier",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_glass_blur),
                defaultValue = "0.25",
                leadingIcon = {
                    Row {
                        SettingsIconChip(
                            icon = Icons.Outlined.BlurOn,
                            color = SettingsIconColors.Teal,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
                entries = mapOf(
                    "0.10" to "10%",
                    "0.25" to "25%",
                    "0.50" to "50%",
                    "0.75" to "75%",
                    "1.00" to "100%",
                ),
            )
            // Phase 207/208: performance mode -- drops the
            // glass blur everywhere the app's own recipe is
            // used. No summary, per the user's naming call.
            SettingsSwitchRow(
                key = "disable_card_press",
                icon = Icons.Outlined.TouchApp,
                iconColor = SettingsIconColors.Green,
                title = stringResource(id = R.string.title_disable_card_press),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "glass_performance_mode",
                icon = Icons.Outlined.BlurOff,
                iconColor = SettingsIconColors.Green,
                title = stringResource(id = R.string.title_glass_performance_mode),
                defaultChecked = false,
            )
        }
        SettingsGroup {
            SettingsSwitchRow(
                key = "listSingle",
                icon = Icons.Outlined.ViewAgenda,
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.settings_forum_single),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "hideExplore",
                icon = Icons.Outlined.Explore,
                iconColor = SettingsIconColors.Pink,
                title = stringResource(id = R.string.title_hide_explore),
                defaultChecked = false,
            )
        }
    }
}
