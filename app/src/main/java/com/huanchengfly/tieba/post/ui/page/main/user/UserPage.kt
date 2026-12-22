package com.huanchengfly.tieba.post.ui.page.main.user

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.graphics.Typeface
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eygraber.compose.placeholder.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AppThemePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FansListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HistoryPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadStorePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.WebViewPageDestination
import com.huanchengfly.tieba.post.ui.page.main.FloatingBarClearance
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsCustomRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.SkeletonCrossfade
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

/**
 * Phase 240: the Me page rebuilt on the Miuix settings kit
 * (same rows, theme-colour icons). Profile card, stats,
 * pull-refresh, night-mode dialog and every destination
 * are unchanged.
 */

@Composable
private fun RowScope.StatItem(
    statNum: Int,
    statText: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "$statNum",
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily(
                Typeface.createFromAsset(
                    LocalContext.current.assets,
                    "bebas.ttf",
                )
            ),
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statText,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ProfileCard(
    account: Account?,
    isLoading: Boolean,
    onProfileClick: () -> Unit,
    onFollowClick: () -> Unit,
    onFansClick: () -> Unit,
    onPostsClick: () -> Unit,
) {
    Card(
        pressFeedbackType = rememberCardPressFeedbackType(),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            // Phase 491: placeholder header -> account
            // through the shared condense crossfade
            // (490) instead of a direct when-switch;
            // fill = false, the host is the card column.
            SkeletonCrossfade(
                visible = isLoading && account == null,
                fill = false,
                skeleton = {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(
                                data = null,
                                size = Sizes.Large,
                                contentDescription = null,
                                modifier = Modifier.placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.secondaryContainer,
                                ),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "",
                                    style = MiuixTheme.textStyles.title3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .placeholder(
                                            visible = true,
                                            color = MiuixTheme.colorScheme.secondaryContainer,
                                        ),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "",
                                    style = MiuixTheme.textStyles.footnote1,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .placeholder(
                                            visible = true,
                                            color = MiuixTheme.colorScheme.secondaryContainer,
                                        ),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.secondaryContainer,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatItem(
                                statNum = 0,
                                statText = stringResource(
                                    id = R.string.text_stat_follow
                                ),
                            )
                            StatItem(
                                statNum = 0,
                                statText = stringResource(
                                    id = R.string.text_stat_fans
                                ),
                            )
                            StatItem(
                                statNum = 0,
                                statText = stringResource(
                                    id = R.string.title_stat_posts_num
                                ),
                            )
                        }
            
                    }
                },
            ) {
            Column {
            when {
                account != null -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProfileClick() },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(
                            data = StringUtil.getAvatarUrl(account.portrait),
                            size = Sizes.Large,
                            contentDescription = stringResource(
                                id = R.string.desc_user_avatar
                            ),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.nameShow ?: account.name ?: "",
                                style = MiuixTheme.textStyles.title3,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = account.intro
                                    ?: stringResource(id = R.string.tip_no_intro),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme
                                    .onSurfaceVariantSummary,
                            )
                        }
                        Icon(
                            imageVector = AppIcons.ChevronRightIcon,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme
                                .onSurfaceVariantSummary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    val postNum by animateIntAsState(
                        targetValue = account.postNum?.toIntOrNull() ?: 0
                    )
                    val fansNum by animateIntAsState(
                        targetValue = account.fansNum?.toIntOrNull() ?: 0
                    )
                    val concernNum by animateIntAsState(
                        targetValue = account.concernNum?.toIntOrNull() ?: 0
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatItem(
                            statNum = concernNum,
                            statText = stringResource(
                                id = R.string.text_stat_follow
                            ),
                            modifier = Modifier.clickable { onFollowClick() },
                        )
                        StatItem(
                            statNum = fansNum,
                            statText = stringResource(
                                id = R.string.text_stat_fans
                            ),
                            modifier = Modifier.clickable { onFansClick() },
                        )
                        StatItem(
                            statNum = postNum,
                            statText = stringResource(
                                id = R.string.title_stat_posts_num
                            ),
                            modifier = Modifier.clickable { onPostsClick() },
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.tip_login),
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = AppIcons.AccountCircleIcon,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(Sizes.Large)
                                .background(color = MiuixTheme.colorScheme.secondaryContainer)
                                .padding(16.dp),
                        )
                    }
                }
            }
            }
            }
        }
    }
}

