package com.huanchengfly.tieba.post.ui.page.user

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.LIQUID_GLASS_ENABLED
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NoAccounts
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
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
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.settings.LeadingIcon
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.InsertionAwareScrolled
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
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
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min

@ExperimentalMaterialApi
@Destination
@Composable
fun UserProfilePage(
    uid: Long,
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
    PermissionSettingDialogM2(
        dialogState = permissionSettingDialogDialogState,
        initialPermissionList = dialogPermissionList,
        onConfirm = { updatedBean ->
            viewModel.send(UserProfileUiIntent.SetUserBlack(uid, account!!.tbs, updatedBean))
        }
    )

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
                    showActionBtn = account != null,
                    disableButton = disableButton,
                    isSelf = isSelf,
                    onBack = { navigator.navigateUp() },
                    onFollow = {
                        viewModel.send(
                            UserProfileUiIntent.Follow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onUnfollow = {
                        viewModel.send(
                            UserProfileUiIntent.Unfollow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onSetUserBlack = { viewModel.send(UserProfileUiIntent.GetUserBlackInfo(uid)) },
                )
            }
        }
    }
}

@ExperimentalMaterialApi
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

@ExperimentalMaterialApi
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
    ConfirmDialog(
        onConfirm = { onConfirm(currentBean) },
        dialogState = dialogState,
        onDismiss = onDismissRequest,
        title = {
            Text(
                stringResource(id = R.string.title_ban_interaction)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 禁止关注
            val followChecked = currentBean.follow == 1
            TextPref(
                title = stringResource(id = R.string.text_ban_interaction_follow),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                onClick = {
                    val next = !followChecked
                    currentBean = currentBean.copy(follow = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = followChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(follow = if (isChecked) 1 else 0)
                    }
                )
            }

            // 2. 禁止互动
            val interactChecked = currentBean.interact == 1
            TextPref(
                title = stringResource(id = R.string.text_ban_interaction_interact),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                summary = stringResource(id = R.string.tip_ban_interaction_interact),
                onClick = {
                    val next = !interactChecked
                    currentBean = currentBean.copy(interact = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = interactChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(interact = if (isChecked) 1 else 0)
                    }
                )
            }

            // 3. 禁止私信
            val chatChecked = currentBean.chat == 1
            TextPref(
                title = stringResource(id = R.string.text_ban_interaction_chat),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                onClick = {
                    val next = !chatChecked
                    currentBean = currentBean.copy(chat = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = chatChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(chat = if (isChecked) 1 else 0)
                    }
                )
            }
        }
    }
}

