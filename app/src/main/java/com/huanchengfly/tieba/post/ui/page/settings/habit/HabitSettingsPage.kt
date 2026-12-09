package com.huanchengfly.tieba.post.ui.page.settings.habit

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.prefs.PrefsScreen
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.GlassDropDownPrefInt
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.SwitchPref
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
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.isPhotoPickerAvailable
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@OptIn(ExperimentalMaterialApi::class, ExperimentalComposeUiApi::class)
@Destination
@Composable
fun HabitSettingsPage(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    // Phase 97: HyperOS chrome -- floating glass title
    // bar over the recorded content (shared GlassChrome).
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val prefsListState = rememberLazyListState()
    val collapseState = rememberCollapseScrollState(prefsListState)
    Box(modifier = Modifier.fillMaxSize()) {
    MyScaffold(
        backgroundColor = Color.Transparent,
    ) { paddingValues ->
        // Phase 159: page-local Miuix Scaffold purely to
        // host the glass dropdown popups (the thread page's
        // sheet-host pattern).
        MiuixScaffold(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
        PrefsScreen(
            listState = prefsListState,
            topContentPadding = topClearance + CollapseChromeDefaults.LargeTitleBlockHeight,
            dataStore = LocalContext.current.dataStore,
            dividerThickness = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .glassRecord(dualBackdrops),
        ) {
            prefsItem {
                GlassDropDownPref(
                    key = "image_load_type",
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(id = R.string.title_settings_image_load_type),
                    entries = mapOf(
                        "0" to stringResource(id = R.string.title_image_load_type_smart_origin),
                        "1" to stringResource(id = R.string.title_image_load_type_smart_load),
                        "2" to stringResource(id = R.string.title_image_load_type_all_origin),
                        "3" to stringResource(id = R.string.title_image_load_type_all_no)
                    ),
                    defaultValue = "0",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.PhotoSizeSelectActual,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                )
            }
            prefsItem {
                GlassDropDownPref(
                    key = "pic_watermark_type",
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(id = R.string.title_settings_image_watermark),
                    entries = mapOf(
                        "0" to stringResource(id = R.string.title_image_watermark_none),
                        "1" to stringResource(id = R.string.title_image_watermark_user_name),
                        "2" to stringResource(id = R.string.title_image_watermark_forum_name)
                    ),
                    defaultValue = "2",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.AutoMirrored.Outlined.BrandingWatermark,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                )
            }
            prefsItem {
                SwitchPref(
                    key = "imageDarkenWhenNightMode",
                    title = stringResource(id = R.string.settings_image_darken_when_night_mode),
                    defaultChecked = true,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.NightsStay,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                // Phase 194: predictive back opt-in
                // (default off); the behaviour gate lives
                // at the nav host in MainActivityV2.
                SwitchPref(
                    key = "predictiveBackAnimation",
                    title = stringResource(id = R.string.settings_predictive_back_animation),
                    summary = { stringResource(id = R.string.settings_predictive_back_animation_summary) },
                    defaultChecked = false,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                GlassDropDownPref(
                    key = "default_sort_type",
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(id = R.string.title_settings_default_sort_type),
                    entries = mapOf(
                        "0" to stringResource(id = R.string.title_sort_by_reply),
                        "1" to stringResource(id = R.string.title_sort_by_send),
                    ),
                    defaultValue = "0",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.CalendarViewDay,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                )
            }
            prefsItem {
                GlassDropDownPref(
                    key = "forumFabFunction",
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(id = R.string.settings_forum_fab_function),
                    defaultValue = "post",
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.AutoMirrored.Outlined.ExitToApp,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = mapOf(
                        "post" to stringResource(id = R.string.btn_post),
                        "refresh" to stringResource(id = R.string.btn_refresh),
                        "back_to_top" to stringResource(id = R.string.btn_back_to_top),
                        "hide" to stringResource(id = R.string.btn_hide)
                    )
                )
            }
            prefsItem {
                GlassDropDownPrefInt(
                    key = "defaultStart",
                    backdrop = dualBackdrops.miuix,
                    title = stringResource(id = R.string.settings_default_start),
                    defaultValue = 0,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Default.TabletAndroid,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    entries = mapOf(
                        0 to stringResource(id = R.string.title_main),
                        1 to stringResource(id = R.string.title_explore),
                        2 to stringResource(id = R.string.title_notifications)
                    )
                )
            }
            prefsItem {
                SwitchPref(
                    key = "incognitoMode",
                    title = stringResource(id = R.string.settings_incognito_mode),
                    defaultChecked = false
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.AddModerator,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "hideMedia",
                    title = stringResource(id = R.string.title_hide_media),
                    defaultChecked = false
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = ImageVector.vectorResource(R.drawable.ic_outline_collapse_all),
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
//            prefsItem {
//                SwitchPref(
//                    key = "showShortcutInThread",
//                    title = stringResource(id = R.string.settings_show_shortcut),
//                    defaultChecked = true,
//                    leadingIcon = {
//                        LeadingIcon {
//                            AvatarIcon(
//                                icon = ImageVector.vectorResource(id = R.drawable.ic_quick_yellow),
//                                size = Sizes.Small,
//                                contentDescription = null,
//                            )
//                        }
//                    },
//                    summaryOn = stringResource(id = R.string.tip_show_shortcut_in_thread_on),
//                    summaryOff = stringResource(id = R.string.tip_show_shortcut_in_thread)
//                )
//            }
            prefsItem {
                SwitchPref(
                    key = "collect_thread_see_lz",
                    title = stringResource(id = R.string.settings_collect_thread_see_lz),
                    defaultChecked = true,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.StarOutline,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    summaryOn = stringResource(id = R.string.tip_collect_thread_see_lz_on),
                    summaryOff = stringResource(id = R.string.tip_collect_thread_see_lz)
                )
            }
            prefsItem {
                SwitchPref(
                    key = "collect_thread_desc_sort",
                    title = stringResource(id = R.string.settings_collect_thread_desc_sort),
                    defaultChecked = false,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    summaryOn = stringResource(id = R.string.tip_collect_thread_desc_sort_on),
                    summaryOff = stringResource(id = R.string.tip_collect_thread_desc_sort)
                )
            }
            prefsItem {
                SwitchPref(
                    key = "show_both_username_and_nickname",
                    title = stringResource(id = R.string.title_show_both_username_and_nickname),
                    defaultChecked = false,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Verified,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "homePageShowHistoryForum",
                    title = stringResource(id = R.string.settings_home_page_show_history_forum),
                    defaultChecked = true,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.WatchLater,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                )
            }
            prefsItem {
                SwitchPref(
                    key = "postOrReplyWarning",
                    title = stringResource(id = R.string.title_post_or_reply_warning),
                    defaultChecked = true,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.SecurityUpdateWarning,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "hideReply",
                    title = stringResource(id = R.string.title_hide_reply),
                    defaultChecked = false,
                ) {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.SpeakerNotesOff,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                }
            }
            prefsItem {
                SwitchPref(
                    key = "doNotUsePhotoPicker",
                    title = stringResource(id = R.string.title_do_not_use_photo_picker),
                    summary = {
                        if (!isPhotoPickerAvailable()) {
                            context.getString(R.string.summary_photo_picker_not_supported)
                        } else if (it) {
                            context.getString(R.string.summary_do_not_use_photo_picker)
                        } else {
                            context.getString(R.string.summary_use_photo_picker)
                        }
                    },
                    defaultChecked = false,
                    leadingIcon = {
                        LeadingIcon {
                            AvatarIcon(
                                icon = Icons.Outlined.ImageSearch,
                                size = Sizes.Small,
                                contentDescription = null,
                            )
                        }
                    },
                    enabled = isPhotoPickerAvailable()
                )
            }
        }
        }
    }
        // Phase 102: scroll-linked collapsing bar,
        // same as the thread store page.
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_settings_read_habit),
            scrollState = collapseState,
            onBack = { navigator.navigateUp() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}