package com.huanchengfly.tieba.post.ui.page.user.edit

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.eygraber.compose.placeholder.placeholder
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.CounterTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasContract
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.flow.filterIsInstance
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

/**
 * Phase 201: edit profile as a real in-app page. It
 * used to be a standalone activity (first View-era,
 * then a Compose activity), so it opened with the
 * system activity transition instead of the app's page
 * transition and its backdrop chain produced a washed
 * monochrome background. As a NavHost destination it
 * gets the same transitions and glass environment as
 * every other page. The view model, intents and the
 * avatar pick/crop/upload flow are unchanged.
 */
@Destination
@Composable
fun EditProfilePage(
    navigator: DestinationsNavigator,
    viewModel: EditProfileViewModel = pageViewModel(),
) {
    val context = LocalContext.current

    val uCropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.send(
                EditProfileIntent.UploadPortrait(
                    File(context.cacheDir, "cropped_portrait")
                )
            )
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            result.data?.let { UCrop.getError(it)?.printStackTrace() }
        }
    }

    // Phase 567: retain the Glide target -- Glide holds it
    // weakly, so the anonymous target could be collected
    // before the load finished and the crop step silently
    // never ran. The whole pick -> Glide -> UCrop chain is
    // also guarded with stage toasts: 561's picker-side
    // guess did not stop the edit-profile single-select
    // crash, so a failure here now surfaces its exception
    // instead of taking the app down unnamed.
    var portraitTarget by remember { mutableStateOf<CustomTarget<File>?>(null) }
    val pickMediasLauncher = rememberLauncherForActivityResult(
        PickMediasContract
    ) { result ->
        if (result.uris.isNotEmpty()) {
            val sourceUri = result.uris[0]
            try {
                val target = object : CustomTarget<File>() {
                    override fun onLoadCleared(placeholder: Drawable?) {}

                    override fun onLoadFailed(errorDrawable: Drawable?) {
                        context.toastShort("567 glide: load failed")
                    }

                    override fun onResourceReady(
                        resource: File,
                        transition: Transition<in File>?
                    ) {
                      try {
                        val sourceFileUri = Uri.fromFile(resource)
                        val destUri = Uri.fromFile(File(context.cacheDir, "cropped_portrait"))
                        val intent = UCrop.of(sourceFileUri, destUri)
                            .withAspectRatio(1f, 1f)
                            .withOptions(UCrop.Options().apply {
                                setShowCropFrame(true)
                                setShowCropGrid(true)
                                setToolbarColor(
                                    ThemeUtils.getColorByAttr(
                                        context,
                                        R.attr.colorPrimary
                                    )
                                )
                                setToolbarWidgetColor(
                                    ThemeUtils.getColorByAttr(
                                        context,
                                        R.attr.colorTextOnPrimary
                                    )
                                )
                                setActiveControlsWidgetColor(
                                    ThemeUtils.getColorByAttr(
                                        context,
                                        R.attr.colorAccent
                                    )
                                )
                                setLogoColor(
                                    ThemeUtils.getColorByAttr(
                                        context,
                                        R.attr.colorPrimary
                                    )
                                )
                                setCompressionFormat(Bitmap.CompressFormat.JPEG)
                            })
                            .getIntent(context)
                        uCropLauncher.launch(intent)
                      } catch (e: Exception) {
                        context.toastShort(
                            "567 ucrop: ${e.javaClass.simpleName}: ${e.message}"
                        )
                      }
                    }
                }
                portraitTarget = target
                Glide.with(context)
                    .asFile()
                    .load(sourceUri)
                    .into(target)
            } catch (e: Exception) {
                context.toastShort(
                    "567 glide: ${e.javaClass.simpleName}: ${e.message}"
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            pickMediasLauncher.launch(
                PickMediasRequest(mediaType = PickMediasRequest.ImageOnly)
            )
        } else {
            context.toastShort(R.string.toast_no_permission_upload_portrait)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.send(EditProfileIntent.Init(AccountUtil.getUid() ?: "0"))
        viewModel.uiEventFlow
            .filterIsInstance<EditProfileEvent>()
            .collect { event ->
                when (event) {
                    is EditProfileEvent.Init.Fail -> {
                        context.toastShort(event.toast)
                    }

                    is EditProfileEvent.Submit.Result -> {
                        if (event.success) {
                            if (event.changed) {
                                context.toastShort(R.string.toast_success)
                            }
                            navigator.navigateUp()
                        } else {
                            context.toastShort(event.message)
                        }
                    }

                    EditProfileEvent.UploadPortrait.Pick -> {
                        if (shouldUsePhotoPicker()) {
                            pickMediasLauncher.launch(
                                PickMediasRequest(mediaType = PickMediasRequest.ImageOnly)
                            )
                        } else {
                            permissionLauncher.launch(
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                    arrayOf(
                                        PermissionUtils.READ_EXTERNAL_STORAGE,
                                        PermissionUtils.WRITE_EXTERNAL_STORAGE
                                    )
                                } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    arrayOf(PermissionUtils.READ_EXTERNAL_STORAGE)
                                } else {
                                    arrayOf(PermissionUtils.READ_MEDIA_IMAGES)
                                }
                            )
                        }
                    }

                    is EditProfileEvent.UploadPortrait.Fail -> {
                        context.toastShort(event.error)
                    }

                    is EditProfileEvent.UploadPortrait.Success -> {
                        context.toastShort(event.message)
                    }
                }
            }
    }

    val uiState by viewModel.uiState.collectAsState()
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val scrollState = rememberScrollState()
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Local edits, (re)initialised from the loaded
    // profile whenever a load completes.
    var sex by remember(uiState.isLoading) { mutableIntStateOf(uiState.sex) }
    val birthdayTime by remember(uiState.isLoading) { mutableLongStateOf(uiState.birthdayTime) }
    val birthdayShowStatus by remember(uiState.isLoading) { mutableStateOf(uiState.birthdayShowStatus) }
    var intro by remember(uiState.isLoading) { mutableStateOf(uiState.intro) }
    var nickName by remember(uiState.isLoading) { mutableStateOf(uiState.nickName) }
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            // Phase 366: record the scroll column, not the
            // scaffold body (popup host outside, audit 8).
            // Phase 559: the two groups are shorter than the
            // viewport, so the scroll column had no travel
            // and the page could not slide at all. Give the
            // content a minimum height of viewport + the
            // large-title collapse range, so it always
            // scrolls (and the title always collapses).
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
                    .padding(paddingValues)
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(
                            topBarScrollBehavior.nestedScrollConnection,
                        )
                        .verticalScroll(scrollState)
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                min = viewportHeight +
                                    CollapseChromeDefaults.LargeTitleBlockHeight
                            )
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Spacer(modifier = Modifier.height(glassTopClearance() + CollapseChromeDefaults.LargeTitleBlockHeight + 8.dp))
                        EditProfileCard(
                            portrait = uiState.portrait,
                            name = uiState.name,
                            nickName = if (uiState.isLoading) "" else nickName,
                            sex = if (uiState.isLoading) 0 else sex,
                            intro = if (uiState.isLoading) "" else (intro ?: ""),
                            loading = uiState.isLoading,
                            backdrop = dualBackdrops.miuix,
                            onNickNameChange = { nickName = it },
                            onIntroChange = { intro = it },
                            onUploadPortrait = { viewModel.send(EditProfileIntent.UploadPortraitStart) },
                            onSexChange = { sex = it }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_activity_edit_profile),
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = scrollState.value > 0,
            onBack = { navigator.navigateUp() },
            trailing = {
                if (!uiState.isLoading) {
                    // Phase 562: stock GlassIconButton in the
                    // bar's trailing slot (inherits the header
                    // backdrop/material like the back button),
                    // replacing the hand-rolled glass capsule
                    // overlay. Submit logic unchanged.
                    GlassIconButton(
                        onClick = {
                            if (sex != uiState.sex ||
                                birthdayTime != uiState.birthdayTime ||
                                birthdayShowStatus != uiState.birthdayShowStatus ||
                                intro != uiState.intro ||
                                nickName != uiState.nickName
                            ) {
                                if (nickName.isNotEmpty()) {
                                    viewModel.send(
                                        EditProfileIntent.Submit(
                                            sex,
                                            birthdayTime,
                                            birthdayShowStatus,
                                            intro ?: "",
                                            nickName
                                        )
                                    )
                                }
                            } else {
                                viewModel.send(EditProfileIntent.SubmitWithoutChange)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = AppIcons.SaveIcon,
                            contentDescription = stringResource(
                                id = R.string.button_save_profile
                            ),
                            modifier = Modifier.size(28.dp),
                            tint = glassContentColor()
                        )
                    }
                }
            },
        )
    }
}

