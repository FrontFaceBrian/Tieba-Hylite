package com.huanchengfly.tieba.post.ui.page.settings.theme

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.layout.WindowInsets
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.state.ToggleableState
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import com.huanchengfly.tieba.post.ui.common.G2Capsule
import com.huanchengfly.tieba.post.ui.common.g2Rounded
import com.huanchengfly.tieba.post.ui.common.ProgressiveBlurEdge
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.github.panpf.sketch.fetch.newResourceUri
import com.godaddy.android.colorpicker.HsvColor
import com.godaddy.android.colorpicker.harmony.ColorHarmonyMode
import com.godaddy.android.colorpicker.harmony.HarmonyColorPicker
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.components.dialogs.CustomThemeDialog
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.putBoolean
import com.huanchengfly.tieba.post.putString
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.dynamicTonalPalette
import com.huanchengfly.tieba.post.ui.common.drawBackdropBase
import com.huanchengfly.tieba.post.ui.common.rememberWallpaperBackdropSource
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaSeed
import com.huanchengfly.tieba.post.ui.common.theme.compose.supportsSpec2025
import com.huanchengfly.tieba.post.ui.common.theme.compose.themePaletteStyle
import com.huanchengfly.tieba.post.ui.common.theme.compose.userPaletteStyle
import com.huanchengfly.tieba.post.ui.common.theme.compose.themeSeedColor
import com.huanchengfly.tieba.post.ui.widgets.compose.HyperGlassTitleBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapseChromeDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCollapseScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.extension.toHexString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconChip

