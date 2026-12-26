package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.content.pm.ActivityInfo
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.fade
import com.eygraber.compose.placeholder.placeholder
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.ThreadBean
import com.huanchengfly.tieba.post.api.models.protos.Media
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PostInfoList
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.VideoInfo
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.utils.getPhotoViewData
import com.huanchengfly.tieba.post.ui.widgets.compose.video.DefaultVideoPlayerController
import com.huanchengfly.tieba.post.ui.widgets.compose.video.OnFullScreenModeChangedListener
import com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayerSource
import com.huanchengfly.tieba.post.ui.widgets.compose.video.rememberVideoPlayerController
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.TiebaUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.utils.EmoticonUtil.emoticonString
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.max
import kotlin.math.min

private val ImmutableHolder<Media>.url: String
    // Phase 207: this URL feeds only the feed's image
    // grid (the photo viewer takes the origin from the
    // media model itself). Put the medium dynamic/src
    // variants ahead of bigPic: on Wi-Fi the smart-origin
    // setting used to pick bigPic for tiny grid cells,
    // which cost download size and cache for nothing.
    // The reversed (mobile-data) order still lands on
    // srcPic first, exactly as before.
    get() = ImageUtil.getUrl(
        App.INSTANCE,
        true,
        get { originPic },
        get { dynamicPic },
        get { bigPic },
        get { srcPic }
    )

@Composable
private fun UserHeader(
    userProvider: () -> ImmutableHolder<User>,
    timeProvider: () -> Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val context = LocalContext.current
    val user = remember(userProvider) { userProvider() }
    val time = remember(timeProvider) { timeProvider() }
    UserHeader(
        avatar = {
            Avatar(
                data = user.get { StringUtil.getAvatarUrl(portrait) },
                size = Sizes.Small,
                contentDescription = stringResource(id = R.string.user_portrait)
            )
        },
        name = {
            Text(
                text = StringUtil.getUsernameAnnotatedString(
                    context = LocalContext.current,
                    username = user.get { name },
                    nickname = user.get { nameShow },
                    color = LocalContentColor.current
                ),
                color = ExtendedTheme.colors.text,
                style = MiuixTheme.textStyles.subtitle
            )
        },
        onClick = onClick,
        desc = {
            Text(
                text = DateTimeUtils.getRelativeTimeString(
                    context,
                    time.toString()
                ),
                color = ExtendedTheme.colors.textSecondary,
                style = MiuixTheme.textStyles.footnote2
            )
        },
        content = content,
        modifier = modifier
    )
}

@Composable
fun UserHeader(
    nameProvider: () -> String,
    nameShowProvider: () -> String,
    portraitProvider: () -> String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    timeProvider: (() -> Int)? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val name = remember(nameProvider) { nameProvider() }
    val nameShow = remember(nameShowProvider) { nameShowProvider() }
    val portrait = remember(portraitProvider) { portraitProvider() }
    val time = remember(timeProvider) { timeProvider?.invoke() }
    UserHeader(
        avatar = {
            Avatar(
                data = StringUtil.getAvatarUrl(portrait),
                size = Sizes.Small,
                contentDescription = stringResource(id = R.string.user_portrait)
            )
        },
        name = {
            Text(
                text = StringUtil.getUsernameAnnotatedString(
                    context = LocalContext.current,
                    username = name,
                    nickname = nameShow,
                    color = LocalContentColor.current
                ),
                color = ExtendedTheme.colors.text,
                style = MiuixTheme.textStyles.subtitle
            )
        },
        onClick = onClick,
        desc = (@Composable {
            Text(
                text = DateTimeUtils.getRelativeTimeString(
                    context,
                    time.toString()
                ),
                color = ExtendedTheme.colors.textSecondary,
                style = MiuixTheme.textStyles.footnote2
            )
        }).takeIf { time != null },
        content = content,
        modifier = modifier
    )
}


@Composable
fun Card(
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
    action: @Composable (ColumnScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val cardModifier =
        if (onClick != null) Modifier.debounceClickable(onClick = onClick) else Modifier

    val paddingModifier = if (action != null) Modifier.padding(top = 16.dp)
    else Modifier.padding(vertical = 16.dp)

    Column(
        modifier = cardModifier
            .then(modifier)
            .then(paddingModifier)
            .padding(contentPadding)
    ) {
        header()
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            content()
        }
        action?.invoke(this)
    }
}

