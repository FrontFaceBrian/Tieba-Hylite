package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MoreSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

/**
 * Phase 236: settings hub rebuilt on the Miuix settings kit
 * (SettingsKit.kt). Same entries and destinations as before;
 * the account row became a proper account card.
 */
@Destination
@Composable
fun SettingsPage(
    navigator: DestinationsNavigator,
) {
    ProvideNavigator(navigator = navigator) {
        SettingsScaffold(
            title = stringResource(id = R.string.title_settings),
            onBack = { navigator.navigateUp() },
        ) {
            val account = LocalAccount.current
            Card(
                pressFeedbackType = rememberCardPressFeedbackType(),
                insideMargin = PaddingValues(0.dp),
                colors = hyperCardColors(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navigator.navigate(
                                if (account != null) {
                                    AccountManagePageDestination
                                } else {
                                    LoginPageDestination
                                }
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(account?.portrait),
                        size = Sizes.Large,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (account != null) {
                                account.nameShow ?: account.name ?: ""
                            } else {
                                stringResource(id = R.string.title_account_manage)
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (account != null) {
                                stringResource(
                                    id = R.string.summary_now_account,
                                    account.nameShow ?: account.name ?: ""
                                )
                            } else {
                                stringResource(id = R.string.summary_not_logged_in)
                            },
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            SettingsGroup(title = stringResource(id = R.string.title_settings_general)) {
                SettingsArrowRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_settings_block),
                    iconColor = SettingsIconColors.Red,
                    title = stringResource(id = R.string.title_block_settings),
                    summary = stringResource(id = R.string.summary_block_settings),
                    onClick = { navigator.navigate(BlockSettingsPageDestination) },
                )
                SettingsArrowRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_brush_black_24dp),
                    iconColor = SettingsIconColors.Purple,
                    title = stringResource(id = R.string.title_settings_custom),
                    summary = stringResource(id = R.string.summary_settings_custom),
                    onClick = { navigator.navigate(CustomSettingsPageDestination) },
                )
                SettingsArrowRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_dashboard_customize_black_24),
                    iconColor = SettingsIconColors.Blue,
                    title = stringResource(id = R.string.title_settings_read_habit),
                    summary = stringResource(id = R.string.summary_settings_habit),
                    onClick = { navigator.navigate(HabitSettingsPageDestination) },
                )
                SettingsArrowRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_rocket_launch_black_24),
                    iconColor = SettingsIconColors.Orange,
                    title = stringResource(id = R.string.title_oksign),
                    summary = stringResource(id = R.string.summary_settings_oksign),
                    onClick = { navigator.navigate(OKSignSettingsPageDestination) },
                )
                SettingsArrowRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_more_horiz_black_24),
                    iconColor = SettingsIconColors.Gray,
                    title = stringResource(id = R.string.title_settings_more),
                    summary = stringResource(id = R.string.summary_settings_more),
                    onClick = { navigator.navigate(MoreSettingsPageDestination) },
                )
            }
        }
    }
}
