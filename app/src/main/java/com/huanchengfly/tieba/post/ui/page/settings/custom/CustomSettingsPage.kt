package com.huanchengfly.tieba.post.ui.page.settings.custom

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.Upcoming
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.AppFontSizeActivity
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.prefs.PrefsScreen
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.ListPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.SwitchPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.page.settings.LeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberElasticCollapseState
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class, ExperimentalComposeUiApi::class)
@Destination
@Composable
fun CustomSettingsPage(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val prefsListState = rememberLazyListState()
    val elastic = rememberElasticCollapseState(prefsListState)
    val collapseState = elastic.collapseState
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { paddingValues ->
        PrefsScreen(
            dataStore = context.dataStore,
            listState = prefsListState,
            topContentPadding = topClearance + CollapseChromeDefaults.LargeTitleBlockHeight,
            elastic = elastic,
            dividerThickness = 0.dp,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .glassRecord(dualBackdrops),
        ) {
            prefsItem {
                TextPref(
                    title = stringResource(id = R.string.title_custom_font_size),
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.FontDownload,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    onClick = {
                        context.goToActivity<AppFontSizeActivity>()
                    }
                )
            }
            prefsItem {
                ListPref(
                    key = "frame_rate",
                    title = stringResource(id = R.string.title_frame_rate),
                    defaultValue = "system",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.Speed,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = mapOf(
                        "system" to stringResource(id = R.string.frame_rate_system),
                        "60" to "60 Hz",
                        "90" to "90 Hz",
                        "120" to "120 Hz",
                        "max" to stringResource(id = R.string.frame_rate_max),
                    ),
                    useSelectedAsSummary = true,
                )
            }
            prefsItem {
                // Phase 101: user factor of the glass
                // recipe's three-factor blur radius
                // (92 x 1.36 x this); the top-bar button
                // group reads it live via GlassDefaults.
                ListPref(
                    key = "glass_blur_multiplier",
                    title = stringResource(id = R.string.title_glass_blur),
                    defaultValue = "0.25",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.BlurOn,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = mapOf(
                        "0.10" to "10%",
                        "0.25" to "25%",
                        "0.50" to "50%",
                        "0.75" to "75%",
                        "1.00" to "100%",
                    ),
                    useSelectedAsSummary = true,
                )
            }
            prefsItem {
                val darkThemeValues = stringArrayResource(id = R.array.dark_theme_values)
                val darkThemeNames = stringArrayResource(id = R.array.dark_theme_names)
                ListPref(
                    key = "dark_theme",
                    title = stringResource(id = R.string.settings_night_mode),
                    defaultValue = ThemeUtil.THEME_AMOLED_DARK,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.Brightness2,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = darkThemeValues.associateWith { value ->
                        darkThemeNames[darkThemeValues.indexOf(
                            value
                        )]
                    },
                    useSelectedAsSummary = true,
                )
            }
            prefsItem {
                ListPref(
                    key = "app_icon",
                    title = stringResource(id = R.string.settings_app_icon),
                    defaultValue = LauncherIcons.DEFAULT_ICON,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.Apps,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = mapOf(
                        LauncherIcons.NEW_ICON to "新图标",
                        LauncherIcons.NEW_ICON_INVERT to "新图标（反色）",
                        LauncherIcons.OLD_ICON to "旧图标",
                    ),
                    icons = mapOf(
                        LauncherIcons.NEW_ICON to {
                            Image(
                                painter = rememberDrawablePainter(
                                    drawable = LocalContext.current.getDrawable(
                                        R.drawable.ic_launcher_new_round
                                    )
                                ),
                                contentDescription = "新图标",
                                modifier = Modifier.size(Sizes.Medium)
                            )
                        },
                        LauncherIcons.NEW_ICON_INVERT to {
                            Image(
                                painter = rememberDrawablePainter(
                                    drawable = LocalContext.current.getDrawable(
                                        R.drawable.ic_launcher_new_invert_round
                                    )
                                ),
                                contentDescription = "新图标（反色）",
                                modifier = Modifier.size(Sizes.Medium)
                            )
                        },
                        LauncherIcons.OLD_ICON to {
                            Image(
                                painter = rememberDrawablePainter(
                                    drawable = LocalContext.current.getDrawable(
                                        R.drawable.ic_launcher_round
                                    )
                                ),
                                contentDescription = "旧图标",
                                modifier = Modifier.size(Sizes.Medium)
                            )
                        },
                    ),
                    onValueChange = { AppIconUtil.setIcon(icon = it) },
                    useSelectedAsSummary = true,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                prefsItem {
                    val supportThemedIcons = remember {
                        persistentListOf(
                            LauncherIcons.NEW_ICON,
//                            LauncherIcons.NEW_ICON_INVERT,
                        )
                    }
                    val currentLauncherIcon by rememberPreferenceAsState(
                        key = stringPreferencesKey("app_icon"),
                        defaultValue = LauncherIcons.NEW_ICON
                    )
                    val isCurrentSupportThemedIcon by remember {
                        derivedStateOf {
                            supportThemedIcons.contains(currentLauncherIcon)
                        }
                    }
                    SwitchPref(
                        key = "useThemedIcon",
                        title = stringResource(id = R.string.title_settings_use_themed_icon),
                        defaultChecked = false,
                        enabled = isCurrentSupportThemedIcon,
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = Icons.Outlined.ColorLens,
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        onCheckedChange = {
                            AppIconUtil.setIcon(isThemed = it)
                        },
                        summary = stringResource(id = R.string.tip_settings_use_themed_icon_summary_not_supported).takeUnless { isCurrentSupportThemedIcon },
                    )
                }
            }
            prefsItem {
                SwitchPref(
                    key = "follow_system_night",
                    title = stringResource(id = R.string.title_settings_follow_system_night),
                    defaultChecked = true,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.BrightnessAuto,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "listSingle",
                    title = stringResource(id = R.string.settings_forum_single),
                    defaultChecked = false,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.ViewAgenda,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "hideExplore",
                    title = stringResource(id = R.string.title_hide_explore),
                    defaultChecked = false,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Explore,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
        }
    }
        // Phase 102: scroll-linked collapsing bar,
        // same as the thread store page.
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_settings_custom),
            scrollState = collapseState,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}