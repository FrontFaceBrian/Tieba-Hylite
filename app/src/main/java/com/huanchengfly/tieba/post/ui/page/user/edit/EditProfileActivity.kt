package com.huanchengfly.tieba.post.ui.page.user.edit

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.github.panpf.sketch.compose.AsyncImage
import com.eygraber.compose.placeholder.material.placeholder
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.R
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.glassContentColor
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.miuixRecipeGlass
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import com.huanchengfly.tieba.post.activities.BaseActivity
import com.huanchengfly.tieba.post.arch.collectIn
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.widgets.compose.ActionItem
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.CounterTextField
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ColorUtils
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.registerPickMediasLauncher
import com.huanchengfly.tieba.post.utils.requestPermission
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.yalantis.ucrop.UCrop
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import java.io.File

@AndroidEntryPoint
class EditProfileActivity : BaseActivity<Nothing>() {
    private val uCropLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                viewModel.send(EditProfileIntent.UploadPortrait(File(cacheDir, "cropped_portrait")))
            } else if (it.resultCode == UCrop.RESULT_ERROR) {
                val cropError = UCrop.getError(it.data!!)
                cropError!!.printStackTrace()
            }
        }

    private val pickMediasLauncher =
        registerPickMediasLauncher { (_, uris) ->
            if (uris.isNotEmpty()) {
                val sourceUri = uris[0]
                Glide.with(this)
                    .asFile()
                    .load(sourceUri)
                    .into(object : CustomTarget<File>() {
                        override fun onLoadCleared(placeholder: Drawable?) {}

                        override fun onResourceReady(
                            resource: File,
                            transition: Transition<in File>?
                        ) {
                            val sourceFileUri = Uri.fromFile(resource)
                            val destUri = Uri.fromFile(File(cacheDir, "cropped_portrait"))
                            val intent = UCrop.of(sourceFileUri, destUri)
                                .withAspectRatio(1f, 1f)
                                .withOptions(UCrop.Options().apply {
                                    setShowCropFrame(true)
                                    setShowCropGrid(true)
                                    setToolbarColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorPrimary
                                        )
                                    )
                                    setToolbarWidgetColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorTextOnPrimary
                                        )
                                    )
                                    setActiveControlsWidgetColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorAccent
                                        )
                                    )
                                    setLogoColor(
                                        ThemeUtils.getColorByAttr(
                                            this@EditProfileActivity,
                                            R.attr.colorPrimary
                                        )
                                    )
                                    setCompressionFormat(Bitmap.CompressFormat.JPEG)
                                }
                                )
                                .getIntent(this@EditProfileActivity)
                            uCropLauncher.launch(intent)
                        }
                    })
            }
            }

    private val viewModel: EditProfileViewModel by viewModels()

    private val intents by lazy {
        merge(
            flowOf(EditProfileIntent.Init(AccountUtil.getUid() ?: "0"))
        )
    }
    private val handler = Handler(Looper.getMainLooper())
    override val isNeedImmersionBar: Boolean
        get() = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            TiebaLiteTheme {
                val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
                SideEffect {
                    val statusBarDarkIcons = ThemeUtil.isStatusBarFontDark()
                    val navigationBarDarkIcons = ThemeUtil.isNavigationBarFontDark()

                    systemUIBarsTweaker.tweakStatusBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = statusBarDarkIcons
                        )
                    )
                    systemUIBarsTweaker.tweakNavigationBarStyle(
                        SystemBarStyle(
                            color = Color.Transparent,
                            darkIcons = navigationBarDarkIcons
                        )
                    )
                }
                PageEditProfile(viewModel, onBackPressed = { onBackPressed() })
            }
        }
        handler.post {
            intents.onEach(viewModel::send).launchIn(lifecycleScope)
        }
        viewModel.uiEventFlow
            .filterIsInstance<EditProfileEvent>()
            .collectIn(this) { handleEvent(it) }
    }

    private fun handleEvent(event: EditProfileEvent) {
        when (event) {
            is EditProfileEvent.Init.Fail -> {
                toastShort(event.toast)
            }

            is EditProfileEvent.Submit.Result -> {
                if (event.success) {
                    if (event.changed) toastShort(R.string.toast_success)
                    finish()
                } else {
                    toastShort(event.message)
                }
            }

            EditProfileEvent.UploadPortrait.Pick -> {
                if (shouldUsePhotoPicker()) {
                    pickMediasLauncher.launch(PickMediasRequest(mediaType = PickMediasRequest.ImageOnly))
                } else {
                    requestPermission {
                        permissions = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            listOf(
                                PermissionUtils.READ_EXTERNAL_STORAGE,
                                PermissionUtils.WRITE_EXTERNAL_STORAGE
                            )
                        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            listOf(
                                PermissionUtils.READ_EXTERNAL_STORAGE
                            )
                        } else {
                            listOf(PermissionUtils.READ_MEDIA_IMAGES)
                        }
                        description = context.getString(R.string.tip_permission_storage)
                        onGranted = {
                            pickMediasLauncher.launch(PickMediasRequest(mediaType = PickMediasRequest.ImageOnly))
                        }
                        onDenied = {
                            toastShort(R.string.toast_no_permission_upload_portrait)
                        }
                    }
                }
            }

            is EditProfileEvent.UploadPortrait.Fail -> toastShort(event.error)
            is EditProfileEvent.UploadPortrait.Success -> toastShort(event.message)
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
    color: Color = ExtendedTheme.colors.background,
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
                    .placeholder(visible = loading, color = MaterialTheme.colors.surface)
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
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = stringResource(id = R.string.upload_portrait),
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.Center),
                        tint = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            ProfileFieldRow(label = stringResource(id = R.string.title_username)) {
                Text(
                    text = name,
                    color = ExtendedTheme.colors.textDisabled,
                    modifier = Modifier.placeholder(
                        visible = loading,
                        color = MaterialTheme.colors.surface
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
                            color = MaterialTheme.colors.surface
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
                                color = MaterialTheme.colors.surface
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
                            color = ExtendedTheme.colors.text,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_round_chevron_right),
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
                fontSize = 15.sp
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
                    placeholder = { Text(text = stringResource(id = R.string.tip_no_intro)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(
                            visible = loading,
                            color = MaterialTheme.colors.surface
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
        MiuixText(
            text = label,
            fontSize = 15.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(72.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

/**
 * Phase 200: the edit-profile page rebuilt in the
 * Miuix glass style -- the Material scaffold, toolbar
 * and card are gone, the sex picker is the glass
 * morph menu the rest of the app uses instead of the
 * abrupt legacy dialog, and saving rides a floating
 * glass capsule. The view model, intents and the
 * avatar pick/crop flow are unchanged.
 */
@Composable
fun PageEditProfile(
    viewModel: EditProfileViewModel,
    onBackPressed: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val scrollState = rememberScrollState()
    val collapseState = rememberCollapseScrollState(scrollState)
    // Local edits, (re)initialised from the loaded
    // profile whenever a load completes.
    var sex by remember(uiState.isLoading) { mutableIntStateOf(uiState.sex) }
    val birthdayTime by remember(uiState.isLoading) { mutableLongStateOf(uiState.birthdayTime) }
    val birthdayShowStatus by remember(uiState.isLoading) { mutableStateOf(uiState.birthdayShowStatus) }
    var intro by remember(uiState.isLoading) { mutableStateOf(uiState.intro) }
    var nickName by remember(uiState.isLoading) { mutableStateOf(uiState.nickName) }
    Box(modifier = Modifier.fillMaxSize()) {
        MyScaffold(
            modifier = Modifier.glassRecord(dualBackdrops),
            backgroundColor = Color.Transparent,
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(glassTopClearance() + 8.dp))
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
        CollapsingTopBar(
            backdrop = dualBackdrops.miuix,
            title = stringResource(id = R.string.title_activity_edit_profile),
            scrollState = collapseState,
            onBack = onBackPressed,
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
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_round_save_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = glassContentColor()
                )
                Spacer(modifier = Modifier.width(6.dp))
                MiuixText(
                    text = stringResource(id = R.string.button_save_profile),
                    fontSize = 14.sp,
                    color = glassContentColor()
                )
            }
        }
    }
}

@Preview
@Composable
fun EditProfileCardPreview() {
    EditProfileCard(
        portrait = "",
        name = "test",
        nickName = "test",
        sex = 1,
        intro = "test",
        loading = false,
        color = Color.White
    )
}

@Preview
@Composable
fun EditProfileCardLoadingPreview() {
    EditProfileCard(
        portrait = "",
        name = "",
        nickName = "",
        sex = 0,
        intro = "",
        loading = true,
        color = Color.White
    )
}