/**
 * Phase 552: Xiaomi-account style grouped rows -- group
 * title over a card, label left, value right, chevron on
 * tappable rows. Items are Tieba's own fields (avatar /
 * username / nickname, sex / intro); editing, upload and
 * submit logic are unchanged.
 */
@Composable
fun EditProfileCard(
    portrait: String,
    name: String,
    nickName: String,
    sex: Int,
    intro: String,
    loading: Boolean,
    backdrop: Backdrop? = null,
    onNickNameChange: ((String) -> Unit)? = null,
    onIntroChange: ((String) -> Unit)? = null,
    onUploadPortrait: (() -> Unit)? = null,
    onSexChange: ((Int) -> Unit)? = null,
) {
    SettingsGroup(title = stringResource(id = R.string.title_profile_account_group)) {
        ProfileRow(
            label = stringResource(id = R.string.title_portrait),
            onClick = { onUploadPortrait?.invoke() },
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .placeholder(visible = loading, color = MiuixTheme.colorScheme.surface)
            ) {
                AsyncImage(
                    imageUri = StringUtil.getAvatarUrl(portrait),
                    contentDescription = stringResource(id = R.string.upload_portrait),
                    modifier = Modifier.fillMaxSize()
                )
            }
            ProfileChevron()
        }
        ProfileRow(label = stringResource(id = R.string.title_username)) {
            Text(
                text = name,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.placeholder(
                    visible = loading,
                    color = MiuixTheme.colorScheme.surface
                )
            )
        }
        ProfileRow(label = stringResource(id = R.string.title_nickname)) {
            BaseTextField(
                value = nickName,
                onValueChange = { onNickNameChange?.invoke(it) },
                modifier = Modifier
                    .weight(1f)
                    .placeholder(
                        visible = loading,
                        color = MiuixTheme.colorScheme.surface
                    ),
                textStyle = MiuixTheme.textStyles.body1.merge(
                    TextStyle(
                        textAlign = TextAlign.End,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                ),
                singleLine = true,
                maxLines = 1,
            )
        }
    }
    SettingsGroup(title = stringResource(id = R.string.title_profile_personal_group)) {
        // Phase 559: sex as the stock glass dropdown
        // (theme-page style) instead of the click menu.
        // Unset stays a real entry so the row keeps
        // showing it; index == sex value (0/1/2).
        GlassDropdownPreference(
            title = stringResource(id = R.string.profile_sex),
            items = listOf(
                stringResource(id = R.string.profile_sex_unset),
                stringResource(id = R.string.profile_sex_male),
                stringResource(id = R.string.profile_sex_female),
            ),
            selectedIndex = sex.coerceIn(0, 2),
            onSelectedIndexChange = { index ->
                onSexChange?.invoke(index)
            },
            backdrop = rememberBlurGatedBackdrop(backdrop),
            enabled = !loading,
            showValue = true,
            renderInRootScaffold = false,
        )
        var introExpanded by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.animateContentSize(
                animationSpec = spring(
                    dampingRatio = 1f,
                    stiffness = 246.7f,
                    visibilityThreshold = IntSize.VisibilityThreshold,
                ),
                alignment = Alignment.TopStart,
            )
        ) {
            ProfileRow(
                label = stringResource(id = R.string.title_intro),
                onClick = { introExpanded = !introExpanded },
            ) {
                Text(
                    text = intro.ifEmpty {
                        stringResource(id = R.string.tip_no_intro)
                    },
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .placeholder(
                            visible = loading,
                            color = MiuixTheme.colorScheme.surface
                        )
                )
                ProfileChevron()
            }
            if (introExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    val context = LocalContext.current
                    CounterTextField(
                        value = intro,
                        onValueChange = { onIntroChange?.invoke(it) },
                        maxLength = 500,
                        countWhitespace = false,
                        onLengthBeyondRestrict = {
                            context.toastShort(R.string.toast_intro_length_beyond_restrict)
                        },
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.tip_no_intro),
                                style = MiuixTheme.textStyles.body1,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(
    label: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable { onClick() }
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Spacer(modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun ProfileChevron() {
    Spacer(modifier = Modifier.width(8.dp))
    Icon(
        imageVector = AppIcons.ChevronRightIcon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.size(20.dp)
    )
}
