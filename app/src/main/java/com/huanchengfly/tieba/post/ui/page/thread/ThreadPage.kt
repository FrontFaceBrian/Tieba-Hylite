package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import com.huanchengfly.tieba.post.ui.widgets.compose.PostListSkeleton
import android.os.SystemClock
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTextStyle
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import com.huanchengfly.tieba.post.ui.common.g2Rounded
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalPaneEmbedded
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsContent
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsSheetHeaderState
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsViewModel
import androidx.compose.ui.unit.DpSize
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.GlassShadows
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.common.theme.compose.segmentedIndicatorColor
import androidx.compose.ui.graphics.luminance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.sheetBottomShift
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.booleanToString
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.animateBottomOffset
import com.huanchengfly.tieba.post.ui.common.animateTopOffset
import com.huanchengfly.tieba.post.ui.common.chromeFadeModifier
import com.huanchengfly.tieba.post.ui.common.rememberScrollChromeState
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.PbContentText
import com.huanchengfly.tieba.post.ui.common.PicWaterfallContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.LocalForumSeedColorArgb
import com.huanchengfly.tieba.post.ui.common.theme.compose.SeedColorThemeOverride
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.dialogs.CopyTextDialog
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyArgs
import com.huanchengfly.tieba.post.ui.page.reply.ReplyComposerHost
import com.huanchengfly.tieba.post.ui.page.reply.ReplyComposerState
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.CondenseEnter
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.ListMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TextWithMinWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeaderPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.buildChipInlineContent
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils.getRelativeTimeString
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.Util.getIconColorByLevel
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.ui.page.destinations.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshotFlow
import kotlinx.serialization.Serializable
import kotlin.concurrent.thread
import kotlin.math.max
import kotlinx.coroutines.flow.first
import com.huanchengfly.tieba.post.api.models.protos.renders
import androidx.compose.ui.draw.shadow
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.isTranslucentTheme
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

private fun getDescText(
    time: Long?,
    floor: Int,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { getRelativeTimeString(App.INSTANCE, it) },
        if (floor > 1) App.INSTANCE.getString(R.string.tip_post_floor, floor) else null,
        if (ipAddress.isNullOrEmpty()) null else App.INSTANCE.getString(
            R.string.text_ip_location,
            ipAddress
        )
    )
    if (texts.isEmpty()) {
        return ""
    }
    return texts.joinToString(" · ")
}

@Composable
fun PostAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(
        targetValue = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary,
        label = "postAgreeBtnColor"
    )
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        // Phase 77: transparent, no elevation -- the solid page-
        // background fill read as a black slab on the glass
        // sub-posts sheet (and as a grey box on floor cards).
        elevation = null,
        colors = ButtonDefaults.buttonColors(
            color = Color.Transparent,
            contentColor = animatedColor
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (hasAgreed) AppIcons.FavoriteIcon else AppIcons.FavoriteBorderIcon,
                contentDescription = stringResource(id = R.string.title_agree),
                tint = animatedColor,
                modifier = Modifier.size(16.dp)
            )
            if (agreeNum > 0) {
                Text(
                    text = agreeNum.getShortNumString(),
                    color = animatedColor,
                    style = MiuixTheme.textStyles.footnote1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BottomBarAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary
    val animatedColor by animateColorAsState(color, label = "agreeBtnColor")

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(0),
        contentPadding = PaddingValues(horizontal = 4.dp),
        // Phase 5.1: transparent — the button used to paint the solid
        // bottomBar color, invisible inside the old opaque capsule but a
        // glaring slab now that the capsule is frosted glass. No
        // elevation either, so it sits flat on the glass.
        elevation = null,
        colors = ButtonDefaults.buttonColors(
            color = Color.Transparent,
            contentColor = animatedColor
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (hasAgreed) AppIcons.FavoriteIcon else AppIcons.FavoriteBorderIcon,
                contentDescription = stringResource(id = R.string.title_agree),
                tint = animatedColor
            )
            if (agreeNum > 0) {
                Text(
                    text = agreeNum.getShortNumString(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = animatedColor
                )
            }
        }
    }
}

@Composable
private fun BottomBarPlaceholder() {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(ExtendedTheme.colors.bottomBar)
            // 拦截点击事件
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(ExtendedTheme.colors.bottomBarSurface)
                .padding(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.tip_reply_thread),
                style = MiuixTheme.textStyles.body2,
                color = ExtendedTheme.colors.onBottomBarSurface,
            )
        }

        BottomBarAgreeBtn(
            hasAgreed = false,
            agreeNum = 1,
            onClick = {},
            modifier = Modifier.fillMaxHeight()
        )

        Box(
            modifier = Modifier.fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.MoreVertIcon,
                contentDescription = stringResource(id = R.string.btn_more),
                tint = ExtendedTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ToggleButton(
    text: @Composable (() -> Unit),
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    backgroundColor: Color = MiuixTheme.colorScheme.secondaryContainer,
    contentColor: Color = ExtendedTheme.colors.text,
    selectedBackgroundColor: Color = ExtendedTheme.colors.primary,
    selectedContentColor: Color = ExtendedTheme.colors.onPrimary,
) {
    val animatedColor by animateColorAsState(
        if (checked) selectedContentColor else contentColor,
        label = "toggleBtnColor"
    )
    val animatedBackgroundColor by animateColorAsState(
        if (checked) selectedBackgroundColor else backgroundColor,
        label = "toggleBtnBackgroundColor"
    )

    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = true,
        shape = RoundedCornerShape(20.dp),
        color = animatedBackgroundColor,
        contentColor = animatedColor,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (icon != null) {
                    icon()
                }
                ProvideTextStyle(
                    value = MiuixTheme.textStyles.subtitle.copy(
                        textAlign = TextAlign.Center,
                    )
                ) {
                    text()
                }
            }
        }
    }
}

object ThreadPageFrom {
    const val FROM_FORUM = "forum"

    // 收藏
    const val FROM_STORE = "store_thread"
    const val FROM_PERSONALIZED = "personalized"
    const val FROM_HISTORY = "history"
}

@Serializable
sealed interface ThreadPageExtra

@Serializable
data class ThreadPageFromStoreExtra(
    val maxPid: Long,
    val maxFloor: Int,
) : ThreadPageExtra