@Composable
private fun UserProfileContent(
    user: ImmutableHolder<User>,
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
private fun ProfileBlockMenuItems(
    user: ImmutableHolder<User>,
    onSetUserBlack: () -> Unit,
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    DropdownMenuItem(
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
        }
    ) {
        Text(text = stringResource(id = R.string.menu_add_user_to_black_list))
    }
    DropdownMenuItem(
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
        }
    ) {
        Text(text = stringResource(id = R.string.menu_add_user_to_white_list))
    }
    if (account != null) {
        DropdownMenuItem(
            onClick = onSetUserBlack
        ) {
            Text(text = stringResource(id = R.string.ban_interact))
        }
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
    val tint = glassTintColor(0.65f)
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
    val context = LocalContext.current
    val account = LocalAccount.current

    Toolbar(
        title = {
            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ToolbarUserTitle(user = user)
            }
        },
        navigationIcon = {
            BackNavigationIcon(onBackPressed = onBack)
        },
        actions = {
            user.takeUnless { isSelf }?.let {
                ClickMenu(
                    menuContent = { ProfileBlockMenuItems(user = it, onSetUserBlack = onSetUserBlack) },
                    triggerShape = CircleShape
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NoAccounts,
                            contentDescription = stringResource(id = R.string.btn_block)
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

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (96.dp + 16.dp).toPx()
            }
        )
    }

    // Phase 94: measured tab-row height, part of the list top
    // padding now that the lists run full-height under the header.
    var tabRowHeight by rememberSaveable { mutableFloatStateOf(0f) }

    // Phase 95: the page lists' states are hoisted here so the
    // header collapse can be driven by the visible list's own
    // scroll offset (ForumPage-style), replacing the nested-scroll
    // connection that used to swallow the first stretch of every
    // scroll to collapse the header before the list itself moved.
    val threadsListState = rememberLazyListState()
    val postsListState = rememberLazyListState()
    val forumsListState = rememberLazyListState()

    val isShowHeaderArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    // Phase 49: no scaffold top bar — the content runs full-bleed under
    // a floating glass top row, and the profile header is a card.
    val profileBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 61: Miuix-pipeline twin recording for the morph menu,
    // published to the activity-root overlay.
    val profileMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(profileBackground, wallpaperSource)
        drawContent()
    }
    ProvideTeakMorphBackdrop(profileMiuixBackdrop)
    val profileTopClearance = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding() + 56.dp
    Box(modifier = modifier.fillMaxSize()) {
        var isFakeRefreshing by remember { mutableStateOf(false) }

        LaunchedEffect(isFakeRefreshing) {
            if (isFakeRefreshing) {
                delay(1000)
                isFakeRefreshing = false
            }
        }

        HyperPullRefreshBox(
            isRefreshing = isFakeRefreshing,
            onRefresh = {
                coroutineScope.emitGlobalEvent(GlobalEvent.Refresh(key = "user_profile"))
                isFakeRefreshing = true
            },
            modifier = Modifier
                .fillMaxSize()
                .miuixLayerBackdrop(profileMiuixBackdrop),
            topPadding = profileTopClearance,
        ) {

            ProvideContentColor(color = ExtendedTheme.colors.text) {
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
                    val pagerState = rememberPagerState { pages.size }

                    // Phase 95: visuals read this spring-smoothed copy
                    // of heightOffset (ForumPage 41.8 pattern) so the
                    // header glide is continuous even though scroll
                    // offsets arrive in steps.
                    val collapseAnimValue by animateFloatAsState(
                        targetValue = heightOffset,
                        animationSpec = spring(1f, 1000f),
                        label = "profileCollapseAnim",
                    )

                    val containerHeight by remember {
                        derivedStateOf {
                            with(density) {
                                (headerHeight + collapseAnimValue).toDp()
                            }
                        }
                    }

                    // Phase 95: collapse follows the visible list's
                    // own scroll offset -- the list and the header
                    // now move together in one motion, and switching
                    // tabs re-derives the collapse from that list.
                    val listStatesById = mapOf(
                        "threads" to threadsListState,
                        "posts" to postsListState,
                        "concern_forums" to forumsListState,
                    )
                    val currentListState =
                        listStatesById[pages[pagerState.currentPage].id] ?: threadsListState
                    // Phase 222: one insertion tracker per tab
                    // list (see InsertionAwareScrolled).
                    val collapseTrackers = remember {
                        mutableMapOf<LazyListState, InsertionAwareScrolled>()
                    }
                    LaunchedEffect(currentListState) {
                        val tracker = collapseTrackers.getOrPut(currentListState) {
                            InsertionAwareScrolled()
                        }
                        snapshotFlow {
                            Triple(
                                currentListState.firstVisibleItemIndex,
                                currentListState.firstVisibleItemScrollOffset,
                                currentListState.layoutInfo.totalItemsCount,
                            )
                        }.collect { (index, offset, itemCount) ->
                            if (itemCount == 0) return@collect
                            val scrolled =
                                tracker.onReading(index, offset.toFloat(), itemCount)
                            heightOffset = -scrolled.coerceIn(0f, headerHeight)
                            if (tracker.lastWasInsertion) {
                                currentListState.scrollToItem(0)
                            }
                        }
                    }

                    // Phase 94: the pager fills the whole area so list
                    // content scrolls under the floating top row and the
                    // progressive blur edge at the top has moving content
                    // to blur. The header card and the tab row float as an
                    // overlay; the page lists pad their tops by clearance
                    // + header + tab row heights (see the pages above).
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        LazyLoadHorizontalPager(
                            state = pagerState,
                            key = { pages[it].id },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            pages[it].content(user, false)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(profileTopClearance))

                        Box(
                            modifier = Modifier
                                .height(containerHeight)
                                .clipToBounds()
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
                                            navigator.navigate(EditProfilePageDestination())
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

                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                            modifier = Modifier.onSizeChanged { tabRowHeight = it.height.toFloat() },
                        )
                        }
                    }
                }
            }

        // Phase 79: progressive blur edge under the glass
        // top row.
        // Phase 83: Kyant variant -- the Miuix pipeline
        // rendered this edge as a solid strip here.
        // Phase 116.2 (user call): the Miuix edge after all,
        // sampling the Miuix recording like every other page;
        // the Kyant edge component now has no callers.
        ProgressiveBlurEdge(
            backdrop = profileMiuixBackdrop,
            isTop = true,
            height = profileTopClearance,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Phase 49: floating glass top row — back button, a title capsule
        // that fades in once the header card has collapsed away, and the
        // block menu on other users' profiles.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues()
                        .calculateTopPadding() + 8.dp,
                    start = 12.dp,
                    end = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileGlassButton(
                backdrop = profileMiuixBackdrop,
                onClick = onBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.button_back),
                    tint = glassContentColor(),
                )
            }
            val titleAlpha by animateFloatAsState(
                targetValue = if (!isShowHeaderArea) 1f else 0f,
                label = "profileTitleAlpha"
            )
            val capsuleTint = glassTintColor(0.65f)
            val capsuleBlurPx = with(LocalDensity.current) { 20.dp.toPx() }
            val capsuleLensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
            val capsuleLensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
            Row(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .widthIn(max = 200.dp)
                    // The alpha layer must wrap the backdrop drawing
                    // itself — placed after drawBackdrop it would only
                    // fade the text, leaving an empty glass shell.
                    .graphicsLayer { alpha = titleAlpha }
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
                    text = user.get { nameShow }.ifEmpty { user.get { name } },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = glassContentColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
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
                            imageVector = Icons.Rounded.NoAccounts,
                            contentDescription = stringResource(id = R.string.btn_block),
                            tint = glassContentColor(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContentExpanded(
    user: ImmutableHolder<User>,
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

    MyScaffold(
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
        ProvideContentColor(color = ExtendedTheme.colors.text) {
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
                    val pagerState = rememberPagerState { pages.size }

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
                                navigator.navigate(EditProfilePageDestination())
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

                    Column(
                        modifier = Modifier.weight(2f)
                    ) {
                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                        )

                        LazyLoadHorizontalPager(
                            state = pagerState,
                            key = { pages[it].id },
                            modifier = Modifier.weight(1f)
                        ) {
                            pages[it].content(user, true)
                        }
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
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()

    // Phase 49: HyperOS capsule tabs instead of the Material tab row —
    // selected is a solid primary capsule, the rest are gray capsules.
    Row(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pages.fastForEachIndexed { i, pageData ->
            val selected = pagerState.currentPage == i
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) ExtendedTheme.colors.primary
                        else ExtendedTheme.colors.chip
                    )
                    .clickable {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(i)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = pageData.title(user),
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) ExtendedTheme.colors.onPrimary
                    else ExtendedTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ToolbarUserTitle(
    user: ImmutableHolder<User>,
    modifier: Modifier = Modifier,
) {
    UserHeader(
        avatar = {
            Avatar(
                data = StringUtil.getAvatarUrl(user.get { portrait }),
                size = Sizes.Small,
                contentDescription = null
            )
        },
        name = {
            Text(
                text = StringUtil.getUsernameAnnotatedString(
                    LocalContext.current,
                    user.get { name },
                    user.get { nameShow },
                    LocalContentColor.current
                )
            )
        },
        modifier = modifier
    )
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
        pressFeedbackType = PressFeedbackType.Tilt,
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
                        .background(ExtendedTheme.colors.chip)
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
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = ExtendedTheme.colors.text
                        )
                        Text(
                            text = stringResource(id = R.string.button_private_message),
                            color = ExtendedTheme.colors.text,
                            fontSize = 14.sp,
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
                            if (isPrimaryAction) ExtendedTheme.colors.primary
                            else ExtendedTheme.colors.chip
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
                            if (isPrimaryAction) ExtendedTheme.colors.onPrimary
                            else ExtendedTheme.colors.text
                        if (isSelf) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = actionColor
                            )
                            Text(
                                text = stringResource(id = R.string.menu_edit_info),
                                color = actionColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else if (user.get { has_concerned } == 0) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = actionColor
                            )
                            Text(
                                text = stringResource(id = R.string.button_follow),
                                color = actionColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = stringResource(id = R.string.button_unfollow),
                                color = actionColor,
                                fontSize = 14.sp,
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
                LocalContentColor.current
            ),
            style = MaterialTheme.typography.h6,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Bold
        )
        ProvideTextStyle(value = MaterialTheme.typography.body2) {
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
                        color = ExtendedTheme.colors.textSecondary
                    )
                    Text(
                        text = user.get { concern_num }.getShortNumString(),
                        color = ExtendedTheme.colors.text,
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
                        color = ExtendedTheme.colors.textSecondary
                    )
                    Text(
                        text = user.get { fans_num }.getShortNumString(),
                        color = ExtendedTheme.colors.text,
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
                        color = ExtendedTheme.colors.textSecondary
                    )
                    Text(
                        text = user.get { total_agree_num }.getShortNumString(),
                        color = ExtendedTheme.colors.text,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Text(
            text = user.get { intro }.takeIf { it.isNotEmpty() }
                ?: stringResource(id = R.string.tip_no_intro),
            style = MaterialTheme.typography.body2,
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
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = ExtendedTheme.colors.primary,
                    )
                    Text(
                        text = it.get { desc },
                        style = MaterialTheme.typography.body2,
                        color = ExtendedTheme.colors.primary,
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
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = ExtendedTheme.colors.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.text_god_verify, it.get { field_name }),
                        style = MaterialTheme.typography.body2,
                        color = ExtendedTheme.colors.primary,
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
            Chip(text = sexEmoji, invertColor = true)
            Chip(
                text = stringResource(
                    id = R.string.text_profile_user_id,
                    user.get { tieba_uid }
                ),
                appendIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null
                    )
                },
                onClick = onCopyIdClick
            )
            if (user.get { ip_address }.isNotEmpty()) {
                Chip(
                    text = stringResource(
                        id = R.string.text_profile_ip_location,
                        user.get { ip_address }
                    ),
                )
            }
            Chip(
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
            .background(ExtendedTheme.colors.divider)
            .width(1.dp)
            .then(modifier)
    )
}