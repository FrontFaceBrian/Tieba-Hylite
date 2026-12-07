package com.huanchengfly.tieba.post.ui.page.reply

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Badge
import androidx.compose.material.BadgedBox
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.InsertPhoto
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.Placeholder
import androidx.compose.foundation.text.PlaceholderVerticalAlign
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withAnnotation
import androidx.core.graphics.drawable.toBitmap
import com.huanchengfly.tieba.post.utils.EmoticonUtil
import java.util.regex.Pattern
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.panpf.sketch.compose.AsyncImage
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.pxToDpFloat
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.EMOJI
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.IMAGE
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.NONE
import com.huanchengfly.tieba.post.ui.utils.imeNestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import androidx.compose.ui.draw.clip
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.Emoticon
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.DestinationStyleBottomSheet
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max

data class ReplyArgs(
    val forumId: Long,
    val forumName: String,
    val threadId: Long,
    val postId: Long? = null,
    val subPostId: Long? = null,
    val replyUserId: Long? = null,
    val replyUserName: String? = null,
    val replyUserPortrait: String? = null,
    val tbs: String? = null,
)

@Composable
fun ReplyDialog(
    args: ReplyArgs,
    state: DialogState = rememberDialogState(),
) {
    BaseDialog(
        dialogState = state,
        imePadding = false,
    ) {
        // Phase 108: ReplyPageContent paints its own
        // Miuix sheet surface now; the dialog host is a
        // plain container.
        Box(modifier = Modifier.fillMaxWidth()) {
            ReplyPageContent(
                viewModel = pageViewModel(),
                onBack = { dismiss() },
                forumId = args.forumId,
                forumName = args.forumName,
                threadId = args.threadId,
                postId = args.postId,
                subPostId = args.subPostId,
                replyUserId = args.replyUserId,
                replyUserName = args.replyUserName,
                replyUserPortrait = args.replyUserPortrait,
                tbs = args.tbs,
                isDialog = true
            )
        }
    }
}

/**
 * Phase 108: the editor's divider in Miuix tones.
 */
@Composable
private fun ReplySheetDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(0.5.dp)
            .background(MiuixTheme.colorScheme.dividerLine)
    )
}

