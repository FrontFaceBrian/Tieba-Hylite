package com.huanchengfly.tieba.post.ui.page.user.edit

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.eygraber.compose.placeholder.placeholder
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.CounterTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasContract
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.yalantis.ucrop.UCrop
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.filterIsInstance
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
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

    val pickMediasLauncher = rememberLauncherForActivityResult(
        PickMediasContract
    ) { result ->
        if (result.uris.isNotEmpty()) {
            val sourceUri = result.uris[0]
            Glide.with(context)
                .asFile()
                .load(sourceUri)
                .into(object : CustomTarget<File>() {
                    override fun onLoadCleared(placeholder: Drawable?) {}

                    override fun onResourceReady(
                        resource: File,
                        transition: Transition<in File>?
                    ) {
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
                    }
                })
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .glassRecord(dualBackdrops)
                    .padding(paddingValues)
                    .nestedScroll(
                        topBarScrollBehavior.nestedScrollConnection,
                    )
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(glassTopClearance() + CollapseChromeDefaults.LargeTitleBlockHeight + 8.dp))
                EditProfileCard(
                    portrait = uiState.portrait,
                    name = uiState.name,
                    nickName = if (uiState.isLoading) "" else nickName,
                    sex = if (uiState.isLoading) 0 else sex,
                    intro = if (uiState.isLoading) "" else (intro ?: ""),
                    loading = uiState.isLoading,
                    onNickNameChange = { nickName = it },
                    onIntroChange = { intro = it },
                    onUploadPortrait = { viewModel.send(EditProfileIntent.UploadPortraitStart) },
                    onSexChange = { sex = it }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        GlassCollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_activity_edit_profile),
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = scrollState.value > 0,
            onBack = { navigator.navigateUp() },
        )
        if (!uiState.isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 12.dp, top = 8.dp)
                    .shadow(6.dp, G2Capsule)
                    .clip(G2Capsule)
                    .miuixRecipeGlass(
                        backdrop = dualBackdrops.miuix,
                        shape = G2Capsule,
                    )
                    .debounceClickable(onClick = {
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
                    })
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = AppIcons.SaveIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = glassContentColor()
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.button_save_profile),
                    style = MiuixTheme.textStyles.body2,
                    color = glassContentColor()
                )
            }
        }
    }
}

@Composable
fun EditProfileCard(
    portrait: String,
    name: String,
    nickName: String,
    sex: Int,
    intro: String,
    loading: Boolean,
    onNickNameChange: ((String) -> Unit)? = null,
    onIntroChange: ((String) -> Unit)? = null,
    onUploadPortrait: (() -> Unit)? = null,
    onSexChange: ((Int) -> Unit)? = null,
) {
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        colors = hyperCardColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .align(Alignment.CenterHorizontally)
                    .placeholder(visible = loading, color = MiuixTheme.colorScheme.surface)
            ) {
                AsyncImage(
                    imageUri = StringUtil.getAvatarUrl(portrait),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    modifier = Modifier
                        .background(color = Color(0x77000000))
                        .fillMaxSize(),
                    onClick = {
                        onUploadPortrait?.invoke()
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.PhotoCameraIcon,
                        contentDescription = stringResource(id = R.string.upload_portrait),
                        modifier = Modifier.size(24.dp),
                        tint = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            ProfileFieldRow(label = stringResource(id = R.string.title_username)) {
                Text(
                    text = name,
                    style = MiuixTheme.textStyles.body1,
                    color = ExtendedTheme.colors.textDisabled,
                    modifier = Modifier.placeholder(
                        visible = loading,
                        color = MiuixTheme.colorScheme.surface
                    )
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            ProfileFieldRow(label = stringResource(id = R.string.title_nickname)) {
                BaseTextField(
                    value = nickName,
                    onValueChange = { onNickNameChange?.invoke(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(
                            visible = loading,
                            color = MiuixTheme.colorScheme.surface
                        ),
                    singleLine = true,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            ProfileFieldRow(label = stringResource(id = R.string.profile_sex)) {
                val menuState = rememberMenuState()
                ClickMenu(
                    menuContent = {
                        ListSinglePicker(
                            itemTitles = persistentListOf(
                                stringResource(id = R.string.profile_sex_male),
                                stringResource(id = R.string.profile_sex_female)
                            ),
                            itemValues = persistentListOf(1, 2),
                            selectedPosition = if (sex == 1) 0 else if (sex == 2) 1 else -1,
                            onItemSelected = { _, _, value, _ ->
                                onSexChange?.invoke(value)
                                dismiss()
                            }
                        )
                    },
                    menuState = menuState,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .placeholder(
                                visible = loading,
                                color = MiuixTheme.colorScheme.surface
                            )
                    ) {
                        Text(
                            text = stringResource(
                                id = when (sex) {
                                    1 -> R.string.profile_sex_male
                                    2 -> R.string.profile_sex_female
                                    else -> R.string.profile_sex_unset
                                }
                            ),
                            style = MiuixTheme.textStyles.body1,
                            color = ExtendedTheme.colors.text,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRightIcon,
                            contentDescription = null,
                            tint = ExtendedTheme.colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = R.string.title_intro),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.headline2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(
                            visible = loading,
                            color = MiuixTheme.colorScheme.surface
                        ),
                )
            }
        }
    }
}

@Composable
private fun ProfileFieldRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.headline2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(72.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}
