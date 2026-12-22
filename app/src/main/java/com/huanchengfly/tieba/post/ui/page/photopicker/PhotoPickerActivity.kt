package com.huanchengfly.tieba.post.ui.page.photopicker

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import com.huanchengfly.tieba.post.utils.CrashTrace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Phase 558: the in-app photo picker, Miuix-styled, replacing
 * the third-party Matisse activity on the fallback path (the
 * system photo picker stays first choice, see
 * PickMediasContract). Same contract as Matisse had here:
 * single-select returns on tap, multi-select toggles with a
 * numbered badge and confirms from the top-right button,
 * albums filter from the chip row. Callers gate the storage
 * permission before launching, as they did for Matisse; a
 * missing grant just lands on the empty state.
 */
class PhotoPickerActivity : BaseComposeActivity() {

    private val maxItems: Int
        get() = intent.getIntExtra(EXTRA_MAX_ITEMS, 1).coerceAtLeast(1)

    private val mediaKind: Int
        get() = intent.getIntExtra(EXTRA_MEDIA_KIND, KIND_IMAGE)

    private val mimeType: String?
        get() = intent.getStringExtra(EXTRA_MIME_TYPE)

    private var resultSent = false

    @Composable
    override fun Content() {
        PhotoPickerScreen(
            maxItems = maxItems,
            mediaKind = mediaKind,
            mimeType = mimeType,
            onBack = { finish() },
            onDone = { uris ->
                // Phase 561: guard against a second tap landing
                // while the exit transition runs. Phase 567:
                // single-select from edit profile still crashed
                // on tap after 561, so the return path is
                // hardened and instrumented instead of guessed
                // at again: no ClipData.newUri resolver call in
                // the click path (extra + data + grant is
                // enough for every caller), setResult guarded
                // with a stage toast on failure, and finish()
                // posted to the next frame so the activity does
                // not tear down its backdrop recording layer
                // synchronously inside the cell's touch dispatch.
                if (!resultSent) {
                    resultSent = true
                    // Phase 590: breadcrumb for the avatar
                    // crash trace (see CrashTrace).
                    CrashTrace.mark(this, "picker-done")
                    try {
                        setResult(
                            Activity.RESULT_OK,
                            Intent().apply {
                                putStringArrayListExtra(
                                    EXTRA_RESULT_URIS,
                                    ArrayList(uris.map { it.toString() }),
                                )
                                if (uris.isNotEmpty()) {
                                    data = uris.first()
                                }
                                addFlags(
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                )
                            },
                        )
                    } catch (e: Throwable) {
                        toastShort(
                            "590 picker: ${e.javaClass.simpleName}: ${e.message}",
                        )
                    }
                    window.decorView.post { finish() }
                }
            },
        )
    }

    companion object {
        const val KIND_IMAGE = 0
        const val KIND_VIDEO = 1
        const val KIND_ALL = 2
        const val KIND_SINGLE_MIME = 3

        const val EXTRA_RESULT_URIS = "photo_picker_result_uris"

        private const val EXTRA_MAX_ITEMS = "photo_picker_max_items"
        private const val EXTRA_MEDIA_KIND = "photo_picker_media_kind"
        private const val EXTRA_MIME_TYPE = "photo_picker_mime_type"

        fun createIntent(
            context: Context,
            maxItems: Int,
            mediaKind: Int,
            mimeType: String?,
        ): Intent = Intent(context, PhotoPickerActivity::class.java).apply {
            putExtra(EXTRA_MAX_ITEMS, maxItems)
            putExtra(EXTRA_MEDIA_KIND, mediaKind)
            putExtra(EXTRA_MIME_TYPE, mimeType)
        }
    }
}

private data class PickerMedia(
    val uri: Uri,
    val bucket: String?,
    val isVideo: Boolean,
    val durationMs: Long,
    val dateAdded: Long,
)