@Destination
@Composable
fun AppThemePage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val themeValues = stringArrayResource(id = R.array.theme_values)
    val themeNames = stringArrayResource(id = R.array.themeNames)
    val currentTheme by remember { ThemeUtil.themeState }
    val themeSelection by remember { ThemeUtil.themeSelectionState }
    val isDynamicTheme by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("useDynamicColorTheme"),
        defaultValue = false
    )
    // Phase 372: Monet palette style + color spec picks.
    val paletteStyleKey by context.dataStore.collectPreferenceAsState(
        key = stringPreferencesKey(ThemeUtil.KEY_PALETTE_STYLE),
        defaultValue = ""
    )
    val userStyle = userPaletteStyle(paletteStyleKey)
    val useSpec2025 by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(ThemeUtil.KEY_COLOR_SPEC_2025),
        defaultValue = false
    )
    val colorSpec = if (useSpec2025) {
        ThemeColorSpec.Spec2025
    } else {
        ThemeColorSpec.Spec2021
    }
    val customPrimaryColorDialogState = rememberDialogState()
    var customPrimaryColor by remember {
        mutableStateOf(
            Color(
                App.ThemeDelegate.getColorByAttr(
                    context,
                    R.attr.colorPrimary,
                    ThemeUtil.THEME_CUSTOM
                )
            )
        )
    }
    var customToolbarPrimaryColor by rememberPreferenceAsMutableState(
        key = booleanPreferencesKey(
            ThemeUtil.KEY_CUSTOM_TOOLBAR_PRIMARY_COLOR
        ),
        defaultValue = false
    )
    var customStatusBarFontDark by rememberPreferenceAsMutableState(
        key = booleanPreferencesKey(
            ThemeUtil.KEY_CUSTOM_STATUS_BAR_FONT_DARK
        ),
        defaultValue = false
    )

    Dialog(
        dialogState = customPrimaryColorDialogState,
        title = {
            Text(
                text = stringResource(id = R.string.title_custom_theme),
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold
                ),
            )
        },
        buttons = {
            DialogPositiveButton(
                text = stringResource(id = R.string.button_finish),
                onClick = {
                    customStatusBarFontDark = customStatusBarFontDark || !customToolbarPrimaryColor
                    context.appPreferences.toolbarPrimaryColor = customToolbarPrimaryColor
                    context.appPreferences.customStatusBarFontDark = customStatusBarFontDark
                    // Phase 90: the custom color, the dynamic-theme
                    // opt-out and the theme switch are one atomic
                    // engine write now.
                    ThemeUtil.switchToCustomTheme(
                        CustomThemeDialog.toString(customPrimaryColor.toArgb())
                    )
                }
            )
            DialogNegativeButton(
                text = stringResource(id = R.string.button_cancel),
                onClick = {
                    customPrimaryColor = Color(
                        App.ThemeDelegate.getColorByAttr(
                            context,
                            R.attr.colorPrimary,
                            ThemeUtil.THEME_CUSTOM
                        )
                    )
                }
            )
        }
    ) {
        var useInput by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedContent(
                targetState = useInput,
                label = "",
                modifier = Modifier
                    .wrapContentHeight()
                    .animateContentSize()
            ) { input ->
                if (input) {
                    var inputHexColor by remember { mutableStateOf(customPrimaryColor.toHexString()) }
                    val lastValidColor by produceState(
                        initialValue = customPrimaryColor,
                        inputHexColor
                    ) {
                        if ("^#([0-9a-fA-F]{6})$".toRegex().matches(inputHexColor)) {
                            value = Color(inputHexColor.toColorInt())
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Spacer(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(lastValidColor)
                        )
                        // Miuix TextField: filled container instead of
                        // the Material outline; the focused border
                        // (and cursor, which follows it) keeps the
                        // theme primary.
                        TextField(
                            value = inputHexColor,
                            onValueChange = {
                                if ("^#([0-9a-fA-F]{0,6})$".toRegex().matches(it)) {
                                    inputHexColor = it
                                }
                            },
                            singleLine = true,
                            maxLines = 1,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.weight(1f),
                            colors = TextFieldDefaults.textFieldColors(
                                borderColor = ExtendedTheme.colors.primary,
                                labelColor = ExtendedTheme.colors.primary
                            )
                        )
                        IconButton(
                            onClick = {
                                customPrimaryColor = Color(inputHexColor.toColorInt())
                                useInput = false
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.CheckIcon,
                                contentDescription = stringResource(id = R.string.button_sure_default)
                            )
                        }
                    }
                } else {
                    Box {
                        HarmonyColorPicker(
                            harmonyMode = ColorHarmonyMode.ANALOGOUS,
                            color = HsvColor.from(customPrimaryColor),
                            onColorChanged = {
                                customPrimaryColor = it.toColor()
                            },
                            modifier = Modifier.sizeIn(maxWidth = 320.dp, maxHeight = 320.dp)
                        )

                        IconButton(
                            onClick = { useInput = true },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(
                                imageVector = AppIcons.BorderColorIcon,
                                contentDescription = stringResource(id = R.string.desc_input_color)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            customToolbarPrimaryColor =
                                !customToolbarPrimaryColor
                        }
                    )
            ) {
                Checkbox(
                    state = if (customToolbarPrimaryColor) {
                        ToggleableState.On
                    } else {
                        ToggleableState.Off
                    },
                    onClick = {
                        customToolbarPrimaryColor = !customToolbarPrimaryColor
                    },
                )
                Text(text = stringResource(id = R.string.tip_toolbar_primary_color), style = MiuixTheme.textStyles.body2)
            }

            if (customToolbarPrimaryColor) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                customStatusBarFontDark =
                                    !customStatusBarFontDark
                            }
                        )
                ) {
                    Checkbox(
                        state = if (customStatusBarFontDark) {
                            ToggleableState.On
                        } else {
                            ToggleableState.Off
                        },
                        onClick = {
                            customStatusBarFontDark = !customStatusBarFontDark
                        },
                    )
                    Text(text = stringResource(id = R.string.tip_status_bar_font), style = MiuixTheme.textStyles.body2)
                }
            }
        }
    }

    // Phase 78: HyperOS pass -- floating glass top row over
    // the theme list; entries become Miuix cards / G2 shapes.
    // Phase 114: the top row is the shared HyperGlassTitleBar
    // on the Miuix recording (the bespoke Kyant row and its
    // recording are retired, like the other pages in 112).
    SettingsScaffold(
        title = stringResource(id = R.string.title_theme),
        onBack = { navigator.navigateUp() },
    ) { backdrop ->
        SettingsGroup {
            val appearanceOptions = listOf(
                ThemeUtil.APPEARANCE_SYSTEM to
                    stringResource(id = R.string.theme_appearance_system),
                ThemeUtil.APPEARANCE_LIGHT to
                    stringResource(id = R.string.light_color),
                ThemeUtil.APPEARANCE_DARK to
                    stringResource(id = R.string.dark_color),
            )
            GlassDropdownPreference(
                title = stringResource(id = R.string.title_theme_appearance),
                items = appearanceOptions.map { it.second },
                selectedIndex = appearanceOptions.indexOfFirst {
                    it.first == themeSelection.appearance
                }.coerceAtLeast(0),
                onSelectedIndexChange = { index ->
                    appearanceOptions.getOrNull(index)?.let {
                        ThemeUtil.setAppearance(it.first)
                    }
                },
                backdrop = backdrop,
                showValue = true,
                renderInRootScaffold = false,
                startAction = {
                    Row {
                        SettingsIconChip(
                            icon = AppIcons.DisplayBrightnessIcon,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
            )
            // Phase 372: Monet palette style. First entry is
            // "follow the theme" (no stored pick = the
            // pre-372 per-theme logic); an explicit style
            // overrides it for every theme, grey/amoled
            // included. Dynamic theme ignores the style
            // (platform colors), hence the summary.
            val paletteStyleOptions = listOf<Pair<ThemePaletteStyle?, Int>>(
                null to R.string.palette_style_follow,
                ThemePaletteStyle.TonalSpot to
                    R.string.palette_style_tonal_spot,
                ThemePaletteStyle.Neutral to
                    R.string.palette_style_neutral,
                ThemePaletteStyle.Vibrant to
                    R.string.palette_style_vibrant,
                ThemePaletteStyle.Expressive to
                    R.string.palette_style_expressive,
                ThemePaletteStyle.Rainbow to
                    R.string.palette_style_rainbow,
                ThemePaletteStyle.FruitSalad to
                    R.string.palette_style_fruit_salad,
                ThemePaletteStyle.Monochrome to
                    R.string.palette_style_monochrome,
                ThemePaletteStyle.Fidelity to
                    R.string.palette_style_fidelity,
                ThemePaletteStyle.Content to
                    R.string.palette_style_content,
                ThemePaletteStyle.Cmf to R.string.palette_style_cmf,
            )
            GlassDropdownPreference(
                title = stringResource(id = R.string.title_palette_style),
                items = paletteStyleOptions.map {
                    stringResource(id = it.second)
                },
                selectedIndex = paletteStyleOptions.indexOfFirst {
                    it.first == userStyle
                }.coerceAtLeast(0),
                onSelectedIndexChange = { index ->
                    paletteStyleOptions.getOrNull(index)?.let {
                        context.dataStore.putString(
                            ThemeUtil.KEY_PALETTE_STYLE,
                            it.first?.name,
                        )
                    }
                },
                backdrop = backdrop,
                summary = if (isDynamicTheme) {
                    stringResource(
                        id = R.string.summary_palette_style_dynamic
                    )
                } else {
                    null
                },
                showValue = true,
                renderInRootScaffold = false,
                startAction = {
                    Row {
                        SettingsIconChip(
                            icon = AppIcons.ColorLensIcon,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
            )
            // Phase 372: color spec dropdown. Miuix only
            // honors 2025 for TonalSpot/Neutral/Vibrant/
            // Expressive (Cmf is always 2026); other styles
            // downgrade to 2021 internally, said in summary.
            val effectiveStyle = userStyle
                ?: themePaletteStyle(currentTheme)
            GlassDropdownPreference(
                title = stringResource(
                    id = R.string.title_color_spec
                ),
                items = listOf(
                    stringResource(
                        id = R.string.color_spec_2021
                    ),
                    stringResource(
                        id = R.string.color_spec_2025
                    ),
                ),
                selectedIndex = if (useSpec2025) 1 else 0,
                onSelectedIndexChange = { index ->
                    context.dataStore.putBoolean(
                        ThemeUtil.KEY_COLOR_SPEC_2025,
                        index == 1,
                    )
                },
                backdrop = backdrop,
                summary = when {
                    isDynamicTheme -> stringResource(
                        id = R.string
                            .summary_palette_style_dynamic
                    )
                    useSpec2025 &&
                        !effectiveStyle.supportsSpec2025() ->
                        stringResource(
                            id = R.string
                                .summary_color_spec_2025_unsupported
                        )
                    else -> null
                },
                showValue = true,
                renderInRootScaffold = false,
                startAction = {
                    Row {
                        SettingsIconChip(
                            icon = AppIcons
                                .DashboardCustomizeIcon,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                },
            )
        }
        SettingsGroup {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ThemeItem(
                    themeName = stringResource(
                        id = R.string.title_dynamic_theme
                    ),
                    themeValue = "",
                    primaryColor = ExtendedTheme.colors.primary,
                    accentColor = ExtendedTheme.colors.primary,
                    contentColor = ExtendedTheme.colors.windowBackground,
                    selected = isDynamicTheme,
                    onClick = { ThemeUtil.setUseDynamicTheme(true) },
                )
            }
            ThemeItem(
                themeName = stringResource(id = R.string.title_custom_color),
                themeValue = "",
                primaryColor = customPrimaryColor,
                accentColor = customPrimaryColor,
                contentColor = ExtendedTheme.colors.windowBackground,
                selected = !isDynamicTheme &&
                    currentTheme == ThemeUtil.THEME_CUSTOM,
                onClick = { customPrimaryColorDialogState.show() },
            )
        }
        SettingsGroup {
            themeValues.forEachIndexed { index, item ->
                // Phase 372: preview generates with the same
                // style/spec the theme itself would use.
                val previewController = remember(
                    item,
                    userStyle,
                    colorSpec,
                ) {
                    ThemeController(
                        colorSchemeMode = if (ThemeUtil.isNightMode(item)) {
                            ColorSchemeMode.MonetDark
                        } else {
                            ColorSchemeMode.MonetLight
                        },
                        keyColor = themeSeedColor(item),
                        colorSpec = colorSpec,
                        paletteStyle = userStyle
                            ?: themePaletteStyle(item),
                    )
                }
                var previewColors = previewController.currentColors()
                if (item == ThemeUtil.THEME_GREY_DARK ||
                    item == ThemeUtil.THEME_AMOLED_DARK
                ) {
                    previewColors = previewColors.copy(primary = TiebaSeed)
                }
                ThemeItem(
                    themeName = themeNames[index],
                    themeValue = item,
                    primaryColor = previewColors.primary,
                    accentColor = previewColors.primaryContainer,
                    contentColor = previewColors.onBackground,
                    selected = !isDynamicTheme && currentTheme == item,
                    onClick = {
                        ThemeUtil.switchTheme(item)
                        ThemeUtil.setUseDynamicTheme(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun ThemeItem(
    themeName: String,
    themeValue: String,
    primaryColor: Color,
    accentColor: Color,
    contentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // Phase 78: theme entries ride in Miuix cards like the
    // rest of the app.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(
                onClickLabel = themeName,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            primaryColor,
                            accentColor,
                        )
                    )
                )
                .padding(9.dp),
        ) {
            if (ThemeUtil.isNightMode(themeValue)) {
                Icon(
                    imageVector = AppIcons.NightsStayIcon,
                    contentDescription = stringResource(id = R.string.desc_night_theme),
                    tint = contentColor
                )
            }
        }
        Text(
            text = themeName,
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = AppIcons.CheckIcon,
                contentDescription = stringResource(id = R.string.desc_checked),
                tint = ExtendedTheme.colors.primary
            )
        }
    }
}