@OptIn(
    ExperimentalLayoutApi::class,
    FlowPreview::class
)
@Composable
internal fun ReplyPageContent(
    viewModel: ReplyViewModel,
    onBack: () -> Unit,
    forumId: Long,
    forumName: String,
    threadId: Long,
    postId: Long? = null,
    subPostId: Long? = null,
    replyUserId: Long? = null,
    replyUserName: String? = null,
    replyUserPortrait: String? = null,
    tbs: String? = null,
    isDialog: Boolean = false,
    // Phase 142/143: composer mode -- the ReplyComposerHost
    // owns the surface, the motion and the bottom inset;
    // the content drops its own sheet surface / IME
    // padding and talks to the host through
    // [composerState] (focus-driven editing, hooks).
    isSheet: Boolean = false,
    composerState: ReplyComposerState? = null,
) {
    val hash = remember(forumId, threadId, postId, subPostId) {
        "${threadId}_${postId}_${subPostId}".toMD5()
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val curTbs = remember(tbs) { tbs ?: AccountUtil.getAccountInfo { this.tbs }.orEmpty() }

    val isUploading by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isUploading,
        initial = false
    )
    val isSending by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isSending,
        initial = false
    )
    val isReplying by remember { derivedStateOf { isUploading || isSending } }
    val replySuccess by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replySuccess,
        initial = false
    )
    val curKeyboardType by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replyPanelType,
        initial = NONE
    )
    val selectedImageList by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::selectedImageList,
        initial = persistentListOf()
    )
    val isOriginImage by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isOriginImage,
        initial = false
    )

    val replyType by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replyType,
        initial = NONE
    )
    val isTopicThread = replyType == ReplyType.TOPIC_THREAD
    //threadId为0时切换为发主题帖
    if (forumId != 0L && threadId == 0L) viewModel.send(ReplyUiIntent.SwitchReplyType(ReplyType.TOPIC_THREAD))
    val keyboardController = LocalSoftwareKeyboardController.current
    var threadTitle by remember { mutableStateOf("") }

    // Phase 144: the input field is a Compose
    // BasicTextField (the AndroidView UndoableEditText
    // is retired). Focus and the IME now live in one
    // system: focusRequester.requestFocus() +
    // keyboardController.show() raise the keyboard
    // deterministically, which the cross-boundary
    // showSoftInput on an interop view never could
    // (the phase 142/143 flakiness).
    //
    // The field state is kept in DISPLAY coordinates --
    // exactly what the field produces and consumes, so
    // selection and IME composition are never remapped
    // on the typing path. An emoticon code is a single
    // placeholder char annotated with its full code;
    // the raw text is reconstructed from the
    // annotations only when something reads it (send,
    // draft autosave, char count, programmatic
    // inserts). Deleting a placeholder deletes the
    // whole emoticon, like mainstream editors.
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(AnnotatedString("")))
    }
    val emoticonPattern = remember {
        Pattern.compile(
            EmoticonUtil.getRegex(EmoticonUtil.EMOTICON_ALL_TYPE)
        )
    }
    val emoticonPlaceholder = '\uFFFC'
    val emoticonInlineTag = "emoticonCode"
    val emoticonInlineId = "emoticon"

    fun displayAnnotated(raw: String): AnnotatedString =
        buildAnnotatedString {
            val matcher = emoticonPattern.matcher(raw)
            var last = 0
            while (matcher.find()) {
                append(raw.substring(last, matcher.start()))
                val code = matcher.group()
                withAnnotation(emoticonInlineTag, code) {
                    appendInlineContent(emoticonInlineId, code)
                }
                last = matcher.end()
            }
            append(raw.substring(last))
        }

    fun getText(): String {
        val annotated = fieldValue.annotatedString
        if (!annotated.text.contains(emoticonPlaceholder)) {
            return annotated.text
        }
        val out = StringBuilder()
        var i = 0
        while (i < annotated.text.length) {
            val ch = annotated.text[i]
            if (ch == emoticonPlaceholder) {
                val code = annotated
                    .getStringAnnotations(emoticonInlineTag, i, i + 1)
                    .firstOrNull()?.item
                if (code != null) {
                    out.append(code)
                }
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString()
    }

    fun setText(text: String) {
        val display = displayAnnotated(text)
        fieldValue = TextFieldValue(
            annotatedString = display,
            selection = TextRange(display.length)
        )
    }

    fun insertEmoticon(text: String) {
        // Insert in raw space: map the display selection
        // through the reconstruction lengths, splice the
        // code in, rebuild the display string and put
        // the cursor right behind the inserted emoticon.
        val annotated = fieldValue.annotatedString
        fun rawOffset(displayOffset: Int): Int {
            var raw = 0
            var i = 0
            val target = displayOffset.coerceIn(0, annotated.text.length)
            while (i < target) {
                raw += if (annotated.text[i] == emoticonPlaceholder) {
                    annotated
                        .getStringAnnotations(emoticonInlineTag, i, i + 1)
                        .firstOrNull()?.item?.length ?: 0
                } else {
                    1
                }
                i++
            }
            return raw
        }
        val raw = getText()
        val start = rawOffset(fieldValue.selection.start)
        val end = rawOffset(fieldValue.selection.end)
        val newRaw = raw.replaceRange(start, end, text)
        val cursorRaw = start + text.length
        var displayCursor = 0
        var rawPos = 0
        val matcher = emoticonPattern.matcher(newRaw)
        while (true) {
            val found = matcher.find()
            val segEnd = if (found) matcher.start() else newRaw.length
            if (cursorRaw <= segEnd) {
                displayCursor += cursorRaw - rawPos
                break
            }
            displayCursor += segEnd - rawPos + 1
            rawPos = matcher.end()
            if (cursorRaw <= rawPos) {
                break
            }
        }
        fieldValue = TextFieldValue(
            annotatedString = displayAnnotated(newRaw),
            selection = TextRange(displayCursor)
        )
    }

    val emoticonInlineContent = remember {
        mapOf(
            emoticonInlineId to InlineTextContent(
                Placeholder(
                    width = 20.sp,
                    height = 20.sp,
                    placeholderVerticalAlign =
                        PlaceholderVerticalAlign.TextCenter
                )
            ) { code ->
                val name = code.removePrefix("#(").removeSuffix(")")
                val drawable = remember(code) {
                    EmoticonManager.getEmoticonDrawable(
                        context,
                        EmoticonManager.getEmoticonIdByName(name)
                    )
                }
                val bitmap = remember(drawable) {
                    drawable?.let { d ->
                        runCatching {
                            d.toBitmap(
                                width = d.intrinsicWidth.coerceAtLeast(1),
                                height = d.intrinsicHeight.coerceAtLeast(1)
                            ).asImageBitmap()
                        }.getOrNull()
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        )
    }

    val curTextFlow = remember { MutableStateFlow("") }
    val curText by curTextFlow.collectAsState()
    LaunchedEffect(fieldValue) {
        curTextFlow.emit(getText())
    }
    LaunchedEffect(Unit) {
        val draft = DatabaseUtil.getDraft(hash)
        if (draft != null) {
            setText(draft.content)
        }
        curTextFlow
            .sample(500)
            .distinctUntilChanged()
            .collect {
                Log.i("ReplyPage", "collect: $it")
                if (!replySuccess) {
                    DatabaseUtil.saveDraft(hash, it)
                }
            }
    }
    val textLength by remember { derivedStateOf { curText.length } }
    val isTextEmpty by remember { derivedStateOf { curText.isEmpty() } }
    var topTitle = when (replyType) {
        ReplyType.TOPIC_THREAD -> context.getString(R.string.title_thread)
        else -> context.getString(R.string.title_reply)
    }
    LaunchedEffect(replyType) {
        topTitle = when (replyType) {
            ReplyType.TOPIC_THREAD -> context.getString(R.string.title_thread)
            else -> context.getString(R.string.title_reply)
        }
    }
    // Phase 144: the hint is a composed value now (the
    // Compose field draws it as a placeholder).
    val hintText = when {
        isTopicThread -> context.getString(R.string.tip_thread_content)
        subPostId != null && subPostId != 0L && replyUserName != null ->
            context.getString(R.string.hint_reply, replyUserName)
        else -> context.getString(R.string.tip_reply)
    }
    viewModel.onEvent<ReplyUiEvent.ReplySuccess> {
        if (it.expInc.isEmpty()) {
            context.toastShort(R.string.toast_add_thread_success_default)
        } else {
            context.toastShort(R.string.toast_reply_success, it.expInc)
        }
        coroutineScope.launch {
            DatabaseUtil.deleteDraft(hash)
            onBack()
        }
    }

    var waitUploadSuccessToSend by remember { mutableStateOf(false) }
    viewModel.onEvent<ReplyUiEvent.UploadSuccess> {
        if (waitUploadSuccessToSend) {
            waitUploadSuccessToSend = false
            val imageContent = it.resultList
                .joinToString("\n") { image ->
                    "#(pic,${image.picId ?: 0},${image.picInfo?.originPic?.width ?: 0},${image.picInfo?.originPic?.height ?: 0})"
                }
            viewModel.send(
                ReplyUiIntent.Send(
                    "${getText()}\n$imageContent",
                    forumId,
                    forumName,
                    threadId,
                    curTbs,
                    title = threadTitle.takeIf { isTopicThread },
                    postId,
                    subPostId,
                    replyUserId,
                )
            )
        }
    }

    var closingPanel by remember { mutableStateOf(false) }
    var startClosingAnimation by remember { mutableStateOf(false) }

    // Phase 144: with a Compose field, raising the
    // keyboard is just focus + show on the same input
    // connection -- no view posting, no IMM calls.
    fun showKeyboard() {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun hideKeyboard() {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun switchToPanel(type: ReplyPanelType) {
        if (curKeyboardType == type || type == NONE) {
            if (curKeyboardType != NONE) {
                showKeyboard()
                closingPanel = true
                startClosingAnimation = false
            }
            viewModel.send(ReplyUiIntent.SwitchPanel(NONE))
        } else {
            if (isSheet) {
                // Phase 143/144: hide only the IME, keep
                // the field's focus -- losing focus here
                // would drop `editing` and collapse the
                // composer while its auxiliary panel is
                // opening (bdFun keeps focus for the same
                // reason).
                keyboardController?.hide()
            } else {
                hideKeyboard()
            }
            viewModel.send(ReplyUiIntent.SwitchPanel(type))
        }
    }


    MyBackHandler(
        // Phase 143: in composer mode the host's back
        // handler owns back presses (one unified exit);
        // the destination / dialog hosts keep the
        // panel-first behaviour.
        enabled = curKeyboardType != NONE && !isSheet,
        currentScreen = if (isSheet || isDialog) null else ReplyPageDestination
    ) {
        switchToPanel(NONE)
    }

    val density = LocalDensity.current
    val imeInset = WindowInsets.ime
    val imeAnimationTargetInset = WindowInsets.imeAnimationTarget

    val imeCurrentHeight by produceState(initialValue = 0, imeInset, density) {
        snapshotFlow { imeInset.getBottom(density) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val imeAnimationTargetHeight by produceState(
        initialValue = 0,
        imeAnimationTargetInset,
        density
    ) {
        snapshotFlow { imeAnimationTargetInset.getBottom(density) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val imeAnimationEnd by remember { derivedStateOf { imeCurrentHeight == imeAnimationTargetHeight } }
    val imeVisibleHeightPx by produceState(
        initialValue = remember { context.appPreferences.imeHeight },
        imeAnimationTargetInset,
        density
    ) {
        snapshotFlow { imeAnimationTargetInset.getBottom(density) }
            .filter { it > 0 }
            .distinctUntilChanged()
            .collect {
                context.appPreferences.imeHeight = it
                value = it
            }
    }

    val panelHeight by remember {
        derivedStateOf { max(imeVisibleHeightPx.pxToDpFloat(), 150f).dp }
    }

    val textMeasurer = rememberTextMeasurer()

    val minResult = textMeasurer.measure(
        AnnotatedString("\n\n"),
        style = LocalTextStyle.current
    ).size.height.pxToDpFloat().dp

    val maxResult = textMeasurer.measure(
        AnnotatedString("\n\n\n\n\n"),
        style = LocalTextStyle.current
    ).size.height.pxToDpFloat().dp

    LaunchedEffect(closingPanel, imeAnimationEnd) {
        if (closingPanel) {
            if (!startClosingAnimation && !imeAnimationEnd) {
                startClosingAnimation = true
            } else if (startClosingAnimation && imeAnimationEnd) {
                closingPanel = false
                startClosingAnimation = false
            }
        }
    }

    val canSend by remember { derivedStateOf { !isTextEmpty || selectedImageList.isNotEmpty() } }

    val textFieldScrollState = rememberScrollState()

    // Phase 108: Miuix sheet surface (surfaceContainer,
    // 28dp top corners), painted by the content itself so
    // the dialog host and the bottom-sheet destination
    // look the same. Phase 142: in sheet mode the
    // ReplyComposerHost shell paints the glass surface
    // and owns the IME motion + bottom inset, so the
    // content keeps only its column.
    val parentModifier = if (isSheet) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding()
            .consumeWindowInsets(WindowInsets.ime)
    }

    var columnModifier = parentModifier
    if (!isSheet) {
        columnModifier = columnModifier
            .onVisibilityChanged { visibility ->
                if (imeAnimationEnd && (visibility && imeAnimationTargetHeight == 0)) {
                    showKeyboard()
                }
                if (imeAnimationEnd && (!visibility && imeAnimationTargetHeight > 10)) {
                    hideKeyboard()
                }
            }
            .padding(bottom = with(density) {
                imeAnimationTargetHeight.toDp()
            })
    }

    Column(
        modifier = columnModifier,
        verticalArrangement = Arrangement.Bottom
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiuixText(
                text = topTitle,
                modifier = Modifier.weight(1f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface
            )
            MiuixText(
                text = "$textLength",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            MiuixIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.button_back),
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
        ReplySheetDivider()
        if (isTopicThread) {
            BaseTextField(
                value = threadTitle,
                onValueChange = { if (it.length <= 31) threadTitle = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.subtitle1.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.hint_thread_title),
                        style = MaterialTheme.typography.subtitle1.copy(fontSize = 15.sp),
                        color = ExtendedTheme.colors.textSecondary,
                    )
                },
            )
            ReplySheetDivider()
        }
        Box(
            modifier = Modifier
                .wrapContentHeight()
                .fillMaxWidth()
                .imeNestedScroll(textFieldScrollState),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .requiredHeightIn(min = minResult, max = maxResult)
                    .verticalScroll(textFieldScrollState)
            ) {
                // Phase 144: Compose field (see the
                // state block above for the emoticon
                // placeholder model).
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            // Phase 143/144: in composer
                            // mode this callback is the ONE
                            // source of `editing` -- the
                            // host never sets it directly.
                            if (isSheet) {
                                composerState?.editing = focusState.isFocused
                            }
                            if (focusState.isFocused) {
                                switchToPanel(NONE)
                            }
                        },
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = ExtendedTheme.colors.text
                    ),
                    cursorBrush = SolidColor(
                        MiuixTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    inlineContent = emoticonInlineContent,
                    decorationBox = { innerTextField ->
                        Box {
                            if (fieldValue.text.isEmpty()) {
                                Text(
                                    text = hintText,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        color = ExtendedTheme.colors.textSecondary
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiuixIconButton(onClick = { switchToPanel(EMOJI) }) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEmotions,
                    contentDescription = stringResource(id = R.string.insert_emotions),
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
            if (postId == null || postId == 0L) {
                BadgedBox(
                    badge = {
                        if (selectedImageList.isNotEmpty()) {
                            Badge(
                                backgroundColor = MiuixTheme.colorScheme.primary,
                                contentColor = MiuixTheme.colorScheme.onPrimary,
                            ) {
                                Text(
                                    text = "${selectedImageList.size}",
                                    style = MaterialTheme.typography.caption
                                )
                            }
                        }
                    }
                ) {
                    MiuixIconButton(onClick = { switchToPanel(IMAGE) }) {
                        Icon(
                            imageVector = Icons.Outlined.InsertPhoto,
                            contentDescription = stringResource(id = R.string.insert_photo),
                            modifier = Modifier.size(22.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
//            IconButton(
//                onClick = { switchToPanel(VOICE) },
//                modifier = Modifier.size(24.dp)
//            ) {
//                Icon(
//                    imageVector = Icons.Outlined.KeyboardVoice,
//                    contentDescription = stringResource(id = R.string.insert_voice),
//                    modifier = Modifier.size(24.dp)
//                )
//            }
            Spacer(modifier = Modifier.weight(1f))
            if (isReplying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MiuixTheme.colorScheme.primary
                )
            } else {
                // Phase 108: a real Miuix primary Button
                // (phase 97's hand-rolled capsule retired);
                // the send logic is unchanged.
                MiuixButton(
                    onClick = {
                        val replyContent = if (subPostId == null || subPostId == 0L) {
                            getText()
                        } else {
                            "回复 #(reply, ${replyUserPortrait}, ${replyUserName}) :${getText()}"
                        }
                        if (selectedImageList.isEmpty()) {
                            viewModel.send(
                                ReplyUiIntent.Send(
                                    content = replyContent,
                                    forumId = forumId,
                                    forumName = forumName,
                                    threadId = threadId,
                                    tbs = curTbs,
                                    title = threadTitle.takeIf { isTopicThread },
                                    postId = postId,
                                    subPostId = subPostId,
                                    replyUserId = replyUserId
                                )
                            )
                        } else {
                            waitUploadSuccessToSend = true
                            viewModel.send(
                                ReplyUiIntent.UploadImages(
                                    forumName,
                                    selectedImageList,
                                    isOriginImage
                                )
                            )
                        }
                    },
                    enabled = canSend,
                    cornerRadius = 100.dp,
                    colors = MiuixButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(id = R.string.send_reply),
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    MiuixText(
                        text = stringResource(id = R.string.send_reply),
                        color = MiuixTheme.colorScheme.onPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
//        Spacer(
//            modifier = Modifier
//                .fillMaxWidth()
//                .windowInsetsPadding(WindowInsets.ime)
//        )
        if (curKeyboardType != NONE) {
            Column(modifier = Modifier.height(panelHeight)) {
                when (curKeyboardType) {
                    EMOJI -> {
                        EmoticonPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            onEmoticonClick = { emoticon ->
                                insertEmoticon("#(${emoticon.name})")
                            }
                        )
                    }

                    IMAGE -> {
                        ImagePanel(
                            selectedImages = selectedImageList,
                            onNewImageSelected = { uris ->
                                viewModel.send(ReplyUiIntent.AddImage(uris.map { it.toString() }))
                            },
                            onRemoveImage = {
                                viewModel.send(ReplyUiIntent.RemoveImage(it))
                            },
                            isOriginImage = isOriginImage,
                            onIsOriginImageChange = {
                                viewModel.send(ReplyUiIntent.ToggleIsOriginImage(it))
                            },
                            modifier = Modifier
                                .padding(16.dp, 8.dp)
                                .fillMaxSize(),
                        )
                    }

                    else -> {}
                }
            }
        } else if (closingPanel) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
            )
        }
    }

//    DisposableEffect(Unit) {
//        if (editTextView != null) {
//            showKeyboard()
//        }
//
//        onDispose {
//            if (editTextView != null) {
//                hideKeyboard()
//            }
//        }
//    }

    fun getDispatchUri(): Uri {
        return if (postId != null) {
            Uri.parse("com.baidu.tieba://unidispatch/pb?obj_locate=comment_lzl_cut_guide&obj_source=wise&obj_name=index&obj_param2=chrome&has_token=0&qd=scheme&refer=tieba.baidu.com&wise_sample_id=3000232_2&hightlight_anchor_pid=${postId}&is_anchor_to_comment=1&comment_sort_type=0&fr=bpush&tid=${threadId}")
        } else {
            Uri.parse("com.baidu.tieba://unidispatch/pb?obj_locate=pb_reply&obj_source=wise&obj_name=index&obj_param2=chrome&has_token=0&qd=scheme&refer=tieba.baidu.com&wise_sample_id=3000232_2-99999_9&fr=bpush&tid=${threadId}")
        }
    }

    fun launchOfficialApp() {
        val intent = Intent(Intent.ACTION_VIEW).setData(getDispatchUri())
        val resolveInfos =
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            ).filter { it.activityInfo.packageName != context.packageName }
        try {
            if (resolveInfos.isNotEmpty()) {
                context.startActivity(intent)
            } else {
                context.toastShort(R.string.toast_official_client_not_install)
            }
        } catch (e: ActivityNotFoundException) {
            context.toastShort(R.string.toast_official_client_not_install)
        }
    }

    val warningDialogState = rememberDialogState()
    Dialog(
        dialogState = warningDialogState,
        title = { Text(text = stringResource(id = R.string.title_dialog_reply_warning)) },
        buttons = {
            DialogPositiveButton(
                text = stringResource(id = R.string.button_official_client_reply),
                onClick = { launchOfficialApp() }
            )
            DialogNegativeButton(text = stringResource(id = R.string.btn_continue_reply))
            DialogNegativeButton(
                text = stringResource(id = R.string.btn_cancel_reply),
                onClick = { onBack() }
            )
        },
    ) {
        Text(
            text = stringResource(id = R.string.message_dialog_reply_warning),
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }

    LaunchedEffect(Unit) {
        // Phase 143: in composer mode the warning follows
        // `editing` instead (see below); the destination
        // and dialog hosts keep the on-entry behaviour.
        if (!isSheet && context.appPreferences.postOrReplyWarning) {
            warningDialogState.show()
        }
    }

    // Phase 143 (composer mode): the content owns the
    // field, so it registers the host's hooks (focus the
    // field, clear its focus, flush the draft), reports
    // focus changes as the one source of `editing`, and
    // keeps the warning dialog from fighting the
    // keyboard: the dialog follows editing, the host
    // treats it as an auxiliary surface (an IME drop
    // while it is up must not close the composer), and
    // the keyboard is re-raised when it closes.
    val replySuccessState = rememberUpdatedState(replySuccess)
    if (isSheet && composerState != null) {
        fun flushDraftNow() {
            if (!replySuccessState.value) {
                val text = getText()
                coroutineScope.launch {
                    DatabaseUtil.saveDraft(hash, text)
                }
            }
        }
        LaunchedEffect(composerState.editing) {
            if (composerState.editing &&
                context.appPreferences.postOrReplyWarning
            ) {
                warningDialogState.show()
            }
        }
        LaunchedEffect(warningDialogState.show) {
            composerState.blockingDialog = warningDialogState.show
            if (!warningDialogState.show && composerState.editing) {
                showKeyboard()
            }
        }
        DisposableEffect(Unit) {
            // Phase 144: with a Compose field the hooks
            // are one-liners on the same input system --
            // this is the deterministic keyboard raise
            // the whole migration exists for.
            composerState.focusFieldHook = {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
            composerState.clearFocusHook = {
                focusManager.clearFocus()
            }
            composerState.flushDraftHook = { flushDraftNow() }
            onDispose {
                // Target switch or page switch: the
                // half-written draft for THIS target goes
                // back to the store before the field dies.
                flushDraftNow()
                hideKeyboard()
                composerState.focusFieldHook = null
                composerState.clearFocusHook = null
                composerState.flushDraftHook = null
            }
        }
    }
}

// TODO: 将软键盘状态相关逻辑抽离出来
@Destination(style = DestinationStyleBottomSheet::class)
@Composable
fun ReplyPage(
    navigator: DestinationsNavigator,
    forumId: Long,
    forumName: String,
    threadId: Long,
    postId: Long? = null,
    subPostId: Long? = null,
    replyUserId: Long? = null,
    replyUserName: String? = null,
    replyUserPortrait: String? = null,
    tbs: String? = null,
    viewModel: ReplyViewModel = pageViewModel(),
) {
    ReplyPageContent(
        viewModel = viewModel,
        onBack = { navigator.navigateUp() },
        forumId = forumId,
        forumName = forumName,
        threadId = threadId,
        postId = postId,
        subPostId = subPostId,
        replyUserId = replyUserId,
        replyUserName = replyUserName,
        replyUserPortrait = replyUserPortrait,
        tbs = tbs
    )
}

@Composable
private fun EmoticonPanel(
    modifier: Modifier = Modifier,
    onEmoticonClick: (Emoticon) -> Unit,
) {
    val emoticons = remember {
        EmoticonManager.getAllEmoticon()
            .filter { it.name.isNotEmpty() }
    }

    Column(
        modifier = modifier
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(48.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            items(emoticons) { emoticon ->
                Image(
                    painter = rememberDrawablePainter(
                        drawable = EmoticonManager.getEmoticonDrawable(
                            LocalContext.current,
                            emoticon.id
                        )
                    ),
                    contentDescription = stringResource(
                        id = R.string.emoticon,
                        emoticon.name
                    ),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .padding(8.dp)
                        .clickable { onEmoticonClick(emoticon) },
                )
            }
        }
    }
}

@Composable
private fun ImagePanel(
    selectedImages: ImmutableList<String>,
    onNewImageSelected: (List<Uri>) -> Unit,
    onRemoveImage: (Int) -> Unit,
    isOriginImage: Boolean,
    onIsOriginImageChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = remember { UUID.randomUUID().toString() }
    val coroutineScope = rememberCoroutineScope()
    onGlobalEvent<GlobalEvent.SelectedImages>(
        coroutineScope,
        filter = { it.id == id }
    ) {
        onNewImageSelected(it.images)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Top
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxHeight(0.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
//            item {
//                Spacer(modifier = Modifier.width(16.dp))
//            }
            itemsIndexed(selectedImages) { index, imageUri ->
                Box {
                    AsyncImage(
                        imageUri = imageUri,
                        contentDescription = stringResource(id = R.string.desc_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                    )
                    IconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.desc_remove_image)
                        )
                    }
                }
            }
            if (selectedImages.size < 9) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .background(ExtendedTheme.colors.chip)
                            .clickable {
                                coroutineScope.emitGlobalEvent(
                                    GlobalEvent.StartSelectImages(
                                        id,
                                        9 - selectedImages.size,
                                        PickMediasRequest.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(id = R.string.desc_add_image),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onIsOriginImageChange(!isOriginImage)
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = isOriginImage, onCheckedChange = onIsOriginImageChange)
            Text(text = stringResource(id = R.string.origin_image))
        }
    }
}