@Composable
fun Badge(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(100),
    backgroundColor: Color = Color.Black.copy(0.5f),
    contentColor: Color = Color.White,
) {
    Row(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp)
        )
        Text(text = text, style = MiuixTheme.textStyles.footnote1, color = contentColor)
    }
}

@Composable
fun ThreadContent(
    modifier: Modifier = Modifier,
    title: String = "",
    abstractText: String = "",
    tabName: String = "",
    showTitle: Boolean = true,
    showAbstract: Boolean = true,
    isGood: Boolean = false,
    maxLines: Int = 5,
    highlightKeywords: ImmutableList<String> = persistentListOf(),
) {
    // Title and abstract are separate texts so each takes its
    // own Miuix text style (headline2 Bold vs body2); joined in
    // one AnnotatedString they shared a single size and the
    // hierarchy was only the title's bold. maxLines still caps
    // the pair: the title takes at most 2 lines (1 when the cap
    // is 2, e.g. search results) and the abstract the rest; a
    // lone title or abstract keeps the whole cap.
    val titleMaxLines = when {
        !showTitle -> 0
        showAbstract -> minOf(2, maxLines - 1).coerceAtLeast(1)
        else -> maxLines
    }
    val abstractMaxLines = (maxLines - titleMaxLines).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showTitle) {
            val titleText = buildAnnotatedString {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    if (isGood) {
                        withStyle(style = SpanStyle(color = ExtendedTheme.colors.accent)) {
                            append(stringResource(id = R.string.tip_good))
                        }
                        append(" ")
                    }

                    if (tabName.isNotBlank()) {
                        append(tabName)
                        append(" | ")
                    }

                    append(title)
                }
            }
            HighlightText(
                text = titleText,
                modifier = Modifier.fillMaxWidth(),
                fontWeight = FontWeight.Bold,
                lineSpacing = 0.8.sp,
                overflow = TextOverflow.Ellipsis,
                maxLines = titleMaxLines,
                style = MiuixTheme.textStyles.headline2,
                highlightKeywords = highlightKeywords
            )
        }
        if (showAbstract) {
            HighlightText(
                text = abstractText.emoticonString,
                modifier = Modifier.fillMaxWidth(),
                lineSpacing = 0.8.sp,
                overflow = TextOverflow.Ellipsis,
                maxLines = abstractMaxLines,
                style = MiuixTheme.textStyles.body2,
                highlightKeywords = highlightKeywords
            )
        }
    }
}

@Composable
fun FeedCardPlaceholder() {
    // Phase 224: the old text-based placeholder becomes
    // the shared skeleton card (Skeleton.kt). Phase 225:
    // carry the real cards' outer margins here -- the
    // callers (forum loading state, user posts) stack
    // these in a plain column, and without the padding
    // the skeleton cards sat edge-to-edge.
    ThreadCardSkeleton(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

@Composable
fun ForumInfoChip(
    imageUriProvider: () -> String?,
    nameProvider: () -> String,
    onClick: () -> Unit,
) {
    val imageUri = imageUriProvider()
    val name = nameProvider()
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(percent = 50))
            .background(color = ExtendedTheme.colors.chip)
            .debounceClickable(onClick = onClick)
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        imageUri?.let {
            Avatar(
                data = imageUri,
                contentDescription = stringResource(id = R.string.forum_portrait),
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f),
                shape = RoundedCornerShape(percent = 50)
            )
        }
        Text(
            text = stringResource(id = R.string.title_forum_name, name),
            style = MiuixTheme.textStyles.footnote1,
            color = ExtendedTheme.colors.onChip,
        )
    }
}

@Composable
private fun MediaPlaceholder(
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .clickable(
                enabled = onClick != null
            ) { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProvideContentColor(color = MiuixTheme.colorScheme.onSecondaryContainer) {
          CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSecondaryContainer) {
            Box(
                modifier = Modifier.size(16.dp),
            ) {
                icon()
            }
            ProvideTextStyle(
                value = MiuixTheme.textStyles.subtitle,
                content = text
            )
          }
        }
    }
}