private fun queryMedia(
    context: Context,
    mediaKind: Int,
    mimeType: String?,
): List<PickerMedia> {
    val result = mutableListOf<PickerMedia>()
    val wantImages = mediaKind == PhotoPickerActivity.KIND_IMAGE ||
        mediaKind == PhotoPickerActivity.KIND_ALL ||
        (mediaKind == PhotoPickerActivity.KIND_SINGLE_MIME &&
            mimeType?.startsWith("image/") == true)
    val wantVideos = mediaKind == PhotoPickerActivity.KIND_VIDEO ||
        mediaKind == PhotoPickerActivity.KIND_ALL ||
        (mediaKind == PhotoPickerActivity.KIND_SINGLE_MIME &&
            mimeType?.startsWith("video/") == true)
    if (wantImages) {
        result += queryCollection(
            context,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            isVideo = false,
            mimeType = mimeType.takeIf {
                mediaKind == PhotoPickerActivity.KIND_SINGLE_MIME
            },
        )
    }
    if (wantVideos) {
        result += queryCollection(
            context,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            isVideo = true,
            mimeType = mimeType.takeIf {
                mediaKind == PhotoPickerActivity.KIND_SINGLE_MIME
            },
        )
    }
    return result.sortedByDescending { it.dateAdded }
}

private fun queryCollection(
    context: Context,
    collection: Uri,
    isVideo: Boolean,
    mimeType: String?,
): List<PickerMedia> {
    // bucket_display_name / duration are only public columns
    // from API 29; below that the album row simply does not
    // appear and videos show no duration badge.
    val hasBucket = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val projection = mutableListOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DATE_ADDED,
    )
    if (hasBucket) {
        projection += MediaStore.MediaColumns.BUCKET_DISPLAY_NAME
        if (isVideo) projection += MediaStore.Video.VideoColumns.DURATION
    }
    val selection = if (mimeType != null) {
        "${MediaStore.MediaColumns.MIME_TYPE} = ?"
    } else {
        null
    }
    val selectionArgs = mimeType?.let { arrayOf(it) }
    val items = mutableListOf<PickerMedia>()
    try {
        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            selection,
            selectionArgs,
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val dateIndex =
                cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val bucketIndex = if (hasBucket) {
                cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            } else {
                -1
            }
            val durationIndex = if (hasBucket && isVideo) {
                cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
            } else {
                -1
            }
            while (cursor.moveToNext()) {
                items += PickerMedia(
                    uri = ContentUris.withAppendedId(
                        collection,
                        cursor.getLong(idIndex),
                    ),
                    bucket = if (bucketIndex >= 0) {
                        cursor.getString(bucketIndex)
                    } else {
                        null
                    },
                    isVideo = isVideo,
                    durationMs = if (durationIndex >= 0) {
                        cursor.getLong(durationIndex)
                    } else {
                        0L
                    },
                    dateAdded = cursor.getLong(dateIndex),
                )
            }
        }
    } catch (e: SecurityException) {
        // No storage grant: empty state, same as an empty album.
        return emptyList()
    }
    return items
}

