package com.huanchengfly.tieba.post.ui.page.forum

import com.huanchengfly.tieba.post.ui.widgets.compose.skeletonBreatheSpec
import com.huanchengfly.tieba.post.ui.widgets.compose.bottomFadingEdge
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageGradientBanner
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberImageGradientColors

import com.huanchengfly.tieba.post.ui.widgets.compose.GlassDefaults

import com.huanchengfly.tieba.post.ui.common.AppIcons

import com.huanchengfly.tieba.post.ui.widgets.compose.AppToast
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.roundToInt
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.focusProperties
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.glassTintColor
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.execute
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.fade
import com.eygraber.compose.placeholder.placeholder
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getString
import com.huanchengfly.tieba.post.putString
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.models.ForumHistoryExtra
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.LocalAmbientBackground
import com.huanchengfly.tieba.post.ui.common.theme.compose.LocalForumSeedColorArgb
import com.huanchengfly.tieba.post.ui.common.theme.compose.SeedColorThemeOverride
import com.huanchengfly.tieba.post.ui.common.theme.compose.rememberTabSwitchHaptic
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ChatroomListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.NewThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListPage
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiState
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.GoodThreadListViewModel
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTeakMorphMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuAnchor
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.TeakMorphMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberTeakMorphMenuState
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.common.HyperPullRefreshBox
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.key
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.offset
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults as MiuixGlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.ShaderBrushCache
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassPerformanceMode
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import androidx.compose.ui.layout.onGloballyPositioned
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.border
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource


private val LoadDistance = 70.dp

fun getSortType(
    context: Context,
    forumName: String,
): Int {
    val defaultSortType = context.appPreferences.defaultSortType?.toIntOrNull() ?: 0
    return context.dataStore.getInt("${forumName}_sort_type", defaultSortType)
}

suspend fun setSortType(
    context: Context,
    forumName: String,
    sortType: Int,
) {
    context.dataStore.edit {
        it[intPreferencesKey("${forumName}_sort_type")] = sortType
    }
}

// Phase 430: head-image top luminance, cached per URL
// like the avatar gradient above, so the top-bar icons
// can adapt black/white to the banner they float over
// before the glass material floats in.
private val headImageTopLuminanceCache =
    ConcurrentHashMap<String, Float>()

/**
 * Mean relative luminance of the head image's top strip
 * (the part under the status / top bar in flat style),
 * sampled off the main thread. Null while loading or on
 * any failure (caller keeps the theme icon colour).
 * The displayed image is centre-cropped, so the strip is
 * an approximation of what sits under the bar.
 */
