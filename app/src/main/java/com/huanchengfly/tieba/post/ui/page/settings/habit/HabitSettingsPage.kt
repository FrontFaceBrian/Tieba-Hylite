package com.huanchengfly.tieba.post.ui.page.settings.habit


import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.IMMERSIVE_SCROLL_CHROME_KEY
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPrefInt
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.utils.isPhotoPickerAvailable
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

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
            )
            SettingsSwitchRow(
                key = "imageDarkenWhenNightMode",
                title = stringResource(id = R.string.settings_image_darken_when_night_mode),
                defaultChecked = true,
            )
            // Phase 194: predictive back opt-in (default
            // off); the behaviour gate lives at the nav host
            // in MainActivityV2.
            SettingsSwitchRow(
                key = "predictiveBackAnimation",
                title = stringResource(id = R.string.settings_predictive_back_animation),
                defaultChecked = false,
            )
            // Phase 743: immersive mode -- on retracts
            // floating controls while scrolling up
            // (726-742 behaviour, hence default on),
            // off keeps them put as before. The gate
            // lives in ScrollChrome.kt.
            SettingsSwitchRow(
                key = IMMERSIVE_SCROLL_CHROME_KEY,
                title = stringResource(id = R.string.settings_immersive_mode),
                summary = {
                    context.getString(
                        R.string.settings_immersive_mode_summary
                    )
                },
                defaultChecked = true,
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
            )
            GlassDropDownPref(
                key = "forumFabFunction",
                backdrop = backdrop,
                title = stringResource(id = R.string.settings_forum_fab_function),
                defaultValue = "post",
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
                title = stringResource(id = R.string.settings_incognito_mode),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "hideMedia",
                title = stringResource(id = R.string.title_hide_media),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "collect_thread_see_lz",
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
                title = stringResource(id = R.string.title_show_both_username_and_nickname),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "homePageShowHistoryForum",
                title = stringResource(id = R.string.settings_home_page_show_history_forum),
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "postOrReplyWarning",
                title = stringResource(id = R.string.title_post_or_reply_warning),
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "hideReply",
                title = stringResource(id = R.string.title_hide_reply),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "doNotUsePhotoPicker",
                title = stringResource(id = R.string.title_do_not_use_photo_picker),
                defaultChecked = false,
                enabled = isPhotoPickerAvailable(),
            )
        }
    }
}
