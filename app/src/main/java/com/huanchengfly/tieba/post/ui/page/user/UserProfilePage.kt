package com.huanchengfly.tieba.post.ui.page.user

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionAwareScrolled
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ProfileSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.FansListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.EditProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.PrivateChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.sheetBottomExtension
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows

@Composable
fun UserProfilePage(
    uid: Long,
    initialTab: Int = 0,
    navigator: DestinationsNavigator,
    viewModel: UserProfileViewModel = pageViewModel(),
) {
    val account = LocalAccount.current

    val isSelf = remember(account, uid) {
        account?.uid == uid.toString()
    }

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(UserProfileUiIntent.Refresh(uid))
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::isRefreshing,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::error,
        initial = null
    )
    val user by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::user,
        initial = null
    )
    val disableButton by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::disableButton,
        initial = false
    )

    val isError by remember {
        derivedStateOf { error != null }
    }
    val isEmpty by remember {
        derivedStateOf { user == null }
    }
    val permissionSettingDialogDialogState = rememberDialogState()
    var dialogPermissionList by remember {
        mutableStateOf(PermissionListBean())
    }
    viewModel.onEvent<UserProfileUiEvent.ShowPermissionSettingDialog> {
        dialogPermissionList = it.permList
        permissionSettingDialogDialogState.show()
    }
    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = isEmpty,
            isError = isError,
            isLoading = isRefreshing,
            onReload = { viewModel.send(UserProfileUiIntent.Refresh(uid)) },
            errorScreen = { ErrorScreen(error = error.getOrNull()) },
            loadingScreen = { ProfileSkeleton() }
        ) {
            user?.let {
                UserProfileContent(
                    user = it,
                    initialTab = initialTab,
                    showActionBtn = account != null,
                    disableButton = disableButton,
                    isSelf = isSelf,
                    onBack = { navigator.navigateUp() },
                    // account gates the buttons (showActionBtn),
                    // but it can still be gone by click time
                    // (logout / account switch); no-op then
                    // instead of crashing or faking a tbs.
                    onFollow = {
                        account?.let { acc ->
                            viewModel.send(
                                UserProfileUiIntent.Follow(
                                    it.get { portrait },
                                    acc.tbs,
                                )
                            )
                        }
                    },
                    onUnfollow = {
                        account?.let { acc ->
                            viewModel.send(
                                UserProfileUiIntent.Unfollow(
                                    it.get { portrait },
                                    acc.tbs,
                                )
                            )
                        }
                    },
                    onSetUserBlack = { viewModel.send(UserProfileUiIntent.GetUserBlackInfo(uid)) },
                )
            }
        }
    }
    // Phase 357: composed after the content so the sheet's
    // dimming covers the top bar.
    PermissionSettingDialogM2(
        dialogState = permissionSettingDialogDialogState,
        initialPermissionList = dialogPermissionList,
        onConfirm = { updatedBean ->
            account?.let { acc ->
                viewModel.send(UserProfileUiIntent.SetUserBlack(uid, acc.tbs, updatedBean))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewPermissionDialog() {
    val permissionSettingDialogDialogState = rememberDialogState()
    permissionSettingDialogDialogState.show()
    TiebaLiteTheme {
        PermissionSettingDialogM2(
            dialogState = permissionSettingDialogDialogState,
            initialPermissionList = PermissionListBean(1, 1, 1),
            onDismissRequest = {},
            onConfirm = {}
        )
    }
}

@Composable
fun PermissionSettingDialogM2(
    dialogState: DialogState,
    initialPermissionList: PermissionListBean,
    onDismissRequest: (() -> Unit)? = null,
    onConfirm: (PermissionListBean) -> Unit
) {
    var currentBean by remember(initialPermissionList) {
        mutableStateOf(initialPermissionList.copy())
    }
    // Phase 246: Miuix glass sheet instead of the legacy
    // ConfirmDialog. The local Miuix Scaffold is only the
    // popup host (ThreadPage sheet pattern).
    // Phase 360: host only while showing -- an always-composed
    // full-size transparent scaffold after the content (357)
    // swallowed every touch on the profile page.
    var hostActive by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(dialogState.show) {
        if (dialogState.show) {
            hostActive = true
            visible = true
        } else if (visible) {
            visible = false
        }
    }
    if (!hostActive) return
    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        GlassBottomSheet(
            // Phase 786: panel bottom extension (opaque sheet,
            // so paint the band in its container colour).
            modifier = Modifier.sheetBottomExtension(
                GlassBottomSheetDefaults.containerColor()
            ),
            show = visible,
            renderInRootScaffold = false,
            onDismissRequest = {
                visible = false
            },
            onDismissFinished = {
                hostActive = false
                dialogState.show = false
                onDismissRequest?.invoke()
            },
            backdrop = null,
            title = stringResource(id = R.string.title_ban_interaction),
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // 1. 禁止关注
                val followChecked = currentBean.follow == 1
                PermissionSwitchRow(
                    title = stringResource(id = R.string.text_ban_interaction_follow),
                    summary = null,
                    checked = followChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(follow = if (isChecked) 1 else 0)
                    },
                )
                // 2. 禁止互动
                val interactChecked = currentBean.interact == 1
                PermissionSwitchRow(
                    title = stringResource(id = R.string.text_ban_interaction_interact),
                    summary = stringResource(id = R.string.tip_ban_interaction_interact),
                    checked = interactChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(interact = if (isChecked) 1 else 0)
                    },
                )
                // 3. 禁止私信
                val chatChecked = currentBean.chat == 1
                PermissionSwitchRow(
                    title = stringResource(id = R.string.text_ban_interaction_chat),
                    summary = null,
                    checked = chatChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(chat = if (isChecked) 1 else 0)
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixButton(
                        onClick = {
                            dialogState.show = false
                            onDismissRequest?.invoke()
                        },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 100.dp,
                        colors = MiuixButtonDefaults.buttonColors(),
                        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.button_cancel),
                            style = MiuixTheme.textStyles.body2,
                        )
                    }
                    MiuixButton(
                        onClick = {
                            onConfirm(currentBean)
                            dialogState.show = false
                        },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 100.dp,
                        colors = MiuixButtonDefaults.buttonColorsPrimary(),
                        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.button_sure_default),
                            style = MiuixTheme.textStyles.body2,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    title: String,
    summary: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = AppIcons.BlockIcon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MiuixTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            if (summary != null) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun UserProfileContent(
    user: ImmutableHolder<User>,
    initialTab: Int = 0,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
) {
    when (LocalWindowSizeClass.current.widthSizeClass) {
        WindowWidthSizeClass.Expanded -> {
            UserProfileContentExpanded(
                user = user,
                initialTab = initialTab,
                showActionBtn = showActionBtn,
                disableButton = disableButton,
                isSelf = isSelf,
                onBack = onBack,
                onFollow = onFollow,
                onUnfollow = onUnfollow,
                onSetUserBlack = onSetUserBlack,
            )
        }

        else -> {
            UserProfileContentNormal(
                user = user,
                initialTab = initialTab,
                showActionBtn = showActionBtn,
                disableButton = disableButton,
                isSelf = isSelf,
                onBack = onBack,
                onFollow = onFollow,
                onUnfollow = onUnfollow,
                onSetUserBlack = onSetUserBlack,
            )
        }
    }
}

/**
 * Phase 49: the block-menu items (blacklist / whitelist / ban), shared by
 * the legacy toolbar (expanded layout) and the floating glass top row
 * (normal layout).
 */
@Composable
private fun MenuScope.ProfileBlockMenuItems(
    user: ImmutableHolder<User>,
    onSetUserBlack: () -> Unit,
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    // Phase 246: Miuix menu rows inside the morph glass
    // ClickMenu (DropDownPref row pattern) instead of
    // material DropdownMenuItems.
    ProfileMenuRow(
        text = stringResource(id = R.string.menu_add_user_to_black_list),
        onClick = {
            BlockManager.addBlockAsync(
                Block(
                    category = Block.CATEGORY_BLACK_LIST,
                    type = Block.TYPE_USER,
                    username = user.get { name }.ifEmpty { user.get { nameShow } },
                    uid = user.get { id }.toString()
                )
            ) {
                if (it) context.toastShort(R.string.toast_add_success)
            }
            dismiss()
        },
    )
    ProfileMenuRow(
        text = stringResource(id = R.string.menu_add_user_to_white_list),
        onClick = {
            BlockManager.addBlockAsync(
                Block(
                    category = Block.CATEGORY_WHITE_LIST,
                    type = Block.TYPE_USER,
                    username = user.get { name }.ifEmpty { user.get { nameShow } },
                    uid = user.get { id }.toString()
                )
            ) {
                if (it) context.toastShort(R.string.toast_add_success)
            }
            dismiss()
        },
    )
    if (account != null) {
        ProfileMenuRow(
            text = stringResource(id = R.string.ban_interact),
            onClick = {
                dismiss()
                onSetUserBlack()
            },
        )
    }
}

@Composable
private fun ProfileMenuRow(
    text: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.headline2,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Phase 49: 40dp glass circle button for the profile page's floating top
 * row (same recipe as the thread/forum glass buttons). A null onClick
 * renders the visual only, for use inside a ClickMenu trigger.
 */
@Composable
private fun ProfileGlassButton(
    backdrop: MiuixLayerBackdrop,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val blurPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(6.dp, G2Capsule, clip = false)
            .clip(G2Capsule)
            .miuixRecipeGlass(
                backdrop = backdrop,
                shape = G2Capsule,
            )
            .then(
                if (onClick != null) Modifier.debounceClickable(onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun UserProfileToolbar(
    user: ImmutableHolder<User>,
    isSelf: Boolean,
    showTitle: Boolean,
    onSetUserBlack: () -> Unit,
    onBack: () -> Unit,
) {
    // Phase 416: stock GlassTopAppBar (373 wrapper),
    // expanded layout only. No backdrop recording here, so
    // the buttons use the solid fill and the material is
    // pinned shown (ForumPage placeholder pattern).
    GlassCollapsingTopBar(
        backdrop = null,
        title = "",
        onBack = null,
        expandable = false,
        alwaysShowMaterial = true,
        leading = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTopBarIconButton(
                    onClick = onBack,
                    icon = AppIcons.ArrowBackIcon,
                    contentDescription = stringResource(
                        id = R.string.button_back
                    ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                AnimatedVisibility(
                    visible = showTitle,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ToolbarUserTitle(user = user)
                }
            }
        },
        trailing = {
            if (!isSelf) {
                ClickMenu(
                    menuContent = {
                        ProfileBlockMenuItems(
                            user = user,
                            onSetUserBlack = onSetUserBlack
                        )
                    },
                    triggerShape = CircleShape
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.NoAccountsIcon,
                            contentDescription = stringResource(id = R.string.btn_block),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContentNormal(
    user: ImmutableHolder<User>,
    initialTab: Int = 0,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Phase 579: NOT rememberSaveable (forum 217) --
    // heightOffset is derived from the current list's
    // scroll position; restoring a stale collapsed
    // value opened the profile with the info card
    // already hidden while the list sat at the top.
    var heightOffset by remember { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (96.dp + 16.dp).toPx()
            }
        )
    }

    // Phase 94: measured tab-row height, part of the list top
    // padding now that the lists run full-height under the header.
    // Phase 501: seeded with the segmented band height
    // (40dp track + 4dp above/below) so the lists do not
    // jump when the first measure lands.
    var tabRowHeight by rememberSaveable {
        mutableFloatStateOf(with(density) { 48.dp.toPx() })
    }

    // Phase 95: the page lists' states are hoisted here so the
    // header collapse can be driven by the visible list's own
    // scroll offset (ForumPage-style), replacing the nested-scroll
    // connection that used to swallow the first stretch of every
    // scroll to collapse the header before the list itself moved.
    val threadsListState = rememberLazyListState()
    val postsListState = rememberLazyListState()
    val forumsListState = rememberLazyListState()

    // Phase 49: no scaffold top bar — the content runs full-bleed under
    // a floating glass top row, and the profile header is a card.
    val profileBackground = MiuixTheme.colorScheme.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 61: Miuix-pipeline twin recording for the morph menu,
    // published to the activity-root overlay.
    val profileMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(profileBackground, wallpaperSource)
    }
    ProvideTeakMorphBackdrop(profileMiuixBackdrop)
    // Phase 715: systemBars, not statusBars (701/713
    // missed this page) -- stock bar pads by systemBars
    // incl. freeform caption bar, statusBars is 0 in a
    // small window, so clearance was short by that height
    // and content slid under the bar. Fullscreen equal.
    val profileTopClearance = WindowInsets.systemBars.asPaddingValues()
        .calculateTopPadding() + 56.dp
    // Phase 501: pages/pager/collapse hoisted out of the
    // pull-refresh box so the tab row can live in the top
    // bar's bottomContent (450 arrangement): the stock
    // GlassSegmentedTabRow samples the recorded content,
    // so it must sit outside that recording (366), like
    // the forum tab plate (444).
    val pages = remember {
        listOfNotNull(
            UserProfilePageData(
                id = "threads",
                title = {
                    stringResource(
                        id = R.string.title_profile_threads_tab,
                        it.get { thread_num }.getShortNumString()
                    )
                },
                content = { user, fluid ->
                    UserPostPage(
                        uid = user.get { id },
                        isThread = true,
                        fluid = fluid,
                        topPadding = profileTopClearance +
                            with(density) {
                                (headerHeight + tabRowHeight).toDp()
                            },
                        lazyListState = threadsListState,
                    )
                }
            ),
            UserProfilePageData(
                id = "posts",
                title = {
                    stringResource(
                        id = R.string.title_profile_posts_tab,
                        it.get { post_num }.getShortNumString()
                    )
                },
                content = { user, fluid ->
                    UserPostPage(
                        uid = user.get { id },
                        isThread = false,
                        fluid = fluid,
                        topPadding = profileTopClearance +
                            with(density) {
                                (headerHeight + tabRowHeight).toDp()
                            },
                        lazyListState = postsListState,
                    )
                }
            ).takeIf { isSelf },
            UserProfilePageData(
                id = "concern_forums",
                title = {
                    stringResource(
                        id = R.string.title_profile_concern_forums_tab,
                        it.get { my_like_num }.toString()
                    )
                },
                content = { user, fluid ->
                    UserLikeForumPage(
                        uid = user.get { id },
                        fluid = fluid,
                        topPadding = profileTopClearance +
                            with(density) {
                                (headerHeight + tabRowHeight).toDp()
                            },
                        lazyListState = forumsListState,
                    )
                }
            ),
        ).toImmutableList()
    }
    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, pages.size - 1)
    ) { pages.size }

    // Phase 579/584: page id -> its hoisted list state,
    // the visible tab's list (forum currentListState
    // arrangement), and one insertion tracker per list
    // (222 guard state must not leak across tabs).
    // 579 used all three without declaring them, which
    // failed build #536; declared here, after pages /
    // pagerState exist.
    val listStatesById = remember {
        mapOf(
            "threads" to threadsListState,
            "posts" to postsListState,
            "concern_forums" to forumsListState,
        )
    }
    val currentListState by remember {
        derivedStateOf {
            listStatesById[pages[pagerState.currentPage].id]
                ?: threadsListState
        }
    }
    val collapseTrackers = remember {
        mutableMapOf<LazyListState, InsertionAwareScrolled>()
    }

    // Phase 579: the profile header runs the forum
    // page's shared-overlay logic (447/454) instead of
    // its own variant. The old drive capped the collapse
    // at the card height and slid the card itself an
    // extra clearance-proportional distance (282), so
    // the info card moved faster than the content and a
    // gap opened above the tab band; the band and card
    // also read a snapshotFlow-fed state, a frame behind
    // the list, and switching tabs re-derived the
    // collapse from that list alone, so the header
    // jumped. Now: item 0's layout offset is the scroll
    // distance (origin at the content-padding edge,
    // 427), placement reads it directly in the layout
    // phase (below), the card travels 1:1 with the
    // content over header + clearance and fades out,
    // the tab band pins at the clearance, a held value
    // stands in while no list reports, and off-screen
    // tabs are aligned to the shared header on settle /
    // swipe start (Oolong's alignWithHeader).
    val profileClearancePx = with(density) {
        profileTopClearance.toPx()
    }
    fun profileListScrolledPx(list: LazyListState): Int? =
        list.layoutInfo.visibleItemsInfo
            .firstOrNull { it.index == 0 }
            ?.let { -it.offset }
            ?: if (list.firstVisibleItemIndex > 0) {
                Int.MAX_VALUE
            } else {
                null
            }
    var headerHeldMoved by remember { mutableFloatStateOf(0f) }
    fun alignProfileList(list: LazyListState, moved: Int, away: Int) {
        if (away <= 0) return
        val scrolled = profileListScrolledPx(list) ?: return
        val target = if (moved < away) {
            moved
        } else {
            maxOf(scrolled, away)
        }
        if (target != scrolled) {
            list.requestScrollToItem(0, target)
        }
    }
    LaunchedEffect(currentListState) {
        val tracker = collapseTrackers.getOrPut(currentListState) {
            InsertionAwareScrolled()
        }
        snapshotFlow {
            val info = currentListState.layoutInfo
            Triple(
                info.totalItemsCount,
                currentListState.firstVisibleItemIndex to
                    currentListState.firstVisibleItemScrollOffset,
                profileListScrolledPx(currentListState) ?: -1,
            )
        }.collect { (itemCount, first, scrolledPx) ->
            if (itemCount == 0) return@collect
            val (index, offset) = first
            // Phase 222 insertion guard kept: items
            // prepended above jump the index with the
            // offset unchanged; go back to the top
            // instead of collapsing.
            tracker.onReading(index, offset.toFloat(), itemCount)
            if (tracker.lastWasInsertion) {
                currentListState.scrollToItem(0)
                return@collect
            }
            val scrolled = if (scrolledPx >= 0) {
                scrolledPx.toFloat()
            } else {
                headerHeldMoved
            }
            val awayPx = headerHeight + profileClearancePx
            heightOffset = -scrolled.coerceIn(0f, awayPx)
        }
    }
    // Phase 579: keep the off-screen tabs in line with
    // the shared header (forum 447 timing: sync when
    // the vertical scroll settles or as soon as a
    // horizontal swipe starts, not per frame).
    LaunchedEffect(pagerState) {
        var wasScrolling = false
        var syncedPage = -1
        var syncedMoved = Int.MIN_VALUE
        snapshotFlow {
            val away = (headerHeight + profileClearancePx)
                .roundToInt()
            val moved = (profileListScrolledPx(currentListState)
                ?.coerceAtMost(away)
                ?: headerHeldMoved.roundToInt())
            Triple(
                pagerState.currentPage,
                currentListState.isScrollInProgress,
                pagerState.isScrollInProgress ||
                    pagerState.currentPageOffsetFraction != 0f,
            ) to moved
        }.collect { (state, moved) ->
            val (page, scrolling, swiping) = state
            val stopped = !scrolling && wasScrolling
            wasScrolling = scrolling
            if (scrolling && !swiping) {
                headerHeldMoved = moved.toFloat()
                return@collect
            }
            if (!stopped && !swiping) return@collect
            headerHeldMoved = moved.toFloat()
            if (page == syncedPage && moved == syncedMoved) {
                return@collect
            }
            syncedPage = page
            syncedMoved = moved
            val away = (headerHeight + profileClearancePx)
                .roundToInt()
            pages.mapNotNull { listStatesById[it.id] }
                .distinct()
                .filter { it !== currentListState }
                .forEach { alignProfileList(it, moved, away) }
        }
    }
    val profilePullState = rememberPullToRefreshState()
    val performanceMode = rememberGlassPerformanceMode()
    val profileWindowHeightPx =
        LocalWindowInfo.current.containerSize.height.toFloat()
    // Phase 501: vertical drags on the tab band scroll the
    // current list (473 forwarding); the target is read
    // per dispatch so tab switches retarget the drag.
    val profileTabScrollable = remember {
        ProfileListForwardingScrollable {
            listStatesById[pages[pagerState.currentPage].id]
                ?: threadsListState
        }
    }
    // Phase 579: vertical drags on the info card scroll
    // the current list too (forum 473); separate
    // instance so the gesture detectors never share
    // scroll state. The card area was dead to drags.
    val profileHeaderScrollable = remember {
        ProfileListForwardingScrollable {
            listStatesById[pages[pagerState.currentPage].id]
                ?: threadsListState
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        var isFakeRefreshing by remember { mutableStateOf(false) }

        LaunchedEffect(isFakeRefreshing) {
            if (isFakeRefreshing) {
                delay(1000)
                isFakeRefreshing = false
            }
        }

        // Phase 579: the refresh box wraps the pager, the
        // shared header overlay and the top bar (with the
        // tab band in its bottomContent), forum 494: the
        // header/band drag forwarding otherwise leaves
        // pull-down leftover with no refresh connection
        // ancestor, so pulling from the info card or the
        // band never refreshed. The in-flow push moves
        // pager + header together; the top bar
        // counter-offsets by the same push to stay
        // pinned, and the band mirrors it. The recording
        // stays a sibling subtree the bar samples from
        // outside (366 self-sampling rule).
        HyperPullRefreshBox(
            isRefreshing = isFakeRefreshing,
            onRefresh = {
                coroutineScope.emitGlobalEvent(GlobalEvent.Refresh(key = "user_profile"))
                isFakeRefreshing = true
            },
            modifier = Modifier.fillMaxSize(),
            topPadding = profileTopClearance,
            pullToRefreshState = profilePullState,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .miuixLayerBackdrop(profileMiuixBackdrop)
            ) {
                // Phase 94: the pager fills the whole area so
                // list content scrolls under the floating top
                // row; the page lists pad their tops by
                // clearance + header + tab row heights.
                LazyLoadHorizontalPager(
                    state = pagerState,
                    key = { pages[it].id },
                    modifier = Modifier.fillMaxSize()
                ) {
                    pages[it].content(user, false)
                }

                // Phase 579: shared overlay header,
                // forum 447 placement: the offset reads
                // the current list's item-0 geometry in
                // the layout phase -- the pager is laid
                // out earlier in this same Box, so this
                // is the current frame's scroll, glued
                // 1:1 with no snapshotFlow hop. The card
                // travels header + clearance and fades
                // out over the travel (the 282
                // proportional extra slide is gone, so
                // card, band and content move together).
                Box(
                    modifier = Modifier
                        .offset {
                            val awayPx = headerHeight +
                                profileClearancePx
                            val movedPx =
                                (profileListScrolledPx(
                                    currentListState
                                )?.toFloat()
                                    ?: headerHeldMoved)
                                    .coerceIn(0f, awayPx)
                            IntOffset(
                                x = 0,
                                y = (profileClearancePx -
                                    movedPx).roundToInt(),
                            )
                        }
                        .fillMaxWidth()
                        .scrollable(
                            profileHeaderScrollable,
                            Orientation.Vertical,
                            reverseDirection = true,
                        )
                        .graphicsLayer {
                            val awayPx = headerHeight +
                                profileClearancePx
                            val movedPx =
                                (profileListScrolledPx(
                                    currentListState
                                )?.toFloat()
                                    ?: headerHeldMoved)
                                    .coerceIn(0f, awayPx)
                            alpha = if (awayPx > 0f) {
                                (1f - movedPx / awayPx)
                                    .coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .wrapContentHeight(
                                align = Alignment.Bottom,
                                unbounded = true
                            )
                            .onSizeChanged {
                                headerHeight = it.height.toFloat()
                            }
                    ) {
                    UserProfileDetail(
                        user = user,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        showBtn = showActionBtn,
                        isSelf = isSelf,
                        onBtnClick = {
                            if (disableButton || !showActionBtn) {
                                return@UserProfileDetail
                            }
                            if (isSelf) {
                                navigator.navigate(EditProfilePageDestination)
                            } else if (user.get { has_concerned } == 0) {
                                onFollow()
                            } else {
                                onUnfollow()
                            }
                        },
                        onCopyIdClick = {
                            TiebaUtil.copyText(
                                context,
                                user.get { id }.toString()
                            )
                        }
                    )
                    }
                }
            }
        // Phase 416/579: stock GlassTopAppBar (373
        // wrapper), sibling of the recorded content
        // (366), inside the refresh box (494). Material
        // floats in as soon as the header starts
        // collapsing (forum isTopBarScrolled), instead
        // of only once the card had fully collapsed;
        // the avatar+name capsule fades in draw-phase
        // on the forum name's 35%-to-pin curve.
        val collapseProgress = {
            val travelPx = headerHeight + profileClearancePx
            if (travelPx > 0f) {
                (-heightOffset / travelPx).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
        val isTopBarScrolled by remember {
            derivedStateOf { collapseProgress() > 0.01f }
        }
        GlassCollapsingTopBar(
            backdrop = profileMiuixBackdrop,
            title = "",
            onBack = null,
            expandable = false,
            isContentScrolled = isTopBarScrolled,
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Phase 579: counter the refresh box's
                // in-flow push so the bar stays pinned
                // while the content (and the band, via
                // its mirror) rides the pull (forum 494).
                .offset {
                    val outerPushPx = with(density) {
                        56.dp.toPx()
                    } * profilePullState.visualProgress +
                        maxOf(
                            0f,
                            profilePullState.dragOffset -
                                profileWindowHeightPx / 24f,
                        )
                    IntOffset(
                        x = 0,
                        y = -outerPushPx.roundToInt(),
                    )
                },
            // Phase 501: category strip is the stock Miuix
            // GlassSegmentedTabRow (450/451/458 arrangement:
            // themed indicator 459, material = null 460),
            // pinned in bottomContent like the forum tab
            // plate (444): the slot reports zero height so
            // the bar does not grow, and placement pushes
            // the band below the profile card, riding the
            // collapse up to its parked stop at the
            // clearance and mirroring the pull-refresh push
            // (445/446 formula) so it stays glued to the
            // card. The pager stays swipeable; the stock
            // indicator springs over past halfway.
            bottomContent = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = 0)
                            )
                            layout(placeable.width, 0) {
                                placeable.placeRelative(0, 0)
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                // Phase 579: placement reads
                                // the list geometry (forum
                                // plate 439/447): band under
                                // the shared header's bottom,
                                // pinned at the clearance,
                                // mirroring the pull push so
                                // it stays glued to the card.
                                val refreshPushPx = with(density) {
                                    56.dp.toPx()
                                } * profilePullState.visualProgress +
                                    maxOf(
                                        0f,
                                        profilePullState.dragOffset -
                                            profileWindowHeightPx / 24f,
                                    )
                                val awayPx = headerHeight +
                                    profileClearancePx
                                val movedPx =
                                    (profileListScrolledPx(
                                        currentListState
                                    )?.toFloat()
                                        ?: headerHeldMoved)
                                        .coerceIn(0f, awayPx)
                                val targetYPx = maxOf(
                                    profileClearancePx +
                                        headerHeight - movedPx,
                                    profileClearancePx,
                                ) + refreshPushPx
                                IntOffset(
                                    x = 0,
                                    y = (targetYPx -
                                        profileClearancePx)
                                        .roundToInt(),
                                )
                            }
                            .scrollable(
                                profileTabScrollable,
                                Orientation.Vertical,
                                reverseDirection = true,
                            )
                            .onSizeChanged {
                                tabRowHeight = it.height.toFloat()
                            },
                    ) {
                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                            backdrop = profileMiuixBackdrop,
                            performanceMode = performanceMode,
                        )
                    }
                }
            },
            leading = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTopBarIconButton(
                        onClick = onBack,
                        icon = AppIcons.ArrowBackIcon,
                        contentDescription = stringResource(
                            id = R.string.button_back
                        ),
                    )
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .widthIn(max = 200.dp)
                        // The alpha layer must wrap the backdrop drawing
                        // itself — placed after drawBackdrop it would only
                        // fade the text, leaving an empty glass shell.
                        .graphicsLayer {
                            alpha = ((collapseProgress() - 0.35f) / 0.65f)
                                .coerceIn(0f, 1f)
                        }
                        .shadow(6.dp, G2Capsule, clip = false)
                        .clip(G2Capsule)
                        .miuixRecipeGlass(
                            backdrop = profileMiuixBackdrop,
                            shape = G2Capsule,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(user.get { portrait }),
                        size = 24.dp,
                        contentDescription = null
                    )
                    Text(
                        // Phase 624: dual-name formatter,
                        // same as the header name below.
                        text = StringUtil.getUsernameAnnotatedString(
                            LocalContext.current,
                            user.get { name },
                            user.get { nameShow }
                        ),
                        style = MiuixTheme.textStyles.subtitle,
                        fontWeight = FontWeight.Medium,
                        color = glassContentColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                }
            },
            trailing = {
                if (!isSelf) {
                    ClickMenu(
                        menuContent = {
                            ProfileBlockMenuItems(
                                user = user,
                                onSetUserBlack = onSetUserBlack
                            )
                        },
                        triggerShape = CircleShape
                    ) {
                        ProfileGlassButton(
                            backdrop = profileMiuixBackdrop,
                            onClick = null,
                        ) {
                            Icon(
                                imageVector = AppIcons.NoAccountsIcon,
                                contentDescription = stringResource(id = R.string.btn_block),
                                tint = glassContentColor(),
                            )
                        }
                    }
                }
            },
        )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContentExpanded(
    user: ImmutableHolder<User>,
    initialTab: Int = 0,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    // Phase 501: same segmented tab row as the normal
    // layout; the pager column records its own backdrop
    // for the tab band to sample (366: band stays outside
    // the recording).
    val expandedBackground = MiuixTheme.colorScheme.background
    val expandedWallpaperSource = rememberWallpaperBackdropSource()
    val expandedMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(expandedBackground, expandedWallpaperSource)
    }
    val expandedPerformanceMode = rememberGlassPerformanceMode()

    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            UserProfileToolbar(
                user = user,
                isSelf = isSelf,
                showTitle = false,
                onSetUserBlack = onSetUserBlack,
                onBack = onBack
            )
        }
    ) { paddingValues ->
        run {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxHeight()
                        .fillMaxWidth(0.75f)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val pages = remember {
                        listOfNotNull(
                            UserProfilePageData(
                                id = "threads",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_threads_tab,
                                        it.get { thread_num }.getShortNumString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = true,
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ),
                            UserProfilePageData(
                                id = "posts",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_posts_tab,
                                        it.get { post_num }.getShortNumString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = false,
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ).takeIf { isSelf },
                            UserProfilePageData(
                                id = "concern_forums",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_concern_forums_tab,
                                        it.get { my_like_num }.toString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserLikeForumPage(
                                        uid = user.get { id },
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ),
                        ).toImmutableList()
                    }
                    val pagerState = rememberPagerState(
                        initialPage = initialTab.coerceIn(0, pages.size - 1)
                    ) { pages.size }

                    UserProfileDetail(
                        user = user,
                        modifier = Modifier
                            .weight(1f)
                            .align(Alignment.Top),
                        showBtn = showActionBtn,
                        isSelf = isSelf,
                        onBtnClick = {
                            if (disableButton || !showActionBtn) {
                                return@UserProfileDetail
                            }
                            if (isSelf) {
                                navigator.navigate(EditProfilePageDestination)
                            } else if (user.get { has_concerned } == 0) {
                                onFollow()
                            } else {
                                onUnfollow()
                            }
                        },
                        onCopyIdClick = {
                            TiebaUtil.copyText(
                                context,
                                user.get { id }.toString()
                            )
                        }
                    )

                    Box(
                        modifier = Modifier.weight(2f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .miuixLayerBackdrop(expandedMiuixBackdrop)
                        ) {
                            LazyLoadHorizontalPager(
                                state = pagerState,
                                key = { pages[it].id },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 48.dp)
                            ) {
                                pages[it].content(user, true)
                            }
                        }

                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                            backdrop = expandedMiuixBackdrop,
                            performanceMode = expandedPerformanceMode,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class UserProfilePageData(
    val id: String,
    val title: @Composable (ImmutableHolder<User>) -> String,
    val content: @Composable (ImmutableHolder<User>, Boolean) -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileTabRow(
    user: ImmutableHolder<User>,
    pages: ImmutableList<UserProfilePageData>,
    pagerState: PagerState,
    backdrop: MiuixLayerBackdrop,
    performanceMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()

    // Phase 501: stock Miuix GlassSegmentedTabRow replaces
    // the hand-rolled primary/grey capsules (450/451/458
    // arrangement), full width on the 12dp content margin;
    // its default 40dp track plus 4dp above/below is the
    // 48dp band the lists pad for. The pager stays
    // swipeable; selectedIndex reads currentPage, tapping
    // or dragging a tab animates the pager.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        val tabSwitchHaptic = rememberTabSwitchHaptic()
        GlassSegmentedTabRow(
            tabs = pages.map { it.title(user) },
            selectedIndex = pagerState.currentPage,
            onSelect = { page ->
                if (page != pagerState.currentPage) {
                    tabSwitchHaptic()
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(page)
                    }
                }
            },
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            // Phase 450: performance mode gates the glass
            // layer and shadow, keeping the resting track.
            surfaceAlpha = if (performanceMode) 0f else 1f,
            // Phase 459: themed indicator (stock default is
            // a near-grey tint); selected label unchanged.
            indicatorColor = segmentedIndicatorColor(),
            // Phase 460: no material colour layers, only
            // the style blur, so content scrolling under
            // the track stays visible.
            material = null,
            shadow = if (performanceMode) {
                null
            } else {
                GlassShadows.Float
            },
        )
    }
}

/**
 * Phase 501: passes scrolling on to whichever tab list is
 * in view, so dragging the tab band scrolls it like
 * dragging the list itself would (473 forum arrangement).
 * The target is a lambda read per dispatch, so tab
 * switches retarget without recreating the gesture.
 */
private class ProfileListForwardingScrollable(
    private val target: () -> LazyListState,
) : ScrollableState {
    override suspend fun scroll(
        scrollPriority: MutatePriority,
        block: suspend ScrollScope.() -> Unit,
    ) {
        target().scroll(scrollPriority, block)
    }

    override fun dispatchRawDelta(delta: Float): Float =
        target().dispatchRawDelta(delta)

    override val isScrollInProgress: Boolean
        get() = target().isScrollInProgress
}

@Composable
private fun ToolbarUserTitle(
    user: ImmutableHolder<User>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(
            data = StringUtil.getAvatarUrl(user.get { portrait }),
            size = 36.dp,
            contentDescription = null
        )
        Text(
            text = StringUtil.getUsernameAnnotatedString(
                LocalContext.current,
                user.get { name },
                user.get { nameShow },
                MiuixTheme.colorScheme.onSurface
            ),
            style = MiuixTheme.textStyles.subtitle,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserProfileDetail(
    user: ImmutableHolder<User>,
    modifier: Modifier = Modifier,
    showBtn: Boolean = true,
    isSelf: Boolean = false,
    onBtnClick: () -> Unit = {},
    onCopyIdClick: () -> Unit = {},
) {
    val navigator = LocalNavigator.current
    MiuixCard(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        colors = hyperCardColors(),
        pressFeedbackType = rememberCardPressFeedbackType(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
//            Avatar(
//                data = StringUtil.getBigAvatarUrl(user.get { portrait }),
//                size = 96.dp,
//                contentDescription = null,
//                modifier = Modifier.padding(bottom = 16.dp)
//            )
            Box(
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .size(96.dp)
                    .clip(CircleShape)
            ) {
                val imageUri = StringUtil.getBigAvatarUrl(user.get { portrait })
                NetworkImage(
                    imageUri = imageUri,
                    contentDescription = stringResource(id = R.string.user_portrait),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusable(),
                    //构造PhotoViewData复用NetworkImage，实现头像查看和下载
                    photoViewData = PhotoViewData(
                        picItems = listOf(
                            PicItem(
                                picId = "0",
                                picIndex = 0,
                                url = imageUri,
                                originUrl = imageUri,
                                showOriginBtn = false,
                                originSize = 960
                            )
                        ),
                        index = 0,
                    ),
                    enablePreview = true
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (showBtn && !isSelf) {
                // Phase 128: private message entry, opening the
                // one-to-one IM chat with this user.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MiuixTheme.colorScheme.secondaryContainer)
                        .debounceClickable(onClick = {
                            navigator.navigate(
                                PrivateChatPageDestination(
                                    userId = user.get { id },
                                    userName = user.get { nameShow }
                                        .ifEmpty { user.get { name } },
                                    portrait = user.get { portrait },
                                )
                            )
                        })
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ChatBubbleOutlineIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(id = R.string.button_private_message),
                            color = MiuixTheme.colorScheme.onSurface,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            if (showBtn) {
                val isPrimaryAction = user.get { has_concerned } == 0 || isSelf
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isPrimaryAction) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.secondaryContainer
                        )
                        .debounceClickable(onClick = onBtnClick)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val actionColor =
                            if (isPrimaryAction) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onSurface
                        if (isSelf) {
                            Icon(
                                imageVector = AppIcons.EditIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = actionColor
                            )
                            Text(
                                text = stringResource(id = R.string.menu_edit_info),
                                color = actionColor,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.Medium
                            )
                        } else if (user.get { has_concerned } == 0) {
                            Icon(
                                imageVector = AppIcons.AddIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = actionColor
                            )
                            Text(
                                text = stringResource(id = R.string.button_follow),
                                color = actionColor,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = stringResource(id = R.string.button_unfollow),
                                color = actionColor,
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = StringUtil.getUsernameAnnotatedString(
                LocalContext.current,
                user.get { name },
                user.get { nameShow },
                MiuixTheme.colorScheme.onSurface
            ),
            style = MiuixTheme.textStyles.title3,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Bold
        )
        run {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(IntrinsicSize.Min)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        navigator.navigate(FollowListPageDestination(user.get { id }))
                    }
                ) {
                    Text(
                        text = stringResource(id = R.string.text_stat_follow),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Text(
                        text = user.get { concern_num }.getShortNumString(),
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(modifier = Modifier.fillMaxHeight())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        navigator.navigate(FansListPageDestination(user.get { id }))
                    }
                ) {
                    Text(
                        text = stringResource(id = R.string.text_stat_fans),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Text(
                        text = user.get { fans_num }.getShortNumString(),
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(modifier = Modifier.fillMaxHeight())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.text_stat_agrees),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2
                    )
                    Text(
                        text = user.get { total_agree_num }.getShortNumString(),
                        color = MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Text(
            text = user.get { intro }.takeIf { it.isNotEmpty() }
                ?: stringResource(id = R.string.tip_no_intro),
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        user.getNullableImmutable { bazhu_grade }
            ?.takeIf { it.get { desc }.isNotBlank() }
            ?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.VerifiedIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.primary,
                    )
                    Text(
                        text = it.get { desc },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            } ?: user.getNullableImmutable { new_god_data }
            ?.takeIf { it.get { status } != 0 }
            ?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.VerifiedIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.text_god_verify, it.get { field_name }),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }
        val sexEmoji = when (user.get { sex }) {
            1 -> "♂"
            2 -> "♀"
            else -> "?"
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileChip(text = sexEmoji, invertColor = true)
            // Phase 502: no copy icon -- its default 24dp
            // height made this capsule taller than the
            // text-only ones beside it. Tap still copies.
            ProfileChip(
                text = stringResource(
                    id = R.string.text_profile_user_id,
                    user.get { tieba_uid }
                ),
                onClick = onCopyIdClick
            )
            if (user.get { ip_address }.isNotEmpty()) {
                ProfileChip(
                    text = stringResource(
                        id = R.string.text_profile_ip_location,
                        user.get { ip_address }
                    ),
                )
            }
            ProfileChip(
                text = stringResource(
                    id = R.string.text_profile_tb_age,
                    user.get { tb_age }
                )
            )
        }
    }
    }
}
@Composable
private fun HorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = Modifier
            .background(MiuixTheme.colorScheme.dividerLine)
            .width(1.dp)
            .then(modifier)
    )
}
/**
 * Phase 246: Miuix-token capsule replacing the legacy Chip
 * wrapper in the profile detail card.
 */
@Composable
private fun ProfileChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    invertColor: Boolean = false,
) {
    // Phase 371: profile info chips keep the theme tint
    // explicitly; secondaryContainer is neutral grey now.
    val contentColor = if (invertColor) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onPrimaryContainer
    }
    val backgroundColor = if (invertColor) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.primaryContainer
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(100))
            .background(backgroundColor)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = contentColor,
        )
    }
}
