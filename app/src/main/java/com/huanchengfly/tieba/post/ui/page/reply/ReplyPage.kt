package com.huanchengfly.tieba.post.ui.page.reply

import com.huanchengfly.tieba.post.ui.common.AppIcons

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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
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
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.horizontalFadingEdge
import androidx.compose.ui.draw.clip
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.Emoticon
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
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
        // Phase 357: content paints its own sheet surface.
        insideMargin = DpSize(0.dp, 0.dp),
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
    // BasicTextField on a TextFieldState (the
    // AndroidView UndoableEditText is retired). Focus
    // and the IME now live in one system:
    // focusRequester.requestFocus() +
    // keyboardController.show() raise the keyboard
    // deterministically, which the cross-boundary
    // showSoftInput on an interop view never could
    // (the phase 142/143 flakiness).
    //
    // The text model is unchanged -- a plain string
    // with #(name) emoticon codes, exactly what send,
    // drafts and the char count have always consumed.
    // One honest loss: this Compose version's editable
    // field has no inline-content API (the legacy
    // TextFieldValue overload that had it is hidden in
    // foundation 1.11), so while EDITING an emoticon
    // shows as its code text instead of the little
    // picture the old span-based field drew. The sent
    // content is identical either way.
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val fieldState = rememberTextFieldState()
    fun getText(): String {
        return fieldState.text.toString()
    }

    fun setText(text: String) {
        fieldState.setTextAndPlaceCursorAtEnd(text)
    }

    fun insertEmoticon(text: String) {
        fieldState.edit {
            val sel = selection
            replace(sel.start, sel.end, text)
            selection = TextRange(sel.start + text.length)
        }
    }

    val curTextFlow = remember { MutableStateFlow("") }
    val curText by curTextFlow.collectAsState()
    LaunchedEffect(Unit) {
        snapshotFlow { fieldState.text.toString() }
            .collect { curTextFlow.emit(it) }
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
        // Phase 331: clear the field too -- the composer
        // stays composed, so the sent text lingered.
        setText("")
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
            // Phase 150: mirror the send button's base
            // content -- a sub-post reply keeps its
            // reply-prefix markup when images attach.
            val baseText = if (subPostId == null || subPostId == 0L) {
                getText()
            } else {
                "回复 #(reply, ${replyUserPortrait}, ${replyUserName}) :${getText()}"
            }
            viewModel.send(
                ReplyUiIntent.Send(
                    "$baseText\n$imageContent",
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

    // Phase 148: in sheet mode the composer host pads
    // the navigation bar below the panel itself, and
    // the remembered IME height is measured from the
    // screen bottom (it already contains the nav bar),
    // so the panel content must give that slice back --
    // otherwise switching to the emoji/image panel
    // raises the whole editor by one nav-bar height.
    // The nav height is read here, in composition
    // scope: the WindowInsets.navigationBars property
    // is @Composable and cannot be read inside the
    // derivedStateOf lambda below (build #259).
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val panelHeight by remember {
        derivedStateOf {
            val rawPx = imeVisibleHeightPx.pxToDpFloat()
            val adjustedPx = if (isSheet) {
                rawPx - navBottomPx.pxToDpFloat()
            } else {
                rawPx
            }
            max(adjustedPx, 150f).dp
        }
    }

    val textMeasurer = rememberTextMeasurer()

    val minResult = textMeasurer.measure(
        AnnotatedString("\n\n"),
        style = LocalTextStyle.current.merge(MiuixTheme.textStyles.body2)
    ).size.height.pxToDpFloat().dp

    val maxResult = textMeasurer.measure(
        AnnotatedString("\n\n\n\n\n"),
        style = LocalTextStyle.current.merge(MiuixTheme.textStyles.body2)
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
        // Phase 416: stock GlassTopAppBar (373 wrapper) as
        // the editor header. The editor is sheet/dialog
        // hosted with no backdrop recording of its own, so
        // the buttons use the solid fill, material is
        // pinned, and the status-bar inset is consumed.
        // Title centres stock-style; the character count
        // stays as the trailing slot.
        // Phase 478: in sheet mode the bar sits inside the
        // composer's glass panel, under its grabber row.
        // With backdrop = null the stock bar paints its
        // bandBrush scrim (theme background, up to 0.9
        // alpha) over the header only, so the grabber row
        // above it -- panel glass alone -- read as an
        // opaque white strip against the tinted header
        // below (same colour-strip class as the sub-posts
        // sheet's drag-handle row, 455). Nothing scrolls
        // under this header, so the scrim has no job:
        // backgroundAlpha 0 leaves grabber, header and
        // body one panel material with the panel's own
        // backdrop blur throughout. Dialog / destination
        // modes paint their own opaque surface and keep
        // the stock band.
        GlassCollapsingTopBar(
            backdrop = null,
            title = topTitle,
            onBack = null,
            expandable = false,
            alwaysShowMaterial = true,
            consumeTopInset = true,
            backgroundAlpha = { if (isSheet) 0f else 1f },
            leading = {
                GlassTopBarIconButton(
                    onClick = onBack,
                    icon = AppIcons.CloseIcon,
                    contentDescription = stringResource(
                        id = R.string.button_back
                    ),
                )
            },
            trailing = {
                Text(
                    text = "$textLength",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            },
        )
        ReplySheetDivider()
        if (isTopicThread) {
            BaseTextField(
                value = threadTitle,
                onValueChange = { if (it.length <= 31) threadTitle = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                singleLine = true,
                textStyle = MiuixTheme.textStyles.headline2.copy(
                    fontWeight = FontWeight.Bold,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.hint_thread_title),
                        style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.Bold),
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
                // Phase 144: Compose field on a
                // TextFieldState (see the state block
                // above).
                BasicTextField(
                    state = fieldState,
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
                    textStyle = MiuixTheme.textStyles.body2.copy(
                        color = ExtendedTheme.colors.text
                    ),
                    cursorBrush = SolidColor(
                        MiuixTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    decorator = TextFieldDecorator { innerTextField ->
                        Box {
                            if (fieldState.text.isEmpty()) {
                                Text(
                                    text = hintText,
                                    style = MiuixTheme.textStyles.body2.copy(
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
                    imageVector = AppIcons.EmojiEmotionsIcon,
                    contentDescription = stringResource(id = R.string.insert_emotions),
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
            // Phase 145: image attach is gated on the
            // SUB-post, not the floor. A floor reply is a
            // regular post (quote_id set, post_from "0")
            // and the addPost request carries the same
            // content field, pic markup included -- the
            // old postId gate was stricter than the
            // interface.
            // Phase 150: the sub-post gate is gone too
            // (user request). The request carries the
            // same content field for sub-post replies,
            // so pic markup goes through identically;
            // the upload-success send below mirrors the
            // text path's reply prefix.
            run {
                BadgedBox(
                    badge = {
                        if (selectedImageList.isNotEmpty()) {
                            Badge(
                                containerColor = MiuixTheme.colorScheme.primary,
                                contentColor = MiuixTheme.colorScheme.onPrimary,
                            ) {
                                // Miuix Text ignores the badge's
                                // provided style; footnote2 explicit.
                                Text(
                                    text = "${selectedImageList.size}",
                                    style = MiuixTheme.textStyles.footnote2,
                                )
                            }
                        }
                    }
                ) {
                    MiuixIconButton(onClick = { switchToPanel(IMAGE) }) {
                        Icon(
                            imageVector = AppIcons.InsertPhotoIcon,
                            contentDescription = stringResource(id = R.string.insert_photo),
                            modifier = Modifier.size(22.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
//            MiuixIconButton(
//                onClick = { switchToPanel(VOICE) },
//                modifier = Modifier.size(24.dp)
//            ) {
//                Icon(
//                    imageVector = AppIcons.KeyboardVoiceIcon,
//                    contentDescription = stringResource(id = R.string.insert_voice),
//                    modifier = Modifier.size(24.dp)
//                )
//            }
            Spacer(modifier = Modifier.weight(1f))
            if (isReplying) {
                CircularProgressIndicator(
                    size = 24.dp,
                    strokeWidth = 2.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.primary,
                        // Material indicator had a transparent track.
                        backgroundColor = Color.Transparent
                    )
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
                        imageVector = AppIcons.SendIcon,
                        contentDescription = stringResource(id = R.string.send_reply),
                        modifier = Modifier.size(16.dp),
                        tint = MiuixTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.send_reply),
                        color = MiuixTheme.colorScheme.onPrimary,
                        style = MiuixTheme.textStyles.body2,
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
        } else if (closingPanel && !isSheet) {
            // Phase 147: the closing spacer is an upstream
            // mechanism for window-resized layouts. In
            // sheet mode the composer host already carries
            // the IME as its bottom inset, so the spacer
            // double-counts the keyboard height: a quick
            // double-tap on the emoji/image button (open,
            // then close while the IME is still mid-flight)
            // kept the spacer AND the still-high IME inset
            // at once, the sheet stretched to the top of
            // the screen, then dropped back when the
            // spacer finally cleared. Sheet mode skips the
            // spacer; the host's progress translation
            // covers the transition on its own.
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
        title = { Text(text = stringResource(id = R.string.title_dialog_reply_warning), style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold)) },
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
            style = MiuixTheme.textStyles.body1,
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
// Material removal batch 3: was a DestinationStyleBottomSheet
// destination, which forced material-navigation's
// BottomSheetNavigator + ModalBottomSheetLayout into
// MainActivityV2. It is a plain destination now; the content
// still paints its own Miuix sheet surface and is anchored to
// the bottom below, so the presentation stays sheet-like
// (minus scrim and drag-to-dismiss). No call site navigates
// here today -- Forum/Thread/SubPosts open the in-page
// ReplyEditorSheet / ReplyDialog -- but the route, its
// arguments and navigateUp-on-send behaviour are unchanged.
@Destination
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
    // A plain destination is top-aligned by the nav host; the
    // old bottom-sheet host anchored the sheet to the bottom.
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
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
        val imageRowState =
            androidx.compose.foundation.lazy.rememberLazyListState()
        LazyRow(
            state = imageRowState,
            modifier = Modifier
                .fillMaxHeight(0.5f)
                .horizontalFadingEdge(
                    fadeStart = imageRowState.canScrollBackward,
                    fadeEnd = imageRowState.canScrollForward,
                ),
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
                    MiuixIconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd),
                        minWidth = 48.dp,
                        minHeight = 48.dp
                    ) {
                        Icon(
                            imageVector = AppIcons.CloseIcon,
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
                            .background(MiuixTheme.colorScheme.secondaryContainer)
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
                            imageVector = AppIcons.AddIcon,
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
            Checkbox(
                state = if (isOriginImage) ToggleableState.On else ToggleableState.Off,
                onClick = { onIsOriginImageChange(!isOriginImage) }
            )
            Text(text = stringResource(id = R.string.origin_image), style = MiuixTheme.textStyles.body2)
        }
    }
}