@Composable
private fun ThreadLoadMoreIndicator(
    isLoading: Boolean,
    loadMoreEnd: Boolean,
    willLoad: Boolean,
    hasMore: Boolean,
) {
    Surface(
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(100),
        color = ExtendedTheme.colors.loadMoreIndicator,
        contentColor = ExtendedTheme.colors.text
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(10.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProvideTextStyle(value = MiuixTheme.textStyles.body2) {
                when {
                    isLoading -> {
                        InfiniteProgressIndicator(
                            color = ExtendedTheme.colors.primary,
                            size = 24.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.text_loading),
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    loadMoreEnd -> {
                        Text(
                            text = stringResource(id = R.string.no_more),
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    hasMore -> {
                        Text(
                            text = if (willLoad) stringResource(id = R.string.release_to_load) else stringResource(
                                id = R.string.pull_to_load
                            ),
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    else -> {
                        Text(
                            text = if (willLoad) stringResource(id = R.string.release_to_load_latest_posts) else stringResource(
                                id = R.string.pull_to_load_latest_posts
                            ),
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThreadPage(
    threadId: Long,
    navigator: DestinationsNavigator,
    forumId: Long? = null,
    postId: Long = 0,
    seeLz: Boolean = false,
    sortType: Int = 0,
    from: String = "",
    extra: ThreadPageExtra? = null,
    threadInfo: ThreadInfo? = null,
    scrollToReply: Boolean = false,
    // Phase 464: forum head-image seed colour (ARGB),
    // handed over by the forum page when the thread is
    // opened from inside the forum; 0 = no seed.
    forumSeedColor: Long = 0L,
    viewModel: ThreadViewModel = pageViewModel(),
) {
    // Phase 464: the 462 forum theme follows into the
    // thread page. The personalization switch is read
    // read-only (359 lesson) and collected, so turning
    // it off recolours back to the app theme. The seed
    // is re-provided for thread-to-thread navigation.
    val context = LocalContext.current
    val forumThemeFromHeadImage by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                "forum_theme_from_head_image"
            ),
            defaultValue = false,
        )
    val seed = if (forumThemeFromHeadImage && forumSeedColor != 0L) {
        Color(forumSeedColor.toInt())
    } else {
        null
    }
    SeedColorThemeOverride(seed = seed) {
        CompositionLocalProvider(
            LocalForumSeedColorArgb provides forumSeedColor
        ) {
            ThreadPageContent(
                threadId = threadId,
                navigator = navigator,
                forumId = forumId,
                postId = postId,
                seeLz = seeLz,
                sortType = sortType,
                from = from,
                extra = extra,
                threadInfo = threadInfo,
                scrollToReply = scrollToReply,
                viewModel = viewModel,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadPageContent(
    threadId: Long,
    navigator: DestinationsNavigator,
    forumId: Long? = null,
    postId: Long = 0,
    seeLz: Boolean = false,
    sortType: Int = 0,
    from: String = "",
    extra: ThreadPageExtra? = null,
    threadInfo: ThreadInfo? = null,
    scrollToReply: Boolean = false,
    viewModel: ThreadViewModel = pageViewModel(),
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(
            ThreadUiIntent.Init(
                threadId,
                forumId,
                postId,
                threadInfo,
                seeLz,
                sortType
            )
        )
        viewModel.send(
            ThreadUiIntent.Load(
                threadId,
                page = 0,
                postId = postId,
                forumId = forumId,
                seeLz = seeLz,
                sortType = sortType,
                from = from
            )
        )
        viewModel.initialized = true
    }
    val scaffoldState = rememberScaffoldState()
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::data,
        initial = persistentListOf()
    )
    val author by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::author,
        initial = null
    )
    val thread by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::threadInfo,
        initial = null
    )
    val firstPost by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::firstPost,
        initial = null
    )
    val forum by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::forum,
        initial = null
    )
    val user by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::user,
        initial = wrapImmutable(User())
    )
    val anti by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::anti,
        initial = null
    )
    val firstPostContentRenders by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::firstPostContentRenders,
        initial = persistentListOf()
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isLoadingMore,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isError,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::error,
        initial = null
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::hasMore,
        initial = true
    )
    val nextPagePostId by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::nextPagePostId,
        initial = 0L
    )
    val hasPrevious by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::hasPrevious,
        initial = true
    )
    val currentPageMax by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::currentPageMax,
        initial = 0
    )
    val totalPage by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::totalPage,
        initial = 0
    )
    val descLoadedPages by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::descLoadedPages,
        initial = 0
    )
    val isSeeLz by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::seeLz,
        initial = seeLz
    )
    val curSortType by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::sortType,
        initial = sortType
    )
    // Phase 602: an in-flight comment-mode switch's
    // target, recorded by the ViewModel at Start. The
    // nav tracks (and the menu) select it immediately,
    // so a slow load neither snaps the indicator back
    // nor blocks the next switch; failure clears it
    // and the selection reverts to the loaded mode.
    val pendingSeeLz by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::pendingSeeLz,
        initial = null
    )
    val pendingSortType by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::pendingSortType,
        initial = null
    )
    val commentModeGeneration by viewModel.uiState
        .collectPartialAsState(
            prop1 = ThreadUiState::commentModeGeneration,
            initial = 0
        )
    val navSeeLz = pendingSeeLz ?: isSeeLz
    val navSortType = pendingSortType ?: curSortType
    val isSwitchingComments = pendingSeeLz != null
    val isImmersiveMode by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isImmersiveMode,
        initial = false
    )
    val latestPosts by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::latestPosts,
        initial = persistentListOf()
    )

    val isEmpty by remember {
        derivedStateOf { data.isEmpty() && firstPost == null }
    }
    // Phase 514: entering from a thread list hands over a
    // preview first post (Init), so isEmpty is false from
    // the first frame, the StateScreen skeleton never
    // shows, and the comments used to pop in under the
    // already-visible first post with no transition.
    // Remember that the preview was on screen before the
    // comments arrived; only then do the first comment
    // cards condense in (490), each capturing the window
    // on first composition. Without a preview the whole
    // page already condenses from the skeleton, and
    // refresh / load-more stay still. (Phase 602:
    // comment-mode switches condense too, below.)
    var firstPostPreviewSeen by remember {
        mutableStateOf(false)
    }
    LaunchedEffect(firstPost, data.isEmpty()) {
        if (firstPost != null && data.isEmpty()) {
            firstPostPreviewSeen = true
        }
    }
    // The window must already read open in the same
    // composition that first shows the comments (an
    // effect would run after the cards composed and
    // captured it closed), so it derives from the
    // preview flag and only the closing is timed: long
    // enough for the visible cards to compose and
    // capture it, cards scrolled to after it closes
    // appear normally instead of replaying.
    var commentsCondenseWindowClosed by remember {
        mutableStateOf(false)
    }
    val commentsCondenseWindow =
        firstPostPreviewSeen && !commentsCondenseWindowClosed
    LaunchedEffect(data.isEmpty()) {
        if (!data.isEmpty() && firstPostPreviewSeen) {
            delay(700)
            commentsCondenseWindowClosed = true
        }
    }
    // Phase 602: switching the comment display mode
    // (all / see-LZ, asc / desc) reloads the comments
    // under the already-visible first post, so they
    // condense in like the 514 first load. The
    // ViewModel bumps commentModeGeneration in the
    // same state update that swaps the data, so the
    // window already reads open in that composition;
    // the cards are keyed on the generation below so
    // even posts present in both modes remount and
    // capture it. Saveable closed-generation keeps a
    // return to this page from replaying it.
    var switchCondenseClosedGeneration by rememberSaveable {
        mutableIntStateOf(0)
    }
    val switchCondenseWindow =
        commentModeGeneration > switchCondenseClosedGeneration
    LaunchedEffect(commentModeGeneration) {
        if (switchCondenseWindow) {
            delay(700)
            switchCondenseClosedGeneration =
                commentModeGeneration
        }
    }
    val commentsCondenseEnabled =
        commentsCondenseWindow || switchCondenseWindow
    // Phase 603: no Miuix loading pill for the load-more
    // a comment-mode switch sets off (a short reloaded
    // list sits inside the preload range, so pagination
    // chains in right after the switch). Latch on any
    // load-more running during the switch / condense
    // window and keep the pill hidden until that load
    // finishes; later pagination shows it as usual.
    // Pull-to-refresh keeps its own animation (602 only
    // masks the header while a switch loads).
    var hideSwitchLoadMoreIndicator by remember {
        mutableStateOf(false)
    }
    // The preload trigger is sampled (500ms in
    // LoadMoreLayout), so the chained load-more can
    // start a little after the condense window closes;
    // keep a short grace after each switch.
    var switchLoadMoreGrace by remember {
        mutableStateOf(false)
    }
    LaunchedEffect(commentModeGeneration) {
        if (commentModeGeneration > 0) {
            switchLoadMoreGrace = true
            delay(1500)
            switchLoadMoreGrace = false
        }
    }
    LaunchedEffect(
        isSwitchingComments,
        switchCondenseWindow,
        switchLoadMoreGrace,
        isLoadingMore,
    ) {
        if ((isSwitchingComments || switchCondenseWindow ||
                switchLoadMoreGrace) && isLoadingMore
        ) {
            hideSwitchLoadMoreIndicator = true
        }
        if (!isLoadingMore) {
            hideSwitchLoadMoreIndicator = false
        }
    }
    val enablePullRefresh by remember {
        derivedStateOf {
            hasPrevious || curSortType == ThreadSortType.SORT_TYPE_DESC
        }
    }
    val loadMoreEnd by remember {
        derivedStateOf {
            !hasMore && curSortType == ThreadSortType.SORT_TYPE_DESC
        }
    }
    val loadMorePreloadCount by remember {
        derivedStateOf {
            if (hasMore) {
                3
            } else {
                0
            }
        }
    }
    val isCollected = remember(thread) {
        thread?.get { collectStatus != 0 } == true
    }
    val hasThreadAgreed = remember(thread) {
        thread?.get { agree?.hasAgree == 1 } == true
    }
    val threadAgreeNum = remember(thread) {
        thread?.get { agree?.diffAgreeNum } ?: 0L
    }
    val threadTitle = remember(thread) {
        thread?.get { title } ?: ""
    }
    val curForumId = remember(forumId, forum) {
        forumId ?: forum?.get { id }
    }
    val curForumName = remember(forum) { forum?.get { name } }
    val curTbs = remember(anti) { anti?.get { tbs } }
    var waitLoadSuccessAndScrollToFirstReply by remember { mutableStateOf(scrollToReply) }

    // Phase 75: the sub-posts sheet is a Miuix glass bottom
    // sheet overlaid on this page (same window, so its glass
    // can sample this page's backdrop). Declared early: the
    // PostCard callbacks below already open it.
    // Phase 180: the sheet target lives in saveable
    // state. With plain remember, leaving this page --
    // tapping a user inside the sheet to open their
    // profile -- or an activity recreation dropped the
    // target, and the sheet was gone on return (the
    // user's bug report). The target is three Longs,
    // so it is kept as three saveable fields.
    var subPostsSheetForumId by rememberSaveable { mutableStateOf(0L) }
    var subPostsSheetPostId by rememberSaveable { mutableStateOf(0L) }
    var subPostsSheetSubPostId by rememberSaveable { mutableStateOf(0L) }
    val subPostsSheetTarget: SubPostsSheetTarget? =
        if (subPostsSheetPostId != 0L) {
            SubPostsSheetTarget(
                forumId = subPostsSheetForumId,
                postId = subPostsSheetPostId,
                subPostId = subPostsSheetSubPostId,
            )
        } else {
            null
        }
    fun setSubPostsSheetTarget(target: SubPostsSheetTarget?) {
        subPostsSheetForumId = target?.forumId ?: 0L
        subPostsSheetPostId = target?.postId ?: 0L
        subPostsSheetSubPostId = target?.subPostId ?: 0L
    }
    var subPostsSheetShow by rememberSaveable { mutableStateOf(false) }
    // Phase 437: stock GlassBottomSheet header state for
    // the sub-posts sheet (title/style/scroll synced from
    // SubPostsContent), keyed per floor.
    val subPostsSheetHeaderState = remember(subPostsSheetPostId) {
        SubPostsSheetHeaderState()
    }
    // Phase 75.1: the sheet overlay is only composed while a
    // target exists (see below), so flip show one frame after
    // the target lands -- the sheet then still plays its enter
    // animation instead of popping in fully open.
    LaunchedEffect(subPostsSheetTarget) {
        if (subPostsSheetTarget != null) {
            withFrameNanos { }
            subPostsSheetShow = true
        }
    }

    // Phase 143: the comment editor is a persistent,
    // focus-driven glass composer hosted on this page
    // (ReplyComposerHost), on the same overlay layer as
    // the sub-posts sheet. Reply triggers only set the
    // target and bump the focus signal; the composer
    // owns focus, motion and closing.
    val replyComposerState = remember { ReplyComposerState() }
    fun requestReply(args: ReplyArgs) {
        replyComposerState.requestReply(args)
    }

    val lazyListState = rememberLazyListState()
    // Phase 726: scroll-direction chrome, decoupled from
    // immersive reading (566). Swiping up (reading on)
    // retracts every floating control together with both
    // progressive-blur bands -- top bar, pinned nav plate
    // (737: slides with the page, see below), bottom reply
    // bar and its bottom edge; one swipe down brings them
    // back. This is always on, not a menu toggle, and it
    // no longer drags see-LZ along: immersive mode is now
    // only the card-less pure-read content style. Chrome
    // stays composed (backdrop sampling untouched); only
    // offsets animate. List clearances stay constant --
    // shrinking them on every toggle (566) would shift
    // the whole list under the finger.
    // Phase 727: shared scroll chrome (ui/common/
    // ScrollChrome.kt); hiding gated on being away
    // from the top, back at the top chrome always shows.
    val chromeState = rememberScrollChromeState(
        canHide = { lazyListState.canScrollBackward },
    )
    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.canScrollBackward }
            .collect { canScrollBackward ->
                if (!canScrollBackward) {
                    chromeState.show()
                }
            }
    }
    // Phase 737: cumulative consumed scroll travel
    // plus the nav plate's anchor (its natural Y minus
    // travel, refreshed while the boundary spacer is
    // visible below). Once the spacer scrolls out of
    // the visible set its natural Y is no longer
    // observable from layoutInfo, but anchor + travel
    // reconstructs it exactly, so the plate can keep
    // sliding with the page past the pin slot instead
    // of vanishing. Read only in the plate's layout
    // offset; written by the scroll observer, the
    // plate's own drag forwarding, and the anchor
    // collector.
    val navPlateScrollTravelPx = remember {
        mutableFloatStateOf(0f)
    }
    val navPlateAnchorPx = remember {
        mutableStateOf<Float?>(null)
    }
    val chromeScrollConnection = remember(chromeState) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset =
                chromeState.nestedScrollConnection
                    .onPreScroll(available, source)

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                navPlateScrollTravelPx.floatValue +=
                    consumed.y
                return chromeState.nestedScrollConnection
                    .onPostScroll(
                        consumed,
                        available,
                        source,
                    )
            }
        }
    }
    val topChromeOffset by chromeState.animateTopOffset()
    val bottomChromeOffset by
        chromeState.animateBottomOffset()
    // Phase 403: stock GlassTopAppBar scroll driving.
    val threadTopBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Material purge: the "more" menu sheet is a Miuix
    // GlassBottomSheet now (was Material ModalBottomSheetLayout
    // wrapping the whole scaffold). Session/show split mirrors
    // the sub-posts sheet below: the sheet is only composed
    // while a session is active, and show flips one frame
    // after the session starts so the enter animation plays.
    var threadMenuSheetSession by rememberSaveable { mutableStateOf(false) }
    var threadMenuSheetShow by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(threadMenuSheetSession) {
        if (threadMenuSheetSession) {
            withFrameNanos { }
            threadMenuSheetShow = true
        }
    }
    val lastVisibilityPost by remember {
        derivedStateOf {
            data.firstOrNull { (post) ->
                val lastPostKey = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull { info ->
                    info.key is String && (info.key as String).startsWith("Post_")
                }?.key as String?
                lastPostKey?.endsWith(post.get { id }.toString()) == true
            }?.post ?: firstPost
        }
    }
    val lastVisibilityPostId by remember {
        derivedStateOf { lastVisibilityPost?.get { id } ?: 0L }
    }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val openBottomSheet = {
        // Re-opening mid-close: the session is still composed,
        // so flip show back instead of waiting for a session
        // change that will not come.
        if (threadMenuSheetSession) {
            threadMenuSheetShow = true
        } else {
            threadMenuSheetSession = true
        }
    }
    val closeBottomSheet = {
        threadMenuSheetShow = false
    }

    MyBackHandler(
        enabled = threadMenuSheetShow,
        currentScreen = ThreadPageDestination::class
    ) {
        closeBottomSheet()
    }

    viewModel.onEvent<ThreadUiEvent.ScrollToFirstReply> {
        lazyListState.animateScrollToItem(1)
    }
    viewModel.onEvent<ThreadUiEvent.ScrollToLatestReply> {
        if (curSortType != ThreadSortType.SORT_TYPE_DESC) {
            lazyListState.animateScrollToItem(2 + data.size)
        } else {
            lazyListState.animateScrollToItem(1)
        }
    }
    viewModel.onEvent<ThreadUiEvent.LoadSuccess> {
        if (it.page > 1 || waitLoadSuccessAndScrollToFirstReply) {
            waitLoadSuccessAndScrollToFirstReply = false
            lazyListState.animateScrollToItem(1)
        }
    }
    viewModel.onEvent<ThreadUiEvent.AddFavoriteSuccess> {
        AppToast.showSnackbar(
            context.getString(R.string.message_add_favorite_success, it.floor)
        )
    }
    viewModel.onEvent<ThreadUiEvent.RemoveFavoriteSuccess> {
        AppToast.showSnackbar(
            context.getString(R.string.message_remove_favorite_success)
        )
    }
    // Phase 542: toast first (AppToast.show launches in its
    // own scope on the activity-root host, so it survives
    // leaving the page), then navigate up -- the deleted
    // thread's page should not stay open.
    viewModel.onEvent<ThreadUiEvent.DeleteThreadSuccess> {
        context.toastShort(R.string.toast_delete_success)
        navigator.navigateUp()
    }

    onGlobalEvent<GlobalEvent.ReplySuccess>(
        filter = { it.threadId == threadId }
    ) { event ->
        viewModel.send(
            ThreadUiIntent.LoadMyLatestReply(
                threadId = threadId,
                postId = event.newPostId,
                forumId = curForumId,
                isDesc = curSortType == ThreadSortType.SORT_TYPE_DESC,
                curLatestPostFloor = if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                    data.firstOrNull()?.post?.get { floor } ?: 1
                } else {
                    data.lastOrNull()?.post?.get { floor } ?: 1
                },
                curPostIds = data.map { it.post.get { id } },
            )
        )
    }

    // Phase 5/61: record the thread content as a backdrop
    // (Miuix pipeline) for the reply capsule / morph menu;
    // seeded with the theme background so unpainted regions
    // never sample transparent pixels. Phase 392: created
    // here, before the dialogs, so they can sample it too;
    // the recording modifier stays on the list container.
    val threadBackground = ExtendedTheme.colors.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    val threadMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(threadBackground, wallpaperSource)
    }
    // Phase 600: the nav segmented tracks ride the top
    // bar's bottomContent (444 forum scheme), a sibling of
    // the recorded list container, so they sample
    // threadMiuixBackdrop for true glass again; the 599
    // unrecorded backdrop is gone with the in-list home.
    ProvideTeakMorphBackdrop(threadMiuixBackdrop)
    // Phase 392: dialogs sample the page recording for true
    // glass (364 scheme, as settings); the panel is drawn by
    // the root host outside the recording subtree (362/366),
    // so no self-sampling. Inner pages may override.
    ProvideDialogBackdrop(threadMiuixBackdrop) {
    // Phase 608: copy-comment GlassDialog, held in page
    // state instead of navigating to the old full-screen
    // dialog destination.
    var copyText by remember { mutableStateOf<String?>(null) }
    copyText?.let { text ->
        CopyTextDialog(text = text, onDismiss = { copyText = null })
    }
    val updateCollectMarkDialogState = rememberDialogState()
    var collectPromptHandled by remember { mutableStateOf(false) }
    var readFloorBeforeBack by remember {
        mutableIntStateOf(1)
    }
    ConfirmDialog(
        dialogState = updateCollectMarkDialogState,
        onConfirm = {
            collectPromptHandled = true
            coroutineScope.launch {
                navigator.navigateUp()
                if (lastVisibilityPostId != 0L) {
                    TiebaApi.getInstance()
                        .addStoreFlow(threadId, lastVisibilityPostId)
                        .catch {
                            context.toastShort(
                                R.string.message_update_collect_mark_failed,
                                it.getErrorMessage()
                            )
                        }
                        .collect {
                            context.toastShort(R.string.message_update_collect_mark_success)
                        }
                }
            }
        },
        onCancel = {
            collectPromptHandled = true
            navigator.navigateUp()
        },
        onDismiss = {
            if (!collectPromptHandled) {
                collectPromptHandled = true
                navigator.navigateUp()
            }
        }
    ) {
        Text(text = stringResource(R.string.message_update_collect_mark, readFloorBeforeBack), style = MiuixTheme.textStyles.body1)
    }
    MyBackHandler(
        enabled = isCollected && !threadMenuSheetShow && !updateCollectMarkDialogState.show,
        currentScreen = ThreadPageDestination::class
    ) {
        readFloorBeforeBack = lastVisibilityPost?.get { floor } ?: 0
        if (readFloorBeforeBack != 0) {
            updateCollectMarkDialogState.show()
        } else {
            navigator.navigateUp()
        }
    }

    val confirmDeleteDialogState = rememberDialogState()
    var deletePost by remember { mutableStateOf<ImmutableHolder<Post>?>(null) }
    ConfirmDialog(
        dialogState = confirmDeleteDialogState,
        onConfirm = {
            curForumId ?: return@ConfirmDialog
            val targetDeletePost = deletePost
            if (targetDeletePost == null) {
                val isSelfThread = author?.get { id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeleteThread(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        deleteMyThread = isSelfThread,
                        tbs = curTbs
                    )
                )
            } else {
                val isSelfPost = targetDeletePost.get { author_id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeletePost(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        postId = targetDeletePost.get { id },
                        deleteMyPost = isSelfPost,
                        tbs = curTbs
                    )
                )
            }
        }
    ) {
        Text(
            text = stringResource(
                id = R.string.message_confirm_delete,
                deletePost?.let {
                    stringResource(id = R.string.tip_post_floor, it.get { floor })
                } ?: stringResource(id = R.string.this_thread)
            ),
            style = MiuixTheme.textStyles.body1
        )
    }

    val jumpToPageDialogState = rememberDialogState()
    PromptDialog(
        onConfirm = {
            viewModel.send(
                ThreadUiIntent.Load(
                    threadId = threadId,
                    forumId = forum?.get { id } ?: forumId,
                    page = it.toInt(),
                    seeLz = isSeeLz,
                    sortType = curSortType
                )
            )
        },
        dialogState = jumpToPageDialogState,
        onValueChange = { newVal, _ -> "^[0-9]*$".toRegex().matches(newVal) },
        title = { Text(text = stringResource(id = R.string.title_jump_page), style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold)) },
        content = {
            Text(
                text = stringResource(
                    id = R.string.tip_jump_page,
                    currentPageMax,
                    totalPage
                ),
                style = MiuixTheme.textStyles.body1
            )
        }
    )

    LaunchedEffect(Unit) {
        if (from == ThreadPageFrom.FROM_STORE && extra is ThreadPageFromStoreExtra && extra.maxPid != postId) {
            val result = AppToast.showSnackbar(
                message = context.getString(R.string.message_store_thread_update, extra.maxFloor),
                actionLabel = context.getString(R.string.button_load_new),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId,
                        page = 0,
                        postId = extra.maxPid,
                        forumId = forumId,
                        seeLz = seeLz,
                        sortType = sortType
                    )
                )
            }
        }
    }

    var savedHistory by remember { mutableStateOf(false) }
    LaunchedEffect(threadId, threadTitle, author, lastVisibilityPostId) {
        if ((!savedHistory || lastVisibilityPostId != 0L) && !context.appPreferences.incognitoMode) {
            runCatching {
                if (threadTitle.isNotBlank()) {
                    HistoryUtil.saveHistory(
                        History(
                            title = threadTitle,
                            data = threadId.toString(),
                            type = HistoryUtil.TYPE_THREAD,
                            extras = ThreadHistoryInfoBean(
                                isSeeLz = isSeeLz,
                                pid = lastVisibilityPostId.toString(),
                                forumName = forum?.get { name },
                                floor = lastVisibilityPost?.get { floor }?.toString()
                            ).toJson(),
                            avatar = StringUtil.getAvatarUrl(author?.get { portrait }),
                            username = author?.get { nameShow }
                        )
                    )
                    savedHistory = true
                    Log.i("ThreadPage", "saveHistory $lastVisibilityPostId")
                }
            }
        }
    }


    @Composable
    fun PollWidget(
        pollInfo: PollInfo,
        onPollSubmit: (selectedIds: Set<Int>) -> Unit,
        modifier: Modifier = Modifier
    ) {
        var selectedIds by remember { mutableStateOf(setOf<Int>()) }

        val currentTime = (System.currentTimeMillis() / 1000).toInt()
        val isTimeExpired = pollInfo.end_time in 1..currentTime
        val showResult =
            pollInfo.is_polled == 1 || isTimeExpired || pollInfo.status != 0 || LocalAccount.current == null
        val cardPressFeedbackType = rememberCardPressFeedbackType()

        // Phase 631: stock Miuix Card frame (squircle surface +
        // card press feedback). The fill stays the deeper
        // onSurface wash so the poll separates from the floor
        // card by colour, not outline, and the options sit on
        // it in surfaceContainer (below).
        MiuixCard(
            pressFeedbackType = cardPressFeedbackType,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            // Phase 632: 16dp = stock Card default radius,
            // matching every other card in the app.
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(16.dp),
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            ),
        ) {
            // 标题与类型标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pollInfo.title.ifEmpty { "投票" },
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = if (pollInfo.is_multi == 1) "多选" else "单选",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(
                            MiuixTheme.colorScheme.primary.copy(alpha = 0.1f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (pollInfo.tips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pollInfo.tips,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            pollInfo.options.forEach { option ->
                val ratio = option.num.toFloat() / pollInfo.total_poll
                val animatedProgress by animateFloatAsState(
                    targetValue = if (showResult) ratio else 0f,
                    animationSpec = tween(durationMillis = 500),
                    label = "pollRatioAnim"
                )

                val isUserVotedOption =
                    pollInfo.polled_value.split(",").contains(option.id.toString())
                val isHighlighted =
                    selectedIds.contains(option.id) || (pollInfo.is_polled == 1 && isUserVotedOption)
                // No outline: colour layers only. Phase 632:
                // surfaceContainer sat too close to the outer
                // card's 0.08 onSurface wash and the options
                // melted into it, so unselected options take a
                // deeper 0.16 onSurface wash (darker in light
                // mode, lighter in dark — separated either
                // way) and the highlighted option a stronger
                // 0.30 primary wash so it still stands apart
                // from the unselected rows.
                val itemBackground =
                    if (isHighlighted) {
                        MiuixTheme.colorScheme.primary.copy(alpha = 0.30f)
                    } else {
                        MiuixTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                    }

                // Phase 631: each option is a stock Miuix Card
                // so its press feedback matches every other
                // card in the app; once results show it is
                // inert (no click, no tilt).
                MiuixCard(
                    pressFeedbackType = if (showResult) {
                        PressFeedbackType.None
                    } else {
                        cardPressFeedbackType
                    },
                    onClick = if (showResult) {
                        null
                    } else {
                        {
                            selectedIds = if (pollInfo.is_multi != 1) {
                                setOf(option.id)
                            } else {
                                if (selectedIds.contains(option.id)) {
                                    selectedIds - option.id
                                } else {
                                    selectedIds + option.id
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    // Phase 632: 12dp, one step inside the
                    // outer card's 16dp (concentric nesting).
                    cornerRadius = 12.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(color = itemBackground),
                ) {
                  Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                  ) {
                    if (showResult) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.15f))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option.text,
                            style = MiuixTheme.textStyles.body2,
                            color = if (isHighlighted) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                            fontWeight = if (isHighlighted) FontWeight.Medium else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )

                        if (showResult) {
                            Text(
                                text = "${option.num}票 (${(ratio * 100).toInt()}%)",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "共有 ${pollInfo.total_num} 人参与",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurface
                )

                if (!showResult) {
                    // Phase 631: stock Miuix Button via the
                    // shared wrapper (365), primary colours
                    // with the stock disabled state.
                    Button(
                        onClick = { onPollSubmit(selectedIds) },
                        enabled = selectedIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        contentPadding = PaddingValues(
                            horizontal = 18.dp,
                            vertical = 6.dp,
                        ),
                    ) {
                        Text(text = "投票")
                    }
                } else {
                    Text(
                        text = if (isTimeExpired) "投票已截止" else "已参与投票",
                        style = MiuixTheme.textStyles.footnote1,
                        color = if (isTimeExpired) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    @Composable
    fun PostCard(
        item: ImmutableHolder<Post>,
        contentRenders: ImmutableList<PbContentRender>,
        subPosts: ImmutableList<SubPostItemData>,
        blocked: Boolean,
    ) {
        PostCard(
            postHolder = item,
            contentRenders = contentRenders,
            subPosts = subPosts,
            threadId = threadId,
            forumId = curForumId ?: 0L,
            threadAuthorId = author?.get { id } ?: 0L,
            blocked = blocked,
            canDelete = { it.author_id == user.get { id } },
            immersiveMode = isImmersiveMode,
            isCollected = { it.id == thread?.get { collectMarkPid.toLongOrNull() } },
            onUserClick = {
                navigator.navigate(UserProfilePageDestination(it.id))
            },
            onAgree = {
                val postHasAgreed =
                    item.get { agree?.hasAgree == 1 }
                viewModel.send(
                    ThreadUiIntent.AgreePost(
                        threadId = threadId,
                        postId = item.get { id },
                        agree = !postHasAgreed
                    )
                )
            },
            onReplyClick = {
                requestReply(
                    ReplyArgs(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name } ?: "",
                        threadId = threadId,
                        postId = it.id,
                        replyUserId = it.author?.id ?: it.author_id,
                        replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                            ?: it.author?.name,
                        replyUserPortrait = it.author?.portrait,
                    )
                )
            },
            onSubPostAgreeClick = { post, subPost ->
                viewModel.send(
                    ThreadUiIntent.AgreeSubPost(
                        threadId = threadId,
                        postId = post.id,
                        subPostId = subPost.id,
                        agree = subPost.agree?.hasAgree != 1
                    )
                )
            },
            onSubPostReplyClick = { post, subPost ->
                requestReply(
                    ReplyArgs(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name } ?: "",
                        threadId = threadId,
                        postId = post.id,
                        subPostId = subPost.id,
                        replyUserId = subPost.author?.id ?: subPost.author_id,
                        replyUserName = subPost.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                            ?: subPost.author?.name,
                        replyUserPortrait = subPost.author?.portrait,
                    )
                )
            },
            onOpenSubPosts = {
                if (curForumId != null) {
                    setSubPostsSheetTarget(
                        SubPostsSheetTarget(
                        forumId = curForumId,
                        postId = item.get { id },
                        subPostId = it,
                        )
                    )
                }
            },
            onMenuCopyClick = { copyText = it },
            onMenuFavoriteClick = {
                val isPostCollected =
                    it.id == thread?.get { collectMarkPid.toLongOrNull() }
                val fid = forum?.get { id } ?: forumId
                val tbs = anti?.get { tbs }
                if (fid != null) {
                    if (isPostCollected) {
                        viewModel.send(
                            ThreadUiIntent.RemoveFavorite(
                                threadId = threadId,
                                forumId = fid,
                                tbs = tbs
                            )
                        )
                    } else {
                        viewModel.send(
                            ThreadUiIntent.AddFavorite(
                                threadId = threadId,
                                postId = it.id,
                                floor = it.floor
                            )
                        )
                    }
                }
            },
            onMenuDeleteClick = {
                deletePost = it.wrapImmutable()
                confirmDeleteDialogState.show()
            },
        )
    }

    fun LazyListScope.latestPosts(desc: Boolean) {
        if (latestPosts.isNotEmpty()) {
            if (!desc) {
                item("LatestPostsTip") {
                    Container {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(id = R.string.below_is_latest_post),
                                color = ExtendedTheme.colors.textSecondary,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                            VerticalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            items(
                items = latestPosts,
                key = { (item) -> "LatestPost_${item.get { id }}" }
            ) { (item, blocked, renders, subPosts) ->
                Container {
                    // Phase 602: condense with the rest of
                    // the comments on a mode switch.
                    key(commentModeGeneration) {
                        CondenseEnter(
                            enabled = commentsCondenseEnabled
                        ) {
                            PostCard(
                                item,
                                renders,
                                subPosts,
                                blocked
                            )
                        }
                    }
                }
            }
            if (desc) {
                item("LatestPostsTip") {
                    Container {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(id = R.string.above_is_latest_post),
                                color = ExtendedTheme.colors.textSecondary,
                                style = MiuixTheme.textStyles.footnote1,
                            )
                            VerticalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = isEmpty,
            isError = isError,
            // Phase 602: a comment-mode switch keeps the
            // current comments (and nav plate) on screen
            // while it loads -- no skeleton, and below no
            // pull-refresh header pushing the list.
            isLoading = isRefreshing && !isSwitchingComments,
            loadingScreen = {
                PostListSkeleton(
                    topPadding = WindowInsets.systemBars
                        .asPaddingValues()
                        .calculateTopPadding() + 56.dp
                )
            },
            errorScreen = {
                error?.let {
                    val (e) = it
                    ErrorScreen(error = e)
                }
            },
            onReload = {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId,
                        page = 0,
                        postId = postId,
                        forumId = forumId,
                        seeLz = seeLz,
                        sortType = sortType
                    )
                )
            }
        ) {
            // Material purge: the "more" menu is a GlassBottomSheet
            // overlay composed after the bottom bar below (see
            // threadMenuSheetSession), so it anchors to the real
            // screen bottom and covers the floating capsule bar
            // when open, as the old ModalBottomSheetLayout did.
            // Phase 42: the solid top bar is gone; the floating
            // glass row overlays the content, so the list reserves
            // this much room at the top.
            // Phase 713: systemBars, not statusBars
            // (701 missed this page) -- the stock bar
            // pads by systemBars, whose top includes
            // the freeform caption bar, while
            // statusBars is 0 in a small window. The
            // nav plate's pinned slot below derives
            // from this same value, so with
            // statusBars it pinned a caption-bar
            // height too high, overlapping the top
            // bar instead of sitting under it, and
            // the list clearance was short by the
            // same amount. Fullscreen systemBars
            // top == statusBars, geometry unchanged.
            val threadSystemBarTop = WindowInsets.systemBars
                .asPaddingValues()
                .calculateTopPadding()
            // Phase 726: constant clearance (see chrome
            // state above) -- the bar overlays this room
            // when shown and the content shows through
            // when it retracts, with no list shift.
            val threadTopClearance = threadSystemBarTop +
                56.dp
            // Phase 600: hoisted pull state so the pinned
            // nav plate can mirror the stock header push
            // (445/446 forum scheme); window height feeds
            // the stretch term past saturation.
            val threadPullState = rememberPullToRefreshState()
            // Phase 605: the list bounce offset, so the
            // nav plate can ride the top rebound with
            // the content (user request). The factory
            // overscroll effect translates the list
            // without exposing its offset, and most
            // threads have pull-to-refresh disabled
            // (enablePullRefresh), so hitting the top
            // is pure overscroll and the 600 pull push
            // stays zero while the content bounces
            // under a static plate. The list therefore
            // uses the explicit overScrollVertical
            // (same Miuix spring physics, docs pairing
            // with overscrollEffect = null) and reports
            // its damped offset, spring frames
            // included. The callback identity is
            // stable: the node zeroes the old receiver
            // and replays the offset on replacement.
            val threadOverscrollOffsetPx = remember {
                mutableFloatStateOf(0f)
            }
            val onThreadOverscrollChanged = remember {
                { offset: Float ->
                    threadOverscrollOffsetPx.floatValue = offset
                }
            }
            val threadWindowHeightPx =
                LocalWindowInfo.current.containerSize.height
                    .toFloat()
            val threadDensity = LocalDensity.current
            // Phase 737: refresh the nav plate anchor
            // while its boundary spacer is visible, so
            // anchor + travel keeps reconstructing the
            // plate's natural Y after the spacer leaves
            // the visible set. A mode switch reloads the
            // list under a new generation, so the stale
            // anchor is dropped until the spacer is seen
            // again (plate then stays pinned/hidden by
            // the chrome offset alone, as before 737).
            LaunchedEffect(
                lazyListState,
                commentModeGeneration,
            ) {
                navPlateAnchorPx.value = null
                snapshotFlow {
                    lazyListState.layoutInfo
                        .visibleItemsInfo
                        .firstOrNull {
                            it.key == "ThreadNavTabs"
                        }?.offset
                }.collect { spacerOffset ->
                    if (spacerOffset != null) {
                        navPlateAnchorPx.value =
                            with(threadDensity) {
                                threadTopClearance.toPx()
                            } + spacerOffset -
                            navPlateScrollTravelPx
                                .floatValue
                    }
                }
            }
            // Phase 600: vertical drags on the pinned nav
            // plate scroll the list (473 forum scheme);
            // taps select, and phase 604 blocks the
            // tracks' horizontal indicator drag.
            // Phase 737: plate drags bypass nested scroll
            // (raw delta straight into the list), so feed
            // their consumed travel into the same
            // accumulator -- sign flipped, raw delta is
            // positive scrolling forward where nested
            // consumed.y is negative.
            val threadNavPlateScrollable = remember {
                ThreadListForwardingScrollable(
                    target = { lazyListState },
                    onRawDeltaConsumed = { consumed ->
                        navPlateScrollTravelPx.floatValue -=
                            consumed
                    },
                )
            }
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
            MyScaffold(
                scaffoldState = scaffoldState,
            ) { paddingValues ->
                HyperPullRefreshBox(
                    // Phase 602: switching modes must not
                    // drive the refresh header (it shoves
                    // the list and the pinned nav plate).
                    isRefreshing = isRefreshing &&
                        !isSwitchingComments,
                    onRefresh = {
            viewModel.send(
                ThreadUiIntent.LoadFirstPage(
                    threadId,
                    forumId,
                    isSeeLz,
                    curSortType
                )
            )
        },
                    // Phase 366: record the refresh/list container
                    // instead of the scaffold body, so the scaffold
                    // popup host stays outside the recording
                    // (audit 8). The sub-posts/menu sheets keep
                    // their own hosts as siblings after the scaffold
                    // and still sample this list backdrop.
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(
                            threadTopBarScrollBehavior
                                .nestedScrollConnection
                        )
                        // Phase 726: direction observer for
                        // the scroll-hide chrome.
                        .nestedScroll(
                            chromeScrollConnection
                        )
                        .miuixLayerBackdrop(threadMiuixBackdrop)
                        .padding(paddingValues),
                    // Phase 599: the nav tracks moved into
                    // the list, so the refresh header only
                    // clears the floating top row.
                    topPadding = threadTopClearance,
                    enabled = enablePullRefresh,
                    pullToRefreshState = threadPullState
                ) {
                        LoadMoreLayout(
                            isLoading = isLoadingMore,
                            onLoadMore = {
                                if (hasMore) {
                                    viewModel.send(
                                        ThreadUiIntent.LoadMore(
                                            threadId = threadId,
                                            // pb/page pn semantics (phase 218
                                            // diagnostic log, phase 219 fix):
                                            // pn=0 returns the first chunk in
                                            // the requested sort order, but
                                            // pn>=1 always indexes ASCENDING
                                            // chunks -- is_desc only flips the
                                            // order inside the chunk. A DESC
                                            // thread therefore pages BACKWARD
                                            // through the ascending numbering:
                                            // after k chunks the next pn is
                                            // totalPage - k. The echoed
                                            // current_page must not feed the
                                            // counter (feeding it was the old
                                            // formula's ping-pong), so DESC
                                            // progress lives in descLoadedPages.
                                            page = if (curSortType == ThreadSortType.SORT_TYPE_DESC)
                                                totalPage - descLoadedPages
                                            else currentPageMax + 1,
                                            forumId = forumId,
                                            postId = if (curSortType == ThreadSortType.SORT_TYPE_DESC)
                                                0
                                            else nextPagePostId,
                                            seeLz = isSeeLz,
                                            sortType = curSortType,
                                            postIds = data.map { it.post.get { id } }
                                        )
                                    )
                                } else if (data.isNotEmpty() && curSortType != ThreadSortType.SORT_TYPE_DESC) {
                                    viewModel.send(
                                        ThreadUiIntent.LoadLatestPosts(
                                            threadId = threadId,
                                            curLatestPostId = data.last().post.get { id },
                                            forumId = curForumId,
                                            seeLz = isSeeLz,
                                            sortType = curSortType
                                        )
                                    )
                                }
                            },
                            loadEnd = loadMoreEnd,
                            indicator = { isLoading, loadMoreEnd, willLoad ->
                                // Phase 603: the switch-triggered
                                // load-more runs silently; the
                                // pill (Miuix spinner + text)
                                // only shows for ordinary
                                // pagination.
                                if (!hideSwitchLoadMoreIndicator) {
                                    ThreadLoadMoreIndicator(
                                        isLoading,
                                        loadMoreEnd,
                                        willLoad,
                                        hasMore
                                    )
                                }
                            },
                            lazyListState = lazyListState,
                            isEmpty = data.isEmpty(),
                            preloadCount = loadMorePreloadCount,
                        ) {
                            MyLazyColumn(
                                state = lazyListState,
                                // Phase 605: explicit
                                // overscroll reporting its
                                // offset for the nav plate;
                                // the factory effect is
                                // off so the bounce is not
                                // applied twice. It yields
                                // to pull-to-refresh when
                                // that is enabled, so the
                                // 600 pull push and this
                                // offset never stack.
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .overScrollVertical(
                                        onOffsetChanged =
                                            onThreadOverscrollChanged,
                                    ),
                                overscrollEffectEnabled = false,
                                contentPadding = PaddingValues(
                                    // Phase 599: only the floating
                                    // top row to clear; the nav
                                    // tracks are a list item at the
                                    // first-post/comments boundary.
                                    top = threadTopClearance
                                )
                            ) {
                                item(key = "FirstPost") {
                                    firstPost?.let { firstPostHolder ->
                                        Container {
                                            Column {
                                                PostCard(
                                                    postHolder = firstPostHolder,
                                                    contentRenders = firstPostContentRenders,
                                                    canDelete = { it.author_id == user.get { id } },
                                                    immersiveMode = isImmersiveMode,
                                                    isCollected = {
                                                        it.id == thread?.get { collectMarkPid }
                                                            ?.toLongOrNull()
                                                    },
                                                    showSubPosts = false,
                                                    // Phase 639:
                                                    // show the
                                                    // preview
                                                    // author on
                                                    // the first
                                                    // frame as
                                                    // before 635
                                                    // (avatar /
                                                    // name / time
                                                    // from the
                                                    // handed-over
                                                    // threadInfo);
                                                    // Load then
                                                    // fills level
                                                    // and IP in
                                                    // the same
                                                    // two header
                                                    // lines, so
                                                    // geometry
                                                    // does not
                                                    // move. The
                                                    // 635 skeleton
                                                    // stays only
                                                    // when the
                                                    // preview
                                                    // author is
                                                    // blank (no
                                                    // name and no
                                                    // portrait).
                                                    headerPlaceholder =
                                                        isRefreshing &&
                                                            data.isEmpty() &&
                                                            firstPostHolder.get {
                                                                author?.let {
                                                                    it.get { name }.orEmpty().isBlank() &&
                                                                        it.get { nameShow }.orEmpty().isBlank() &&
                                                                        it.get { portrait }.orEmpty().isBlank()
                                                                } ?: true
                                                            },
                                                    onUserClick = {
                                                        navigator.navigate(
                                                            UserProfilePageDestination(
                                                                it.id
                                                            )
                                                        )
                                                    },
                                                    onReplyClick = {
                                                        requestReply(
                                                            ReplyArgs(
                                                                forumId = curForumId ?: 0,
                                                                forumName = forum?.get { name }
                                                                    .orEmpty(),
                                                                threadId = threadId,
                                                            )
                                                        )
                                                    },
                                                    onMenuCopyClick = { copyText = it },
                                                    onMenuFavoriteClick = {
                                                        viewModel.send(
                                                            ThreadUiIntent.AddFavorite(
                                                                threadId,
                                                                it.id,
                                                                it.floor
                                                            )
                                                        )
                                                    },
                                                ) {
                                                    deletePost = null
                                                    confirmDeleteDialogState.show()
                                                }

                                                thread?.getNullableImmutable { origin_thread_info }
                                                    .takeIf { thread?.get { is_share_thread } == 1 }
                                                    ?.let {
                                                        // Phase 464: keep
                                                        // the forum seed
                                                        // only within the
                                                        // same forum.
                                                        val seedArgb =
                                                            LocalForumSeedColorArgb.current
                                                        val originSeedArgb =
                                                            if (it.get { fid } ==
                                                                (forum?.get { id }
                                                                    ?: forumId)
                                                            ) {
                                                                seedArgb
                                                            } else {
                                                                0L
                                                            }
                                                        OriginThreadCard(
                                                            originThreadInfo = it,
                                                            modifier = Modifier
                                                                .padding(horizontal = 16.dp)
                                                                .padding(bottom = 16.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(ExtendedTheme.colors.floorCard)
                                                                .debounceClickable(onClick = {
                                                                    navigator.navigate(
                                                                        ThreadPageDestination(
                                                                            threadId = it.get { tid.toLong() },
                                                                            forumId = it.get { fid },
                                                                            forumSeedColor = originSeedArgb,
                                                                        )
                                                                    )
                                                                })
                                                                .padding(16.dp)
                                                        )
                                                    }

                                                thread?.get { poll_info }?.let { pollInfo ->
                                                    PollWidget(
                                                        pollInfo,
                                                        {selectedIds ->
                                                            viewModel.send(
                                                                ThreadUiIntent.PollThread(
                                                                    curForumId,
                                                                    threadId,
                                                                    selectedIds.joinToString(separator = ",")
                                                                )
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                item(key = "ThreadNavTabs") {
                                    // Phase 600: spacer
                                    // reserving the nav
                                    // plate's boundary slot
                                    // (4dp + 34dp track +
                                    // 8dp); the plate itself
                                    // rides the top bar's
                                    // bottomContent and is
                                    // placement-pushed onto
                                    // this slot until it
                                    // pins under the bar.
                                    Spacer(
                                        modifier = Modifier
                                            .height(46.dp)
                                    )
                                }
                                if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                                    latestPosts(true)
                                }
                                item(key = "LoadPreviousBtn") {
                                    if (hasPrevious) {
                                        Container {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .debounceClickable(onClick = {
                                                        viewModel.send(
                                                            ThreadUiIntent.LoadPrevious(
                                                                threadId,
                                                                max(currentPageMax - 1, 1),
                                                                forumId,
                                                                postId = data
                                                                    .first()
                                                                    .post
                                                                    .get { id },
                                                                seeLz = isSeeLz,
                                                                sortType = curSortType,
                                                                postIds = data.map { it.post.get { id } }
                                                            )
                                                        )
                                                    })
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.AlignVerticalTopIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(16.dp))
                                                Text(
                                                    text = stringResource(id = R.string.btn_load_previous),
                                                    color = ExtendedTheme.colors.text,
                                                    style = MiuixTheme.textStyles.body2
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!isRefreshing && data.isEmpty()) {
                                    item(key = "EmptyTip") {
                                        Container {
                                            TipScreen(
                                                title = { Text(text = stringResource(id = R.string.title_empty), style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)) },
                                                image = {
                                                    val composition by rememberLottieComposition(
                                                        LottieCompositionSpec.RawRes(R.raw.lottie_empty_box)
                                                    )
                                                    LottieAnimation(
                                                        composition = composition,
                                                        iterations = LottieConstants.IterateForever,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(2f)
                                                    )
                                                },
                                                actions = {
                                                    if (canReload) {
                                                        Button(onClick = { reload() }) {
                                                            Text(text = stringResource(id = R.string.btn_refresh), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                                scrollable = false
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = data,
                                        key = { (item) -> "Post_${item.get { id }}" }
                                    ) { (item, blocked, renders, subPosts) ->
                                        Container {
                                            // Phase 514: first
                                            // comments under a
                                            // previewed first post
                                            // condense in. Phase
                                            // 602: keyed on the
                                            // mode generation so
                                            // a switch remounts
                                            // the cards and they
                                            // condense again,
                                            // even posts present
                                            // in both modes; the
                                            // lazy item key (and
                                            // scroll anchor) is
                                            // untouched.
                                            key(commentModeGeneration) {
                                            CondenseEnter(
                                                enabled = commentsCondenseEnabled
                                            ) {
                                                PostCard(
                                                    item,
                                                    renders,
                                                    subPosts,
                                                    blocked
                                                )
                                            }
                                            }
                                        }
                                    }
                                }
                                if (curSortType != ThreadSortType.SORT_TYPE_DESC) {
                                    latestPosts(false)
                                }
                                item(key = "FloatingBarSpacer") {
                                    Spacer(
                                        modifier = Modifier.height(
                                            24.dp + 96.dp
                                        )
                                    )
                                }
                            }
                        }

                    }
                }
                // Phase 403: stock GlassTopAppBar (373 wrapper,
                // as forum page 400) — progressiveBlur band and
                // GlassIconButton back button are stock; the
                // forum capsule stays in the leading slot (stock
                // title is plain centred text, not tappable).
                // Phase 565: the capsule itself is the stock
                // GlassFloatingToolbar (cornerRadius 50 stock
                // capsule, puredThinGlass material, bloom
                // stroke, regular shadow) instead of the house
                // clip + miuixRecipeGlass recipe; content,
                // geometry and tap-to-forum unchanged. rc06 has
                // no stock text-chip; the floating toolbar is
                // the stock capsule container. Performance mode
                // passes backdrop = null with the house solid
                // fill, matching the wrapper's back button.
                // Phase 596: the capsule is always visible
                // (568 scroll-emerge removed at user
                // request); tappable at any scroll position.
                // Sibling of the recorded list container, so no
                // self-sampling; performance mode falls back to
                // the wrapper's solid fill. Material floats in
                // once the list scrolls (canScrollBackward).
                GlassCollapsingTopBar(
                    backdrop = threadMiuixBackdrop,
                    title = "",
                    scrollBehavior = threadTopBarScrollBehavior,
                    onBack = null,
                    expandable = false,
                    isContentScrolled =
                        lazyListState.canScrollBackward,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = topChromeOffset)
                        .then(chromeState.chromeFadeModifier()),
                    leading = {
                    Row(
                        verticalAlignment =
                            Alignment.CenterVertically,
                    ) {
                    // Phase 695: embedded as the detail
                    // pane of the wide notification
                    // two-pane layout, no back button --
                    // tapping another notification
                    // switches panes (same as
                    // PrivateChatPage in 694). Navigation
                    // logic itself is unchanged.
                    if (!LocalPaneEmbedded.current) {
                        GlassTopBarIconButton(
                            onClick = { navigator.navigateUp() },
                            icon = AppIcons.ArrowBackIcon,
                            contentDescription = stringResource(
                                id = R.string.button_back
                            ),
                        )
                    }
                    val topForum = forum
                    if (topForum != null) {
                        val topForumName = topForum.get { name }
                        if (topForumName.isNotBlank()) {
                            val performanceMode =
                                rememberGlassPerformanceMode()
                            val isDark =
                                ExtendedTheme.colors.text
                                    .luminance() > 0.5f
                            GlassFloatingToolbar(
                                modifier = Modifier
                                    .padding(start = 8.dp),
                                backdrop = if (performanceMode) {
                                    null
                                } else {
                                    threadMiuixBackdrop
                                },
                                outSidePadding =
                                    PaddingValues(0.dp),
                                fill = if (performanceMode) {
                                    if (isDark) {
                                        GlassDefaults
                                            .PerformanceSolidDark
                                    } else {
                                        GlassDefaults
                                            .PerformanceSolidLight
                                    }
                                } else {
                                    MiuixTheme.colorScheme
                                        .surfaceContainer
                                },
                            ) {
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .widthIn(max = 200.dp)
                                    .debounceClickable(
                                        onClick = {
                                            navigator.navigate(
                                                ForumPageDestination(
                                                    topForumName
                                                )
                                            )
                                        }
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Avatar(
                                    data = topForum.get { avatar },
                                    contentDescription = null,
                                    size = 24.dp,
                                )
                                Spacer(
                                    modifier = Modifier.width(8.dp)
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.title_forum,
                                        topForumName
                                    ),
                                    style = MiuixTheme.textStyles.subtitle.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = glassContentColor(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            }
                        }
                    }
                    }
                    },
                    // Phase 600: nav segmented plate
                    // in the stock bar's bottomContent
                    // (444 forum tab-plate scheme): the
                    // slot reports zero height so the
                    // bar and its progressive band do
                    // not grow, and placement pushes
                    // the plate down onto its boundary
                    // spacer in the list until
                    // scrolling pins it at the slot
                    // (status bar + 56dp, the forum
                    // pinned stop). Placement reads
                    // the spacer geometry in the layout
                    // phase -- the list is laid out
                    // earlier in this same Box, so the
                    // plate is glued to the boundary
                    // with no snapshotFlow hop (439).
                    // The pull push is mirrored (445)
                    // so a pull at the top carries the
                    // plate with the content. The
                    // scroll-hide slide-out (726,
                    // reworked 737): pinned deep it
                    // leaves with the bar, still at
                    // the boundary it stays in flow
                    // and slides away with the page.
                    bottomContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .layout { measurable, constraints ->
                                    val placeable =
                                        measurable.measure(
                                            constraints.copy(
                                                minHeight = 0
                                            )
                                        )
                                    layout(
                                        placeable.width,
                                        0
                                    ) {
                                        placeable.placeRelative(
                                            0,
                                            0
                                        )
                                    }
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val slotYPx =
                                            with(threadDensity) {
                                                (threadSystemBarTop +
                                                    56.dp).toPx()
                                            }
                                        val clearancePx =
                                            with(threadDensity) {
                                                threadTopClearance
                                                    .toPx()
                                            }
                                        val spacerInfo =
                                            lazyListState
                                                .layoutInfo
                                                .visibleItemsInfo
                                                .firstOrNull {
                                                    it.key ==
                                                        "ThreadNavTabs"
                                                }
                                        // Phase 636: only
                                        // mirror the pull
                                        // while pull-refresh
                                        // is composed.
                                        // Refreshing an
                                        // anchored thread
                                        // flips hasPrevious
                                        // off, HyperPull-
                                        // RefreshBox then
                                        // unmounts PullTo-
                                        // Refresh, and the
                                        // hoisted state
                                        // freezes at its
                                        // refreshing offset
                                        // -- the plate kept
                                        // that ~56dp push
                                        // and sat over the
                                        // first comment.
                                        val pullPushPx = if (!enablePullRefresh) {
                                            0f
                                        } else {
                                            with(threadDensity) {
                                                56.dp.toPx()
                                            } * threadPullState
                                                .visualProgress +
                                                maxOf(
                                                    0f,
                                                    threadPullState
                                                        .dragOffset -
                                                        threadWindowHeightPx /
                                                        24f,
                                                )
                                        }
                                        // Spacer offset
                                        // origin is the
                                        // content-padding
                                        // edge (427), so
                                        // its screen top is
                                        // clearance +
                                        // offset. Index 1:
                                        // past it the plate
                                        // is pinned; not
                                        // yet visible it
                                        // waits below the
                                        // screen.
                                        // Phase 605: the
                                        // bounce translates
                                        // the whole list,
                                        // spacer included,
                                        // so it joins the
                                        // pull push in the
                                        // plate's natural
                                        // position; pinned
                                        // (spacer past) the
                                        // plate stays put,
                                        // at the boundary it
                                        // rebounds with the
                                        // content.
                                        val plateHeightPx =
                                            with(threadDensity) {
                                                46.dp.toPx()
                                            }
                                        val naturalYPx = when {
                                            spacerInfo != null ->
                                                clearancePx +
                                                    spacerInfo.offset +
                                                    pullPushPx +
                                                    threadOverscrollOffsetPx
                                                        .floatValue
                                            lazyListState
                                                .firstVisibleItemIndex > 1 -> {
                                                // Phase 737:
                                                // spacer past
                                                // the visible
                                                // set; rebuild
                                                // its natural Y
                                                // from the
                                                // anchor plus
                                                // consumed
                                                // travel, so
                                                // the plate
                                                // keeps sliding
                                                // with the page
                                                // instead of
                                                // jumping to
                                                // fully hidden
                                                // the moment
                                                // the spacer
                                                // leaves.
                                                // Capped at the
                                                // spacer-exit
                                                // point: a
                                                // stale anchor
                                                // (content
                                                // changed under
                                                // it) can then
                                                // only leave a
                                                // sliver at the
                                                // top, never
                                                // drop the plate
                                                // into the
                                                // content.
                                                val anchorPx =
                                                    navPlateAnchorPx
                                                        .value
                                                if (anchorPx !=
                                                    null
                                                ) {
                                                    (anchorPx +
                                                        navPlateScrollTravelPx
                                                            .floatValue)
                                                        .coerceAtMost(
                                                            slotYPx -
                                                                plateHeightPx
                                                        )
                                                } else {
                                                    Float.NEGATIVE_INFINITY
                                                }
                                            }
                                            else ->
                                                Float.POSITIVE_INFINITY
                                        }
                                        val chromeOffsetPx =
                                            with(threadDensity) {
                                                topChromeOffset
                                                    .toPx()
                                            }
                                        // Phase 737: the
                                        // plate pins at the
                                        // slot shifted by
                                        // the chrome offset,
                                        // but never above
                                        // its natural
                                        // in-flow position.
                                        // Chrome shown
                                        // (offset 0) this is
                                        // the old pin;
                                        // chrome already
                                        // hidden, the plate
                                        // arriving at the
                                        // boundary simply
                                        // keeps sliding up
                                        // with the page at
                                        // scroll speed and
                                        // exits the top,
                                        // instead of the
                                        // old pinnedProgress
                                        // weighting, which
                                        // folded the whole
                                        // -160dp chrome
                                        // travel into the
                                        // last 46dp of
                                        // approach and
                                        // yanked the plate
                                        // away at over 4x
                                        // scroll speed.
                                        // Hiding while
                                        // pinned deep still
                                        // rides the chrome
                                        // animation, and
                                        // showing again
                                        // carries the plate
                                        // back down to the
                                        // slot; both stay
                                        // continuous in
                                        // natural Y and in
                                        // the chrome offset.
                                        val desiredYPx =
                                            maxOf(
                                                naturalYPx,
                                                slotYPx +
                                                    chromeOffsetPx
                                            )
                                        val pushPx = (
                                            desiredYPx - slotYPx -
                                                chromeOffsetPx
                                            ).coerceIn(
                                                0f,
                                                threadWindowHeightPx
                                            )
                                        IntOffset(
                                            x = 0,
                                            y = pushPx
                                                .roundToInt(),
                                        )
                                    }
                                    .scrollable(
                                        threadNavPlateScrollable,
                                        Orientation.Vertical,
                                        reverseDirection = true,
                                    ),
                            ) {
                            // Phase 598/599/600: nav
                            // segmented tracks at the
                            // boundary between the first
                            // post and the comments,
                            // pinning under the top bar
                            // once scrolled to (user
                            // request, forum tab-plate
                            // scheme). Two stock
                            // GlassSegmentedTabRow tracks
                            // side by side -- all/LZ left,
                            // asc/desc right -- same
                            // LoadFirstPage intents,
                            // re-tap is a no-op. Phase
                            // 604: the indicator must
                            // not slide (user: 导航条不
                            // 应滑动) -- taps only. 609:
                            // a scroll starting on the
                            // bar must not select on
                            // release either -- only a
                            // tap within touch slop
                            // counts. 459
                            // themed
                            // indicator via
                            // segmentedIndicatorColor()
                            // (580 stock fill under the
                            // native default), 460
                            // material = null; performance
                            // mode (关闭模糊) drops
                            // surfaceAlpha and the shadow
                            // for the opaque track.
                            val navPerformanceMode =
                                rememberGlassPerformanceMode()
                            // Phase 609: release-time
                            // suppression window (uptime
                            // millis). Set in the Initial
                            // pass below when the finger
                            // travelled past touch slop,
                            // read by both onSelect
                            // lambdas in the same up
                            // dispatch; expires on its
                            // own so keyboard/semantics
                            // selection is unaffected.
                            val navSelectSuppressUntil =
                                remember { mutableStateOf(0L) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Phase 604: no
                                    // indicator sliding.
                                    // rc06
                                    // GlassSegmentedTabRow
                                    // has no switch for
                                    // its built-in drag
                                    // (checked at the
                                    // v0.9.5-rc06 tag),
                                    // so a horizontal
                                    // drag past touch
                                    // slop is consumed
                                    // here in the
                                    // Initial pass: the
                                    // track sees the
                                    // change consumed,
                                    // abandons the
                                    // gesture without
                                    // selecting, and
                                    // the indicator
                                    // settles back.
                                    // Taps never cross
                                    // slop and select
                                    // as before;
                                    // vertical-dominant
                                    // drags are left
                                    // alone for the
                                    // plate's scroll
                                    // forwarding (600).
                                    // Phase 609: the
                                    // stock track still
                                    // selects on release
                                    // after a vertical
                                    // scroll that started
                                    // on the bar (rc06
                                    // GlassTabRow selects
                                    // on changedToUp with
                                    // no displacement
                                    // check), which read
                                    // as a mis-tap while
                                    // scrolling the
                                    // thread. Vertical
                                    // moves must stay
                                    // unconsumed or the
                                    // plate stops
                                    // forwarding (600)
                                    // and loses its
                                    // fling, so instead
                                    // any excursion past
                                    // slop arms the
                                    // suppression window
                                    // above and the
                                    // release select is
                                    // dropped in onSelect.
                                    // Only a tap within
                                    // slop selects.
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down =
                                                awaitFirstDown(
                                                    requireUnconsumed = false,
                                                    pass = PointerEventPass.Initial,
                                                )
                                            var decided = false
                                            var blockSlide = false
                                            var movedPastSlop = false
                                            navSelectSuppressUntil.value = 0L
                                            while (true) {
                                                val event =
                                                    awaitPointerEvent(
                                                        PointerEventPass.Initial
                                                    )
                                                val change = event.changes
                                                    .firstOrNull {
                                                        it.id == down.id
                                                    } ?: break
                                                if (!change.pressed) {
                                                    val upDx = abs(
                                                        change.position.x -
                                                            down.position.x
                                                    )
                                                    val upDy = abs(
                                                        change.position.y -
                                                            down.position.y
                                                    )
                                                    if (movedPastSlop ||
                                                        upDx >
                                                        viewConfiguration.touchSlop ||
                                                        upDy >
                                                        viewConfiguration.touchSlop
                                                    ) {
                                                        navSelectSuppressUntil.value =
                                                            change.uptimeMillis + 100L
                                                    }
                                                    if (blockSlide) {
                                                        change.consume()
                                                    }
                                                    break
                                                }
                                                if (!decided) {
                                                    val dx = abs(
                                                        change.position.x -
                                                            down.position.x
                                                    )
                                                    val dy = abs(
                                                        change.position.y -
                                                            down.position.y
                                                    )
                                                    val slop =
                                                        viewConfiguration.touchSlop
                                                    if (dx > slop ||
                                                        dy > slop
                                                    ) {
                                                        movedPastSlop = true
                                                    }
                                                    if (dx > slop &&
                                                        dx > dy
                                                    ) {
                                                        decided = true
                                                        blockSlide = true
                                                    } else if (dy > slop) {
                                                        decided = true
                                                    }
                                                }
                                                if (blockSlide) {
                                                    change.consume()
                                                }
                                            }
                                        }
                                    }
                                    .padding(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 4.dp,
                                        bottom = 8.dp,
                                    ),
                                verticalAlignment =
                                    Alignment.CenterVertically,
                                horizontalArrangement =
                                    Arrangement.spacedBy(8.dp),
                            ) {
                                val tabSwitchHaptic =
                                    rememberTabSwitchHaptic()
                                GlassSegmentedTabRow(
                                    tabs = listOf(
                                        stringResource(
                                            R.string.title_thread_header,
                                            "${thread?.get { replyNum - 1 } ?: 0}",
                                        ),
                                        stringResource(
                                            R.string.title_see_lz
                                        ),
                                    ),
                                    selectedIndex = if (navSeeLz) 1 else 0,
                                    onSelect = { index ->
                                        val seeLz = index == 1
                                        if (seeLz != navSeeLz &&
                                            SystemClock.uptimeMillis() >
                                            navSelectSuppressUntil.value
                                        ) {
                                            tabSwitchHaptic()
                                            viewModel.send(
                                                ThreadUiIntent.LoadFirstPage(
                                                    threadId = threadId,
                                                    forumId = forumId,
                                                    seeLz = seeLz,
                                                    sortType = navSortType,
                                                )
                                            )
                                        }
                                    },
                                    backdrop = threadMiuixBackdrop,
                                    modifier = Modifier.weight(1.5f),
                                    // Phase 666: flatter
                                    // track (stock 40dp).
                                    height = 34.dp,
                                    surfaceAlpha = if (navPerformanceMode) {
                                        0f
                                    } else {
                                        1f
                                    },
                                    indicatorColor =
                                        segmentedIndicatorColor(),
                                    material = null,
                                    shadow = if (navPerformanceMode) {
                                        null
                                    } else {
                                        GlassShadows.Float
                                    },
                                )
                                GlassSegmentedTabRow(
                                    tabs = listOf(
                                        stringResource(R.string.title_asc),
                                        stringResource(R.string.title_desc),
                                    ),
                                    // SORT_TYPE_HOT (2) is
                                    // never set; coerce
                                    // keeps index in range.
                                    selectedIndex =
                                        navSortType.coerceIn(0, 1),
                                    onSelect = { index ->
                                        if (index != navSortType &&
                                            SystemClock.uptimeMillis() >
                                            navSelectSuppressUntil.value
                                        ) {
                                            tabSwitchHaptic()
                                            viewModel.send(
                                                ThreadUiIntent.LoadFirstPage(
                                                    threadId = threadId,
                                                    forumId = forumId,
                                                    seeLz = navSeeLz,
                                                    sortType = index,
                                                )
                                            )
                                        }
                                    },
                                    backdrop = threadMiuixBackdrop,
                                    modifier = Modifier.weight(1f),
                                    // Phase 666: flatter
                                    // track (stock 40dp).
                                    height = 34.dp,
                                    surfaceAlpha = if (navPerformanceMode) {
                                        0f
                                    } else {
                                        1f
                                    },
                                    indicatorColor =
                                        segmentedIndicatorColor(),
                                    material = null,
                                    shadow = if (navPerformanceMode) {
                                        null
                                    } else {
                                        GlassShadows.Float
                                    },
                                )
                            }
                            }
                        }
                    },
                )
                // Phase 37: progressive blur edge under the reply capsule.
                ProgressiveBlurEdge(
                    backdrop = threadMiuixBackdrop,
                    isTop = false,
                    height = 124.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = bottomChromeOffset)
                        .then(chromeState.chromeFadeModifier()),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = bottomChromeOffset)
                        .then(chromeState.chromeFadeModifier())
                ) {
                // Phase 635: seed the bottom bar from the
                // local account on the first frame -- the
                // VM user only lands with Load, so the
                // reply capsule used to pop in half a
                // second after entry and shove the agree /
                // more buttons left.
                val bottomAccount = LocalAccount.current
                val bottomUser =
                    if (user.get { is_login } == 1 ||
                        bottomAccount == null
                    ) {
                        user
                    } else {
                        wrapImmutable(
                            User(
                                is_login = 1,
                                name = bottomAccount.name,
                                portrait = bottomAccount.portrait,
                            )
                        )
                    }
                BottomBar(
                    user = bottomUser,
                    onClickReply = {
                        requestReply(
                            ReplyArgs(
                                forumId = curForumId ?: 0,
                                forumName = forum?.get { name }.orEmpty(),
                                threadId = threadId,
                            )
                        )
                    },
                    onAgree = {
                        val firstPostId =
                            thread?.get { firstPostId }.takeIf { it != 0L }
                                ?: firstPost?.get { id }
                                ?: 0L
                        if (firstPostId != 0L) viewModel.send(
                            ThreadUiIntent.AgreeThread(
                                threadId,
                                firstPostId,
                                !hasThreadAgreed
                            )
                        )
                    },
                    onClickMore = {
                        if (threadMenuSheetShow) {
                            closeBottomSheet()
                        } else {
                            openBottomSheet()
                        }
                    },
                    hasAgreed = hasThreadAgreed,
                    agreeNum = threadAgreeNum,
                    backdrop = threadMiuixBackdrop,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
                }
                // Material purge: glass "more" menu sheet, same
                // hosting as the sub-posts sheet below (own
                // transparent Miuix Scaffold as popup host,
                // glass sampling the page backdrop from outside
                // the recorded subtree).
                if (threadMenuSheetSession) {
                MiuixScaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { _ ->
                    GlassBottomSheet(
                        // Phase 787: panel bottom shift (786 band showed).
                        modifier = Modifier.sheetBottomShift(),
                        show = threadMenuSheetShow,
                        renderInRootScaffold = false,
                        onDismissRequest = { threadMenuSheetShow = false },
                        onDismissFinished = { threadMenuSheetSession = false },
                        // Phase 572: 关闭模糊 -- opaque sheet.
                        backdrop = rememberBlurGatedBackdrop(threadMiuixBackdrop),
                        insideMargin = DpSize(0.dp, 0.dp),
                    ) { _ ->
                ThreadMenu(
                    // Phase 602: menu state follows the
                    // pending switch target, like the nav
                    // tracks.
                    isSeeLz = navSeeLz,
                    isCollected = isCollected,
                    isImmersiveMode = isImmersiveMode,
                    isDesc = navSortType == ThreadSortType.SORT_TYPE_DESC,
                    canDelete = { author?.get { id } == user.get { id } },
                    onSeeLzClick = {
                        if (!threadMenuSheetShow) return@ThreadMenu
                        viewModel.send(
                            ThreadUiIntent.LoadFirstPage(
                                threadId,
                                forumId,
                                !navSeeLz,
                                navSortType
                            )
                        )
                        closeBottomSheet()
                    },
                    onCollectClick = {
                        if (!threadMenuSheetShow) return@ThreadMenu
                        if (isCollected) {
                            val fid = forum?.get { id } ?: forumId
                            val tbs = anti?.get { tbs }
                            if (fid != null) {
                                viewModel.send(
                                    ThreadUiIntent.RemoveFavorite(
                                        threadId,
                                        fid,
                                        tbs
                                    )
                                )
                            }
                        } else {
                            val readItem = lastVisibilityPost
                            if (readItem != null) {
                                viewModel.send(
                                    ThreadUiIntent.AddFavorite(
                                        threadId,
                                        readItem.get { id },
                                        readItem.get { floor }
                                    )
                                )
                            }
                        }
                        closeBottomSheet()
                    },
                    onImmersiveModeClick = {
                        if (!threadMenuSheetShow) return@ThreadMenu
                        // Phase 726: decoupled -- immersive
                        // reading no longer forces see-LZ;
                        // it only switches the pure-read
                        // content style. Scroll-hide chrome
                        // is always on either way.
                        viewModel.send(ThreadUiIntent.ToggleImmersiveMode(!isImmersiveMode))
                        closeBottomSheet()
                    },
                    onDescClick = {
                        if (!threadMenuSheetShow) return@ThreadMenu
                        viewModel.send(
                            ThreadUiIntent.LoadFirstPage(
                                threadId,
                                forumId,
                                navSeeLz,
                                if (navSortType != ThreadSortType.SORT_TYPE_DESC) ThreadSortType.SORT_TYPE_DESC else ThreadSortType.SORT_TYPE_DEFAULT
                            )
                        )
                        closeBottomSheet()
                    },
                    onJumpPageClick = {
                        closeBottomSheet()
                        jumpToPageDialogState.show()
                    },
                    onShareClick = {
                        TiebaUtil.shareText(
                            context,
                            "https://tieba.baidu.com/p/$threadId",
                            threadTitle
                        )
                    },
                    onCopyLinkClick = {
                        TiebaUtil.copyText(
                            context,
                            "https://tieba.baidu.com/p/$threadId?see_lz=${isSeeLz.booleanToString()}"
                        )
                    },
                    onReportClick = {
                        val firstPostId =
                            thread?.get { firstPostId }.takeIf { it != 0L }
                                ?: firstPost?.get { id }
                                ?: 0L
                        coroutineScope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                firstPostId.toString()
                            )
                        }
                    },
                    onDeleteClick = {
                        deletePost = null
                        confirmDeleteDialogState.show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .defaultMinSize(minHeight = 1.dp)
                )
                    }
                }
                }

                // Phase 75: glass sub-posts sheet (Miuix
                // GlassBottomSheet, SheetMotion.Glass motion).
                // Phase 75.1: composed only while a sheet
                // session is active -- the Miuix popup host
                // otherwise parks a full-screen touch layer
                // over the page even when nothing is shown.
                if (subPostsSheetTarget != null) {
                // (block kept at its original indentation)
                // The local Miuix Scaffold exists only to host
                // the popup; the panel's glass samples this
                // page's Miuix backdrop, whose recording (the
                // scaffold above) excludes this overlay.
                MiuixScaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { _ ->
                    // Phase 437: stock progressiveBlur header
                    // -- centered reply-count title, close
                    // left, style toggle right; the band
                    // samples the sheet body and button
                    // material floats in once the list
                    // scrolls (scrollOffset fed from the
                    // content's list state). The content
                    // receives the header PaddingValues so
                    // its list clears the overlay header.
                    // Phase 455/509: containerColor feeds
                    // the band's scrim gradient + blur
                    // blend via copy(alpha = ...) -- only
                    // the alpha is replaced, the RGB is
                    // kept. 455 passed Color.Transparent
                    // hoping for no scrim tint, but
                    // Transparent is black at alpha 0, so
                    // the copies became a black gradient
                    // (0.5 alpha over the drag-handle row,
                    // 0.2 blend) -- the dark band over the
                    // header. The stock default (theme
                    // background) read as a colour strip
                    // against the panel, whose effective
                    // tint is surfaceContainer glass over
                    // the dimmed page, so pass
                    // surfaceContainer itself: scrim and
                    // blend then match the panel material
                    // and only the progressive blur shows.
                    // Without runtime shaders the panel
                    // falls back to an opaque fill, so
                    // keep the stock container there.
                    GlassBottomSheet(
                        // Phase 787: panel bottom shift (786 band showed).
                        modifier = Modifier.sheetBottomShift(),
                        show = subPostsSheetShow,
                        renderInRootScaffold = false,
                        onDismissRequest = { subPostsSheetShow = false },
                        onDismissFinished = { setSubPostsSheetTarget(null) },
                        // Phase 572: 关闭模糊 -- opaque sheet.
                        backdrop = rememberBlurGatedBackdrop(threadMiuixBackdrop),
                        insideMargin = DpSize(0.dp, 0.dp),
                        progressiveBlur = true,
                        containerColor = if (
                            isRuntimeShaderSupported()
                        ) {
                            MiuixTheme.colorScheme
                                .surfaceContainer
                        } else {
                            GlassBottomSheetDefaults
                                .containerColor()
                        },
                        title = subPostsSheetHeaderState.title,
                        scrollOffset = {
                            subPostsSheetHeaderState.scrollOffset()
                        },
                        startAction = {
                            GlassTopBarIconButton(
                                onClick = { subPostsSheetShow = false },
                                icon = AppIcons.CloseIcon,
                                contentDescription = stringResource(
                                    id = R.string.btn_close
                                ),
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        },
                        endAction = {
                            GlassTopBarIconButton(
                                onClick = {
                                    subPostsSheetHeaderState.onToggleStyle()
                                },
                                icon = if (subPostsSheetHeaderState.redditStyle) {
                                    AppIcons.AccountTreeIcon
                                } else {
                                    AppIcons.FormatListBulletedIcon
                                },
                                contentDescription = stringResource(
                                    id = if (subPostsSheetHeaderState.redditStyle) {
                                        R.string.sub_posts_style_reddit
                                    } else {
                                        R.string.sub_posts_style_flat
                                    }
                                ),
                                modifier = Modifier.padding(end = 12.dp),
                            )
                        },
                    ) { sheetHeaderPadding ->
                        // Phase 197: the sheet's predictive
                        // back runs on the NavigationEvent
                        // dispatcher (Miuix uses
                        // NavigationBackHandler, composed in
                        // its popup host after this page), so
                        // the classic handlers of phases 194
                        // and 196 never see the gesture. This
                        // handler lives inside the sheet
                        // content, which composes after the
                        // sheet's own handler: while
                        // predictive back is off it captures
                        // the gesture, previews nothing (its
                        // state is never observed) and a
                        // completed press just dismisses the
                        // sheet. While on, it is disabled and
                        // the sheet's predictive back works.
                        val predictiveBackEnabled by
                            LocalContext.current.dataStore
                                .collectPreferenceAsState(
                                    key = booleanPreferencesKey(
                                        "predictiveBackAnimation"
                                    ),
                                    defaultValue = false,
                                )
                        val sheetBackState =
                            rememberNavigationEventState(
                                currentInfo = NavigationEventInfo.None
                            )
                        NavigationBackHandler(
                            state = sheetBackState,
                            isBackEnabled = !predictiveBackEnabled,
                            onBackCancelled = {},
                            onBackCompleted = {
                                subPostsSheetShow = false
                            },
                        )
                        subPostsSheetTarget?.let { target ->
                            val sheetViewModel =
                                pageViewModel<SubPostsViewModel>(
                                    key = "subposts-${target.postId}"
                                )
                            SubPostsContent(
                                viewModel = sheetViewModel,
                                forumId = target.forumId,
                                threadId = threadId,
                                postId = target.postId,
                                subPostId = target.subPostId,
                                loadFromSubPost = false,
                                isSheet = true,
                                sheetHeaderState = subPostsSheetHeaderState,
                                sheetHeaderPadding = sheetHeaderPadding,
                                onNavigateUp = { subPostsSheetShow = false },
                                onReplyRequest = { args -> requestReply(args) },
                            )
                        }
                    }
                }
                }


                // Phase 143: the comment editor composer,
                // hosted on the same overlay layer as the
                // sub-posts sheet and drawn above it, so
                // replies from inside the sub-posts sheet
                // open here too. Always composed (it is
                // focus-driven); collapsed it is translated
                // off-screen and touches nothing.
                ReplyComposerHost(
                    state = replyComposerState,
                    defaultTarget = ReplyArgs(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId
                    ),
                    backdrop = threadMiuixBackdrop
                )
            }
        }
    }
    }
}

@Composable
private fun TopBar(
    forum: ImmutableHolder<SimpleForum>?,
    onBack: () -> Unit,
    onForumClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // HyperOS 4 shell (phase 12): Miuix small top bar. The old centred
    // forum chip (avatar + name pill) becomes a left-aligned title with
    // the forum avatar as an action — tapping the avatar still jumps
    // to the forum page, as the chip did.
    val forumName = forum?.get { name }.orEmpty()
    MiuixSmallTopAppBar(
        title = if (forumName.isNotBlank()) {
            stringResource(id = R.string.title_forum, forumName)
        } else {
            ""
        },
        modifier = modifier,
        navigationIcon = {
            BackNavigationIcon(onBack)
        },
        actions = {
            forum?.let {
                if (forumName.isNotBlank()) {
                    Avatar(
                        data = it.get { avatar },
                        contentDescription = forumName,
                        size = Sizes.Small,
                        modifier = Modifier.debounceClickable(onClick = onForumClick)
                    )
                }
            }
        },
    )
}

@Composable
private fun BottomBar(
    user: ImmutableHolder<User>,
    onClickReply: () -> Unit,
    onAgree: () -> Unit,
    onClickMore: () -> Unit,
    modifier: Modifier = Modifier,
    hasAgreed: Boolean = false,
    agreeNum: Long = 0,
    backdrop: MiuixLayerBackdrop? = null,
) {
    // HyperOS 4 shell (phase 2): floating capsule bottom bar — inset from
    // the screen edges, fully rounded, near-opaque surface. The
    // navigation-bar lift spacer below stays outside the capsule.
    // Phase 5: with a backdrop, the capsule surface becomes real frosted
    // glass (Kyant Backdrop: platform RenderEffect blur + vibrancy, no
    // lens/refraction); the tint keeps it readable and, where the
    // effects no-op (Android < 12), keeps it from going fully clear.
    val capsuleColor = ExtendedTheme.colors.threadBottomBar
    val capsuleTint = if (isTranslucentTheme()) glassTintColor(GlassDefaults.GlassTintAlphaRaised) else capsuleColor.copy(alpha = GlassDefaults.GlassTintAlphaRaised)
    val lensHeightPx = with(LocalDensity.current) { 20.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 32.dp.toPx() }
    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .shadow(8.dp, g2Rounded(24.dp))
                .clip(g2Rounded(24.dp))
                .then(
                    if (backdrop != null) {
                        // Phase 116: the recipe (was Kyant).
                        Modifier.miuixRecipeGlass(
                            backdrop = backdrop,
                            shape = g2Rounded(24.dp),
                            cornerRadius = 24.dp,
                        )
                    } else {
                        Modifier.background(if (isTranslucentTheme()) glassTintColor(GlassDefaults.GlassTintAlphaNearOpaque) else capsuleColor.copy(alpha = GlassDefaults.CapsuleTintAlphaOpaque))
                    }
                )
                .height(IntrinsicSize.Min)
                .then(modifier)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (user.get { is_login } == 1 && !LocalContext.current.appPreferences.hideReply) {
                Avatar(
                    data = StringUtil.getAvatarUrl(user.get { portrait }),
                    size = Sizes.Tiny,
                    contentDescription = user.get { name },
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ExtendedTheme.colors.bottomBarSurface)
                        .debounceClickable(onClick = onClickReply)
                        .padding(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.tip_reply_thread),
                        style = MiuixTheme.textStyles.body2,
                        color = ExtendedTheme.colors.onBottomBarSurface,
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                )
            }

            BottomBarAgreeBtn(
                hasAgreed = hasAgreed,
                agreeNum = agreeNum,
                onClick = onAgree,
                modifier = Modifier.fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .debounceClickable(onClick = onClickMore)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.MoreVertIcon,
                    contentDescription = stringResource(id = R.string.btn_more),
                    tint = ExtendedTheme.colors.textSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .requiredHeightIn(min = if (LocalContext.current.appPreferences.liftUpBottomBar) 16.dp else 0.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
fun PostCard(
    postHolder: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    subPosts: ImmutableList<SubPostItemData> = persistentListOf(),
    threadId: Long = 0L,
    forumId: Long = 0L,
    threadAuthorId: Long = 0L,
    blocked: Boolean = false,
    canDelete: (Post) -> Boolean = { false },
    immersiveMode: Boolean = false,
    isCollected: (Post) -> Boolean = { false },
    showSubPosts: Boolean = true,
    headerPlaceholder: Boolean = false,
    onUserClick: (User) -> Unit = {},
    onAgree: () -> Unit = {},
    onReplyClick: (Post) -> Unit = {},
    onSubPostReplyClick: ((Post, SubPostList) -> Unit)? = null,
    onSubPostAgreeClick: ((Post, SubPostList) -> Unit)? = null,
    onOpenSubPosts: (subPostId: Long) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuFavoriteClick: ((Post) -> Unit)? = null,
    onMenuDeleteClick: ((Post) -> Unit)? = null,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val post = remember(postHolder) { postHolder.get() }
    val hasPadding = remember(key1 = postHolder, key2 = immersiveMode) {
        postHolder.get { floor > 1 } && !immersiveMode
    }
    val paddingModifier = Modifier.padding(start = if (hasPadding) Sizes.Small + 8.dp else 0.dp)
    val author = postHolder.get { author }
    val showTitle = remember(postHolder) {
        post.title.isNotBlank() && post.floor <= 1 && post.is_ntitle != 1
    }
    val hasAgreed = remember(postHolder) {
        post.agree?.hasAgree == 1
    }
    val agreeNum = remember(postHolder) {
        post.agree?.diffAgreeNum ?: 0L
    }
    val menuState = rememberMenuState()
    BlockableContent(
        blocked = blocked,
        blockedTip = {
            BlockTip {
                Text(
                    text = stringResource(id = R.string.tip_blocked_post, postHolder.get { floor }),
                    style = MiuixTheme.textStyles.body2,
                )
            }
        },
        hideBlockedContent = context.appPreferences.hideBlockedContent || immersiveMode,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        // Phase 65: every floor is a real HyperOS card,
        // same as the thread-list post cards (MiuixCard,
        // Tilt press feedback, hyperCardColors). The old
        // app "Card" was a plain padded Column with no
        // surface at all, so floors never read as cards
        // and the phase-64 sub-post inner card (page
        // background tone) was invisible on top of it.
        val floorContent: @Composable () -> Unit = {
            LongClickMenu(
                menuState = menuState,
                indication = null,
                onClick = {
                    onReplyClick(post)
                }.takeIf { !context.appPreferences.hideReply && account != null },
                menuContent = {
                    val showCopy = onMenuCopyClick != null
                    val showReply = account != null && !context.appPreferences.hideReply
                    val showReport = account != null
                    val showFavorite = account != null && onMenuFavoriteClick != null
                    val showDelete = account != null &&
                        (canDelete(post) || threadAuthorId == account.uid.toLong()) &&
                        onMenuDeleteClick != null
                    // Phase 725: copy splits into two items.
                    val replyIndex = if (showCopy) 2 else 0
                    val reportIndex = replyIndex + if (showReply) 1 else 0
                    val favoriteIndex = reportIndex + if (showReport) 1 else 0
                    val deleteIndex = favoriteIndex + if (showFavorite) 1 else 0
                    val menuItemCount = deleteIndex + if (showDelete) 1 else 0
                    if (showCopy) {
                        // Phase 725: copy-all goes straight to the
                        // clipboard (toast via TiebaUtil.copyText);
                        // free copy opens the selection dialog.
                        // First floor keeps the title, as before.
                        val copyText =
                            if (post.floor == 1) post.title + "\n" + post.content.plainText else post.content.plainText
                        MorphMenuItem(
                            text = stringResource(id = R.string.btn_copy_all),
                            onClick = {
                                TiebaUtil.copyText(context, copyText)
                                menuState.expanded = false
                            }
                        )
                        MorphMenuItem(
                            text = stringResource(id = R.string.menu_copy_free),
                            onClick = {
                                onMenuCopyClick?.invoke(copyText)
                                menuState.expanded = false
                            }
                        )
                    }
                    if (showReply) {
                        MorphMenuItem(
                            text = stringResource(id = R.string.btn_reply),
                            onClick = {
                                onReplyClick(post)
                                menuState.expanded = false
                            }
                        )
                    }
                    if (showReport) {
                        MorphMenuItem(
                            text = stringResource(id = R.string.title_report),
                            onClick = {
                                coroutineScope.launch {
                                    TiebaUtil.reportPost(context, navigator, post.id.toString())
                                }
                                menuState.expanded = false
                            }
                        )
                    }
                    if (showFavorite) {
                        MorphMenuItem(
                            text = stringResource(
                                id = if (isCollected(post)) R.string.title_collect_on
                                else R.string.title_collect_floor
                            ),
                            onClick = {
                                onMenuFavoriteClick?.invoke(post)
                                menuState.expanded = false
                            }
                        )
                    }
                    if (showDelete) {
                        MorphMenuItem(
                            text = stringResource(id = R.string.title_delete),
                            onClick = {
                                onMenuDeleteClick?.invoke(post)
                                menuState.expanded = false
                            }
                        )
                    }
                }
            ) {
                Card(
                    header = {
                        if (!immersiveMode && headerPlaceholder) {
                            UserHeaderPlaceholder(
                                avatarSize = Sizes.Small
                            )
                        } else if (!immersiveMode) {
                            author?.let { author ->
                            UserHeader(
                                avatar = {
                                    Avatar(
                                        data = StringUtil.getAvatarUrl(author.portrait),
                                        size = Sizes.Small,
                                        contentDescription = stringResource(id = R.string.user_portrait)
                                    )
                                },
                                name = {
                                    ProvideTextStyle(value = MiuixTheme.textStyles.subtitle) {
                                    UserNameText(
                                        userName = StringUtil.getUsernameAnnotatedString(
                                            LocalContext.current,
                                            author.name,
                                            author.nameShow
                                        ),
                                        userLevel = author.level_id,
                                        isLz = author.id == threadAuthorId,
                                        bawuType = author.bawuType,
                                    )
                                    }
                                },
                                desc = {
                                    Text(
                                        text = getDescText(
                                            post.time.toLong(),
                                            post.floor,
                                            author.ip_address
                                        ),
                                        style = MiuixTheme.textStyles.footnote2
                                    )
                                },
                                onClick = {
                                    onUserClick(author)
                                }
                            ) {
                                if (post.floor > 1) {
                                    PostAgreeBtn(
                                        hasAgreed = hasAgreed,
                                        agreeNum = agreeNum,
                                        onClick = onAgree
                                    )
                                }
                            }
                            } ?: UserHeaderPlaceholder(
                                avatarSize = Sizes.Small
                            )
                        }
                    },
                    content = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = paddingModifier
                                .fillMaxWidth()
                        ) {
                            if (showTitle) {
                                Text(
                                    text = post.title,
                                    style = MiuixTheme.textStyles.title4.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            if (isCollected(post)) {
                                Chip(
                                    text = stringResource(id = R.string.title_collected_floor),
                                    invertColor = true,
                                    prefixIcon = {
                                        Icon(
                                            imageVector = AppIcons.StarIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }

                            var waterfallImages: MutableList<PicContentRender>? = null

                            contentRenders.forEach { render ->
                                if (render is PicContentRender) {
                                    (waterfallImages
                                        ?: mutableListOf<PicContentRender>().also {
                                            waterfallImages = it
                                        }).add(render)
                                } else {
                                    waterfallImages?.let { PicWaterfallContentRender(it) }
                                    waterfallImages = null
                                    render.Render()
                                }
                            }
                            waterfallImages?.let { PicWaterfallContentRender(it) }
                        }

                        if (showSubPosts && post.sub_post_number > 0 && subPosts.isNotEmpty() && !immersiveMode) {
                            // Phase 110: preview only. The reddit-style
                            // inline box (rail, scroll trap, chunk loading,
                            // in-place expansion) is gone; the preview items
                            // render as delivered, and tapping one -- or the
                            // view-all footer -- opens the glass sub-posts
                            // sheet (the onOpenSubPosts wiring above).
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(paddingModifier)
                                    .clip(g2Rounded(16.dp))
                                    .background(ExtendedTheme.colors.background)
                                    .padding(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 10.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    subPosts.forEach { item ->
                                        BlockableContent(
                                            blocked = item.blocked,
                                            blockedTip = {
                                                Text(
                                                    text = stringResource(id = R.string.tip_blocked_sub_post),
                                                    style = MiuixTheme.textStyles.footnote1.copy(
                                                        color = ExtendedTheme.colors.textDisabled
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                )
                                            },
                                        ) {
                                            SubPostItem(
                                                showAgreeBtn = false,
                                                subPostList = item.subPost,
                                                subPostContent = item.subPostContent,
                                                threadAuthorId = threadAuthorId,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp),
                                                onReplyClick = {
                                                    onSubPostReplyClick?.invoke(post, it)
                                                },
                                                onAgreeClick = { sub ->
                                                    onSubPostAgreeClick?.invoke(post, sub)
                                                },
                                                onOpenSubPosts = onOpenSubPosts,
                                                onMenuCopyClick = {
                                                    onMenuCopyClick?.invoke(it.content.plainText)
                                                }
                                            )
                                        }
                                    }
                                    if (post.sub_post_number > subPosts.size) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.open_all_sub_posts,
                                                post.sub_post_number
                                            ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = ExtendedTheme.colors.accent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .debounceClickable(onClick = { onOpenSubPosts(0) })
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
        // Phase 67: BlockableContent only applies its modifier
        // in the blocked branch, so the phase 65/66 outer padding
        // never reached normal floors and the cards touched. The
        // spacing lives on the card itself now.
        if (immersiveMode) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                floorContent()
            }
        } else {
            MiuixCard(
                pressFeedbackType = rememberCardPressFeedbackType(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                insideMargin = PaddingValues(0.dp),
                colors = hyperCardColors(),
            ) {
                floorContent()
            }
        }
    }
}

@Composable
private fun SubPostItem(
    subPostList: ImmutableHolder<SubPostList>,
    subPostContent: AnnotatedString,
    modifier: Modifier = Modifier,
    threadAuthorId: Long = 0L,
    onReplyClick: ((SubPostList) -> Unit)?,
    onAgreeClick: (SubPostList) -> Unit = {},
    showAgreeBtn: Boolean = true,
    onOpenSubPosts: (Long) -> Unit,
    onMenuCopyClick: ((SubPostList) -> Unit)?,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val menuState = rememberMenuState()
    val bodyText = remember(subPostList) {
        val parts = subPostList.get { content }.renders.map { it.toAnnotationString() }
        if (parts.isEmpty()) {
            AnnotatedString("")
        } else {
            parts.reduce { acc, part -> acc + part }
        }
    }
    LongClickMenu(
        menuState = menuState,
        menuContent = {
            val showCopy = onMenuCopyClick != null
            val showReply = LocalAccount.current != null && !context.appPreferences.hideReply
            val showReport = LocalAccount.current != null
            // copy-all + free-copy + view-sub-posts (always) + reply? + report?
            val viewIndex = if (showCopy) 2 else 0
            val replyIndex = viewIndex + 1
            val reportIndex = replyIndex + if (showReply) 1 else 0
            val menuItemCount = reportIndex + if (showReport) 1 else 0
            if (showCopy) {
                // Phase 725: copy-all direct, free copy dialog.
                MorphMenuItem(
                    text = stringResource(id = R.string.btn_copy_all),
                    onClick = {
                        TiebaUtil.copyText(
                            context,
                            subPostList.get().content.plainText
                        )
                        menuState.expanded = false
                    }
                )
                MorphMenuItem(
                    text = stringResource(id = R.string.menu_copy_free),
                    onClick = {
                        onMenuCopyClick?.invoke(subPostList.get())
                        menuState.expanded = false
                    }
                )
            }
            // Phase 73: jump from any sub-post straight into
            // the sub-posts page.
            MorphMenuItem(
                text = stringResource(id = R.string.menu_view_sub_posts),
                onClick = {
                    onOpenSubPosts(subPostList.get { id })
                    menuState.expanded = false
                }
            )
            if (showReply) {
                MorphMenuItem(
                    text = stringResource(id = R.string.title_reply),
                    onClick = {
                        onReplyClick?.invoke(subPostList.get())
                        menuState.expanded = false
                    }
                )
            }
            if (showReport) {
                MorphMenuItem(
                    text = stringResource(id = R.string.title_report),
                    onClick = {
                        coroutineScope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                subPostList.get { id }.toString()
                            )
                        }
                        menuState.expanded = false
                    }
                )
            }
        },
        shape = RoundedCornerShape(0),
        onClick = {
            // Phase 110: a tap always opens the glass
            // sub-posts sheet; replying lives in the
            // long-press menu.
            onOpenSubPosts(subPostList.get { id })
        }
    ) {
        run {
            val subAuthor = subPostList.get { author }
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(subAuthor?.portrait),
                        size = 24.dp,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        if (subAuthor != null) {
                            // Phase 523: preview name/badges one
                            // notch below the floor author row.
                            UserNameText(
                                userName = StringUtil.getUsernameAnnotatedString(
                                    context,
                                    subAuthor.name,
                                    subAuthor.nameShow
                                ),
                                userLevel = subAuthor.level_id,
                                isLz = subAuthor.id == threadAuthorId,
                                bawuType = subAuthor.bawuType,
                                compact = true
                            )
                        }
                        Text(
                            text = getRelativeTimeString(
                                App.INSTANCE,
                                subPostList.get { time }.toLong()
                            ),
                            style = MiuixTheme.textStyles.footnote2,
                            color = ExtendedTheme.colors.textSecondary
                        )
                    }
                }
                // Phase 436: preview sits one notch below the
                // floor body (body2, 14sp) at footnote1 (13sp).
                // The style must be passed explicitly:
                // PbContentText's default merges body2 back in,
                // which would override the ProvideTextStyle.
                ProvideTextStyle(value = MiuixTheme.textStyles.footnote1.copy(color = ExtendedTheme.colors.text)) {
                    PbContentText(
                        text = bodyText,
                        style = MiuixTheme.textStyles.footnote1.copy(color = ExtendedTheme.colors.text),
                        modifier = Modifier.padding(start = 32.dp, top = 4.dp),
                        emoticonSize = 0.9f,
                        lineSpacing = 0.4.sp,
                        inlineContent = mapOf(
                            "Lz" to buildChipInlineContent(
                                stringResource(id = R.string.tip_lz),
                                backgroundColor = ExtendedTheme.colors.textSecondary.copy(alpha = 0.1f),
                                color = ExtendedTheme.colors.textSecondary
                            ),
                        )
                    )
                }
                // Phase 43: sub-posts get the same agree button the
                // dedicated sub-posts sheet already had.
                val subHasAgreed = remember(subPostList) {
                    subPostList.get { agree?.hasAgree == 1 }
                }
                val subAgreeNum = remember(subPostList) {
                    subPostList.get { agree?.diffAgreeNum ?: 0L }
                }
                // Phase 77: hidden in the inline preview state;
                // liking lives in the expanded list and the
                // sub-posts sheet.
                if (showAgreeBtn) {
                    PostAgreeBtn(
                        hasAgreed = subHasAgreed,
                        agreeNum = subAgreeNum,
                        onClick = { onAgreeClick(subPostList.get()) },
                        modifier = Modifier.padding(start = 32.dp, top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun UserNameText(
    userName: AnnotatedString,
    userLevel: Int,
    modifier: Modifier = Modifier,
    isLz: Boolean = false,
    bawuType: String? = null,
    // Phase 523: sub-post preview drops the name from
    // subtitle to footnote1 and the level/Lz/bawu chips
    // from footnote1 to footnote2; floor and sheet rows
    // keep the default sizes.
    compact: Boolean = false,
) {
    val chipStyle = LocalTextStyle.current.merge(
        if (compact) MiuixTheme.textStyles.footnote2
        else MiuixTheme.textStyles.footnote1
    )
    val text = buildAnnotatedString {
        append(userName)
        append(" ")
        if (userLevel > 0) appendInlineContent("Level", alternateText = "$userLevel")
        if (!bawuType.isNullOrBlank()) {
            append(" ")
            appendInlineContent("Bawu", alternateText = bawuType)
        }
        if (isLz) {
            append(" ")
            appendInlineContent("Lz")
        }
    }
    Text(
        text = text,
        inlineContent = mapOf(
            "Level" to buildChipInlineContent(
                "18",
                textStyle = chipStyle,
                chipTextStyle = chipStyle,
                color = Color(getIconColorByLevel("$userLevel")),
                backgroundColor = Color(getIconColorByLevel("$userLevel")).copy(alpha = 0.25f)
            ),
            "Bawu" to buildChipInlineContent(
                bawuType ?: "",
                textStyle = chipStyle,
                chipTextStyle = chipStyle,
                color = ExtendedTheme.colors.primary,
                backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.1f)
            ),
            "Lz" to buildChipInlineContent(
                stringResource(id = R.string.tip_lz),
                textStyle = chipStyle,
                chipTextStyle = chipStyle
            ),
        ),
        style = LocalTextStyle.current.merge(
            if (compact) MiuixTheme.textStyles.footnote1
            else MiuixTheme.textStyles.subtitle
        ),
        modifier = modifier
    )
}

@Composable
private fun ThreadMenu(
    isSeeLz: Boolean,
    isCollected: Boolean,
    isImmersiveMode: Boolean,
    isDesc: Boolean,
    canDelete: () -> Boolean,
    onSeeLzClick: () -> Unit,
    onCollectClick: () -> Unit,
    onImmersiveModeClick: () -> Unit,
    onDescClick: () -> Unit,
    onJumpPageClick: () -> Unit,
    onShareClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onReportClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = LocalAccount.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Material purge: no own drag handle -- the
        // GlassBottomSheet provides one.
        VerticalGrid(
            column = 2,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            rowModifier = Modifier.height(IntrinsicSize.Min),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            item {
                ToggleButton(
                    text = {
                        TextWithMinWidth(
                            text = stringResource(id = R.string.title_see_lz),
                            minLength = 4,
                            style = MiuixTheme.textStyles.subtitle
                        )
                    },
                    checked = isSeeLz,
                    onClick = onSeeLzClick,
                    icon = {
                        Icon(
                            imageVector = if (isSeeLz) AppIcons.Face6Icon else AppIcons.FaceRetouchingOffIcon,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (account != null) {
                item {
                    ToggleButton(
                        text = {
                            TextWithMinWidth(
                                text = stringResource(
                                    id = if (isCollected) R.string.title_collected else R.string.title_uncollected
                                ),
                                minLength = 4,
                                style = MiuixTheme.textStyles.subtitle
                            )
                        },
                        checked = isCollected,
                        onClick = onCollectClick,
                        icon = {
                            Icon(
                                imageVector = if (isCollected) AppIcons.StarIcon else AppIcons.StarBorderIcon,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            item {
                ToggleButton(
                    text = {
                        TextWithMinWidth(
                            text = stringResource(
                                id = R.string.title_pure_read
                            ),
                            minLength = 4,
                            style = MiuixTheme.textStyles.subtitle
                        )
                    },
                    checked = isImmersiveMode,
                    onClick = onImmersiveModeClick,
                    icon = {
                        Icon(
                            imageVector = if (isImmersiveMode) AppIcons.ChromeReaderModeIcon else AppIcons.ChromeReaderModeIcon,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            item {
                ToggleButton(
                    text = {
                        TextWithMinWidth(
                            text = stringResource(
                                id = R.string.title_sort
                            ),
                            minLength = 4,
                            style = MiuixTheme.textStyles.subtitle
                        )
                    },
                    checked = isDesc,
                    onClick = onDescClick,
                    icon = {
                        Icon(
                            imageVector = AppIcons.SortIcon,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ExtendedTheme.colors.card)
        ) {
            ListMenuItem(
                icon = AppIcons.RocketLaunchIcon,
                text = stringResource(id = R.string.title_jump_page),
                onClick = onJumpPageClick,
                modifier = Modifier.fillMaxWidth(),
            )
            ListMenuItem(
                icon = AppIcons.ShareIcon,
                text = stringResource(id = R.string.title_share),
                onClick = onShareClick,
                modifier = Modifier.fillMaxWidth(),
            )
            ListMenuItem(
                icon = AppIcons.ContentCopyIcon,
                text = stringResource(id = R.string.title_copy_link),
                onClick = onCopyLinkClick,
                modifier = Modifier.fillMaxWidth(),
            )
            if (account != null) {
                ListMenuItem(
                    icon = AppIcons.ReportIcon,
                    text = stringResource(id = R.string.title_report),
                    onClick = onReportClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (canDelete()) {
                ListMenuItem(
                    icon = AppIcons.DeleteIcon,
                    text = stringResource(id = R.string.title_delete),
                    onClick = onDeleteClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
    }
}

/** Phase 75: what the glass sub-posts sheet is showing. */
private data class SubPostsSheetTarget(
    val forumId: Long,
    val postId: Long,
    val subPostId: Long,
)

/**
 * Phase 600: forwards the pinned nav plate's vertical
 * drags to the thread list (473 forum scheme).
 */
private class ThreadListForwardingScrollable(
    private val target: () -> LazyListState,
    private val onRawDeltaConsumed: (Float) -> Unit = {},
) : ScrollableState {
    override suspend fun scroll(
        scrollPriority: MutatePriority,
        block: suspend ScrollScope.() -> Unit,
    ) {
        target().scroll(scrollPriority, block)
    }

    override fun dispatchRawDelta(delta: Float): Float {
        val consumed = target().dispatchRawDelta(delta)
        onRawDeltaConsumed(consumed)
        return consumed
    }

    override val isScrollInProgress: Boolean
        get() = target().isScrollInProgress
}
