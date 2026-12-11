package com.huanchengfly.tieba.post.ui.page.settings.oksign

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BrowseGallery
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsTimeRow
import com.huanchengfly.tieba.post.ui.page.settings.rememberPrefBoolean
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.utils.isIgnoringBatteryOptimizations
import com.huanchengfly.tieba.post.utils.powerManager
import com.huanchengfly.tieba.post.utils.requestIgnoreBatteryOptimizations
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

/**
 * Phase 239: rebuilt on the Miuix settings kit. Keys,
 * defaults, summaries and the auto_sign dependency
 * (including its default-true quirk) are unchanged.
 */
@Destination
@Composable
fun OKSignSettingsPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    SettingsScaffold(
        title = stringResource(id = R.string.title_oksign),
        onBack = { navigator.navigateUp() },
    ) {
        val slowOn = stringResource(id = R.string.summary_oksign_slow_mode_on)
        val slowOff = stringResource(id = R.string.summary_oksign_slow_mode)
        val officialSummary =
            stringResource(id = R.string.summary_oksign_use_official_oksign)
        val failStopSummary =
            stringResource(id = R.string.summary_oksign_fail_auto_stop)
        val autoOn = stringResource(id = R.string.summary_auto_sign_on)
        val autoOff = stringResource(id = R.string.summary_auto_sign)
        SettingsGroup {
            SettingsSwitchRow(
                key = "oksign_slow_mode",
                icon = Icons.Outlined.BrowseGallery,
                iconColor = SettingsIconColors.Blue,
                title = stringResource(id = R.string.title_oksign_slow_mode),
                summary = { checked -> if (checked) slowOn else slowOff },
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "oksign_use_official_oksign",
                icon = Icons.Outlined.Speed,
                iconColor = SettingsIconColors.Orange,
                title = stringResource(
                    id = R.string.title_oksign_use_official_oksign
                ),
                summary = { officialSummary },
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "oksign_fail_auto_stop",
                icon = Icons.Outlined.Cancel,
                iconColor = SettingsIconColors.Red,
                title = stringResource(id = R.string.title_oksign_fail_auto_stop),
                summary = { failStopSummary },
                defaultChecked = true,
            )
        }
        SettingsGroup {
            SettingsSwitchRow(
                key = "auto_sign",
                icon = Icons.Outlined.OfflinePin,
                iconColor = SettingsIconColors.Green,
                title = stringResource(id = R.string.title_auto_sign),
                summary = { checked -> if (checked) autoOn else autoOff },
                defaultChecked = false,
            )
            val autoSignTimeSummaryFormat =
                stringResource(id = R.string.summary_auto_sign_time, "%s")
            SettingsTimeRow(
                key = "auto_sign_time",
                icon = Icons.Outlined.WatchLater,
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.title_auto_sign_time),
                summary = { time ->
                    autoSignTimeSummaryFormat.replace("%s", time)
                },
                defaultValue = "09:00",
                dialogTitle = stringResource(id = R.string.title_auto_sign_time),
                // Old depend() default was true; preserved.
                enabled = rememberPrefBoolean(
                    key = "auto_sign",
                    defaultValue = true,
                ),
            )
            SettingsArrowRow(
                icon = Icons.Outlined.BatteryAlert,
                iconColor = SettingsIconColors.Yellow,
                title = stringResource(
                    id = R.string.title_ignore_battery_optimization
                ),
                summary = when {
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.M ->
                        stringResource(
                            id = R.string.summary_battery_optimization_old_android_version
                        )
                    context.isIgnoringBatteryOptimizations() ->
                        stringResource(
                            id = R.string.summary_battery_optimization_ignored
                        )
                    else ->
                        stringResource(
                            id = R.string.summary_ignore_battery_optimization
                        )
                },
                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    !context.isIgnoringBatteryOptimizations(),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        if (!context.powerManager.isIgnoringBatteryOptimizations(
                                context.packageName
                            )
                        ) {
                            context.requestIgnoreBatteryOptimizations()
                        } else {
                            coroutineScope.launch {
                                AppToast.showSnackbar(
                                    context.getString(
                                        R.string.toast_ignore_battery_optimization_already
                                    )
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}
