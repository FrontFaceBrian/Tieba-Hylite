package com.huanchengfly.tieba.post.ui.page.settings.more

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsSwitchRow
import com.huanchengfly.tieba.post.ui.page.settings.rememberPrefBoolean
import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.utils.ImageCacheUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

/**
 * Phase 239: rebuilt on the Miuix settings kit. Keys,
 * defaults, summaries and the use_webview dependency
 * (including its default-false quirk) are unchanged.
 */
@Destination
@Composable
fun MoreSettingsPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var cacheUsage by remember { mutableStateOf(ImageCacheUtil.CacheUsage()) }
    LaunchedEffect(Unit) {
        thread {
            cacheUsage = ImageCacheUtil.getCacheUsage(context)
        }
    }
    SettingsScaffold(
        title = stringResource(id = R.string.title_settings_more),
        onBack = { navigator.navigateUp() },
    ) {
        val checkCiSummary = stringResource(id = R.string.tip_check_ci_update)
        val webviewOn = stringResource(id = R.string.tip_use_webview_on)
        val webviewOff = stringResource(id = R.string.tip_use_webview)
        val customTabOn = stringResource(id = R.string.tip_use_custom_tab_on)
        val customTabOff = stringResource(id = R.string.tip_use_custom_tab)
        SettingsGroup {
            if (context.appPreferences.showExperimentalFeatures) {
                SettingsSwitchRow(
                    key = "checkCIUpdate",
                    icon = Icons.Outlined.BugReport,
                    iconColor = SettingsIconColors.Red,
                    title = stringResource(id = R.string.title_check_ci_update),
                    summary = { checkCiSummary },
                    defaultChecked = false,
                )
            }
            SettingsSwitchRow(
                key = "use_webview",
                icon = ImageVector.vectorResource(id = R.drawable.ic_chrome),
                iconColor = SettingsIconColors.Blue,
                title = stringResource(id = R.string.title_use_webview),
                summary = { checked -> if (checked) webviewOn else webviewOff },
                defaultChecked = true,
            )
            SettingsSwitchRow(
                key = "use_custom_tabs",
                icon = ImageVector.vectorResource(id = R.drawable.ic_today),
                iconColor = SettingsIconColors.Teal,
                title = stringResource(id = R.string.title_use_custom_tabs),
                summary = { checked ->
                    if (checked) customTabOn else customTabOff
                },
                defaultChecked = true,
                // Old dependNot() default was false; preserved.
                enabled = !rememberPrefBoolean(
                    key = "use_webview",
                    defaultValue = false,
                ),
            )
        }
        SettingsGroup {
            val cacheSummary = stringResource(
                id = R.string.tip_cache_breakdown,
                ImageCacheUtil.getFormatSize(cacheUsage.totalBytes.toDouble()),
                ImageCacheUtil.getFormatSize(cacheUsage.imageBytes.toDouble()),
                ImageCacheUtil.getFormatSize(cacheUsage.temporaryBytes.toDouble()),
                ImageCacheUtil.getFormatSize(cacheUsage.emoticonBytes.toDouble()),
                ImageCacheUtil.getFormatSize(cacheUsage.otherBytes.toDouble()),
            )
            SettingsArrowRow(
                icon = Icons.Outlined.OfflineBolt,
                iconColor = SettingsIconColors.Orange,
                title = stringResource(id = R.string.title_clear_app_cache),
                summary = cacheSummary,
                onClick = {
                    coroutineScope.launch {
                        ImageCacheUtil.clearAppCache(context)
                        cacheUsage = ImageCacheUtil.CacheUsage()
                        AppToast.showSnackbar(
                            context.getString(
                                R.string.toast_clear_app_cache_success
                            )
                        )
                    }
                },
            )
            SettingsArrowRow(
                icon = ImageVector.vectorResource(id = R.drawable.ic_link),
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.title_open_by_default),
                summary = stringResource(id = R.string.tip_open_by_default),
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(
                            Intent.FLAG_ACTIVITY_NO_HISTORY or
                                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                        )
                    )
                },
            )
            SettingsArrowRow(
                icon = Icons.Outlined.Info,
                iconColor = SettingsIconColors.Gray,
                title = stringResource(id = R.string.title_about),
                summary = stringResource(
                    id = R.string.tip_about,
                    BuildConfig.VERSION_NAME
                ),
                onClick = { navigator.navigate(AboutPageDestination) },
            )
        }
    }
}
