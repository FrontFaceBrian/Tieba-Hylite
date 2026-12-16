package com.huanchengfly.tieba.post.ui.page.main.user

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
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eygraber.compose.placeholder.material.placeholder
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
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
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
            fontSize = 20.sp,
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
            fontSize = 12.sp,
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
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = account.intro
                                    ?: stringResource(id = R.string.tip_no_intro),
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme
                                    .onSurfaceVariantSummary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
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
                isLoading -> {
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
                                color = ExtendedTheme.colors.chip,
                            ),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "",
                                fontSize = 20.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .placeholder(
                                        visible = true,
                                        color = ExtendedTheme.colors.chip,
                                    ),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "",
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .placeholder(
                                        visible = true,
                                        color = ExtendedTheme.colors.chip,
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
                                color = ExtendedTheme.colors.chip,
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
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.tip_login),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = ExtendedTheme.colors.onChip,
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(Sizes.Large)
                                .background(color = ExtendedTheme.colors.chip)
                                .padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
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
        Text(text = stringResource(id = R.string.message_dialog_follow_system_night))
    }

    val topClearance = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding() + 16.dp
    Scaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier.fillMaxSize()
    ) { contentPaddings ->
        HyperPullRefreshBox(
            isRefreshing = isLoading && hasLoadedOnce,
            onRefresh = { viewModel.send(UserUiIntent.Refresh) },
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
                                icon = ImageVector.vectorResource(
                                    id = R.drawable.ic_favorite
                                ),
                                title = stringResource(
                                    id = R.string.title_my_collect
                                ),
                                onClick = {
                                    navigator.navigate(ThreadStorePageDestination)
                                },
                            )
                        }
                        SettingsArrowRow(
                            icon = ImageVector.vectorResource(
                                id = R.drawable.ic_outline_watch_later_24
                            ),
                            title = stringResource(id = R.string.title_history),
                            onClick = {
                                navigator.navigate(HistoryPageDestination)
                            },
                        )
                        SettingsCustomRow(
                            icon = ImageVector.vectorResource(
                                id = R.drawable.ic_brush_24
                            ),
                            title = stringResource(id = R.string.title_theme),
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
                                fontSize = 12.sp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                checked = ThemeUtil.isNightMode(
                                    ThemeUtil.themeState.value
                                ),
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
                                icon = ImageVector.vectorResource(
                                    id = R.drawable.ic_help_outline_black_24
                                ),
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
                            icon = ImageVector.vectorResource(
                                id = R.drawable.ic_settings_24
                            ),
                            title = stringResource(
                                id = R.string.my_info_settings
                            ),
                            onClick = {
                                navigator.navigate(SettingsPageDestination)
                            },
                        )
                        SettingsArrowRow(
                            icon = ImageVector.vectorResource(
                                id = R.drawable.ic_info_black_24
                            ),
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