@Composable
private fun rememberHeadImageTopLuminance(url: String?): Float? {
    val context = LocalContext.current
    val luminance by produceState<Float?>(
        initialValue = url?.let { headImageTopLuminanceCache[it] },
        url,
    ) {
        if (url.isNullOrBlank()) return@produceState
        headImageTopLuminanceCache[url]?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val result = DisplayRequest(context, url).execute()
                if (result !is DisplayResult.Success) return@runCatching null
                val bitmap = ImageUtil.drawableToBitmap(result.drawable)
                val scaled = if (bitmap.width > 64) {
                    android.graphics.Bitmap.createScaledBitmap(
                        bitmap,
                        64,
                        (64f * bitmap.height / bitmap.width)
                            .toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    bitmap
                }
                val stripRows = (scaled.height * 0.3f)
                    .toInt().coerceAtLeast(1)
                var sum = 0.0
                var count = 0
                for (y in 0 until stripRows) {
                    for (x in 0 until scaled.width) {
                        sum += Color(scaled.getPixel(x, y)).luminance()
                        count++
                    }
                }
                if (count == 0) return@runCatching null
                val mean = (sum / count).toFloat()
                if (headImageTopLuminanceCache.size > 64) {
                    headImageTopLuminanceCache.clear()
                }
                headImageTopLuminanceCache[url] = mean
                mean
            }.getOrNull()
        }
    }
    return luminance
}
@Composable
private fun ForumHeader(
    forumInfoImmutableHolder: ImmutableHolder<ForumInfo>,
    onOpenForumInfo: () -> Unit,
    onBtnClick: () -> Unit,
    modifier: Modifier = Modifier,
    headImageUrl: String? = null,
    // Phase 486: whether the head-image request has
    // resolved; the avatar-colour gradient banner only
    // extracts once it has, so a late head image never
    // flips the banner twice.
    headImageResolved: Boolean = false,
    // Phase 534: official theme_color for the no-head-
    // image banner; null = Palette from the avatar.
    headThemeColorArgb: Int? = null,
    // Phase 422: the banner extends up under
    // the top bar; the parent passes the top clearance
    // here and shifts the whole header up by the same
    // amount, so the info row stays put and the bar
    // floats transparent over the image.
    bannerTopExtension: Dp = 0.dp,
) {
    val (forum) = forumInfoImmutableHolder
    // Phase 472: flat only -- no card container; the
    // banner runs full-bleed and the info row carries
    // the 16dp padding.
    // Phase 486: the avatar-colour gradient banner is
    // back (421/461, deleted in 477 at the user's word
    // then restored at their word): the banner slot
    // always exists at head-image size, so the skeleton,
    // the unresolved state and both resolved states
    // share one geometry and nothing shifts. Extraction
    // waits for the head request to resolve without an
    // image; until then (or on failure) a neutral
    // surfaceContainer gradient holds the slot and the
    // colours animate in over 350ms.
    val hasHeadImage = !headImageUrl.isNullOrBlank()
    Column(modifier = modifier) {
        val bannerHeight = 150.dp + bannerTopExtension
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
        ) {
        if (hasHeadImage) {
            // Forum head image (activityhead from frsBottom_pc;
            // endpoint; commercial images show too, with no
            // click-through). Phase 476: bottom fade is a
            // DstIn alpha erase (82.5dp, same zone as the old
            // background-colour scrim) instead of painting
            // the theme background over the image, so dark /
            // pure-black / seed themes cannot mismatch.
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    request = DisplayRequest(LocalContext.current, headImageUrl) {
                        crossfade()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .bottomFadingEdge(82.5.dp)
                )
                if (bannerTopExtension > 0.dp) {
                    // Phase 422: top scrim so status-bar
                    // icons and the transparent top-bar
                    // buttons stay readable over a bright
                    // head image.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.32f),
                                    0.38f to Color.Transparent,
                                    1f to Color.Transparent,
                                )
                            )
                    )
                }
            }
        } else {
            // Phase 489: shared flat-header colour banner
            // (421/461/486-488 recipe in ImageGradient.kt,
            // also used by the topic page). Extraction
            // waits for the head request to resolve, so a
            // late head image never flips the banner
            // twice; until then the neutral placeholder
            // holds the slot.
            ImageGradientBanner(
                imageUrl = if (headImageResolved) {
                    forum.avatar
                } else {
                    null
                },
                bannerHeight = bannerHeight,
                overrideColors = headThemeColorArgb?.let {
                    val start = Color(it)
                    start to lerp(start, Color.Black, 0.35f)
                },
            )
        }
        }
        // Phase 423: flat style info layout (official-like):
        // big round avatar + forum name + slogan, level bar
        // under the name (user-specified), follow/thread
        // counts with the sign-in button after them
        // (phase 426).
        // Phase 426: info block rides up over the banner's
        // faded bottom edge (covering part of the head
        // image is fine, user-specified); reported height
        // shrinks by the same amount so no blank gap is
        // left below. Phase 486: the banner slot always
        // exists (head image or avatar gradient), so
        // the overlap is unconditional again.
        val infoOverlap = 28.dp
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .offset(y = -infoOverlap)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val overlapPx = infoOverlap.roundToPx()
                    layout(
                        placeable.width,
                        (placeable.height - overlapPx).coerceAtLeast(0),
                    ) {
                        placeable.placeRelative(0, 0)
                    }
                },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    data = forum.avatar,
                    size = 72.dp,
                    contentDescription = null,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.title_forum, forum.name),
                        style = MiuixTheme.textStyles.title2.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.debounceClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenForumInfo,
                        ),
                    )
                    AnimatedVisibility(visible = forum.is_like == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = max(
                                    0F,
                                    min(
                                        1F,
                                        forum.cur_score * 1.0F / (max(1.0F, forum.levelup_score * 1.0F))
                                    )
                                ),
                                modifier = Modifier.clip(RoundedCornerShape(100)),
                                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                    foregroundColor = ExtendedTheme.colors.primary,
                                    backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.25f)
                                ),
                                height = 8.dp,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.tip_forum_header_liked,
                                    forum.user_level.toString(),
                                    forum.level_name,
                                ),
                                style = MiuixTheme.textStyles.footnote2,
                                color = ExtendedTheme.colors.textSecondary,
                            )
                        }
                    }
                    if (forum.slogan.isNotBlank()) {
                        Text(
                            text = forum.slogan,
                            style = MiuixTheme.textStyles.body2,
                            color = ExtendedTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formatForumCount(forum.member_num),
                        style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = stringResource(id = R.string.text_stat_follow),
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formatForumCount(forum.thread_num),
                        style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = stringResource(id = R.string.text_stat_threads),
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
                // Phase 426: sign-in button sits after the
                // thread count on the same row (right side),
                // no longer a full-width row of its own.
                if (LocalAccount.current != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    val btnEnabled =
                        (forum.is_like != 1) || (forum.sign_in_info?.user_info?.is_sign_in != 1)
                    // Phase 429/432: longer pill (wider margin +
                    // minimum width) per user request.
                    MiuixButton(
                        onClick = onBtnClick,
                        enabled = btnEnabled,
                        cornerRadius = 100.dp,
                        colors = MiuixButtonDefaults.buttonColorsPrimary(),
                        insideMargin = PaddingValues(horizontal = 40.dp, vertical = 8.dp),
                        modifier = Modifier.widthIn(min = 152.dp),
                    ) {
                        val text = when {
                            forum.is_like != 1 -> stringResource(id = R.string.button_follow)
                            forum.sign_in_info?.user_info?.is_sign_in == 1 -> stringResource(
                                id = R.string.button_signed_in,
                                forum.sign_in_info.user_info.cont_sign_num,
                            )
                            else -> stringResource(id = R.string.button_sign_in)
                        }
                        Text(
                            text = text,
                            // Phase 443: one step up
                            // (footnote1 13sp -> body2
                            // 14sp) per user request.
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
//        Row(
//            modifier = Modifier
//                .clip(RoundedCornerShape(8.dp))
//                .background(color = ExtendedTheme.colors.chip)
//                .padding(vertical = 20.dp),
//            verticalAlignment = Alignment.CenterVertically,
//        ) {
//            StatCardItem(
//                statNum = forum.member_num,
//                statText = stringResource(id = R.string.text_stat_follow)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.thread_num,
//                statText = stringResource(id = R.string.text_stat_threads)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.post_num,
//                statText = stringResource(id = R.string.title_stat_posts_num)
//            )
//        }
    }
}


private fun formatForumCount(count: Int): String = when {
    count >= 100_000_000 -> trimCount(count / 100_000_000.0) + "亿"
    count >= 10_000 -> trimCount(count / 10_000.0) + "万"
    else -> count.toString()
}

private fun trimCount(value: Double): String {
    val rounded = (value * 10).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}

private fun shareForum(context: Context, forumName: String) {
    TiebaUtil.shareText(
        context,
        "https://tieba.baidu.com/f?kw=$forumName",
        context.getString(R.string.title_forum, forumName)
    )
}

private suspend fun sendToDesktop(
    context: Context,
    forum: ForumInfo,
    onSuccess: () -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    requestPinShortcut(
        context,
        "forum_${forum.id}",
        forum.avatar,
        context.getString(R.string.title_forum, forum.name),
        Intent(Intent.ACTION_VIEW).setData(Uri.parse("tblite://forum/${forum.name}")),
        onSuccess = onSuccess,
        onFailure = onFailure
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://forum/{forumName}")
    ]
)
@Composable
fun ForumPage(
    forumName: String,
    viewModel: ForumViewModel = pageViewModel(),
    navigator: DestinationsNavigator
) {
    // Phase 462: forum-page theme from the head image,
    // behind the personalization switch (default off).
    // The seed is the head image's dominant/vibrant
    // colour (the 421 extraction, cached per URL); a
    // forum without a head image falls back to its
    // avatar colour (the same colour the phase-486
    // gradient banner shows) -- but only once
    // the head request has resolved, so a late head
    // image never flips the theme twice. The override
    // wraps only this destination's subtree: leaving the
    // forum restores the app theme, and dialogs/menus
    // hosted at the activity root keep the app theme.
    // Phase 527: the top bar follows the seed (526),
    // except its progressive-band scrim, which takes
    // the app theme's neutral background published by
    // the override (LocalAmbientBackground) so the
    // band is not dyed by the head image; buttons,
    // title and tab plate keep the seed.
    // The switch is read read-only (359 lesson) and
    // collected, so flipping it in personalization and
    // coming back recolours in place.
    val context = LocalContext.current
    val forumThemeFromHeadImage by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                "forum_theme_from_head_image"
            ),
            defaultValue = false,
        )
    val headImageUrl by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::headImageUrl,
        initial = null
    )
    val headImageResolved by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::headImageResolved,
        initial = false
    )
    val headThemeColorArgb by viewModel.uiState
        .collectPartialAsState(
            prop1 = ForumUiState::headThemeColorArgb,
            initial = null
        )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::forum,
        initial = null
    )
    // Phase 534: official theme_color is the seed when
    // the response carries one; Palette extraction from
    // the head image / avatar is only the fallback.
    val officialSeed = headThemeColorArgb?.let { Color(it) }
    val seedImageUrl = when {
        !forumThemeFromHeadImage -> null
        officialSeed != null -> null
        !headImageUrl.isNullOrBlank() -> headImageUrl
        headImageResolved -> forumInfo?.get { avatar }
        else -> null
    }
    val paletteSeed =
        rememberImageGradientColors(seedImageUrl)?.first
    val seed = if (forumThemeFromHeadImage) {
        officialSeed ?: paletteSeed
    } else {
        null
    }
    Box(modifier = Modifier.fillMaxSize()) {
        SeedColorThemeOverride(seed = seed) {
            // Phase 556: paint the seeded background as
            // this page's bottom layer. MyScaffold below
            // is transparent, so without this the gaps
            // between cards, the blank a pull-refresh
            // opens above the header and the page edge
            // during the nav slide all showed the
            // activity root Surface -- the app theme's
            // background -- under the seeded content.
            // Seed off stays transparent, so the root
            // (and a translucent-theme wallpaper) shows
            // exactly as before; the colour animates so
            // the seed arriving asynchronously fades the
            // bottom layer in with the recolour.
            val pageBackground by animateColorAsState(
                targetValue = if (seed == null) {
                    Color.Transparent
                } else {
                    MiuixTheme.colorScheme.background
                },
                animationSpec = tween(300),
                label = "forumSeededPageBackground",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBackground)
            ) {
                // Phase 464: publish the seed so the
                // thread lists can pass it to the thread
                // page (and the in-forum search page) as
                // a navigation argument.
                CompositionLocalProvider(
                    LocalForumSeedColorArgb provides
                        (seed?.toArgb()?.toLong() ?: 0L)
                ) {
                    ForumPageContent(
                        forumName = forumName,
                        viewModel = viewModel,
                        navigator = navigator,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ForumPageContent(
    forumName: String,
    viewModel: ForumViewModel,
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumUiIntent.Load(forumName, getSortType(context, forumName)))
        viewModel.initialized = true
    }

    val scaffoldState = rememberScaffoldState()
    viewModel.onEvent<ForumUiEvent.SignIn.Success> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_sign_success,
                "${it.signBonusPoint}",
                "${it.userSignRank}"
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.SignIn.Failure> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_sign_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Success> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_like_success,
                it.memberSum,
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Failure> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_like_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Success> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_success
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Failure> {
        AppToast.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_failed,
                it.errorMsg
            )
        )
    }

    // Phase 570: initial true, matching the state
    // default, so the first frame is the skeleton --
    // not the empty screen, and not blank.
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isLoading,
        initial = true
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isError,
        initial = false
    )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::forum,
        initial = null
    )
    val tbs by viewModel.uiState.collectPartialAsState(prop1 = ForumUiState::tbs, initial = null)
    // Phase 218: the essence tab's classify picker lives
    // in this page's tab strip, so the good list's
    // ViewModel (same destination-scoped instance the
    // pager page uses) is hoisted here for its classify
    // list and current selection.
    val goodViewModel = pageViewModel<GoodThreadListViewModel>()
    val goodClassifies by goodViewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::goodClassifies,
        initial = persistentListOf()
    )
    val goodClassifyId by goodViewModel.uiState.collectPartialAsState(
        prop1 = ForumThreadListUiState::goodClassifyId,
        initial = null
    )
    val navTabInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::navTabInfo,
        initial = null
    )
    val headImageUrl by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::headImageUrl,
        initial = null
    )
    // Phase 486: the gradient banner (and the top-bar
    // icon luminance over it) needs the resolved flag
    // in the content scope too, not just the seed scope.
    val headImageResolved by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::headImageResolved,
        initial = false
    )
    val headThemeColorArgb by viewModel.uiState
        .collectPartialAsState(
            prop1 = ForumUiState::headThemeColorArgb,
            initial = null
        )
    // Phase 472: card style deleted, flat only. Migrate
    // any stored card preference to flat once.
    LaunchedEffect(Unit) {
        if (context.dataStore.getString(
                "forum_header_style", "flat"
            ) != "flat"
        ) {
            context.dataStore.putString(
                "forum_header_style", "flat"
            )
        }
    }
    val generalTabs by remember {
        derivedStateOf {
            navTabInfo?.tab?.filter { it.isGeneralTab == 1 }?.filter { it.tabType == 15 } ?: emptyList()
        }
    }

    val account = LocalAccount.current
    val pagerState = rememberPagerState(pageCount = { 3 + generalTabs.size })
    // Phase 248: snap assist -- if scrolling stops off-page,
    // settle onto the nearest page (target offset = 0f).
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling) {
                val offset = pagerState.currentPageOffsetFraction
                if (offset > 0.02f || offset < -0.02f) {
                    val target = if (offset > 0.5f) {
                        pagerState.currentPage + 1
                    } else if (offset < -0.5f) {
                        pagerState.currentPage - 1
                    } else {
                        pagerState.currentPage
                    }
                    val coerced = target.coerceIn(0, pagerState.pageCount - 1)
                    runCatching {
                        pagerState.animateScrollToPage(coerced)
                    }
                    repeat(3) {
                        val left = pagerState.currentPageOffsetFraction
                        if (pagerState.isScrollInProgress ||
                            (left <= 0.02f && left >= -0.02f)
                        ) return@repeat
                        runCatching {
                            pagerState.animateScrollToPage(coerced)
                        }
                    }
                }
            }
        }
    }
    // Phase 37: record the pager for the bottom progressive blur edge.
    val forumPageBackground = MiuixTheme.colorScheme.background
    val wallpaperSource = rememberWallpaperBackdropSource()
    // Phase 60: a Miuix-pipeline recording of the same content for
    // the ported TeakMorphMenu's GlassTransformPopup (it samples
    // top.yukonga.miuix.kmp.blur.Backdrop, not Kyant's).
    val forumMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(forumPageBackground, wallpaperSource)
    }
    // Phase 80: Miuix twin of forumTopBackdrop (whole content
    // column) for the migrated progressive blur edge.
    val forumTopMiuixBackdrop = rememberMiuixLayerBackdrop {
        drawBackdropBase(forumPageBackground, wallpaperSource)
    }
    // Phase 400: stock GlassTopAppBar scroll behavior; its
    // nested-scroll connection is attached to the pager below
    // (ancestor of every tab list). expandable=false pins the
    // bar height, so the connection only tracks content
    // offset / overscroll for the material float; the header
    // card collapse keeps its own snapshotFlow choreography.
    val forumTopBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 59/61: glass morph menu (top-bar overflow) on the
    // activity-global controller; the page only keeps its anchor
    // state and publishes its Miuix backdrop. ProvideTeakMorphBackdrop
    // withdraws both when the page leaves, so the menu can never
    // linger over another page holding a stale anchor.
    val forumMorphState = rememberTeakMorphMenuState()
    // Phase 429: publish the OUTER recording, not the pager-only
    // one. forumMiuixBackdrop records just the pager, so the
    // card-style overlay header (head image + info, a sibling of
    // the pager) was never in the sample and the top-bar overflow
    // popup over it showed plain background instead of the header.
    // forumTopMiuixBackdrop records pager + overlay header
    // (both styles, 447). The popup panel is drawn
    // by the root overlay outside both recording subtrees, so no
    // self-sampling -- same channel dialogs already use (392).
    ProvideTeakMorphBackdrop(forumTopMiuixBackdrop)
    val latestListState = rememberLazyListState()
    val hotListState = rememberLazyListState()
    val goodListState = rememberLazyListState()
    // Phase 40: general tabs keep their own list states here so the
    // header choreography can follow whichever list is on screen.
    val generalListStates = remember { mutableStateMapOf<Int, LazyListState>() }

    val currentPage by remember {
        derivedStateOf {
            pagerState.currentPage
        }
    }

    val currentListState by remember {
        derivedStateOf {
            when (currentPage) {
                0 -> latestListState
                1 -> hotListState
                2 -> goodListState
                else -> generalListStates[currentPage] ?: goodListState
            }
        }
    }

    // Phase 473: dragging the shared header or the tab
    // plate scrolls the current tab's list, Oolong's
    // scrollsPageContent arrangement (a forwarding
    // ScrollableState under Modifier.scrollable). Both
    // overlays sit outside the pager, so touches on them
    // never reached the list -- the header/plate area was
    // dead to vertical drags (the 447 known trade-off).
    // The target is read per dispatch, so a tab switch
    // retargets the drag without recreating the gesture.
    // Two instances, one per overlay, so their gesture
    // detectors never share scroll state.
    val forumHeaderScrollable = remember {
        ForumListForwardingScrollable { currentListState }
    }
    val forumPlateScrollable = remember {
        ForumListForwardingScrollable { currentListState }
    }

    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current

    // Phase 217: NOT rememberSaveable. heightOffset is
    // derived from the current list's scroll position;
    // restoring a stale collapsed value across entries
    // opened the forum with the info card already
    // hidden while the list sat at the top. The
    // collector below re-derives it from the real list
    // within the first frames.
    var heightOffset by remember { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }

    // Phase 454: card style runs the same shared-overlay
    // logic as flat (447) -- item-0 geometry, held value,
    // off-screen tab sync, pull mirror. The card-only
    // insertion tracker + spring chase are gone; only the
    // card appearance (inset, glass, radius, shadow)
    // differs.
    val collapseAnim = remember { Animatable(0f) }

    // Phase 447/454: header is a shared overlay in both
    // styles -- the Oolong SharedHeaderPager arrangement,
    // undoing 428's
    // in-list first item. The lists leave room for it in
    // their top padding; how far the current list has
    // scrolled is item 0's layout offset negated (item
    // offsets start at the content-padding edge, 427), and
    // item 0 stays laid out well past the header's collapse
    // range because the padding above it is taller than the
    // header -- once it is gone the list counts as far.
    // Null while no item reports (empty / not laid out yet),
    // when the held value below stands in.
    fun forumListScrolledPx(list: LazyListState): Int? =
        list.layoutInfo.visibleItemsInfo
            .firstOrNull { it.index == 0 }
            ?.let { -it.offset }
            ?: if (list.firstVisibleItemIndex > 0) {
                Int.MAX_VALUE
            } else {
                null
            }

    // How far the header had moved up when the list in
    // view last stopped (Oolong's held): holds the header
    // while no list reports, and every other tab's list is
    // kept in line with it.
    var headerHeldMoved by remember { mutableFloatStateOf(0f) }
    val forumClearancePx = with(density) {
        (WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding() + 56.dp).toPx()
    }

    // Puts a tab list where it belongs under the shared
    // header: as far down as the header has moved while any
    // of it shows; once it has left, anywhere below it, so
    // a list further down keeps its place (Oolong's
    // alignWithHeader).
    fun alignForumList(list: LazyListState, moved: Int, away: Int) {
        if (away <= 0) return
        val scrolled = forumListScrolledPx(list) ?: return
        val target = if (moved < away) {
            moved
        } else {
            maxOf(scrolled, away)
        }
        if (target != scrolled) {
            list.requestScrollToItem(0, target)
        }
    }

    // Phase 40: the collapse follows the current list's own scroll
    // offset, so the header, the tab bar and the content move
    // together in one motion instead of two stages.
    LaunchedEffect(currentListState) {
        snapshotFlow {
            val info = currentListState.layoutInfo
            ForumScrollReading(
                index = currentListState.firstVisibleItemIndex,
                offset = currentListState.firstVisibleItemScrollOffset,
                itemCount = info.totalItemsCount,
                scrolledPx = forumListScrolledPx(currentListState) ?: -1,
            )
        }.collect { reading ->
            // Phase 217: before the list's first layout
            // (the phase 96 data gate holds it back) its
            // reported position is meaningless; a
            // transient scrolled reading here collapsed
            // the header on entry for good.
            if (reading.itemCount == 0) return@collect
            // Phase 447/454: both styles follow item 0's
            // geometry (see forumListScrolledPx); the top
            // padding must NOT be added (427). No reading
            // (list empty / not laid out) keeps the held
            // value.
            val scrolled = if (reading.scrolledPx >= 0) {
                reading.scrolledPx.toFloat()
            } else {
                headerHeldMoved
            }
            val collapseCap = headerHeight + forumClearancePx
            val newOffset = -scrolled.coerceIn(0f, collapseCap)
            heightOffset = newOffset
            // Phase 425/454: no spring chase in either
            // style -- the header is glued to the scroll
            // position (the spring is what made card style
            // lag and then adsorb upward).
            collapseAnim.snapTo(newOffset)
        }
    }

    // Phase 447/454: keep the off-screen tabs in line with
    // the shared header (both styles), Oolong's timing:
    // sync when the
    // vertical scroll settles or as soon as a horizontal
    // swipe starts, not per frame on invisible lists.
    LaunchedEffect(pagerState) {
        var wasScrolling = false
        var syncedPage = -1
        var syncedMoved = Int.MIN_VALUE
        snapshotFlow {
            val away = (headerHeight + forumClearancePx)
                .roundToInt()
            val moved = (forumListScrolledPx(currentListState)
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
            val away = (headerHeight + forumClearancePx)
                .roundToInt()
            (listOf(latestListState, hotListState, goodListState) +
                generalListStates.values)
                .filter { it !== currentListState }
                .forEach { alignForumList(it, moved, away) }
        }
    }

    val collapseAnimValue by collapseAnim.asState()

    // Phase 115.2: the old layout's refresh gate (page < 2 &&
    // list at top && header expanded) is NOT reused for the
    // Miuix box: HyperPullRefreshBox implements `enabled` by
    // swapping the whole content subtree between the refresh
    // container and a plain Box, so a gate that flips the
    // moment scrolling starts tore the pager down mid-gesture
    // (scroll stuck, posts flickered, every time the list
    // left or returned to the top). The at-top condition is
    // the refresh connection's own business; only the page
    // condition stays, and it changes on tab switches only.

    val isShowTopBarArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    // Phase 392: dialogs sample the page recording for true
    // glass (364 scheme, as settings); the panel is drawn by
    // the root host outside the recording subtree (362/366),
    // so no self-sampling. Inner pages may override.
    ProvideDialogBackdrop(forumTopMiuixBackdrop) {
    val unlikeDialogState = rememberDialogState()

    LaunchedEffect(forumInfo) {
        if (forumInfo != null && !context.appPreferences.incognitoMode) {
            val (forum) = forumInfo as ImmutableHolder<ForumInfo>
            HistoryUtil.saveHistory(
                History(
                    title = context.getString(R.string.title_forum, forum.name),
                    timestamp = System.currentTimeMillis(),
                    avatar = forum.avatar,
                    type = HistoryUtil.TYPE_FORUM,
                    data = forum.name,
                    extras = Json.encodeToString(ForumHistoryExtra(forum.id))
                )
            )
        }
    }

    if (account != null && forumInfo != null) {
        ConfirmDialog(
            dialogState = unlikeDialogState,
            onConfirm = {
                viewModel.send(
                    ForumUiIntent.Unlike(forumInfo!!.get { id }, forumName, tbs ?: account.tbs)
                )
            },
            title = {
                Text(
                    text = stringResource(
                        id = R.string.title_dialog_unfollow_forum,
                        forumName
                    ),
                    style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold)
                )
            }
        )
    }

    onGlobalEvent<GlobalEvent.AddThreadSuccess>() {
        coroutineScope.launch {
            if (currentPage >= 3) {
                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
            } else {
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.BackToTop(
                        currentPage == 2,
                        currentPage == 1
                    )
                )
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.Refresh(
                        currentPage == 2,
                        getSortType(
                            context,
                            forumName
                        ),
                        isHot = currentPage == 1
                    )
                )
            }
        }
    }

    // Phase 531: seed for the standalone editor theme,
    // captured in composition (the event lambda below is
    // not a composable scope).
    val addThreadSeedArgb = LocalForumSeedColorArgb.current
    onGlobalEvent<ForumThreadListUiEvent.AddThread>(
        filter = { it.forumName == forumName },
    ) {
        if (account == null) {
            context.toastShort(R.string.title_not_logged_in)
        } else if (forumInfo != null) {
            // Phase 536: 发帖 is the rewritten standalone
            // NewThreadPage (531's full-page mode of the
            // old reply editor is removed). Replies keep
            // their composer.
            navigator.navigate(
                NewThreadPageDestination(
                    forumId = forumInfo!!.get { id },
                    forumName = forumName,
                    forumSeedColor = addThreadSeedArgb,
                )
            )
        } else context.toastShort(R.string.toast_add_thread_failed)
    }

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = forumInfo == null,
            isError = isError,
            isLoading = isLoading,
            // Phase 570: no skeleton grace period here.
            // The 250ms default left the page blank
            // (empty + loading draws nothing) before
            // the skeleton appeared.
            skeletonGraceMillis = 0,
            onReload = {
                viewModel.send(
                    ForumUiIntent.Load(
                        forumName,
                        getSortType(context, forumName)
                    )
                )
            },
            loadingScreen = {
                LoadingPlaceholder(forumName)
            }
        ) {
            MyScaffold(
                scaffoldState = scaffoldState,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                floatingActionButton = {
                    if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                        ForumGlassButton(
                            backdrop = forumMiuixBackdrop,
                            size = 56.dp,
                            onClick = {
                                when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= 3) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                                            } else {
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentPage == 2,
                                                        currentPage == 1
                                                    )
                                                )
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.Refresh(
                                                        currentPage == 2,
                                                        getSortType(
                                                            context,
                                                            forumName
                                                        ),
                                                        isHot = currentPage == 1
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    "back_to_top" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= 3) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                            } else {
                                                emitGlobalEvent(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentPage == 2,
                                                        currentPage == 1
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        coroutineScope.launch {
                                            emitGlobalEvent(
                                                ForumThreadListUiEvent.AddThread(forumName)
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            Icon(
                                imageVector = when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> AppIcons.RefreshIcon
                                    "back_to_top" -> AppIcons.VerticalAlignTopIcon
                                    else -> AppIcons.AddIcon
                                },
                                contentDescription = null,
                                tint = glassContentColor()
                            )
                        }
                    }
                }
            ) { contentPadding ->
                // Phase 38: the forum toolbar floats over the content;
                // this clearance (status bar + bar height) sizes the
                // top blur strip and the collapsed-header rest stop.
                val forumTopClearance =
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp
                // Phase 422: flat style with a banner (head
                // image or avatar gradient) extends it up
                // under the top bar: the header shifts up by
                // the clearance and the banner grows by the
                // same amount, so the info row, tab plate
                // and list padding stay where they were and
                // the bar floats transparent over the image
                // until collapse floats its material in.
                // Phase 447: the header is a shared overlay
                // (flat back from 428's in-list item,
                // Oolong-style); the lists' top padding
                // leaves its room. Phase 486: the banner
                // slot always exists (head image or the
                // restored avatar-colour gradient, neutral
                // while unresolved), extended under the
                // bar from y=0, so the inset is always 0
                // and the header bottom at rest is just
                // headerHeight.
                val headerTopInset = 0.dp
                // Phase 443/446: one pull state shared by the
                // tab lists (only the current page composes),
                // so the tab plate below can ride the stock
                // header push while pulling. The phase-443
                // clearance reserve above the content (and
                // 445's smoothstep easing of it) changed the
                // pull feel and was removed in 446, back to
                // the 442 motion: the stock 56dp header push
                // is the whole content movement. Phase 448:
                // the flat indicator sits in the blank the
                // pull opens above the header (offset =
                // headerTopInset, see the list calls), not
                // at the top-bar clearance -- that landed it
                // on the banner, under the 447 overlay
                // header, so it was covered.
                val forumPullState = rememberPullToRefreshState()
                // Phase 494: the outer refresh box gets its
                // own hoisted state (below) so the plate
                // mirror and the top-bar counter-offset can
                // follow a pull that starts on the header /
                // plate, which the inner list boxes never
                // see.
                val forumOuterPullState =
                    rememberPullToRefreshState()
                // Phase 445: Miuix's visual scale end /
                // refresh threshold offset is
                // windowHeight * (1/6) * (1/4); the tab
                // plate mirror below needs it for the
                // stretch past saturation.
                val forumWindowHeightPx =
                    LocalWindowInfo.current.containerSize.height
                        .toFloat()
                // Phase 439/444: the tab plate is not in
                // the list (438's stickyHeader cost it the
                // glass sampling inside the recording
                // subtrees); it rides the top bar's
                // bottomContent, pushed below the forum
                // info by placement offset (see the bar
                // call below).
                @Composable
                fun ForumTabPlate() {
                    // Phase 394: Miuix GlassScrollableTabRow
                    // replaces the hand-rolled pill strip in
                    // its glass plate. Each tab is its own
                    // glass pill (selected = theme primary,
                    // as before); the row scrolls
                    // horizontally and samples the same
                    // forum-top backdrop from outside the
                    // recorded subtree, so the dual
                    // recording layers are untouched.
                    // Phase 399/414: re-tapping the
                    // selected tab opens the morph glass
                    // dropdown (sort order, essence
                    // classification, general sort); each
                    // dropdown pill is a GlassTransformPopup
                    // anchor, so the panel morphs out of
                    // the button rect itself.
                    // Phase 402: tabs that re-tap into a
                    // dropdown carry the CallOutMenu icon;
                    // the original GlassScrollableTabRow
                    // only takes text labels, so the row
                    // is forked below (ForumGlassTabRow)
                    // on the same defaults/material. The
                    // Phase 356 fading edge stays off.
                    // Phase 616: the fork auto-scrolls
                    // the row as a whole so the selected
                    // pill is visible after a pager swipe
                    // lands on an off-screen tab (610's
                    // freeze did the opposite and is gone).
                    val forumTabLabels = listOf(
                        stringResource(id = R.string.tab_forum_latest),
                        stringResource(id = R.string.tab_forum_hot),
                        stringResource(id = R.string.tab_forum_good),
                    ) + generalTabs.map { it.tabName }
                    var currentSortType by remember {
                        mutableIntStateOf(
                            getSortType(
                                context,
                                forumName
                            )
                        )
                    }
                    val generalSortIndices = remember {
                        mutableStateMapOf<Int, Int>()
                    }
                    val tabMorphController =
                        LocalTeakMorphMenu.current
                    // Phase 482/526: hand the seed to the
                    // dropdown panel (root morph host,
                    // outside this page's seed override),
                    // so it follows the head-image seed
                    // like the tab plate it morphs from.
                    // 0 (switch off / unresolved) hands
                    // over nothing.
                    val tabDropdownSeedArgb =
                        LocalForumSeedColorArgb.current
                    // Phase 414: one morph state per
                    // dropdown tab, anchored on the pill
                    // itself so the popup morphs out of
                    // the button rect (GlassTransformPopup)
                    // instead of growing from the tap point.
                    // Phase 419: states must be created
                    // composably (rememberGlassPopupAnchor
                    // wires the close-rebound scope);
                    // keyed by tab index so general-tab
                    // count changes keep each pill's state.
                    val tabMorphStates =
                        forumTabLabels.indices.map { index ->
                            key(index) {
                                rememberTeakMorphMenuState()
                            }
                        }
                    fun tabMorphState(index: Int) =
                        tabMorphStates[index]
                    val sortMenuTitles = persistentListOf(
                        stringResource(id = R.string.title_sort_by_reply),
                        stringResource(id = R.string.title_sort_by_send)
                    )
                    fun openTabDropdown(
                        index: Int,
                        content: @androidx.compose.runtime.Composable
                            androidx.compose.foundation.layout.ColumnScope.(
                                dismiss: (after: () -> Unit) -> Unit
                            ) -> Unit,
                    ) {
                        tabMorphController?.showContent(
                            state = tabMorphState(index),
                            showAnchorCopy = true,
                            // Phase 482/526: seeded,
                            // like the plate it morphs
                            // from. Mask the sign-extended
                            // ARGB long back to 0xAARRGGBB
                            // for the Color constructor.
                            themeSeed =
                                tabDropdownSeedArgb
                                    .takeIf { it != 0L }
                                    ?.let {
                                        Color(
                                            it and 0xFFFFFFFFL
                                        )
                                    },
                        ) { dismiss ->
                            ProvideContentColor(
                                color = ExtendedTheme.colors.text
                            ) {
                                content(dismiss)
                            }
                        }
                    }
                    fun openSortDropdown() = openTabDropdown(0) { dismiss ->
                        ListSinglePicker(
                            itemTitles = sortMenuTitles,
                            itemValues = persistentListOf(0, 1),
                            selectedPosition = currentSortType,
                            onItemSelected = { _, _, value, changed ->
                                // Phase 419: refresh only after
                                // the collapse morph lands --
                                // refreshing mid-flight moved
                                // the anchor and broke the exit.
                                if (changed) {
                                    currentSortType = value
                                }
                                dismiss {
                                    if (changed) coroutineScope.launch {
                                        setSortType(context, forumName, value)
                                        emitGlobalEvent(
                                            ForumThreadListUiEvent.Refresh(
                                                currentPage == 2,
                                                value,
                                                isHot = currentPage == 1
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                    fun openGoodDropdown() = openTabDropdown(2) { dismiss ->
                        ListSinglePicker(
                            itemTitles = goodClassifies.map { it.get { class_name } }.toImmutableList(),
                            itemValues = goodClassifies.map { it.get { class_id } }.toImmutableList(),
                            selectedPosition = goodClassifies.indexOfFirst {
                                it.get { class_id } == (goodClassifyId ?: 0)
                            }.coerceAtLeast(0),
                            onItemSelected = { _, _, value, changed ->
                                dismiss {
                                    if (changed) coroutineScope.launch {
                                        emitGlobalEvent(
                                            ForumThreadListUiEvent.Refresh(
                                                isGood = true,
                                                sortType = -1,
                                                goodClassifyId = value
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                    fun openGeneralDropdown(tabIndex: Int) {
                        val pickerTab = generalTabs
                            .getOrNull(tabIndex - 3)
                            ?.takeIf { it.sort_menu.isNotEmpty() }
                            ?: return
                        openTabDropdown(tabIndex) { dismiss ->
                            ListSinglePicker(
                                itemTitles = pickerTab.sort_menu.map { it.text }.toImmutableList(),
                                itemValues = pickerTab.sort_menu.map { it.source_id }.toImmutableList(),
                                selectedPosition =
                                    generalSortIndices[tabIndex] ?: 0,
                                onItemSelected = { position, _, value, changed ->
                                    if (changed) {
                                        generalSortIndices[tabIndex] =
                                            position
                                    }
                                    dismiss {
                                        if (changed) coroutineScope.launch {
                                            emitGlobalEvent(GeneralTabListUiEvent.Refresh(sortType = value))
                                        }
                                    }
                                }
                            )
                        }
                    }
                    val tabPerformanceMode = rememberGlassPerformanceMode()
                    val tabSwitchHaptic = rememberTabSwitchHaptic()
                    Box {
                    ForumGlassTabRow(
                        tabs = forumTabLabels,
                        dropdownIndices = buildSet {
                            add(0)
                            if (goodClassifies.isNotEmpty()) {
                                add(2)
                            }
                            generalTabs.forEachIndexed { i, tab ->
                                if (tab.sort_menu.isNotEmpty()) {
                                    add(i + 3)
                                }
                            }
                        },
                        selectedIndex = currentPage,
                        onSelect = { index ->
                            if (index != currentPage) {
                                tabSwitchHaptic()
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            } else {
                                when {
                                    index == 0 ->
                                        openSortDropdown()
                                    index == 2 &&
                                        goodClassifies.isNotEmpty() ->
                                        openGoodDropdown()
                                    index >= 3 ->
                                        openGeneralDropdown(index)
                                }
                            }
                        },
                        morphStateFor = { index ->
                            if (index == 0 || index == 2 ||
                                generalTabs.getOrNull(index - 3)
                                    ?.sort_menu?.isNotEmpty() == true
                            ) {
                                tabMorphState(index)
                            } else {
                                null
                            }
                        },
                        // Phase 439: overlay plate samples
                        // the outer recording (true glass)
                        // in both styles; only performance
                        // mode takes the solid fill.
                        backdrop = if (tabPerformanceMode) {
                            null
                        } else {
                            forumTopMiuixBackdrop
                        },
                    )
                    }
                }
                var isFakeLoading by remember { mutableStateOf(false) }
                LaunchedEffect(isFakeLoading) {
                    if (isFakeLoading) {
                        delay(1000)
                        isFakeLoading = false
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                // Phase 115: Miuix pull-to-refresh, like the
                // rest of the app (was PullToRefreshLayout with
                // a custom text indicator; Miuix brings its own
                // spinner and state texts).
                // Phase 494: the refresh box wraps the pager,
                // the shared header overlay and the top bar
                // (with the tab plate in its bottomContent),
                // undoing the 115.1 pager-only nesting: the
                // header/plate drag forwarding (473) left
                // pull-down leftover with no refresh
                // connection ancestor and no gesture session,
                // so pulling from the header/plate area never
                // refreshed. Inside the box, the leftover
                // post-scroll reaches the stock connection
                // and the box's pointer session arms it, the
                // same as a list-origin pull into the inner
                // list boxes. The in-flow header push moves
                // pager + header together (the header's own
                // mirror term now only covers inner list
                // pulls); the top bar counter-offsets by the
                // same push to stay pinned, and the plate
                // mirror sums both pushes. The top recording
                // stays a sibling subtree the bar samples
                // from outside (366 self-sampling rule).
                // topPadding matches the inner boxes
                // (headerTopInset) so the indicator sits in
                // the blank the pull opens above the banner.
                HyperPullRefreshBox(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    isRefreshing = isFakeLoading,
                    topPadding = headerTopInset,
                    pullToRefreshState = forumOuterPullState,
                    onRefresh = {
                        if (currentPage >= 3) {
                            coroutineScope.emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                        } else {
                            coroutineScope.emitGlobalEvent(
                                ForumThreadListUiEvent.Refresh(
                                    currentPage == 2,
                                    getSortType(
                                        context,
                                        forumName
                                    ),
                                    isHot = currentPage == 1
                                )
                            )
                        }
                        isFakeLoading = true
                    }
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .miuixLayerBackdrop(forumTopMiuixBackdrop)
                ) {
                            if (forumInfo != null) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                LazyLoadHorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                    .nestedScroll(
                                        forumTopBarScrollBehavior
                                            .nestedScrollConnection
                                    )
                                    .miuixLayerBackdrop(forumMiuixBackdrop),
                                    key = { it },
                                    verticalAlignment = Alignment.Top,
                                    beyondViewportPageCount = 0,
                                    touchSlopMultiplier = 2.2f,
                                    userScrollEnabled = true,
                                ) { pageIndex ->
                                    when (pageIndex) {
                                        0, 1, 2 -> ForumThreadListPage(
                                            forumId = forumInfo!!.get { id },
                                            forumName = forumInfo!!.get { name },
                                            isGood = pageIndex == 2,
                                            isHot = pageIndex == 1,
                                            lazyListState = when (pageIndex) {
                                                0 -> latestListState
                                                1 -> hotListState
                                                else -> goodListState
                                            },
                                            // Phase 161/449: 66 =
                                            // 4 gap + 44 plate + 18
                                            // below it to the first
                                            // card (was 8 + 44 + 26
                                            // = 78; user asked the
                                            // plate's top/bottom
                                            // whitespace tightened).
                                            topPadding = headerTopInset + with(density) { headerHeight.toDp() } + 66.dp,
                                            // Phase 440/448: flat
                                            // refresh indicator in
                                            // the blank above the
                                            // header. Its height
                                            // grows exactly with
                                            // the header's pull
                                            // push (56dp x
                                            // visualProgress +
                                            // stretch, the 446
                                            // mirror), so offset
                                            // by the header's rest
                                            // top inset it fills
                                            // that blank and its
                                            // bottom meets the
                                            // banner top -- never
                                            // under the overlay
                                            // header. Phase 486:
                                            // the banner slot
                                            // always exists, so
                                            // inset is 0 and the
                                            // blank is the strip
                                            // above the banner.
                                            // Phase 454: card
                                            // style too -- the
                                            // indicator sits in
                                            // the blank above
                                            // the header
                                            // (inset = clearance
                                            // for card).
                                            refreshTopPadding =
                                                headerTopInset,
                                            pullToRefreshState = forumPullState,
                                            suppressPullIndicator =
                                                isFakeLoading,
                                        )
                                        else -> {
                                            val tabIndex = pageIndex - 3
                                            if (tabIndex < generalTabs.size) {
                                                val pageListState =
                                                    rememberLazyListState()
                                                LaunchedEffect(pageListState) {
                                                    generalListStates[pageIndex] =
                                                        pageListState
                                                    // Phase 447/454: a
                                                    // general tab first
                                                    // composing under a
                                                    // moved shared
                                                    // header aligns to
                                                    // it (Oolong's
                                                    // register align),
                                                    // both styles.
                                                    alignForumList(
                                                        pageListState,
                                                        headerHeldMoved
                                                            .roundToInt(),
                                                        (headerHeight +
                                                            with(density) {
                                                                forumTopClearance
                                                                    .toPx()
                                                            }).roundToInt(),
                                                    )
                                                }
                                                GeneralTabListPage(
                                                    lazyListState = pageListState,
                                                    forumId = forumInfo!!.get { id },
                                                    forumName = forumInfo!!.get { name },
                                                    navTabInfo = generalTabs[tabIndex],
                                                    viewModel = pageViewModel(key = "general_tab_$tabIndex"),
                                                    topPadding = headerTopInset + with(density) { headerHeight.toDp() } + 66.dp,
                                                    // Phase 440/448: see
                                                    // thread list above.
                                                    refreshTopPadding =
                                                        headerTopInset,
                                                    pullToRefreshState =
                                                        forumPullState,
                                                    suppressPullIndicator =
                                                        isFakeLoading,
                                                )
                                            }
                                        }
                                    }
                                }
                                // Phase 86: the bottom progressive blur
                                // edge is removed at the user's request.
                                }
                            }
                            // Phase 41.5/472: no morph; the flat
                            // header rides the collapse up and
                            // fades out, top-bar title fades in (563).
                            val fadeP = {
                                // Phase 447: fade over the
                                // header's full travel (inset
                                // + height), as in-list did.
                                val travelPx = headerHeight +
                                    with(density) {
                                        headerTopInset.toPx()
                                    }
                                if (travelPx > 0f) {
                                    (-collapseAnimValue / travelPx)
                                        .coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            }
                            // Phase 447/454: shared overlay
                            // header, same logic both
                            // styles. Placement reads the
                            // current list's item-0 geometry
                            // in the layout phase -- the
                            // pager is laid out earlier in
                            // this same Box, so this is the
                            // current frame's scroll, glued
                            // 1:1 with no snapshotFlow hop
                            // (Oolong's offset = clearance -
                            // moved). It also rides the pull
                            // push (446 mirror) so it stays
                            // glued while pulling. Card only
                            // differs in appearance below
                            // (padding, shadow, glass,
                            // radius).
                            Box(
                                modifier = Modifier
                                    .offset {
                                        // Phase 447/454: both
                                        // styles read item-0
                                        // geometry in placement
                                        // and ride the pull
                                        // push (446 mirror).
                                        val clearancePx =
                                            with(density) {
                                                forumTopClearance
                                                    .toPx()
                                            }
                                        val awayPx =
                                            headerHeight + clearancePx
                                        val movedPx =
                                            (forumListScrolledPx(
                                                currentListState
                                            )?.toFloat()
                                                ?: headerHeldMoved)
                                                .coerceIn(0f, awayPx)
                                        val pullPushPx =
                                            with(density) {
                                                56.dp.toPx() *
                                                    forumPullState
                                                        .visualProgress
                                            } + maxOf(
                                                0f,
                                                forumPullState
                                                    .dragOffset -
                                                    forumWindowHeightPx /
                                                    24f,
                                            )
                                        IntOffset(
                                            x = 0,
                                            y = (with(density) {
                                                headerTopInset.toPx()
                                            } - movedPx + pullPushPx)
                                                .roundToInt(),
                                        )
                                    }
                                    .fillMaxWidth()
                                    // Phase 473: vertical drags
                                    // on the header scroll the
                                    // current list (forwarding
                                    // state above); taps still
                                    // reach the sign-in button
                                    // and info row inside.
                                    .scrollable(
                                        forumHeaderScrollable,
                                        Orientation.Vertical,
                                        reverseDirection = true,
                                    )
                                    .graphicsLayer {
                                        alpha = (1f - fadeP())
                                            .coerceIn(0f, 1f)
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
                                    forumInfo?.let { holder ->
                                        ForumHeader(
                                            forumInfoImmutableHolder = holder,
                                            onOpenForumInfo = {
                                                navigator.navigate(
                                                    ForumDetailPageDestination(
                                                        forumId = holder.get { this.id })
                                                )
                                            },
                                            onBtnClick = {
                                                val (forum) = holder
                                                when {
                                                    forum.is_like != 1 -> viewModel.send(
                                                        ForumUiIntent.Like(
                                                            forum.id,
                                                            forum.name,
                                                            tbs ?: account!!.tbs
                                                        )
                                                    )
                            
                                                    forum.sign_in_info?.user_info?.is_sign_in != 1 -> {
                                                        viewModel.send(
                                                            ForumUiIntent.SignIn(
                                                                forum.id,
                                                                forum.name,
                                                                tbs ?: account!!.tbs
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            headImageUrl = headImageUrl,
                                            headImageResolved = headImageResolved,
                                            headThemeColorArgb = headThemeColorArgb,
                                            bannerTopExtension = forumTopClearance,
                                        )
                                    }
                                }
                            }
                    }
                    // Phase 400: stock Miuix GlassTopAppBar +
                    // GlassIconButton (373 wrapper), replacing
                    // the hand-rolled floating row and the
                    // self-drawn ProgressiveBlurEdge band. The
                    // bar is a sibling of the recorded content
                    // box above and samples forumTopMiuixBackdrop
                    // from outside the recording subtree; the
                    // dual recording layers are untouched and
                    // nothing here records, so no self-sampling.
                    // Phase 563/564: no name capsule, and
                    // not the stock centred title either
                    // (563) -- the user wants the name back
                    // at its original spot beside the back
                    // button, left-aligned, as bare text.
                    // rc06 GlassTopAppBar has no title
                    // alignment parameter (the compact title
                    // is hardcoded centred), so the name
                    // rides the leading slot next to the
                    // back button and the stock title stays
                    // empty; it fades in on the capsule's
                    // old collapse curve as the header
                    // collapses. Not clickable; forum
                    // detail stays on the header info tap.
                    // Material /
                    // progressive band float in once the header
                    // starts collapsing (isContentScrolled),
                    // instead of the old always-glass buttons
                    // with a continuously faded band.
                    // Performance mode: the wrapper drops the
                    // backdrop, band and shadow for the solid
                    // fill, as on the 373 pages.
                    val forumNavigator = LocalNavigator.current
                    val forumDensity = LocalDensity.current
                    val collapseProgress = {
                        val travelPx = headerHeight +
                            with(forumDensity) {
                                headerTopInset.toPx()
                            }
                        if (travelPx > 0f) {
                            (-collapseAnimValue / travelPx)
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    }
                    val isTopBarScrolled by remember {
                        derivedStateOf { collapseProgress() > 0.01f }
                    }
                    // Phase 430: before the button material
                    // floats in, the top-bar icons sit bare
                    // over the banner (flat style extends it
                    // under the bar), so tint them black or
                    // white by the banner's top luminance;
                    // once scrolled (material in) they return
                    // to the theme colour. Card style never
                    // overlaps the banner before the material
                    // (the card starts below the clearance),
                    // so it keeps the theme colour throughout.
                    // The status-bar icons follow the same
                    // rule; the theme style is restored when
                    // not adapting and on dispose, since the
                    // activity root only reapplies it on its
                    // own recomposition.
                    val headTopLuminance =
                        rememberHeadImageTopLuminance(
                            headImageUrl
                        )
                    // Phase 486: over the restored
                    // avatar-colour gradient the icons
                    // adapt by the gradient start colour's
                    // luminance (same 461 blend as the
                    // banner, no top scrim to discount --
                    // 475); while unresolved / on failure
                    // the neutral placeholder's luminance
                    // stands in. The extraction is cached
                    // per URL, shared with the banner.
                    // Head image: 0.88 discounts the
                    // phase-422 top scrim over the
                    // icon/status zone.
                    val avatarGradientForIcons =
                        rememberImageGradientColors(
                            if (headImageUrl.isNullOrBlank() &&
                                headImageResolved &&
                                headThemeColorArgb == null
                            ) {
                                forumInfo?.get { avatar }
                            } else {
                                null
                            }
                        )
                    // Phase 534: banner start colour for
                    // icon luminance -- official theme_color
                    // when present, else the Palette start.
                    val bannerStartColor =
                        headThemeColorArgb?.let { Color(it) }
                            ?: avatarGradientForIcons?.first
                    val bannerTopLuminance: Float? =
                        if (!headImageUrl.isNullOrBlank()) {
                            headTopLuminance?.times(0.88f)
                        } else {
                            bannerStartColor?.let {
                                lerp(
                                    it,
                                    MiuixTheme.colorScheme.background,
                                    if (ExtendedTheme.colors.isNightMode) {
                                        0.25f
                                    } else {
                                        // Phase 488/497 light blend.
                                        0.7f
                                    },
                                ).luminance()
                            } ?: MiuixTheme.colorScheme
                                .surfaceContainer.luminance()
                        }
                    val adaptTopBarIcons =
                        bannerTopLuminance != null && !isTopBarScrolled
                    val bannerIsLight =
                        (bannerTopLuminance ?: 0f) > 0.22f
                    // Phase 526: once the material is in,
                    // the icons take this (seeded)
                    // subtree's text colour again.
                    val topBarIconTint by animateColorAsState(
                        targetValue = if (adaptTopBarIcons) {
                            if (bannerIsLight) Color.Black
                            else Color.White
                        } else {
                            glassContentColor()
                        },
                        animationSpec = tween(300),
                        label = "forumTopBarIconTint",
                    )
                    val systemUIBarsTweaker =
                        rememberSystemUIBarsTweaker()
                    SideEffect {
                        systemUIBarsTweaker.tweakStatusBarStyle(
                            SystemBarStyle(
                                color = Color.Transparent,
                                darkIcons = if (adaptTopBarIcons) {
                                    bannerIsLight
                                } else {
                                    ThemeUtil.isStatusBarFontDark()
                                },
                            )
                        )
                    }
                    DisposableEffect(systemUIBarsTweaker) {
                        onDispose {
                            systemUIBarsTweaker.tweakStatusBarStyle(
                                SystemBarStyle(
                                    color = Color.Transparent,
                                    darkIcons =
                                        ThemeUtil.isStatusBarFontDark(),
                                )
                            )
                        }
                    }
                    // Phase 527: the top bar (buttons,
                    // title and the tab plate in
                    // bottomContent) follows the
                    // head-image seed (462/526); only
                    // the progressive band's scrim veil
                    // is neutral -- the app theme's
                    // background from before the seed
                    // override, at the stock scrim
                    // alpha, like the seed-off page.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                    ) {
                    GlassCollapsingTopBar(
                        backdrop = forumTopMiuixBackdrop,
                        // Phase 564: stock title empty --
                        // the name is bare text in the
                        // leading slot (see above).
                        title = "",
                        scrollBehavior = forumTopBarScrollBehavior,
                        onBack = null,
                        expandable = false,
                        isContentScrolled = isTopBarScrolled,
                        // Phase 527: neutral veil.
                        bandScrimColor =
                            LocalAmbientBackground.current,
                        // Phase 494: counter the outer
                        // refresh box's in-flow push so the
                        // bar stays pinned while the content
                        // (and the plate, via its mirror)
                        // rides the pull.
                        modifier = Modifier
                            .offset {
                                val outerPushPx =
                                    with(forumDensity) {
                                        56.dp.toPx() *
                                            forumOuterPullState
                                                .visualProgress
                                    } + maxOf(
                                        0f,
                                        forumOuterPullState
                                            .dragOffset -
                                            forumWindowHeightPx /
                                            24f,
                                    )
                                IntOffset(
                                    x = 0,
                                    y = -outerPushPx.roundToInt(),
                                )
                            },
                        // Phase 564: back button + bare
                        // forum name at the capsule's old
                        // spot (custom slot kept for the
                        // 430 banner-luminance tint; the
                        // wrapper's onBack would fix the
                        // tint to the theme colour). The
                        // name takes the stock compact
                        // title's type (title3 size,
                        // Medium, rc06 TopAppBar) and the
                        // capsule's 180dp width cap with
                        // ellipsis, fading in draw-phase
                        // on the old 35%-to-pin curve; it
                        // stays composed at alpha 0 so the
                        // row never jumps.
                        leading = {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                GlassTopBarIconButton(
                                    onClick = {
                                        forumNavigator.navigateUp()
                                    },
                                    icon = AppIcons.ArrowBackIcon,
                                    tint = topBarIconTint,
                                    contentDescription =
                                        stringResource(
                                            id = R.string
                                                .button_back
                                        ),
                                )
                                Spacer(
                                    modifier =
                                        Modifier.width(8.dp)
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string
                                            .title_forum,
                                        forumName
                                    ),
                                    color = topBarIconTint,
                                    fontSize = MiuixTheme
                                        .textStyles.title3
                                        .fontSize,
                                    fontWeight =
                                        FontWeight.Medium,
                                    maxLines = 1,
                                    overflow =
                                        TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 180.dp)
                                        .graphicsLayer {
                                            alpha = ((collapseProgress() - 0.35f) / 0.65f)
                                                .coerceIn(0f, 1f)
                                        },
                                )
                            }
                        },
                        // Phase 444: the tab plate lives in
                        // the stock bar's bottomContent (the
                        // Oolong pinnedContent arrangement the
                        // user asked for), instead of a
                        // floating overlay sibling. Its
                        // natural slot sits at the clearance
                        // (status bar + 52dp collapsed row +
                        // 4dp bottom padding = status + 56dp),
                        // which is exactly the pinned stop
                        // minus the 4dp gap (449), so placement only
                        // pushes it down to under the forum
                        // info until scrolling pins it there.
                        // The slot reports zero height: the
                        // plate must not grow the bar, or the
                        // progressive band and the bar's tap
                        // area would stretch 52dp over the
                        // header while the plate is pushed
                        // down (the offset cancelling the
                        // bottomContent height participation).
                        // Placement reads the list geometry in
                        // the layout phase -- the pager is
                        // laid out earlier in this same Box,
                        // so the plate is glued to the header
                        // bottom with no snapshotFlow hop
                        // (439). True glass is untouched: the
                        // plate still samples the outer
                        // recording from outside its subtree,
                        // in both styles; only performance
                        // mode takes the solid fill.
                        bottomContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            constraints.copy(minHeight = 0)
                                        )
                                        layout(placeable.width, 0) {
                                            placeable.placeRelative(0, 0)
                                        }
                                    },
                            ) {
                                // Placement-phase offset (439):
                                // reading the geometry here
                                // relayouts only this offset,
                                // never remeasures the plate.
                                Box(
                                    modifier = Modifier.offset {
                                        val clearancePx = with(forumDensity) {
                                            forumTopClearance.toPx()
                                        }
                                        // Phase 449: gap above
                                        // the plate 8 -> 4dp.
                                        val gapPx = with(forumDensity) {
                                            4.dp.toPx()
                                        }
                                        // Phase 445/446: mirror the
                                        // actual stock content push
                                        // so the plate follows the
                                        // pull: stock header
                                        // (56dp * visualProgress,
                                        // plus the stretch extra
                                        // past the threshold, which
                                        // visualProgress alone
                                        // saturates before). The
                                        // 443 reserve term is gone
                                        // with the reserve itself
                                        // (446, back to 442 feel).
                                        // Reading dragOffset (a
                                        // plain snapshot state)
                                        // here also guarantees
                                        // this placement reruns
                                        // every pull frame.
                                        // Phase 494: sum both
                                        // pushes -- inner list
                                        // pull or outer
                                        // header/plate pull,
                                        // never both at once.
                                        val pullVisual =
                                            forumPullState.visualProgress +
                                                forumOuterPullState
                                                    .visualProgress
                                        val pullDragPx =
                                            forumPullState.dragOffset +
                                                forumOuterPullState
                                                    .dragOffset
                                        val refreshPushPx =
                                            with(forumDensity) {
                                                56.dp.toPx() * pullVisual
                                            } + maxOf(
                                                0f,
                                                pullDragPx -
                                                    forumWindowHeightPx /
                                                    24f,
                                            )
                                        // Phase 447/454: plate
                                        // under the shared
                                        // header's bottom, read
                                        // in placement from
                                        // item-0 geometry (same
                                        // moved as the header
                                        // offset), both styles.
                                        val awayPx =
                                            headerHeight + clearancePx
                                        val movedPx =
                                            (forumListScrolledPx(
                                                currentListState
                                            )?.toFloat()
                                                ?: headerHeldMoved)
                                                .coerceIn(0f, awayPx)
                                        val targetYPx = maxOf(
                                            with(forumDensity) {
                                                headerTopInset.toPx()
                                            } + headerHeight -
                                                movedPx,
                                            clearancePx,
                                        ) + gapPx + refreshPushPx
                                        IntOffset(
                                            x = 0,
                                            y = (targetYPx - clearancePx)
                                                .roundToInt(),
                                        )
                                    }
                                    // Phase 473: vertical drags
                                    // on the plate scroll the
                                    // current list too; the
                                    // row's own horizontal
                                    // scroll and the pills'
                                    // taps keep their axes.
                                    .scrollable(
                                        forumPlateScrollable,
                                        Orientation.Vertical,
                                        reverseDirection = true,
                                    ),
                                ) {
                                    ForumTabPlate()
                                }
                            }
                        },
                        trailing = {
                            val overlayForumId = forumInfo?.get { id }
                            if (overlayForumId != null) {
                                // Phase 464: seed for the
                                // thread page theme.
                                val seedArgb =
                                    LocalForumSeedColorArgb.current
                                var lastSearchClickTime by remember {
                                    mutableLongStateOf(0L)
                                }
                                GlassTopBarIconButton(
                                    onClick = {
                                        val currentTime =
                                            System.currentTimeMillis()
                                        if (currentTime - lastSearchClickTime >= 500L) {
                                            forumNavigator.navigate(
                                                ForumSearchPostPageDestination(
                                                    forumName,
                                                    overlayForumId,
                                                    forumSeedColor = seedArgb
                                                )
                                            )
                                        }
                                        lastSearchClickTime = currentTime
                                    },
                                    icon = AppIcons.SearchIcon,
                                        tint = topBarIconTint,
                                    contentDescription = stringResource(
                                        id = R.string.btn_search_in_forum
                                    ),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Phase 286: chatroom entry
                                // between search and the more
                                // menu.
                                GlassTopBarIconButton(
                                    onClick = {
                                        forumNavigator.navigate(
                                            ChatroomListPageDestination(
                                                overlayForumId,
                                                forumName,
                                            )
                                        )
                                    },
                                    icon = AppIcons.ChatBubbleIcon,
                                        tint = topBarIconTint,
                                    contentDescription = "群聊",
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            val morphController =
                                LocalTeakMorphMenu.current
                            val shareText =
                                stringResource(id = R.string.title_share)
                            val sendToDesktopText = stringResource(
                                id = R.string.title_send_to_desktop
                            )
                            val unfollowText =
                                stringResource(id = R.string.title_unfollow)
                            TeakMorphMenuAnchor(
                                state = forumMorphState,
                                cornerRadius = 22.dp,
                                autoOpen = false,
                                onClick = {
                                    morphController?.show(
                                        state = forumMorphState,
                                        items = listOf(
                                            TeakMorphMenuItem(text = shareText) {
                                                shareForum(context, forumName)
                                            },
                                            TeakMorphMenuItem(text = sendToDesktopText) {
                                                if (forumInfo != null) {
                                                    val (forum) = forumInfo!!
                                                    coroutineScope.launch {
                                                        sendToDesktop(
                                                            context,
                                                            forum,
                                                            onSuccess = {
                                                                coroutineScope.launch {
                                                                    AppToast.showSnackbar(
                                                                        message = context.getString(
                                                                            R.string.toast_send_to_desktop_success
                                                                        )
                                                                    )
                                                                }
                                                            },
                                                            onFailure = {
                                                                coroutineScope.launch {
                                                                    AppToast.showSnackbar(
                                                                        message = context.getString(
                                                                            R.string.toast_send_to_desktop_failed,
                                                                            it
                                                                        )
                                                                    )
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                            },
                                            TeakMorphMenuItem(text = unfollowText) {
                                                unlikeDialogState.show()
                                            },
                                        ),
                                        onDismiss = {},
                                    )
                                },
                            ) { openMenu ->
                                GlassTopBarIconButton(
                                    onClick = openMenu,
                                    icon = AppIcons.MoreVertIcon,
                                    tint = topBarIconTint,
                                    contentDescription = stringResource(
                                        id = R.string.btn_more
                                    ),
                                )
                            }
                        },
                    )
                    }
                }
                }
                    // Phase 61: the morph menu host lives at the
                    // activity root now (BaseComposeActivity); this
                    // page only publishes its backdrop and anchors.
                    // Phase 531: the new-thread composer overlay
                    // (156) is gone -- 发帖 navigates to the
                    // standalone ReplyPage destination.
                }
            }
        }
    }
    }
}

/**
 * Phase 402: fork of Miuix GlassScrollableTabRow (0.9.5-rc06,
 * Apache-2.0) with one change — tabs in [dropdownIndices] show a
 * trailing CallOutMenu icon, since the original only takes text
 * labels. Defaults, material, colours and the shadow-padding
 * layout trick are the original's; surfaceAlpha is fixed at 1
 * (the only call site never drove it).
 *
 * Phase 616: the row follows the selection as a whole -- when
 * a pager swipe (or a tap) lands on a tab whose pill sits
 * off-screen in the row, the row animates its own scroll just
 * far enough to bring the selected pill fully into view (with
 * a small margin), so the user can see which tab they landed
 * on; a pill already fully visible does not move the row, and
 * manual row scrolling is untouched (the follow only runs on
 * selection/geometry changes, and a finger drag cancels the
 * animation). This replaces 610's freeze, which pinned the
 * offset during swipes and left the selected pill off-screen.
 * The pills still take no focus, so the focus group's
 * bring-into-view cannot fight the explicit scroll.
 */
@Composable
private fun ForumGlassTabRow(
    tabs: List<String>,
    dropdownIndices: Set<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    morphStateFor: (Int) -> TeakMorphMenuState?,
    backdrop: MiuixLayerBackdrop?,
) {
    if (tabs.isEmpty()) return
    val height = 44.dp
    val tabGap = 8.dp
    val minTabWidth = 64.dp
    val index = selectedIndex.coerceIn(0, tabs.lastIndex)
    val shape = GlassTabRowDefaults.shape(height)
    val stroke = GlassTabRowDefaults.stroke()
    val material = GlassTabRowDefaults.material()
    val colors = GlassTabRowDefaults.primaryColors(
        selectedContainerColor = ExtendedTheme.colors.primary,
    )
    val rampState = animateFloatAsState(
        targetValue = if (backdrop != null) 1f else 0f,
        animationSpec = tween(450, easing = LinearEasing),
        label = "forumGlassTabRamp",
    )
    val showGlass = backdrop != null && rampState.value > 0.001f
    val shadow = GlassShadows.Float
    val horizontalShadowPadding =
        ((shadow.radius + kotlin.math.abs(shadow.offsetX)) /
            MiuixGlassDefaults.SourceDensity).dp
    val verticalShadowPadding = 20.dp

    // Phase 616: follow the selected pill. Pill widths are
    // measured per position (onSizeChanged below); the
    // selected pill's content offset is the shadow padding
    // plus the widths/gaps before it. Reading the map here
    // subscribes this composition, so the effect re-runs when
    // measurement lands or the tab list grows.
    val tabScrollState = rememberScrollState()
    val tabWidthsPx = remember { mutableStateMapOf<Int, Int>() }
    var tabViewportWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val tabGapPx = with(density) { tabGap.roundToPx() }
    val shadowPaddingPx =
        with(density) { horizontalShadowPadding.roundToPx() }
    val followMarginPx = with(density) { 16.dp.roundToPx() }
    val selectedWidthPx = tabWidthsPx[index]
    var selectedLeftPx: Int? = shadowPaddingPx
    for (position in 0 until index) {
        val width = tabWidthsPx[position]
        if (width == null) {
            selectedLeftPx = null
            break
        }
        selectedLeftPx = (selectedLeftPx ?: 0) + width + tabGapPx
    }
    LaunchedEffect(
        index,
        tabViewportWidthPx,
        selectedLeftPx,
        selectedWidthPx,
    ) {
        val left = selectedLeftPx ?: return@LaunchedEffect
        val width = selectedWidthPx ?: return@LaunchedEffect
        if (tabViewportWidthPx <= 0) return@LaunchedEffect
        if (tabScrollState.maxValue == Int.MAX_VALUE) {
            return@LaunchedEffect
        }
        val right = left + width
        // The shadow-padding layout trick shifts the row by
        // -shadowPaddingPx inside the reported viewport, so
        // the visible content window starts that far into
        // the scroll range.
        val visibleLeft = tabScrollState.value + shadowPaddingPx
        val visibleRight = visibleLeft + tabViewportWidthPx
        val target = when {
            left - followMarginPx < visibleLeft ->
                left - followMarginPx - shadowPaddingPx
            right + followMarginPx > visibleRight ->
                right + followMarginPx - tabViewportWidthPx -
                    shadowPaddingPx
            else -> tabScrollState.value
        }.coerceIn(0, tabScrollState.maxValue)
        if (target != tabScrollState.value) {
            tabScrollState.animateScrollTo(
                target,
                animationSpec = tween(
                    durationMillis = 250,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }

    // Expand the scroll clip around the reported bounds so the
    // shadow padding doesn't inset the tabs (original trick).
    Box(
        modifier = Modifier
            // Phase 616: reported width = the visible
            // viewport the follow math above works in.
            .onSizeChanged { tabViewportWidthPx = it.width }
            .layout { measurable, constraints ->
            val horizontalPx = horizontalShadowPadding.roundToPx()
            val verticalPx = verticalShadowPadding.roundToPx()
            val placeable = measurable.measure(
                constraints.copy(minHeight = 0)
                    .offset(horizontal = horizontalPx * 2, vertical = verticalPx * 2),
            )
            val layoutWidth = (placeable.width - horizontalPx * 2).coerceAtLeast(0)
            val layoutHeight = (placeable.height - verticalPx * 2).coerceAtLeast(0)
            layout(layoutWidth, layoutHeight) {
                placeable.placeRelative(-horizontalPx, -verticalPx)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(tabScrollState)
                .padding(
                    horizontal = horizontalShadowPadding,
                    vertical = verticalShadowPadding,
                )
                .height(height)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(tabGap),
        ) {
            tabs.forEachIndexed { position, label ->
                key(label) {
                    val selected = position == index
                    val hasDropdown = position in dropdownIndices
                    val interactionSource = remember { MutableInteractionSource() }
                    val edgeBrushCache = remember { ShaderBrushCache() }
                    val target = animateColorAsState(
                        targetValue = if (selected) {
                            colors.selectedContainerColor
                        } else {
                            colors.containerColor
                        },
                        animationSpec = GlassMotion.navContent(),
                        label = "forumGlassTabContainer",
                    )
                    val contentColorState = animateColorAsState(
                        targetValue = if (selected) {
                            colors.selectedContentColor
                        } else {
                            colors.contentColor
                        },
                        animationSpec = GlassMotion.navContent(),
                        label = "forumGlassTabContent",
                    )
                    val contentColorProducer =
                        remember { ColorProducer { contentColorState.value } }
                    val rim = animateFloatAsState(
                        targetValue = if (selected) {
                            0f
                        } else {
                            colors.restingStrokeAlpha
                        },
                        animationSpec = GlassMotion.navContentFloat(),
                        label = "forumGlassTabRim",
                    )

                    fun containerColor(): Color {
                        val settled = target.value
                        return if (selected) {
                            settled
                        } else {
                            lerp(
                                colors.restingContainerColor,
                                settled,
                                if (backdrop != null) rampState.value else 0f,
                            )
                        }
                    }

                    val morphState = morphStateFor(position)
                    // Phase 419: register the pill's label as the
                    // morph anchor copy so it dissolves back in
                    // while the panel collapses into the pill
                    // (414 had no copy: empty endpoint, then the
                    // pill popped back at the end).
                    if (morphState != null) {
                        val copyLabel = label
                        val copyColor = contentColorState.value
                        val pillCopy = remember(copyLabel, copyColor) {
                            @Composable {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = copyLabel,
                                            color = copyColor,
                                            style = MiuixTheme
                                                .textStyles.subtitle,
                                            maxLines = 1,
                                            overflow =
                                                TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector =
                                                AppIcons.CallOutMenuIcon,
                                            contentDescription = null,
                                            tint = copyColor,
                                            modifier = Modifier.size(
                                                width = 10.dp,
                                                height = 18.dp,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                        SideEffect {
                            morphState.registerTriggerContent(pillCopy)
                        }
                    }
                    Box(
                        modifier = Modifier
                            // Phase 610/616: no focus on
                            // the pills -- the focus group's
                            // bring-into-view must not fight
                            // the explicit follow scroll
                            // above. Semantics (selected/
                            // role/onClick) stay.
                            .focusProperties { canFocus = false }
                            // Phase 616: measured width
                            // feeds the follow math.
                            .onSizeChanged {
                                tabWidthsPx[position] = it.width
                            }
                            .fillMaxHeight()
                            .widthIn(min = minTabWidth)
                            .then(
                                if (morphState != null) {
                                    Modifier.glassPopupAnchor(
                                        morphState.anchor,
                                        cornerRadius = height / 2,
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .glassShadow(
                                shape,
                                shadow,
                                if (backdrop != null) rampState.value else 1f,
                            )
                            .clip(shape)
                            .drawBehind {
                                if (!selected) {
                                    drawRect(colors.restingContainerColor)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (backdrop != null) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        alpha = if (showGlass) rampState.value else 0f
                                    }
                                    .glass(
                                        backdrop = backdrop,
                                        shape = shape,
                                        material = material,
                                        stroke = stroke,
                                        enabled = showGlass,
                                        shading = false,
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = minTabWidth)
                                .drawBehind {
                                    val settled = target.value
                                    val currentRamp =
                                        if (backdrop != null) rampState.value else 0f
                                    if (selected) {
                                        drawRect(settled)
                                    } else if (settled.alpha > 0f) {
                                        val fillAlpha =
                                            if (settled != colors.containerColor) {
                                                1f
                                            } else {
                                                currentRamp
                                            }
                                        if (fillAlpha > 0f) {
                                            drawRect(
                                                settled.copy(
                                                    alpha = settled.alpha * fillAlpha,
                                                ),
                                            )
                                        }
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    val currentRamp =
                                        if (backdrop != null) rampState.value else 0f
                                    val restingRim =
                                        (1f - currentRamp) * rim.value
                                    if (restingRim > 0.001f) {
                                        drawGlassEdge(
                                            shape,
                                            stroke,
                                            MiuixGlassDefaults.Style,
                                            containerColor(),
                                            restingRim,
                                            brushCache = edgeBrushCache,
                                        )
                                    }
                                }
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelect(position) },
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = remember { MiuixIndication() },
                                )
                                .padding(
                                    start = GlassTabRowDefaults.TabPaddingHorizontal,
                                    end = if (hasDropdown) {
                                        10.dp
                                    } else {
                                        GlassTabRowDefaults.TabPaddingHorizontal
                                    },
                                    top = GlassTabRowDefaults.TabPaddingVertical,
                                    bottom = GlassTabRowDefaults.TabPaddingVertical,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Reserve the selected (subtitle) width
                            // so pills don't resize on selection,
                            // as the original does.
                            if (!selected) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.alpha(0f),
                                ) {
                                    Text(
                                        text = label,
                                        style = MiuixTheme.textStyles.subtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (hasDropdown) {
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector = AppIcons.CallOutMenuIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(width = 10.dp, height = 18.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    color = contentColorProducer,
                                    style = if (selected) {
                                        MiuixTheme.textStyles.subtitle
                                    } else {
                                        MiuixTheme.textStyles.body2
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (hasDropdown) {
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = AppIcons.CallOutMenuIcon,
                                        contentDescription = null,
                                        tint = contentColorState.value,
                                        modifier = Modifier.size(width = 10.dp, height = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoadingPlaceholder(
    forumName: String
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    // Phase 471/472/486: flat skeleton (banner
    // placeholder, tiled info, bare tab capsules);
    // card skeleton deleted with card style.
    val topClearance =
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
            56.dp

    Box(modifier = Modifier.fillMaxSize()) {
        // Phase 486: skeleton mirrors the loaded page
        // again -- the banner slot always exists there
        // (head image or avatar gradient), so the
        // placeholder banner is back at the same size
        // (150dp + top clearance extension, 422/461)
        // and the info rides up over its faded bottom
        // by the same 28dp (426); loading no longer
        // shifts the info in either direction.
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp + topClearance)
            ) {
                // Breathing neutral placeholder with the
                // gradient banner's DstIn fade (475/476/
                // 487; 488: 88dp in light, 64dp in dark,
                // midAlpha 0.85 both);
                // bottomFadingEdge precedes placeholder
                // so the fill sits inside the erased
                // offscreen layer.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .bottomFadingEdge(
                            height = if (ExtendedTheme.colors.isNightMode) {
                                64.dp
                            } else {
                                88.dp
                            },
                            midAlpha = 0.85f,
                        )
                        .placeholder(
                            visible = true,
                            color = MiuixTheme.colorScheme.surfaceContainer,
                            highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                            shape = RoundedCornerShape(0.dp),
                        )
                )
                // Phase 521: no top scrim on the skeleton
                // (the 422 head-image scrim kept in 476 read
                // as a dark band over the neutral banner);
                // the top-bar icons use the text colour and
                // stay legible on the placeholder.
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .offset(y = (-28).dp)
                    .layout { measurable, constraints ->
                        val placeable =
                            measurable.measure(constraints)
                        val overlapPx = 28.dp.roundToPx()
                        layout(
                            placeable.width,
                            (placeable.height - overlapPx)
                                .coerceAtLeast(0),
                        ) {
                            placeable.placeRelative(0, 0)
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarPlaceholder(size = 72.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Phase 521: name as a neutral block,
                        // no readable text on the skeleton.
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .height(24.dp)
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.surfaceContainer,
                                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                    shape = RoundedCornerShape(4.dp),
                                )
                        )
                        // Level bar (423: under the name).
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(100))
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.surfaceContainer,
                                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                    shape = RoundedCornerShape(100),
                                )
                        )
                        Box(
                            modifier = Modifier
                                .width(96.dp)
                                .height(11.dp)
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.surfaceContainer,
                                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                    shape = RoundedCornerShape(4.dp),
                                )
                        )
                        // Slogan line.
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .height(14.dp)
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.surfaceContainer,
                                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                    shape = RoundedCornerShape(4.dp),
                                )
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Phase 521: count + label both neutral
                    // blocks, no readable text.
                    repeat(2) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(22.dp)
                                    .placeholder(
                                        visible = true,
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                        shape = RoundedCornerShape(4.dp),
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(11.dp)
                                    .placeholder(
                                        visible = true,
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                        shape = RoundedCornerShape(4.dp),
                                    )
                            )
                        }
                    }
                    if (LocalAccount.current != null) {
                        Spacer(modifier = Modifier.weight(1f))
                        // Sign-in pill after the counts
                        // (426/429/432: min width 152dp).
                        // Phase 521: neutral breathing block
                        // like every other skeleton piece --
                        // 479's static primary pill with its
                        // label was the loudest thing on the
                        // loading page; the breathing card
                        // highlight over neutral surface is
                        // the same pulse as the blocks above,
                        // not the flicker 479 fixed.
                        Box(
                            modifier = Modifier
                                .widthIn(min = 152.dp)
                                .height(44.dp)
                                .placeholder(
                                    visible = true,
                                    color = MiuixTheme.colorScheme.surfaceContainer,
                                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                    shape = RoundedCornerShape(100),
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            Spacer(modifier = Modifier.height(4.dp)) // Phase 449: plate top gap
            // Bare tab capsules (44dp, 8dp gap, min
            // width 64dp -- ForumGlassTabRow geometry),
            // no glass plate around them in flat style.
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Phase 521: all capsules neutral blocks --
                // no selected primary, no labels. 64dp is
                // the loaded capsules' min width (two
                // glyphs + 14dp padding each side).
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .width(64.dp)
                            .placeholder(
                                visible = true,
                                color = MiuixTheme.colorScheme.surfaceContainer,
                                highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                                shape = RoundedCornerShape(percent = 50),
                            )
                    )
                }
            }
            // 18dp below the capsules to the first card
            // (449), minus the card skeleton's own 5dp
            // vertical margin.
            Spacer(modifier = Modifier.height(13.dp))
            repeat(4) {
                FeedCardPlaceholder()
            }
        }
        // Phase 400: mirror the loaded page's stock bar; no
        // backdrop yet, so the buttons use the solid fill and
        // the material is pinned shown.
        // Phase 526: seeded, like the loaded bar.
        Box(modifier = Modifier.align(Alignment.TopCenter)) {
        GlassCollapsingTopBar(
            backdrop = null,
            title = "",
            onBack = { navigator.navigateUp() },
            expandable = false,
            // Phase 471/486: no material at rest, same
            // as the loaded page before scrolling; the
            // bare buttons sit over the banner
            // placeholder.
            alwaysShowMaterial = false,
            isContentScrolled = false,
            trailing = {
            val placeholderMenuState = rememberMenuState()
            ClickMenu(
                menuContent = {
                    DropdownImpl(
                        text = stringResource(id = R.string.title_share),
                        optionSize = 1,
                        isSelected = false,
                        index = 0,
                        dropdownColors = DropdownDefaults.dropdownColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = Color.Transparent,
                        ),
                        onSelectedIndexChange = {
                            shareForum(context, forumName)
                            dismiss()
                        }
                    )
                },
                menuState = placeholderMenuState,
                triggerShape = CircleShape,
            ) {
                ForumGlassCircle(backdrop = null, size = 44.dp) {
                    Icon(
                        imageVector = AppIcons.MoreVertIcon,
                        contentDescription = stringResource(id = R.string.btn_more),
                        tint = glassContentColor(),
                    )
                }
            }
            },
        )
        }
    }
}

@Composable
private fun BackNavigationIconPlaceholder() {
    MiuixIconButton(
        onClick = {},
        enabled = false,
        modifier = Modifier.alpha(0f),
        minWidth = 48.dp,
        minHeight = 48.dp
    ) {
        Icon(
            imageVector = AppIcons.ArrowBackIcon,
            contentDescription = null
        )
    }
}

// Phase 39: 40dp glass circle (visual only) and its clickable
// variant with the HyperOS press-scale, mirroring the home page's
// glass top-bar buttons but recording the forum backdrop.
@Composable
private fun ForumGlassCircle(
    backdrop: MiuixLayerBackdrop?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassTint = glassTintColor(GlassDefaults.GlassTintAlpha)
    val lensHeightPx = with(LocalDensity.current) { 16.dp.toPx() }
    val lensAmountPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, G2Capsule)
            .clip(G2Capsule)
            .then(
                if (backdrop != null) {
                    // Phase 116: the recipe (was Kyant).
                    Modifier.miuixRecipeGlass(
                        backdrop = backdrop,
                        shape = G2Capsule,
                    )
                } else {
                    Modifier.background(glassTintColor(GlassDefaults.GlassTintAlphaStrong))
                }
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun ForumGlassButton(
    backdrop: MiuixLayerBackdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "forumGlassButtonScale"
    )
    val haptic = LocalHapticFeedback.current
    ForumGlassCircle(
        backdrop = backdrop,
        size = size,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        content = content,
    )
}

@Composable
private fun ForumToolbar(
    forumName: String,
    showTitle: Boolean,
    menuContent: @Composable (MenuScope.() -> Unit)? = null,
    forumId: Long? = null,
) {
    val navigator = LocalNavigator.current
    // HyperOS 4 shell (phase 8): Miuix small top bar; the title appears
    // once the header card has scrolled away (showTitle), as before.
    MiuixSmallTopAppBar(
        color = Color.Transparent,
        title = if (showTitle) {
            stringResource(id = R.string.title_forum, forumName)
        } else {
            ""
        },
        navigationIcon = {
            BackNavigationIcon(onBackPressed = {
                val navigateUp =
                    navigator.navigateUp()
            })
        },
        actions = {
            if (forumId != null) {
                // Phase 464: seed for the thread page theme.
                val seedArgb = LocalForumSeedColorArgb.current
                var lastClickTime by remember { mutableLongStateOf(0L) }
                MiuixIconButton(
                    onClick = {
                        val currentTime = System.currentTimeMillis()
                        val delayMillis = 500L
                        if (currentTime - lastClickTime >= delayMillis) {
                            navigator.navigate(
                                ForumSearchPostPageDestination(
                                    forumName,
                                    forumId,
                                    forumSeedColor = seedArgb
                                )
                            )
                        }
                        lastClickTime = currentTime
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.SearchIcon,
                        contentDescription = stringResource(id = R.string.btn_search_in_forum)
                    )
                }
            }
            Box {
                if (menuContent != null) {
                    val menuState = rememberMenuState()
                    ClickMenu(
                        menuContent = menuContent,
                        menuState = menuState,
                        triggerShape = CircleShape
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.MoreVertIcon,
                                contentDescription = stringResource(id = R.string.btn_more)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun RowScope.StatCardItem(
    statNum: Int,
    statText: String
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = statNum.getShortNumString(),
            style = MiuixTheme.textStyles.title3,
            fontFamily = FontFamily(
                Typeface.createFromAsset(
                    LocalContext.current.assets,
                    "bebas.ttf"
                )
            ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statText,
            style = MiuixTheme.textStyles.footnote1,
            color = ExtendedTheme.colors.textSecondary
        )
    }
}

/**
 * Phase 425/447/454: one scroll reading of the current
 * tab list -- item 0's geometry distance for the shared
 * header (-1 = no reading); index/offset keep the flow
 * emitting while scrolling.
 */
private data class ForumScrollReading(
    val index: Int,
    val offset: Int,
    val itemCount: Int,
    val scrolledPx: Int,
)

/**
 * Phase 473: passes scrolling on to whichever tab list is
 * in view, so dragging the shared header / tab plate
 * scrolls it like dragging the list itself would
 * (Oolong's PageContentScrollable). The target is a
 * lambda read per dispatch, so tab switches retarget
 * without recreating the overlay gesture detectors.
 */
private class ForumListForwardingScrollable(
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