@Composable
private fun ThreadMedia(
    forumId: Long,
    forumName: String,
    threadId: Long,
    modifier: Modifier = Modifier,
    medias: ImmutableList<ImmutableHolder<Media>> = persistentListOf(),
    videoInfo: ImmutableHolder<VideoInfo>? = null,
) {
    val context = LocalContext.current

    val mediaCount = remember(medias) {
        medias.size
    }
    val hasPhoto = remember(mediaCount) { mediaCount > 0 }
    val isSinglePhoto = remember(mediaCount) { mediaCount == 1 }

    val hideMedia = context.appPreferences.hideMedia

    val windowWidthSizeClass = LocalWindowSizeClass.current.widthSizeClass
    val singleMediaFraction = remember(windowWidthSizeClass) {
        if (windowWidthSizeClass == WindowWidthSizeClass.Compact)
            1f
        else 0.5f
    }

    val hasMedia = remember(hasPhoto, videoInfo) {
        hasPhoto || videoInfo != null
    }

    if (hasMedia) {
        Box(modifier = modifier) {
            if (videoInfo != null) {
                if (hideMedia) {
                    MediaPlaceholder(
                        icon = {
                            Icon(
                                imageVector = AppIcons.OndemandVideoIcon,
                                contentDescription = stringResource(id = R.string.desc_video)
                            )
                        },
                        text = {
                            Text(text = stringResource(id = R.string.desc_video), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val aspectRatio = remember(videoInfo) {
                        max(
                            videoInfo
                                .get { thumbnailWidth }
                                .toFloat() / videoInfo.get { thumbnailHeight },
                            16f / 9
                        )
                    }
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                    ) {
                        VideoPlayer(
                            videoUrl = videoInfo.get { videoUrl },
                            thumbnailUrl = videoInfo.get { thumbnailUrl },
                            modifier = Modifier
                                .fillMaxWidth(singleMediaFraction)
                                .aspectRatio(aspectRatio)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            } else if (hasPhoto) {
                val mediaWidthFraction = remember(isSinglePhoto, singleMediaFraction) {
                    if (isSinglePhoto) singleMediaFraction else 1f
                }
                val mediaAspectRatio = remember(isSinglePhoto) {
                    if (isSinglePhoto) 2f else 3f
                }
                if (hideMedia) {
                    val photoViewData = remember(
                        medias, forumId, forumName, threadId
                    ) {
                        getPhotoViewData(
                            medias = medias.map { it.get() },
                            forumId = forumId,
                            forumName = forumName,
                            threadId = threadId,
                            index = 0
                        )
                    }
                    MediaPlaceholder(
                        icon = {
                            Icon(
                                imageVector = if (isSinglePhoto) AppIcons.PhotoIcon else AppIcons.PhotoLibraryIcon,
                                contentDescription = stringResource(id = R.string.desc_photo)
                            )
                        },
                        text = {
                            Text(text = stringResource(id = R.string.btn_open_photos, mediaCount), style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Medium)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            context.goToActivity<PhotoViewActivity> {
                                putExtra(
                                    PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA,
                                    photoViewData
                                )
                            }
                        }
                    )
                } else {
                    val showMediaCount = remember(medias) { min(medias.size, 3) }
                    val hasMoreMedia = remember(medias) { medias.size > 3 }
                    val showMedias = remember(medias) { medias.subList(0, showMediaCount) }
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(mediaWidthFraction)
                                .aspectRatio(mediaAspectRatio)
                                .clip(RoundedCornerShape(8.dp)),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            showMedias.fastForEachIndexed { index, media ->
                                val photoViewData = remember(
                                    index, medias, forumId, forumName, threadId
                                ) {
                                    getPhotoViewData(
                                        medias = medias.map { it.get() },
                                        forumId = forumId,
                                        forumName = forumName,
                                        threadId = threadId,
                                        index = index
                                    )
                                }
                                NetworkImage(
                                    imageUri = remember(media) { media.url },
                                    contentDescription = stringResource(id = R.string.desc_photo),
                                    modifier = Modifier
                                        .focusable()
                                        .fillMaxHeight()
                                        .weight(1f),
                                    photoViewData = photoViewData,
                                    contentScale = ContentScale.Crop,
                                    enablePreview = true
                                )
                            }
                        }
                        if (hasMoreMedia) {
                            Badge(
                                icon = AppIcons.PhotoSizeSelectActualIcon,
                                text = "${medias.size}",
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadMedia(
    item: ImmutableHolder<ThreadInfo>,
    modifier: Modifier = Modifier,
) {
    ThreadMedia(
        forumId = item.get { forumId },
        forumName = item.get { forumName },
        threadId = item.get { threadId },
        medias = item.getImmutableList { media },
        videoInfo = item.get { videoInfo }?.wrapImmutable(),
        modifier = modifier,
    )
}

@Composable
fun OriginThreadCard(
    originThreadInfo: ImmutableHolder<OriginThreadInfo>,
    modifier: Modifier = Modifier,
) {
    val contentRenders = remember(originThreadInfo) { originThreadInfo.get { content.renders } }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            contentRenders.fastForEach {
                it.Render()
            }
        }
        ThreadMedia(
            forumId = originThreadInfo.get { fid },
            forumName = originThreadInfo.get { fname },
            threadId = originThreadInfo.get { tid.toLong() },
            medias = originThreadInfo.getImmutableList { media },
            videoInfo = originThreadInfo.get { video_info }?.wrapImmutable()
        )
    }
}

@Composable
private fun ThreadForumInfo(
    item: ImmutableHolder<ThreadInfo>,
    onClick: (SimpleForum) -> Unit,
) {
    val forumInfo = remember(item) { item.getNullableImmutable { forumInfo } }
    forumInfo?.let { holder ->
        ThreadForumInfo(
            forumName = holder.get { name },
            forumAvatar = holder.get { avatar },
            onClick = { onClick(holder.get()) }
        )
    }
}

// Phase 519: PostInfoList (profile post cards) carries
// forum_id/forum_name but no forum avatar in the proto,
// so the chip rendered text-only while feed cards show
// the avatar. Fill it from getForumDetail by forum_id,
// cached process-wide in a snapshot map so every card of
// the same forum updates together; in-flight ids dedupe
// simultaneous cards. Bounded crudely like the gradient
// cache: cleared wholesale past 128 entries.
private val forumAvatarCache = mutableStateMapOf<Long, String>()
private val forumAvatarInFlight = mutableSetOf<Long>()

@Composable
private fun rememberForumAvatar(forumId: Long): String? {
    val cached = forumAvatarCache[forumId]
    LaunchedEffect(forumId) {
        if (forumId <= 0L || cached != null ||
            forumId in forumAvatarInFlight
        ) {
            return@LaunchedEffect
        }
        forumAvatarInFlight += forumId
        try {
            TiebaApi.getInstance()
                .getForumDetailFlow(forumId)
                .collect { response ->
                    val avatar =
                        response.data_?.forum_info?.avatar
                    if (!avatar.isNullOrBlank()) {
                        if (forumAvatarCache.size > 128) {
                            forumAvatarCache.clear()
                        }
                        forumAvatarCache[forumId] = avatar
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Chip stays text-only; a later recomposition
            // of a recycled card retries.
        } finally {
            forumAvatarInFlight -= forumId
        }
    }
    return cached?.takeIf { it.isNotBlank() }
}

@Composable
private fun ThreadForumInfo(
    forumName: String,
    forumAvatar: String?,
    onClick: () -> Unit,
) {
    val hasForum = remember(forumName) { forumName.isNotBlank() }
    if (hasForum) {
        ForumInfoChip(
            imageUriProvider = { forumAvatar },
            nameProvider = { forumName },
            onClick = onClick
        )
    }
}

@Composable
fun ThreadReplyBtn(
    replyNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActionBtn(
        icon = {
            Icon(
                imageVector = AppIcons.ReplyIcon,
                contentDescription = stringResource(id = R.string.desc_comment),
            )
        },
        text = {
            Text(
                text = if (replyNum == "0" || replyNum.isEmpty())
                    stringResource(id = R.string.title_reply)
                else replyNum.toLongOrNull()?.getShortNumString() ?: replyNum,
                style = MiuixTheme.textStyles.footnote1
            )
        },
        modifier = modifier,
        onClick = onClick,
        color = ExtendedTheme.colors.textSecondary,
    )
}

@Composable
fun ThreadAgreeBtn(
    hasAgree: Boolean,
    agreeNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor =
        if (hasAgree) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary
    val animatedColor by animateColorAsState(contentColor, label = "agreeBtnContentColor")

    ActionBtn(
        icon = {
            Icon(
                imageVector = if (hasAgree) AppIcons.FavoriteIcon else AppIcons.FavoriteBorderIcon,
                contentDescription = stringResource(id = R.string.desc_like),
            )
        },
        text = {
            Text(
                text = if (agreeNum == "0" || agreeNum.isEmpty())
                    stringResource(id = R.string.title_agree)
                else agreeNum.toLongOrNull()?.getShortNumString() ?: agreeNum,
                style = MiuixTheme.textStyles.footnote1
            )
        },
        modifier = modifier,
        color = animatedColor,
        onClick = onClick
    )
}

@Composable
fun ThreadShareBtn(
    shareNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActionBtn(
        icon = {
            Icon(
                imageVector = AppIcons.SwapCallsIcon,
                contentDescription = stringResource(id = R.string.desc_share),
            )
        },
        text = {
            Text(
                text = if (shareNum == "0" || shareNum.isEmpty())
                    stringResource(id = R.string.title_share)
                else shareNum.toLongOrNull()?.getShortNumString() ?: shareNum,
                style = MiuixTheme.textStyles.footnote1
            )
        },
        modifier = modifier,
        onClick = onClick,
        color = ExtendedTheme.colors.textSecondary,
    )
}


/**
 * Phase 231: long-press menu for thread cards (share / copy
 * link / dislike / report), same morph glass menu as the
 * home forum items. The card click moves here so one
 * combinedClickable owns both gestures.
 */
@Composable
private fun FeedCardLongPressMenu(
    threadId: Long,
    title: String?,
    firstPostId: Long?,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val menuState = rememberMenuState()
    val url = "https://tieba.baidu.com/p/$threadId"
    LongClickMenu(
        indication = null,
        shape = RoundedCornerShape(16.dp),
        menuContent = {
            val menuItemCount = if (firstPostId != null && firstPostId != 0L) 3 else 2
            MorphMenuItem(
                text = stringResource(id = R.string.title_share),
                onClick = {
                    menuState.expanded = false
                    TiebaUtil.shareText(
                        context,
                        url,
                        title?.takeIf { it.isNotBlank() }
                    )
                }
            )
            MorphMenuItem(
                text = stringResource(id = R.string.title_copy_link),
                onClick = {
                    menuState.expanded = false
                    TiebaUtil.copyText(context, url)
                }
            )
            if (firstPostId != null && firstPostId != 0L) {
                MorphMenuItem(
                    text = stringResource(id = R.string.title_report),
                    onClick = {
                        menuState.expanded = false
                        scope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                firstPostId.toString()
                            )
                        }
                    }
                )
            }
        },
        menuState = menuState,
        onClick = onClick,
    ) {
        content()
    }
}

@Composable
@JvmName("FeedCardForThreadInfo")
fun FeedCard(
    item: ImmutableHolder<ThreadInfo>,
    onClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadInfo) -> Unit = {},
    onClickUser: (User) -> Unit = {},
    onClickForum: (SimpleForum) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
    dislikeAction: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    FeedCardLongPressMenu(
        threadId = item.get { id },
        title = item.get { title },
        firstPostId = item.get { firstPostId },
        onClick = { onClick(item.get()) },
    ) {
    Card(
        header = {
            val author = remember(item) { item.getNullableImmutable { author } }
            author?.let {
                UserHeader(
                    userProvider = { it },
                    timeProvider = { item.get { lastTimeInt } },
                    onClick = {
                        onClickUser(it.get())
                    },
                ) { dislikeAction() }
            }
        },
        content = {
            ThreadContent(
                title = item.get { title },
                abstractText = item.get { abstractText },
                tabName = item.get { tabName },
                showTitle = item.get { isNoTitle != 1 && title.isNotBlank() },
                showAbstract = item.get { abstractText.isNotBlank() },
                isGood = item.get { isGood == 1 },
            )

            ThreadMedia(
                item = item,
            )

            item.getNullableImmutable { origin_thread_info }
                .takeIf { item.get { is_share_thread } == 1 }?.let {
                    OriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ExtendedTheme.colors.floorCard)
                            .debounceClickable(onClick = {
                                onClickOriginThread(it.get())
                            })
                            .padding(16.dp)
                    )
                }

            ThreadForumInfo(item = item, onClick = onClickForum)
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                ThreadShareBtn(
                    shareNum = item.get { shareNum }.toString(),
                    onClick = {
                        // Phase 229: the share button was an
                        // empty stub in every FeedCard variant.
                        TiebaUtil.shareText(
                            context,
                            "https://tieba.baidu.com/p/${item.get { id }}",
                            item.get { title }.takeIf { it.isNotBlank() }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )

                ThreadReplyBtn(
                    replyNum = item.get { replyNum }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                ThreadAgreeBtn(
                    hasAgree = item.get { agree?.hasAgree == 1 },
                    agreeNum = item.get { agreeNum }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        modifier = modifier,
    )
    }
}


@Composable
@JvmName("FeedCardForThreadBean")
fun FeedCard(
    item: ImmutableHolder<ThreadBean>,
    onClick: (ThreadBean) -> Unit,
    onAgree: (ThreadBean) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadBean) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) {
    val context = LocalContext.current
    FeedCardLongPressMenu(
        threadId = item.get { threadInfo.threadId },
        title = item.get { threadInfo.title },
        firstPostId = item.get { threadInfo.firstPostId },
        onClick = { onClick(item.get()) },
    ) {
    Card(
        header = {
            UserHeader(
                nameProvider = { item.get { threadInfo.author.name }.orEmpty() },
                nameShowProvider = { item.get { threadInfo.author.showNickName } },
                portraitProvider = { item.get { threadInfo.author.portrait } },
                timeProvider = { item.get { threadInfo.createTime.toInt() } },
                onClick = {
                    onClickUser(item.get { threadInfo.userId })
                },
            )
        },
        content = {
            ThreadContent(
                title = item.get { threadInfo.title }.orEmpty(),
                abstractText = item.get { threadInfo.abstractText },
                showTitle = item.get { threadInfo.title?.isNotBlank() == true },
                showAbstract = item.get { threadInfo.abstractText.isNotBlank() },
            )

            ThreadMedia(
                forumId = item.get { threadInfo.forumId },
                forumName = item.get { threadInfo.forumName },
                threadId = item.get { threadInfo.threadId },
            )
            ThreadForumInfo(
                forumName = item.get { threadInfo.forumName },
                forumAvatar = item.get { threadInfo.avatar },
                onClick = { onClickForum(item.get { threadInfo.forumName }) }
            )
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                ThreadShareBtn(
                    shareNum = item.get { threadInfo.shareNum }.toString(),
                    onClick = {
                        TiebaUtil.shareText(
                            context,
                            "https://tieba.baidu.com/p/${item.get { threadInfo.threadId }}",
                            item.get { threadInfo.title }?.takeIf { it.isNotBlank() }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )

                ThreadReplyBtn(
                    replyNum = item.get { threadInfo.replyNum }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                ThreadAgreeBtn(
                    hasAgree = item.get { threadInfo.agree.hasAgree == 1 },
                    agreeNum = item.get { threadInfo.agreeNum }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        modifier = modifier,
    )
    }
}

@Composable
fun FeedCard(
    item: ImmutableHolder<PostInfoList>,
    onClick: (PostInfoList) -> Unit,
    onAgree: (PostInfoList) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (PostInfoList) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) {
    val context = LocalContext.current
    // Phase 519: PostInfoList has no forum avatar field;
    // fill it by forum_id (cached, see rememberForumAvatar).
    val forumAvatar = rememberForumAvatar(item.get { forum_id })
    FeedCardLongPressMenu(
        threadId = item.get { thread_id },
        title = item.get { title },
        firstPostId = null,
        onClick = { onClick(item.get()) },
    ) {
    Card(
        header = {
            UserHeader(
                nameProvider = { item.get { user_name } },
                nameShowProvider = { item.get { name_show } },
                portraitProvider = { item.get { user_portrait } },
                timeProvider = { item.get { create_time } },
                onClick = {
                    onClickUser(item.get { user_id })
                },
            )
        },
        content = {
            ThreadContent(
                title = item.get { title },
                abstractText = item.get { abstractText },
                showTitle = item.get { is_ntitle != 1 && title.isNotBlank() },
                showAbstract = item.get { abstractText.isNotBlank() },
            )

            ThreadMedia(
                forumId = item.get { forum_id },
                forumName = item.get { forum_name },
                threadId = item.get { thread_id },
                medias = item.getImmutableList { media },
                videoInfo = item.getNullableImmutable { video_info }
            )

            item.getNullableImmutable { origin_thread_info }
                .takeIf { item.get { is_share_thread } == 1 }?.let {
                    OriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ExtendedTheme.colors.floorCard)
                            .debounceClickable(onClick = {
                                onClickOriginThread(it.get())
                            })
                            .padding(16.dp)
                    )
                }

            ThreadForumInfo(
                forumName = item.get { forum_name },
                forumAvatar = forumAvatar,
                onClick = { onClickForum(item.get { forum_name }) }
            )
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                ThreadShareBtn(
                    shareNum = item.get { share_num }.toString(),
                    onClick = {
                        TiebaUtil.shareText(
                            context,
                            "https://tieba.baidu.com/p/${item.get { thread_id }}",
                            item.get { title }.takeIf { it.isNotBlank() }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )

                ThreadReplyBtn(
                    replyNum = item.get { reply_num }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                ThreadAgreeBtn(
                    hasAgree = item.get { agree?.hasAgree == 1 },
                    agreeNum = item.get { agree_num }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        modifier = modifier,
    )
    }
}

@Composable
private fun ActionBtnPlaceholder(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = Modifier
            .padding(vertical = 16.dp)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Button",
            style = MiuixTheme.textStyles.footnote1,
            modifier = Modifier
                .placeholder(
                    visible = true,
                    color = MiuixTheme.colorScheme.surface,
                    highlight = PlaceholderHighlight.fade(highlightColor = ExtendedTheme.colors.card, animationSpec = skeletonBreatheSpec()),
                ),
        )
    }
}

@Composable
private fun ActionBtn(
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier =
        if (onClick != null) Modifier.debounceClickable(onClick = onClick) else Modifier
    Row(
        modifier = clickableModifier
            .padding(vertical = 16.dp)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ProvideContentColor(color = color) {
          CompositionLocalProvider(LocalContentColor provides color) {
            Box(modifier = Modifier.size(18.dp)) {
                icon()
            }
            Spacer(modifier = Modifier.width(8.dp))
            ProvideTextStyle(value = MiuixTheme.textStyles.footnote1) {
                text()
            }
          }
        }
    }
}

@Composable
fun VideoPlayer(
    videoUrl: String,
    thumbnailUrl: String,
    modifier: Modifier = Modifier,
    title: String = "",
) {
    val context = LocalContext.current
    val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
    // Phase 362: fullscreen orientation follows the video aspect
    // ratio instead of forcing landscape (portrait videos were
    // rotated sideways). The listener is created before the
    // controller exists, so it reads the size through a holder
    // filled in right after creation; by the time fullscreen is
    // toggled the controller (and usually the real videoSize)
    // is ready. Unknown size keeps the 16:9 default -> landscape.
    val controllerHolder = remember {
        mutableStateOf<DefaultVideoPlayerController?>(null)
    }
    val videoPlayerController = rememberVideoPlayerController(
        source = VideoPlayerSource.Network(videoUrl),
        thumbnailUrl = thumbnailUrl,
        // Phase 714: the listener fires synchronously from
        // toggleFullScreen(), before the isFullScreen state
        // reaches composition. Setting requestedOrientation
        // here rotated the activity while the list was still
        // the topmost surface, so the landscape list flashed
        // before the fullscreen Dialog appeared; and the
        // Dialog window itself carries no screenOrientation,
        // so once it became topmost the display fell back to
        // portrait. The listener now only marks fullscreen
        // as supported; orientation and system bars are
        // applied from an effect after the Dialog is composed
        // (below), and the Dialog window gets the same
        // orientation so it cannot pull the display back.
        fullScreenModeChangedListener = object : OnFullScreenModeChangedListener {
            override fun onFullScreenModeChanged(isFullScreen: Boolean) {
                Log.i("VideoPlayer", "onFullScreenModeChanged $isFullScreen")
            }
        }
    )
    SideEffect {
        controllerHolder.value =
            videoPlayerController as? DefaultVideoPlayerController
    }
    val fullScreen by (videoPlayerController as DefaultVideoPlayerController).collect { isFullScreen }
    val videoPlayerContent =
        movableContentOf { isFullScreen: Boolean, playerModifier: Modifier ->
            com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayer(
                videoPlayerController = videoPlayerController,
                modifier = playerModifier,
                backgroundColor = if (isFullScreen) Color.Black else Color.Transparent
            )
        }

    // Phase 712: entering fullscreen used to kill playback and
    // strand the activity in landscape. The old code wrapped
    // each branch in its own DisposableEffect whose onDispose
    // released the controller, so switching branches released
    // the player; and the movable content was moved into a
    // separate WindowManager composition where it did not
    // render, leaving only the rotated page behind with no
    // way back. Now: release only when this composable leaves
    // for good, fullscreen is a Dialog in the same composition
    // (movable content and the ExoPlayer survive the move),
    // and disposal while fullscreen restores orientation and
    // system bars so landscape can never stick.
    val fullScreenState = rememberUpdatedState(fullScreen)
    DisposableEffect(videoPlayerController) {
        onDispose {
            if (fullScreenState.value) {
                systemUIBarsTweaker.tweakStatusBarVisibility(true)
                systemUIBarsTweaker.tweakNavigationBarVisibility(true)
                context.findActivity()?.requestedOrientation =
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            videoPlayerController.release()
        }
    }
    // Phase 714 (see listener note above): apply orientation
    // and system bars only after the fullscreen branch has
    // composed, so the black Dialog covers the list before
    // the activity rotates and the list never flashes in
    // landscape. On exit the Dialog is already gone when
    // this runs, so restoring UNSPECIFIED rotates straight
    // back to the portrait list.
    val fullScreenOrientation = run {
        val (width, height) =
            controllerHolder.value?.state?.value?.videoSize
                ?: (1920f to 1080f)
        if (width >= height) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
    }
    var wasFullScreen by remember { mutableStateOf(false) }
    LaunchedEffect(fullScreen) {
        if (fullScreen) {
            wasFullScreen = true
            systemUIBarsTweaker.tweakStatusBarVisibility(false)
            systemUIBarsTweaker.tweakNavigationBarVisibility(false)
            context.findActivity()?.requestedOrientation =
                fullScreenOrientation
        } else if (wasFullScreen) {
            wasFullScreen = false
            systemUIBarsTweaker.tweakStatusBarVisibility(true)
            systemUIBarsTweaker.tweakNavigationBarVisibility(true)
            context.findActivity()?.requestedOrientation =
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    if (fullScreen) {
        Spacer(
            modifier = modifier
        )
        Dialog(
            onDismissRequest = {
                (videoPlayerController as? DefaultVideoPlayerController)
                    ?.toggleFullScreen()
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            )
        ) {
            // Phase 714: pin the Dialog window to the same
            // orientation as the activity. A Dialog window
            // with unspecified orientation is the topmost
            // window and wins over the activity request,
            // which dropped fullscreen back to portrait.
            val dialogView = LocalView.current
            SideEffect {
                (dialogView.parent as? DialogWindowProvider)
                    ?.window?.let { window ->
                        val attributes = window.attributes
                        if (attributes.screenOrientation !=
                            fullScreenOrientation
                        ) {
                            attributes.screenOrientation =
                                fullScreenOrientation
                            window.attributes = attributes
                        }
                    }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                videoPlayerContent(
                    true,
                    Modifier.fillMaxSize()
                )
            }
        }
    } else {
        videoPlayerContent(
            false,
            modifier
        )
    }
}

@Preview("FeedCardPreview")
@Composable
fun FeedCardPreview() {
    FeedCard(
        item = wrapImmutable(
            ThreadInfo(
                title = "预览",
                author = User(),
                lastTimeInt = (System.currentTimeMillis() / 1000).toInt()
            )
        ),
        onClick = {},
        onAgree = {},
        modifier = Modifier.background(ExtendedTheme.colors.card)
    )
}