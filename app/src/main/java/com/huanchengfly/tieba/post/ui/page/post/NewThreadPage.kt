package com.huanchengfly.tieba.post.ui.page.post

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.github.panpf.sketch.compose.AsyncImage
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.pxToDpFloat
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.SeedColorThemeOverride
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassTopBarIconButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.UUID
import kotlin.math.max

/**
 * Phase 536: 发帖页完全重写. This is a brand-new page
 * (new file, new UI, new ViewModel) replacing the 531
 * full-page mode grafted onto the old reply editor;
 * that mode and its destination are removed. Thread /
 * sub-post replies keep the old composer (ReplyPage /
 * ReplyEditorSheet) untouched.
 *
 * Layout, top to bottom: stock glass top bar (back,
 * 发帖 + forum name, send capsule), scrolling editor
 * (title, body, attached-image strip, topic/poll
 * chips, poll editor, visibility row), bottom toolbar
 * (emoticon / image / char count) and the auxiliary
 * panel pinned above the IME. Layers are separated by
 * colour, no borders (MIUIX-SPEC). The top bar takes
 * backdrop = null (solid material, nothing recorded),
 * so no glass consumer sits inside a recording layer;
 * dialogs go through the repo Dialog (root popup
 * host, 362).
 *
 * Features carried over: topic tag (532, topic_id),
 * poll editor UI with send blocked (532, creation
 * protocol still unwired), visibility switch (533,
 * is_hide, default on), emoticons, image attach +
 * origin toggle, draft autosave under the same hash
 * as the old editor so an in-progress draft carries
 * over, entry warning dialog, forum seed colour
 * (462/531).
 */
private enum class NewThreadPanel { NONE, EMOJI, IMAGE }