@Composable
fun UserPage(
    viewModel: UserViewModel = pageViewModel<UserUiIntent, UserViewModel>(
        listOf(
            UserUiIntent.Refresh
        )
    )
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = UserUiState::isLoading,
        initial = false
    )
    var hasLoadedOnce by remember { mutableStateOf(false) }
    var sawLoading by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) sawLoading = true
        else if (sawLoading) hasLoadedOnce = true
    }
    val account by viewModel.uiState.collectPartialAsState(
        prop1 = UserUiState::account,
        initial = null
    )

    val switchToNightDialogState = rememberDialogState()
    ConfirmDialog(
        dialogState = switchToNightDialogState,
        onConfirm = {},
        onCancel = {
            context.appPreferences.followSystemNight = false
            ThemeUtil.switchNightMode()
        },
        confirmText = stringResource(id = R.string.btn_keep_following),
        cancelText = stringResource(id = R.string.btn_close_following)
    ) {
        Text(text = stringResource(id = R.string.message_dialog_follow_system_night), style = LocalTextStyle.current)
    }

    val topClearance = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding() + 16.dp
    MyScaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier.fillMaxSize()
    ) { contentPaddings ->
        HyperPullRefreshBox(
            isRefreshing = isLoading && hasLoadedOnce,
            onRefresh = {
                // Phase 626/627: the first-entry
                // auto-refresh re-emits the cached account
                // immediately, so the page looks loaded
                // while its request is still in flight and
                // hasLoadedOnce has not tripped. A pull
                // then attaches to that request (627);
                // count the manual pull as loaded-once so
                // isRefreshing follows isLoading and the
                // header stays until it lands instead of
                // retracting on the 5s watchdog.
                hasLoadedOnce = true
                viewModel.send(UserUiIntent.Refresh)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPaddings),
            topPadding = topClearance
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val userViewportH = maxHeight
                Column(
                    modifier = Modifier
                        .verticalScroll(state = rememberScrollState())
                        .heightIn(min = userViewportH + 96.dp)
                        .fillMaxSize()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = topClearance,
                            bottom = FloatingBarClearance,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfileCard(
                        account = account,
                        isLoading = isLoading,
                        onProfileClick = {
                            account?.let {
                                navigator.navigate(
                                    UserProfilePageDestination(it.uid.toLong())
                                )
                            }
                        },
                        onFollowClick = {
                            navigator.navigate(FollowListPageDestination())
                        },
                        onFansClick = {
                            navigator.navigate(FansListPageDestination())
                        },
                        onPostsClick = {
                            // Phase 283: 回贴 stat opens the
                            // profile page on its replies tab.
                            account?.let {
                                navigator.navigate(
                                    UserProfilePageDestination(
                                        it.uid.toLong(),
                                        initialTab = 1,
                                    )
                                )
                            }
                        },
                    )
                    SettingsGroup {
                        if (account != null) {
                            SettingsArrowRow(
                                // Phase 522: outline heart,
                                // matching the rows below
                                // (FavoritesFill was solid).
                                icon = AppIcons.FavoriteBorderIcon,
                                title = stringResource(
                                    id = R.string.title_my_collect
                                ),
                                onClick = {
                                    navigator.navigate(ThreadStorePageDestination)
                                },
                            )
                        }
                        SettingsArrowRow(
                            icon = AppIcons.WatchLaterIcon,
                            title = stringResource(id = R.string.title_history),
                            onClick = {
                                navigator.navigate(HistoryPageDestination)
                            },
                        )
                        SettingsCustomRow(
                            icon = AppIcons.ColorLensIcon,
                            title = stringResource(id = R.string.title_theme_settings),
                            onClick = {
                                navigator.navigate(AppThemePageDestination)
                            },
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.my_info_night
                                ),
                                color = MiuixTheme.colorScheme
                                    .onSurfaceVariantSummary,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                // Phase 413: effective night
                                // state, not the theme name
                                // (custom spans both slots).
                                checked = ThemeUtil.isNightMode(),
                                onCheckedChange = {
                                    if (context.appPreferences
                                            .followSystemNight
                                    ) {
                                        switchToNightDialogState.show()
                                    } else {
                                        ThemeUtil.switchNightMode()
                                    }
                                }
                            )
                        }
                        if (account != null) {
                            SettingsArrowRow(
                                icon = AppIcons.HelpOutlineIcon,
                                title = stringResource(
                                    id = R.string.my_info_service_center
                                ),
                                onClick = {
                                    navigator.navigate(
                                        WebViewPageDestination(
                                            initialUrl = "https://tieba.baidu.com/mo/q/hybrid-main-service/uegServiceCenter?cuid=${CuidUtils.getNewCuid()}&cuid_galaxy2=${CuidUtils.getNewCuid()}&cuid_gid=&timestamp=${System.currentTimeMillis()}&_client_version=${ClientVersion.TIEBA_V12.version}&nohead=1"
                                        )
                                    )
                                },
                            )
                        }
                    }
                    SettingsGroup {
                        SettingsArrowRow(
                            icon = AppIcons.SettingsIcon,
                            title = stringResource(
                                id = R.string.my_info_settings
                            ),
                            onClick = {
                                navigator.navigate(SettingsPageDestination)
                            },
                        )
                        SettingsArrowRow(
                            icon = AppIcons.InfoIcon,
                            title = stringResource(id = R.string.my_info_about),
                            onClick = {
                                navigator.navigate(AboutPageDestination)
                            },
                        )
                    }
                }
            }
        }
    }
}
