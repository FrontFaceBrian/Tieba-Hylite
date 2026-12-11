package com.huanchengfly.tieba.post.ui.page.settings.habit

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.BrandingWatermark
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.outlined.AddModerator
import androidx.compose.material.icons.outlined.CalendarViewDay
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoSizeSelectActual
import androidx.compose.material.icons.outlined.SecurityUpdateWarning
import androidx.compose.material.icons.outlined.SpeakerNotesOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPrefInt
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconChip
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.utils.isPhotoPickerAvailable
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
private fun DropdownIcon(
    icon: ImageVector,
    color: Color,
) {
    Row {
        SettingsIconChip(icon = icon, color = color)
        Spacer(modifier = Modifier.width(14.dp))
    }
}

/**
 * Phase 236: rebuilt on the Miuix settings kit. Every key,
 * default, entry set and summary is carried over unchanged.
 */
@Destination
@Composable
fun HabitSettingsPage(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    SettingsScaffold(
        title = stringResource(id = R.string.title_settings_read_habit),
        onBack = { navigator.navigateUp() },
    ) { backdrop ->
        SettingsGroup {
            GlassDropDownPref(
                key = "image_load_type",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_settings_image_load_type),
                entries = mapOf(
                    "0" to stringResource(id = R.string.title_image_load_type_smart_origin),
                    "1" to stringResource(id = R.string.title_image_load_type_smart_load),
                    "2" to stringResource(id = R.string.title_image_load_type_all_origin),
                    "3" to stringResource(id = R.string.title_image_load_type_all_no)
                ),
                defaultValue = "0",
                leadingIcon = {
                    DropdownIcon(
                        Icons.Outlined.PhotoSizeSelectActual,
                        SettingsIconColors.Blue,
                    )
                },
            )
            GlassDropDownPref(
                key = "pic_watermark_type",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_settings_image_watermark),
                entries = mapOf(
                    "0" to stringResource(id = R.string.title_image_watermark_none),
                    "1" to stringResource(id = R.string.title_image_watermark_user_name),
                    "2" to stringResource(id = R.string.title_image_watermark_forum_name)
                ),
                defaultValue = "2",
                leadingIcon = {
                    DropdownIcon(
                        Icons.AutoMirrored.Outlined.BrandingWatermark,
                        SettingsIconColors.Teal,
                    )
                },
            )
            SettingsSwitchRow(
                key = "imageDarkenWhenNightMode",
                icon = Icons.Outlined.NightsStay,
                iconColor = SettingsIconColors.Indigo,
                title = stringResource(id = R.string.settings_image_darken_when_night_mode),
                defaultChecked = true,
            )
            // Phase 194: predictive back opt-in (default
            // off); the behaviour gate lives at the nav host
            // in MainActivityV2.
            SettingsSwitchRow(
                key = "predictiveBackAnimation",
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.settings_predictive_back_animation),
                defaultChecked = false,
            )
        }
        SettingsGroup {
            GlassDropDownPref(
                key = "default_sort_type",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_settings_default_sort_type),
                entries = mapOf(
                    "0" to stringResource(id = R.string.title_sort_by_reply),
                    "1" to stringResource(id = R.string.title_sort_by_send),
                ),
                defaultValue = "0",
                leadingIcon = {
                    DropdownIcon(
                        Icons.Outlined.CalendarViewDay,
                        SettingsIconColors.Orange,
                    )
                },
            )
            GlassDropDownPref(
                key = "forumFabFunction",
                backdrop = backdrop,
                title = stringResource(id = R.string.settings_forum_fab_function),
                defaultValue = "post",
                leadingIcon = {
                    DropdownIcon(
                        Icons.AutoMirrored.Outlined.ExitToApp,
                        SettingsIconColors.Pink,
                    )
                },
                entries = mapOf(
                    "post" to stringResource(id = R.string.btn_post),
                    "refresh" to stringResource(id = R.string.btn_refresh),
                    "back_to_top" to stringResource(id = R.string.btn_back_to_top),
                    "hide" to stringResource(id = R.string.btn_hide)
                )
            )
            GlassDropDownPrefInt(
                key = "defaultStart",
                backdrop = backdrop,
                title = stringResource(id = R.string.settings_default_start),
                defaultValue = 0,
                leadingIcon = {
                    DropdownIcon(
                        Icons.Default.TabletAndroid,
                        SettingsIconColors.Green,
                    )
                },
                entries = mapOf(
                    0 to stringResource(id = R.string.title_main),
                    1 to stringResource(id = R.string.title_explore),
                    2 to stringResource(id = R.string.title_notifications)
                )
            )
        }
        SettingsGroup {
            SettingsSwitchRow(
                key = "incognitoMode",
                icon = Icons.Outlined.AddModerator,
                iconColor = SettingsIconColors.Gray,
                title = stringResource(id = R.string.settings_incognito_mode),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "hideMedia",
                icon = ImageVector.vectorResource(R.drawable.ic_outline_collapse_all),
                iconColor = SettingsIconColors.Red,
                title = stringResource(id = R.string.title_hide_media),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "collect_thread_see_lz",
                icon = Icons.Outlined.StarOutline,
                iconColor = SettingsIconColors.Yellow,
                title = stringResource(id = R.string.settings_collect_thread_see_lz),
                summary = { checked ->
                    context.getString(
                        if (checked) R.string.tip_collect_thread_see_lz_on
                        else R.string.tip_collect_thread_see_lz
                    )
                },
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "collect_thread_desc_sort",
                icon = Icons.AutoMirrored.Rounded.Sort,
                iconColor = SettingsIconColors.Blue,
                title = stringResource(id = R.string.settings_collect_thread_desc_sort),
                summary = { checked ->
                    context.getString(
                        if (checked) R.string.tip_collect_thread_desc_sort_on
                        else R.string.tip_collect_thread_desc_sort
                    )
                },
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "show_both_username_and_nickname",
                icon = Icons.Outlined.Verified,
                iconColor = SettingsIconColors.Teal,
                title = stringResource(id = R.string.title_show_both_username_and_nickname),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "homePageShowHistoryForum",
                icon = Icons.Outlined.WatchLater,
                iconColor = SettingsIconColors.Orange,
                title = stringResource(id = R.string.settings_home_page_show_history_forum),
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "postOrReplyWarning",
                icon = Icons.Outlined.SecurityUpdateWarning,
                iconColor = SettingsIconColors.Red,
                title = stringResource(id = R.string.title_post_or_reply_warning),
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "hideReply",
                icon = Icons.Outlined.SpeakerNotesOff,
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.title_hide_reply),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "doNotUsePhotoPicker",
                icon = Icons.Outlined.ImageSearch,
                iconColor = SettingsIconColors.Pink,
                title = stringResource(id = R.string.title_do_not_use_photo_picker),
                summary = { checked ->
                    when {
                        !isPhotoPickerAvailable() ->
                            context.getString(R.string.summary_photo_picker_not_supported)
                        checked ->
                            context.getString(R.string.summary_do_not_use_photo_picker)
                        else ->
                            context.getString(R.string.summary_use_photo_picker)
                    }
                },
                defaultChecked = false,
                enabled = isPhotoPickerAvailable(),
            )
        }
    }
}