@Destination
@Composable
fun NewThreadPage(
    navigator: DestinationsNavigator,
    forumId: Long,
    forumName: String,
    forumSeedColor: Long = 0L,
    viewModel: NewThreadViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val forumThemeFromHeadImage by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey("forum_theme_from_head_image"),
            defaultValue = false,
        )
    val seed = if (forumThemeFromHeadImage && forumSeedColor != 0L) {
        Color(forumSeedColor.toInt())
    } else {
        null
    }
    SeedColorThemeOverride(seed = seed) {
        NewThreadContent(
            viewModel = viewModel,
            forumId = forumId,
            forumName = forumName,
            onBack = { navigator.navigateUp() },
        )
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun NewThreadContent(
    viewModel: NewThreadViewModel,
    forumId: Long,
    forumName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()

    // Same draft hash the old editor used for a new
    // thread ("0_null_null"), so drafts carry over.
    val draftHash = remember { "0_null_null".toMD5() }

    var title by remember { mutableStateOf("") }
    val bodyState = rememberTextFieldState()
    val bodyText by produceState(initialValue = "") {
        snapshotFlow { bodyState.text.toString() }
            .collect { value = it }
    }

    var selectedTopic by remember { mutableStateOf<NewThreadTopic?>(null) }
    val topicDialogState = rememberDialogState()
    var pollEnabled by remember { mutableStateOf(false) }
    var pollMulti by remember { mutableStateOf(false) }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    // 533: default on = is_hide 1, the value sent
    // before the switch existed; semantics unverified.
    var hideThread by remember { mutableStateOf(true) }

    var panel by remember { mutableStateOf(NewThreadPanel.NONE) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun showKeyboard() {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun switchPanel(target: NewThreadPanel) {
        if (panel == target || target == NewThreadPanel.NONE) {
            panel = NewThreadPanel.NONE
            showKeyboard()
        } else {
            keyboardController?.hide()
            panel = target
        }
    }

    BackHandler(enabled = panel != NewThreadPanel.NONE) {
        switchPanel(NewThreadPanel.NONE)
    }

    // Draft: restore once, then autosave (sampled).
    var sent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        DatabaseUtil.getDraft(draftHash)?.let { draft ->
            if (draft.content.isNotEmpty()) {
                bodyState.setTextAndPlaceCursorAtEnd(draft.content)
            }
        }
        snapshotFlow { bodyState.text.toString() }
            .sample(500)
            .distinctUntilChanged()
            .collect { text ->
                if (!sent) DatabaseUtil.saveDraft(draftHash, text)
            }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is NewThreadEvent.Success -> {
                    if (event.expInc.isEmpty()) {
                        context.toastShort(
                            R.string.toast_add_thread_success_default
                        )
                    } else {
                        context.toastShort(
                            R.string.toast_reply_success, event.expInc
                        )
                    }
                    sent = true
                    coroutineScope.launch {
                        DatabaseUtil.deleteDraft(draftHash)
                        onBack()
                    }
                }

                is NewThreadEvent.Failure -> context.toastShort(
                    R.string.toast_reply_failed, event.code, event.message
                )

                is NewThreadEvent.UploadFailure -> context.toastShort(
                    R.string.toast_upload_image_failed, event.message
                )
            }
        }
    }

    // Entry warning (same preference as the old editor).
    val warningDialogState = rememberDialogState()
    LaunchedEffect(Unit) {
        if (context.appPreferences.postOrReplyWarning) {
            warningDialogState.show()
        } else {
            showKeyboard()
        }
    }
    LaunchedEffect(warningDialogState.show) {
        if (!warningDialogState.show) showKeyboard()
    }

    // Image picking through the global picker event.
    val pickerId = remember { UUID.randomUUID().toString() }
    onGlobalEvent<GlobalEvent.SelectedImages>(
        coroutineScope,
        filter = { it.id == pickerId },
    ) { event ->
        viewModel.addImages(event.images.map { it.toString() })
    }

    val canSend = (bodyText.isNotBlank() || state.images.isNotEmpty()) &&
        !state.busy

    fun onSendClick() {
        // 532: never silently drop a filled poll -- its
        // creation protocol is not wired yet.
        if (pollEnabled && pollOptions.count { it.isNotBlank() } >= 2) {
            context.toastShort("投票帖协议未接通，暂不能发送")
            return
        }
        if (pollEnabled) {
            context.toastShort("投票至少填写两个选项")
            return
        }
        viewModel.send(
            forumId = forumId,
            forumName = forumName,
            title = title,
            content = bodyText,
            topicId = selectedTopic?.id,
            isHide = if (hideThread) 1 else 0,
        )
    }

    // Bottom inset: taller of IME target and nav bar,
    // so the toolbar rides the keyboard and rests on
    // the nav bar when it is down.
    val density = LocalDensity.current
    val imeTarget = WindowInsets.imeAnimationTarget
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val imeTargetPx by produceState(initialValue = 0, imeTarget, density) {
        snapshotFlow { imeTarget.getBottom(density) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val panelHeight = remember {
        max(context.appPreferences.imeHeight.pxToDpFloat(), 150f).dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .consumeWindowInsets(WindowInsets.ime)
            .padding(
                bottom = with(density) {
                    max(imeTargetPx, navBottomPx).toDp()
                }
            ),
    ) {
        GlassCollapsingTopBar(
            backdrop = null,
            title = stringResource(id = R.string.title_thread),
            subtitle = forumName,
            onBack = null,
            expandable = false,
            alwaysShowMaterial = true,
            consumeTopInset = false,
            leading = {
                GlassTopBarIconButton(
                    onClick = onBack,
                    icon = AppIcons.ArrowBackIcon,
                    contentDescription = stringResource(
                        id = R.string.button_back
                    ),
                )
            },
            trailing = {
                if (state.busy) {
                    CircularProgressIndicator(
                        size = 24.dp,
                        strokeWidth = 2.dp,
                        colors = ProgressIndicatorDefaults
                            .progressIndicatorColors(
                                foregroundColor =
                                    MiuixTheme.colorScheme.primary,
                                backgroundColor = Color.Transparent,
                            ),
                    )
                } else {
                    MiuixButton(
                        onClick = { onSendClick() },
                        enabled = canSend,
                        cornerRadius = 100.dp,
                        colors = MiuixButtonDefaults.buttonColorsPrimary(),
                        insideMargin = PaddingValues(
                            horizontal = 18.dp, vertical = 9.dp
                        ),
                    ) {
                        Icon(
                            imageVector = AppIcons.SendIcon,
                            contentDescription = stringResource(
                                id = R.string.send_reply
                            ),
                            modifier = Modifier.size(16.dp),
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "发布",
                            color = MiuixTheme.colorScheme.onPrimary,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .clickable(
                    interactionSource = remember {
                        MutableInteractionSource()
                    },
                    indication = null,
                ) { showKeyboard() }
                .padding(horizontal = 20.dp),
        ) {
            BaseTextField(
                value = title,
                onValueChange = { if (it.length <= 31) title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                singleLine = true,
                textStyle = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                placeholder = {
                    Text(
                        text = stringResource(
                            id = R.string.hint_thread_title
                        ),
                        style = MiuixTheme.textStyles.title3.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = ExtendedTheme.colors.textSecondary,
                    )
                },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(MiuixTheme.colorScheme.dividerLine)
            )
            BasicTextField(
                state = bodyState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .focusRequester(focusRequester),
                textStyle = MiuixTheme.textStyles.body1.copy(
                    color = ExtendedTheme.colors.text
                ),
                cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                decorator = TextFieldDecorator { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (bodyState.text.isEmpty()) {
                            Text(
                                text = stringResource(
                                    id = R.string.tip_thread_content
                                ),
                                style = MiuixTheme.textStyles.body1,
                                color = ExtendedTheme.colors.textSecondary,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            if (state.images.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp),
                ) {
                    itemsIndexed(state.images) { index, uri ->
                        Box {
                            AsyncImage(
                                imageUri = uri,
                                contentDescription = stringResource(
                                    id = R.string.desc_image
                                ),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                            MiuixIconButton(
                                onClick = { viewModel.removeImage(index) },
                                modifier = Modifier.align(Alignment.TopEnd),
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                            ) {
                                Icon(
                                    imageVector = AppIcons.CloseIcon,
                                    contentDescription = stringResource(
                                        id = R.string.desc_remove_image
                                    ),
                                    modifier = Modifier.size(18.dp),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
                Chip(
                    text = selectedTopic?.let { "# ${it.name} ×" }
                        ?: "# 话题",
                    invertColor = selectedTopic != null,
                    onClick = {
                        if (selectedTopic != null) {
                            selectedTopic = null
                        } else {
                            topicDialogState.show()
                        }
                    },
                )
                Chip(
                    text = "投票",
                    invertColor = pollEnabled,
                    onClick = { pollEnabled = !pollEnabled },
                )
            }

            if (pollEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            MiuixTheme.colorScheme.surfaceContainer
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "投票选项",
                            style = MiuixTheme.textStyles.subtitle,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "多选",
                            style = MiuixTheme.textStyles.body2,
                            color = ExtendedTheme.colors.textSecondary,
                        )
                        Switch(
                            checked = pollMulti,
                            onCheckedChange = { pollMulti = it },
                        )
                    }
                    pollOptions.forEachIndexed { index, option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                        ) {
                            BaseTextField(
                                value = option,
                                onValueChange = { value ->
                                    pollOptions = pollOptions
                                        .toMutableList()
                                        .also { it[index] = value }
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = MiuixTheme.textStyles.body2,
                                placeholder = {
                                    Text(
                                        text = "选项 ${index + 1}",
                                        style = MiuixTheme.textStyles.body2,
                                        color = ExtendedTheme.colors
                                            .textSecondary,
                                    )
                                },
                            )
                            if (pollOptions.size > 2) {
                                Chip(
                                    text = "删除",
                                    neutral = true,
                                    onClick = {
                                        pollOptions = pollOptions
                                            .filterIndexed { i, _ ->
                                                i != index
                                            }
                                    },
                                )
                            }
                        }
                    }
                    if (pollOptions.size < 10) {
                        Chip(
                            text = "+ 添加选项",
                            neutral = true,
                            onClick = { pollOptions = pollOptions + "" },
                        )
                    }
                    Text(
                        text = "投票创建协议未接通，填写后暂不能发送",
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "仅自己可见",
                        style = MiuixTheme.textStyles.body2,
                    )
                    Text(
                        text = "可见范围取值待实测，默认与此前一致",
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
                Switch(
                    checked = hideThread,
                    onCheckedChange = { hideThread = it },
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiuixIconButton(
                onClick = { switchPanel(NewThreadPanel.EMOJI) }
            ) {
                Icon(
                    imageVector = AppIcons.EmojiEmotionsIcon,
                    contentDescription = stringResource(
                        id = R.string.insert_emotions
                    ),
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
            BadgedBox(
                badge = {
                    if (state.images.isNotEmpty()) {
                        Badge(
                            containerColor =
                                MiuixTheme.colorScheme.primary,
                            contentColor =
                                MiuixTheme.colorScheme.onPrimary,
                        ) {
                            Text(
                                text = "${state.images.size}",
                                style = MiuixTheme.textStyles.footnote2,
                            )
                        }
                    }
                }
            ) {
                MiuixIconButton(
                    onClick = { switchPanel(NewThreadPanel.IMAGE) }
                ) {
                    Icon(
                        imageVector = AppIcons.InsertPhotoIcon,
                        contentDescription = stringResource(
                            id = R.string.insert_photo
                        ),
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${bodyText.length}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }

        if (panel != NewThreadPanel.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
                    .background(MiuixTheme.colorScheme.surfaceContainer)
            ) {
                when (panel) {
                    NewThreadPanel.EMOJI -> EmoticonGrid(
                        onPick = { name ->
                            bodyState.edit {
                                val sel = selection
                                val code = "#($name)"
                                replace(sel.start, sel.end, code)
                                selection = TextRange(
                                    sel.start + code.length
                                )
                            }
                        }
                    )

                    NewThreadPanel.IMAGE -> ImageAttachPanel(
                        imageCount = state.images.size,
                        originImage = state.originImage,
                        onOriginChange = viewModel::setOriginImage,
                        onAddClick = {
                            coroutineScope.emitGlobalEvent(
                                GlobalEvent.StartSelectImages(
                                    pickerId,
                                    9 - state.images.size,
                                    PickMediasRequest.ImageOnly,
                                )
                            )
                        },
                    )

                    NewThreadPanel.NONE -> Unit
                }
            }
        }
    }

    Dialog(
        dialogState = topicDialogState,
        title = {
            Text(
                text = "选择话题",
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold
                ),
            )
        },
        buttons = {
            DialogNegativeButton(text = "取消")
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
        ) {
            if (state.topics.isEmpty()) {
                Text(
                    text = if (state.topicsLoaded) {
                        "暂无话题"
                    } else {
                        "话题加载中…"
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = ExtendedTheme.colors.textSecondary,
                    modifier = Modifier.padding(12.dp),
                )
            }
            state.topics.forEach { topic ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedTopic = topic
                            topicDialogState.show = false
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "# ${topic.name}",
                        style = MiuixTheme.textStyles.body1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = topic.discussNum,
                        style = MiuixTheme.textStyles.footnote1,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
            }
        }
    }

    Dialog(
        dialogState = warningDialogState,
        title = {
            Text(
                text = stringResource(
                    id = R.string.title_dialog_reply_warning
                ),
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold
                ),
            )
        },
        buttons = {
            DialogPositiveButton(
                text = stringResource(
                    id = R.string.button_official_client_reply
                ),
                onClick = { launchOfficialApp(context) }
            )
            DialogNegativeButton(
                text = stringResource(id = R.string.btn_continue_reply)
            )
            DialogNegativeButton(
                text = stringResource(id = R.string.btn_cancel_reply),
                onClick = onBack
            )
        },
    ) {
        Text(
            text = stringResource(
                id = R.string.message_dialog_reply_warning
            ),
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

@Composable
private fun EmoticonGrid(onPick: (String) -> Unit) {
    val emoticons = remember {
        EmoticonManager.getAllEmoticon().filter { it.name.isNotEmpty() }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(48.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        items(emoticons) { emoticon ->
            Image(
                painter = rememberDrawablePainter(
                    drawable = EmoticonManager.getEmoticonDrawable(
                        LocalContext.current,
                        emoticon.id,
                    )
                ),
                contentDescription = stringResource(
                    id = R.string.emoticon, emoticon.name
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(48.dp)
                    .padding(8.dp)
                    .clickable { onPick(emoticon.name) },
            )
        }
    }
}

@Composable
private fun ImageAttachPanel(
    imageCount: Int,
    originImage: Boolean,
    onOriginChange: (Boolean) -> Unit,
    onAddClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (imageCount < 9) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiuixTheme.colorScheme.secondaryContainer)
                    .clickable { onAddClick() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.AddIcon,
                    contentDescription = stringResource(
                        id = R.string.desc_add_image
                    ),
                    modifier = Modifier.size(40.dp),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
        }
        Row(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onOriginChange(!originImage) },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                state = if (originImage) {
                    ToggleableState.On
                } else {
                    ToggleableState.Off
                },
                onClick = { onOriginChange(!originImage) },
            )
            Text(
                text = stringResource(id = R.string.origin_image),
                style = MiuixTheme.textStyles.body2,
            )
        }
        Text(
            text = "已选 $imageCount / 9，图片显示在正文下方",
            style = MiuixTheme.textStyles.footnote1,
            color = ExtendedTheme.colors.textSecondary,
        )
    }
}

private fun launchOfficialApp(context: android.content.Context) {
    val uri = Uri.parse(
        "com.baidu.tieba://unidispatch/pb?obj_locate=pb_reply" +
            "&obj_source=wise&obj_name=index" +
            "&obj_param2=chrome&has_token=<redacted>&qd=scheme" +
            "&refer=tieba.baidu.com&wise_sample_id=3000232_2-99999_9" +
            "&fr=bpush&tid=0"
    )
    val intent = Intent(Intent.ACTION_VIEW).setData(uri)
    val resolveInfos = context.packageManager.queryIntentActivities(
        intent,
        PackageManager.MATCH_DEFAULT_ONLY,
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