@Composable
private fun PhotoPickerScreen(
    maxItems: Int,
    mediaKind: Int,
    mimeType: String?,
    onBack: () -> Unit,
    onDone: (List<Uri>) -> Unit,
) {
    val context = LocalContext.current
    val multiSelect = maxItems > 1
    var media by remember { mutableStateOf<List<PickerMedia>?>(null) }
    var selectedBucket by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<List<Uri>>(emptyList()) }

    LaunchedEffect(mediaKind, mimeType) {
        media = withContext(Dispatchers.IO) {
            queryMedia(context, mediaKind, mimeType)
        }
    }

    val buckets = remember(media) {
        media.orEmpty()
            .mapNotNull { it.bucket }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
    }
    val visible = remember(media, selectedBucket) {
        val all = media.orEmpty()
        if (selectedBucket == null) all else all.filter { it.bucket == selectedBucket }
    }

    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val gridState = rememberLazyGridState()
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    val isContentScrolled by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 ||
                gridState.firstVisibleItemScrollOffset > 0
        }
    }
    val title = stringResource(
        id = when (mediaKind) {
            PhotoPickerActivity.KIND_VIDEO -> R.string.title_video_picker
            PhotoPickerActivity.KIND_ALL -> R.string.title_media_picker
            else -> R.string.title_photo_picker
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background),
    ) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = gridState,
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
                    .padding(paddingValues)
                    .nestedScroll(topBarScrollBehavior.nestedScrollConnection),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(
                        modifier = Modifier.height(
                            glassTopClearance() +
                                CollapseChromeDefaults.LargeTitleBlockHeight + 8.dp,
                        ),
                    )
                }
                if (buckets.size > 1) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            item {
                                AlbumChip(
                                    text = stringResource(id = R.string.title_album_all),
                                    selected = selectedBucket == null,
                                    onClick = { selectedBucket = null },
                                )
                            }
                            items(buckets, key = { it }) { bucket ->
                                AlbumChip(
                                    text = bucket,
                                    selected = selectedBucket == bucket,
                                    onClick = { selectedBucket = bucket },
                                )
                            }
                        }
                    }
                }
                when {
                    media == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            InfiniteProgressIndicator()
                        }
                    }

                    visible.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.tip_photo_picker_empty,
                                ),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }

                    else -> items(visible, key = { it.uri.toString() }) { item ->
                        val selectedIndex = selected.indexOf(item.uri)
                        PickerCell(
                            item = item,
                            selectedIndex = selectedIndex,
                            multiSelect = multiSelect,
                            onClick = {
                                when {
                                    !multiSelect -> onDone(listOf(item.uri))
                                    selectedIndex >= 0 ->
                                        selected = selected - item.uri
                                    selected.size >= maxItems -> context.toastShort(
                                        context.getString(
                                            R.string.toast_photo_picker_max,
                                            maxItems,
                                        ),
                                    )

                                    else -> selected = selected + item.uri
                                }
                            },
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = title,
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = isContentScrolled,
            onBack = onBack,
            trailing = {
                if (multiSelect) {
                    // Phase 562: stock GlassIconButton in the
                    // bar's trailing slot (inherits the header
                    // backdrop/material like the back button),
                    // replacing the hand-rolled glass capsule
                    // overlay. Phase 561: empty-selection
                    // dimming stays on the icon tint only --
                    // no alpha layer around the sampler.
                    GlassIconButton(
                        onClick = {
                            if (selected.isNotEmpty()) onDone(selected)
                        },
                    ) {
                        Icon(
                            imageVector = AppIcons.CheckIcon,
                            contentDescription = stringResource(
                                id = R.string.button_sure_default,
                            ),
                            modifier = Modifier.size(28.dp),
                            tint = glassContentColor().copy(
                                alpha = if (selected.isEmpty()) 0.4f else 1f,
                            ),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun AlbumChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(G2Capsule)
            .background(
                if (selected) {
                    MiuixTheme.colorScheme.primaryContainer
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = if (selected) {
                MiuixTheme.colorScheme.onPrimaryContainer
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
        )
    }
}

@Composable
private fun PickerCell(
    item: PickerMedia,
    selectedIndex: Int,
    multiSelect: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            // Phase 561: no ripple inside the backdrop
            // recording layer (house style for recorded
            // lists); selection overlay is the feedback.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        AsyncImage(
            imageUri = item.uri.toString(),
            contentDescription = stringResource(id = R.string.desc_image),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (selectedIndex >= 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MiuixTheme.colorScheme.primary.copy(alpha = 0.25f),
                    ),
            )
        }
        if (item.isVideo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(G2Capsule)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Icon(
                    imageVector = AppIcons.PlayArrowIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color.White,
                )
                if (item.durationMs > 0) {
                    Spacer(modifier = Modifier.size(2.dp))
                    Text(
                        text = formatDuration(item.durationMs),
                        style = MiuixTheme.textStyles.footnote2,
                        color = Color.White,
                    )
                }
            }
        }
        if (multiSelect) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selectedIndex >= 0) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            Color.Black.copy(alpha = 0.35f)
                        },
                    ),
            ) {
                if (selectedIndex >= 0) {
                    Text(
                        text = (selectedIndex + 1).toString(),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
