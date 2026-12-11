package com.huanchengfly.tieba.post.ui.page.settings.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SupervisedUserCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsArrowRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsEditRow
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconChip
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.AllAccounts
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference

/**
 * Phase 238: rebuilt on the Miuix settings kit. Account
 * switching keeps the phase-159 glass dropdown; every
 * action and the little_tail key are unchanged.
 */
@Destination
@Composable
fun AccountManagePage(
    navigator: DestinationsNavigator,
) {
    val account = LocalAccount.current
    val context = LocalContext.current
    SettingsScaffold(
        title = stringResource(id = R.string.title_account_manage),
        onBack = { navigator.navigateUp() },
    ) { backdrop ->
        SettingsGroup {
            if (account != null) {
                val allAccounts = AllAccounts.current
                GlassDropdownPreference(
                    onSelectedIndexChange = { index ->
                        allAccounts.getOrNull(index)?.let { acc ->
                            if (acc.id != account.id) {
                                AccountUtil.switchAccount(
                                    context,
                                    acc.id.toInt(),
                                )
                            }
                        }
                    },
                    items = allAccounts.map {
                        it.nameShow ?: it.name
                    },
                    selectedIndex = allAccounts.indexOfFirst {
                        it.id == account.id
                    }.coerceAtLeast(0),
                    title = stringResource(id = R.string.title_switch_account),
                    backdrop = backdrop,
                    summary = stringResource(
                        id = R.string.summary_now_account,
                        account.nameShow ?: account.name
                    ),
                    showValue = false,
                    renderInRootScaffold = false,
                    startAction = {
                        Row {
                            SettingsIconChip(
                                icon = Icons.Outlined.AccountCircle,
                                color = SettingsIconColors.Blue,
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                    },
                )
            } else {
                SettingsArrowRow(
                    icon = Icons.Outlined.AccountCircle,
                    iconColor = SettingsIconColors.Blue,
                    title = stringResource(id = R.string.title_switch_account),
                    enabled = false,
                    onClick = {},
                )
            }
            SettingsArrowRow(
                icon = Icons.Outlined.AddCircleOutline,
                iconColor = SettingsIconColors.Green,
                title = stringResource(id = R.string.title_new_account),
                onClick = { navigator.navigate(LoginPageDestination) },
            )
        }
        Text(
            text = buildAnnotatedString {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(stringResource(id = R.string.tip_start))
                }
                append(stringResource(id = R.string.tip_account_error))
            },
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color = ExtendedTheme.colors.chip)
                .padding(12.dp),
            color = ExtendedTheme.colors.onChip,
            fontSize = 12.sp,
        )
        SettingsGroup {
            SettingsArrowRow(
                icon = ImageVector.vectorResource(id = R.drawable.ic_outlined_close_circle_24),
                iconColor = SettingsIconColors.Red,
                title = stringResource(id = R.string.title_exit_account),
                onClick = { AccountUtil.exit(context) },
            )
            SettingsArrowRow(
                icon = Icons.Outlined.SupervisedUserCircle,
                iconColor = SettingsIconColors.Purple,
                title = stringResource(id = R.string.title_modify_username),
                enabled = account != null,
                onClick = {
                    launchUrl(
                        context,
                        navigator,
                        "https://wappass.baidu.com/static/manage-chunk/change-username.html#/showUsername"
                    )
                },
            )
            SettingsArrowRow(
                icon = Icons.Outlined.ContentCopy,
                iconColor = SettingsIconColors.Orange,
                title = stringResource(id = R.string.title_copy_bduss),
                summary = stringResource(id = R.string.summary_copy_bduss),
                enabled = account != null,
                onClick = {
                    TiebaUtil.copyText(context, account?.bduss, isSensitive = true)
                },
            )
            val noLittleTail = stringResource(id = R.string.tip_no_little_tail)
            SettingsEditRow(
                key = "little_tail",
                icon = Icons.Outlined.Edit,
                iconColor = SettingsIconColors.Teal,
                title = stringResource(id = R.string.title_my_tail),
                summary = { value ->
                    if (value.isNullOrEmpty()) noLittleTail else value
                },
                dialogTitle = stringResource(
                    id = R.string.title_dialog_modify_little_tail
                ),
            )
        }
    }
}
