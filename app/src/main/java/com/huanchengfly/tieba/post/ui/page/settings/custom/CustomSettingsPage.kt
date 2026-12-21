package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.ui.text.font.FontWeight
import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPref
import com.huanchengfly.tieba.post.ui.page.destinations.FontSizePageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconChip
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
                icon = AppIcons.FontDownloadIcon,
                title = stringResource(id = R.string.title_custom_font_size),
                onClick = { navigator.navigate(FontSizePageDestination()) },
            )
            // Phase 275/276: launcher icon picker with
            // previews, plus the dynamic-colour (themed
            // icon) switch. Phase 279: the picker uses the
            // same floating-card dialog as "我的小尾巴"
            // (widgets.compose.Dialog) instead of the Miuix
            // glass bottom sheet.
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val prefs by remember { context.dataStore.data }
                .collectAsState(initial = null)
            val currentIcon = prefs?.get(
                stringPreferencesKey(AppIconUtil.PREF_KEY_APP_ICON)
            ) ?: LauncherIcons.DEFAULT_ICON
            val useThemedIcon = prefs?.get(
                booleanPreferencesKey("useThemedIcon")
            ) ?: false
            val iconOptions = listOf(
                Triple(LauncherIcons.BEAR_ICON, "默认图标", R.mipmap.ic_launcher_new_round),
                Triple(LauncherIcons.NEW_ICON, "新图标", R.mipmap.ic_launcher_icon_new),
                Triple(LauncherIcons.NEW_ICON_INVERT, "新图标（反色）", R.mipmap.ic_launcher_icon_invert),
                Triple(LauncherIcons.OLD_ICON, "旧图标", R.mipmap.ic_launcher_icon_old),
            )
            val iconDialogState = rememberDialogState()
            SettingsArrowRow(
                icon = AppIcons.AppsIcon,
                title = stringResource(id = R.string.settings_app_icon),
                summary = iconOptions.firstOrNull { it.first == currentIcon }?.second,
                onClick = { iconDialogState.show() },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val supportThemed = LauncherIcons.SUPPORT_THEMED_ICON.contains(currentIcon)
                SettingsSwitchRow(
                    key = "useThemedIcon",
                    icon = AppIcons.ColorLensIcon,
                    title = stringResource(id = R.string.title_settings_use_themed_icon),
                    summary = {
                        if (supportThemed) null
                        else context.getString(R.string.tip_settings_use_themed_icon_summary_not_supported)
                    },
                    defaultChecked = false,
                    enabled = supportThemed,
                    onCheckedChange = { AppIconUtil.setIcon(currentIcon, it) },
                )
            }
            if (iconDialogState.show) {
            Dialog(
                dialogState = iconDialogState,
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_app_icon),
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.title3.copy(
                            fontWeight = FontWeight.Bold
                        ),
                    )
                },
                buttons = {
                    DialogNegativeButton(
                        text = stringResource(id = R.string.button_cancel),
                    )
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    iconOptions.forEach { (icon, label, previewRes) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    AppIconUtil.setIcon(icon, useThemedIcon)
                                    scope.launch {
                                        context.dataStore.edit { preferences ->
                                            preferences[stringPreferencesKey(AppIconUtil.PREF_KEY_APP_ICON)] = icon
                                        }
                                    }
                                    iconDialogState.show = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = rememberDrawablePainter(
                                    drawable = context.getDrawable(previewRes)
                                ),
                                contentDescription = label,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = label,
                                style = MiuixTheme.textStyles.headline2,
                                color = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (icon == currentIcon) {
                                Icon(
                                    imageVector = AppIcons.CheckIcon,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
            }
            GlassDropDownPref(
                key = "frame_rate",
                backdrop = backdrop,
                title = stringResource(id = R.string.title_frame_rate),
                defaultValue = "system",
                leadingIcon = {
                    Row {
                        SettingsIconChip(
                            icon = AppIcons.SpeedIcon,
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
                            icon = AppIcons.BlurOnIcon,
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
                icon = AppIcons.TouchAppIcon,
                title = stringResource(id = R.string.title_disable_card_press),
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "glass_performance_mode",
                icon = AppIcons.BlurOffIcon,
                title = stringResource(id = R.string.title_glass_performance_mode),
                defaultChecked = false,
            )
        }
        SettingsGroup {
            SettingsSwitchRow(
                key = "listSingle",
                icon = AppIcons.ViewAgendaIcon,
                title = stringResource(id = R.string.settings_forum_single),
                defaultChecked = false,
            )
            // Phase 417: forum header style.
            GlassDropDownPref(
                key = "forum_header_style",
                backdrop = backdrop,
                title = "吧信息展示方式",
                defaultValue = "card",
                leadingIcon = {
                    Row {
                        SettingsIconChip(
                            icon = AppIcons.ViewAgendaIcon,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
                entries = mapOf(
                    "card" to "卡片式",
                    "flat" to "平铺式",
                ),
            )
            // Phase 462: forum-page theme seeded by the
            // head image (avatar colour when the forum has
            // none), forum page only. Default off.
            SettingsSwitchRow(
                key = "forum_theme_from_head_image",
                icon = AppIcons.ColorLensIcon,
                title = "吧页主题色跟随头图",
                defaultChecked = false,
            )
            SettingsSwitchRow(
                key = "hideExplore",
                icon = AppIcons.ExploreIcon,
                title = stringResource(id = R.string.title_hide_explore),
                defaultChecked = false,
            )
        }
    }
}
