package com.huanchengfly.tieba.post.ui.page.settings.theme

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.layout.WindowInsets
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.isSystemInDarkTheme
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.HsvHueSlider
import top.yukonga.miuix.kmp.basic.HsvSaturationSlider
import top.yukonga.miuix.kmp.basic.HsvValueSlider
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.components.dialogs.CustomThemeDialog
import com.huanchengfly.tieba.post.goToActivity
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
import com.huanchengfly.tieba.post.ui.common.theme.compose.withNativePageBackground
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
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
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import com.huanchengfly.tieba.post.ui.page.settings.SettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.SettingsGroup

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
    // Phase 574: accent "default" = Miuix native blue.
    val useMiuixDefaultAccent by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                ThemeUtil.KEY_USE_MIUIX_DEFAULT_ACCENT
            ),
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
    // Phase 391: pure-black background overlay preference.
    val pureBlackBackground by context.dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                ThemeUtil.KEY_PURE_BLACK_BACKGROUND
            ),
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

    // Phase 384: theme page rebuilt after the Miuix example
    // ThemeSettingsPage (user screenshot): light/dark preview
    // cards, one grouped card (follow system / Monet / accent /
    // palette style / color spec / pure black). Phase 549:
    // preset theme list below the card removed at user
    // request (presets pickable via their own dropdown
    // since 577). Phase 387: interface/blur group
    // removed at user request (blur switch stays in custom
    // settings).
    // All preference keys and the 373 stock top bar (via
    // SettingsScaffold) are unchanged.
    SettingsScaffold(
        title = stringResource(id = R.string.title_theme_settings),
        onBack = { navigator.navigateUp() },
    ) { backdrop ->
        val systemDark = isSystemInDarkTheme()
        val effectiveDark = when (themeSelection.appearance) {
            ThemeUtil.APPEARANCE_DARK -> true
            ThemeUtil.APPEARANCE_LIGHT -> false
            else -> systemDark
        }
        // Preview palettes mirror TiebaLiteTheme resolution per
        // side: dynamic seed (platform accent, 374/376), custom
        // seed on either slot (413: both), else the side
        // theme's seed, generated with the effective style/spec.
        val configuration = LocalConfiguration.current
        val dynamicSeed = remember(configuration, isDynamicTheme) {
            if (isDynamicTheme &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                Color(
                    context.resources.getColor(
                        android.R.color.system_accent1_500,
                        context.theme,
                    )
                )
            } else {
                null
            }
        }
        val lightSeed = when {
            dynamicSeed != null -> dynamicSeed
            themeSelection.lightTheme == ThemeUtil.THEME_CUSTOM ->
                customPrimaryColor
            else -> themeSeedColor(themeSelection.lightTheme)
        }
        val darkSeed = when {
            dynamicSeed != null -> dynamicSeed
            themeSelection.darkTheme == ThemeUtil.THEME_CUSTOM ->
                customPrimaryColor
            else -> themeSeedColor(themeSelection.darkTheme)
        }
        val lightPreviewController = remember(
            lightSeed,
            userStyle,
            themeSelection.lightTheme,
            colorSpec,
        ) {
            ThemeController(
                colorSchemeMode = ColorSchemeMode.MonetLight,
                keyColor = lightSeed,
                colorSpec = colorSpec,
                paletteStyle = userStyle
                    ?: themePaletteStyle(themeSelection.lightTheme),
            )
        }
        val darkPreviewController = remember(
            darkSeed,
            userStyle,
            themeSelection.darkTheme,
            colorSpec,
        ) {
            ThemeController(
                colorSchemeMode = ColorSchemeMode.MonetDark,
                keyColor = darkSeed,
                colorSpec = colorSpec,
                paletteStyle = userStyle
                    ?: themePaletteStyle(themeSelection.darkTheme),
            )
        }
        // Phase 574: previews mirror the native default
        // accent while Monet is off (dynamicSeed == null),
        // same condition as TiebaLiteTheme.
        val nativeDefaultPreview =
            useMiuixDefaultAccent && dynamicSeed == null
        var darkPreviewColors = if (nativeDefaultPreview) {
            // Phase 575: native page layering, as in
            // TiebaLiteTheme.
            darkColorScheme().withNativePageBackground()
        } else {
            darkPreviewController.currentColors()
        }
        if (dynamicSeed == null && !nativeDefaultPreview) {
            darkPreviewColors = when (themeSelection.darkTheme) {
                ThemeUtil.THEME_GREY_DARK ->
                    darkPreviewColors.copy(primary = TiebaSeed)
                ThemeUtil.THEME_AMOLED_DARK -> darkPreviewColors.copy(
                    primary = TiebaSeed,
                    background = Color.Black,
                    surfaceContainer = Color(0xFF101010),
                )
                else -> darkPreviewColors
            }
        }
        // Phase 391: preview mirrors the pure-black overlay:
        // only the background goes black on the current
        // palette (cards keep surfaceContainer), dynamic
        // theme included -- same tokens as TiebaLiteTheme.
        if (pureBlackBackground) {
            darkPreviewColors = darkPreviewColors.copy(
                background = Color.Black,
                surface = Color.Black,
            )
        }
        // Phase 581: preview cards untinted, matching
        // the retired phase-573 card tint.
        val lightPreviewColors = if (nativeDefaultPreview) {
            lightColorScheme().withNativePageBackground()
        } else {
            lightPreviewController.currentColors()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThemeModePreview(
                title = stringResource(id = R.string.light_color),
                colors = lightPreviewColors,
                isSelected = !effectiveDark,
                onClick = {
                    ThemeUtil.setAppearance(ThemeUtil.APPEARANCE_LIGHT)
                },
                modifier = Modifier.weight(1f),
            )
            ThemeModePreview(
                title = stringResource(id = R.string.dark_color),
                colors = darkPreviewColors,
                isSelected = effectiveDark,
                onClick = {
                    ThemeUtil.setAppearance(ThemeUtil.APPEARANCE_DARK)
                },
                modifier = Modifier.weight(1f),
            )
        }
        SettingsGroup {
            SwitchPreference(
                title = stringResource(
                    id = R.string.theme_appearance_system
                ),
                checked = themeSelection.appearance ==
                    ThemeUtil.APPEARANCE_SYSTEM,
                onCheckedChange = { follow ->
                    ThemeUtil.setAppearance(
                        when {
                            follow -> ThemeUtil.APPEARANCE_SYSTEM
                            effectiveDark -> ThemeUtil.APPEARANCE_DARK
                            else -> ThemeUtil.APPEARANCE_LIGHT
                        }
                    )
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchPreference(
                    title = stringResource(
                        id = R.string.title_enable_monet
                    ),
                    checked = isDynamicTheme,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            ThemeUtil.setUseDynamicTheme(true)
                        } else {
                            // Phase 576: turning Monet off
                            // returns straight to the default
                            // theme (Miuix native blue), not
                            // to whatever preset/custom accent
                            // sat underneath it.
                            ThemeUtil.setUseMiuixDefaultAccent()
                        }
                    },
                )
            }
            // Phase 587: the accent row is a plain
            // "custom accent colour" arrow row; tapping
            // it opens the custom colour dialog
            // directly. Phase 577 moved the preset
            // themes into their own dropdown below and
            // phase 578 moved "default" (the Miuix
            // native blue with Monet off, 574) in there
            // too, which left this row a one-item
            // dropdown; it is no longer a dropdown.
            // The Monet switch above overlays dynamic
            // colour, and turning it off returns
            // straight to the default accent (576);
            // saving in the dialog switches to the
            // custom theme as before.
            ArrowPreference(
                title = stringResource(
                    id = R.string.title_custom_accent_color
                ),
                onClick = {
                    customPrimaryColorDialogState.show()
                },
            )
            // Phase 577: preset themes in their own
            // dropdown (user asked to pull them out of
            // the accent dropdown; a dropdown, not a
            // list section). Phase 578: "default" sits
            // at the head of this dropdown too. Picking
            // a preset keeps the old behaviour
            // (switchTheme + dynamic off, appearance
            // follows the pick) and clears the native
            // flag; picking default sets it. While a
            // custom colour is active nothing here is
            // selected (selectedIndex -1, no value).
            GlassDropdownPreference(
                title = stringResource(
                    id = R.string.title_preset_theme
                ),
                items = listOf(
                    stringResource(id = R.string.accent_default)
                ) + themeNames.toList(),
                selectedIndex = when {
                    useMiuixDefaultAccent -> 0
                    currentTheme == ThemeUtil.THEME_CUSTOM -> -1
                    else -> themeValues.indexOf(currentTheme)
                        .let { if (it < 0) -1 else it + 1 }
                },
                onSelectedIndexChange = { index ->
                    if (index == 0) {
                        ThemeUtil.setUseMiuixDefaultAccent()
                    } else {
                        themeValues.getOrNull(index - 1)?.let {
                            ThemeUtil.switchTheme(it)
                            ThemeUtil.setUseDynamicTheme(false)
                        }
                    }
                },
                backdrop = rememberBlurGatedBackdrop(backdrop),
                showValue = true,
                renderInRootScaffold = false,
            )
            // Phase 372: Monet palette style. First entry is
            // "follow the theme" (no stored pick = the
            // pre-372 per-theme logic); an explicit style
            // overrides it for every theme, grey/amoled
            // included. Phase 374: dynamic theme honors an
            // explicit pick too (platform accent as seed).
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
                backdrop = rememberBlurGatedBackdrop(backdrop),
                showValue = true,
                renderInRootScaffold = false,
            )
            // Phase 372: color spec dropdown. Miuix only
            // honors 2025 for TonalSpot/Neutral/Vibrant/
            // Expressive. Phase 382: Cmf always generates
            // with the 2026 spec, so the row shows 2026
            // and is disabled (faded, no menu). Phase 383:
            // styles without 2025 support likewise show
            // the 2021 spec they actually generate with
            // and lock the row. In both cases the stored
            // 2021/2025 pick is left untouched and returns
            // for a style that honors it.
            val effectiveStyle = userStyle
                ?: themePaletteStyle(currentTheme)
            val isCmfStyle =
                effectiveStyle == ThemePaletteStyle.Cmf
            val specRowLocked = isCmfStyle ||
                !effectiveStyle.supportsSpec2025()
            GlassDropdownPreference(
                title = stringResource(
                    id = R.string.title_color_spec
                ),
                // 2026 is display-only under Cmf (row
                // disabled); other styles never see it in
                // the menu.
                items = if (isCmfStyle) {
                    listOf(
                        stringResource(
                            id = R.string.color_spec_2021
                        ),
                        stringResource(
                            id = R.string.color_spec_2025
                        ),
                        stringResource(
                            id = R.string.color_spec_2026
                        ),
                    )
                } else {
                    listOf(
                        stringResource(
                            id = R.string.color_spec_2021
                        ),
                        stringResource(
                            id = R.string.color_spec_2025
                        ),
                    )
                },
                selectedIndex = when {
                    isCmfStyle -> 2
                    // Locked to the actual 2021 generation
                    // for styles without 2025 support; the
                    // stored pick is not overwritten.
                    specRowLocked -> 0
                    useSpec2025 -> 1
                    else -> 0
                },
                onSelectedIndexChange = { index ->
                    // Index 2 (2026) is display-only for Cmf;
                    // the row is disabled then, never store it.
                    if (index <= 1) {
                        context.dataStore.putBoolean(
                            ThemeUtil.KEY_COLOR_SPEC_2025,
                            index == 1,
                        )
                    }
                },
                backdrop = rememberBlurGatedBackdrop(backdrop),
                enabled = !specRowLocked,
                summary = when {
                    !isCmfStyle &&
                        !effectiveStyle.supportsSpec2025() ->
                        stringResource(
                            id = R.string
                                .summary_color_spec_2025_unsupported
                        )
                    else -> null
                },
                showValue = true,
                renderInRootScaffold = false,
            )
            // Phase 391: pure black is an overlay on the
            // current theme (background tokens only), not a
            // switch to the AMOLED theme; toggling it does
            // not flip the appearance (the summary says it
            // applies in dark mode). A selection still on
            // the AMOLED slot from 384 reads as on and is
            // normalized by setPureBlackBackground on the
            // first toggle. Phase 398: in light mode the
            // row is disabled (faded, no toggle) since the
            // overlay only applies in dark; the stored
            // preference is left untouched and the row
            // re-enables in dark. The row has no icon
            // (384), so the stock disabled colors fade
            // title/summary/switch together.
            SwitchPreference(
                title = stringResource(
                    id = R.string.title_pure_black_background
                ),
                summary = stringResource(
                    id = R.string.summary_pure_black_background
                ),
                checked = pureBlackBackground ||
                    themeSelection.darkTheme ==
                    ThemeUtil.THEME_AMOLED_DARK,
                onCheckedChange = {
                    ThemeUtil.setPureBlackBackground(it)
                },
                enabled = effectiveDark,
            )
        }
        // Phase 407: custom accent dialog composed inside
        // SettingsScaffold so it samples the recorded column
        // (true-glass panel, 364); it previously sat outside
        // and fell back to the opaque container. GlassDialog
        // only registers state with the root host (362), so
        // composing it in the scroll column is safe.
        Dialog(
            dialogState = customPrimaryColorDialogState,
            backdrop = rememberBlurGatedBackdrop(backdrop),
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
                        // Phase 415: the toolbar-primary /
                        // status-bar-font checkboxes are gone
                        // at user request. The preferences are
                        // still read elsewhere (toolbar color,
                        // status-bar font), so pin them to the
                        // old unchecked defaults on save:
                        // toolbar does not follow the accent,
                        // status-bar font dark in light mode.
                        context.appPreferences.toolbarPrimaryColor = false
                        context.appPreferences.customStatusBarFontDark = true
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
                            // Phase 588: stock ColorPicker has no
                            // showAlpha switch and the accent seed
                            // must stay opaque, so compose the
                            // preview + HSV sliders from the stock
                            // Hsv*Slider parts and drop alpha.
                            AccentColorPicker(
                                color = customPrimaryColor,
                                onColorChanged = {
                                    customPrimaryColor = it
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 48.dp)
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
            }
        }
    }
}

/**
 * Phase 588: Miuix ColorPicker layout (preview capsule + HSV
 * sliders, 12dp spacing) without the alpha slider, built from
 * the stock Hsv*Slider components.
 */
@Composable
private fun AccentColorPicker(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialHsv = remember {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(color.toArgb(), it)
        }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    fun emit() {
        onColorChanged(
            Color(
                android.graphics.Color.HSVToColor(
                    floatArrayOf(hue, saturation, value)
                )
            )
        )
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(CircleShape)
                .background(color)
        )
        HsvHueSlider(
            currentHue = hue,
            onHueChanged = {
                hue = it * 360f
                emit()
            },
        )
        HsvSaturationSlider(
            currentHue = hue,
            currentSaturation = saturation,
            onSaturationChanged = {
                saturation = it
                emit()
            },
        )
        HsvValueSlider(
            currentHue = hue,
            currentSaturation = saturation,
            currentValue = value,
            onValueChanged = {
                value = it
                emit()
            },
        )
    }
}

/**
 * Phase 384: light/dark preview card after the Miuix example
 * ThemeModePreview -- squircle illustration with two panel
 * rows, primary squircle border + label when selected.
 */
@Composable
private fun ThemeModePreview(
    title: String,
    colors: Colors,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MiuixCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.RadioButton
            selected = isSelected
        },
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(vertical = 6.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        pressFeedbackType = rememberCardPressFeedbackType(),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = 3.dp,
                    color = if (isSelected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    cornerRadius = 26.dp,
                )
                .padding(6.dp),
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .squircleClip(20.dp)
                    .drawWithCache {
                        val bgColor = colors.background
                        // First row carries the theme tint
                        // (primaryContainer, cf. phase 377);
                        // second row is the neutral panel.
                        val accentPanelColor = colors.primaryContainer
                        val accentLineColor = colors.onPrimaryContainer
                        val panelColor = colors.surfaceContainer
                        val lineColor = colors.onSurfaceContainer
                        onDrawBehind {
                            drawRect(color = bgColor)
                            val unitX = size.width / 680f
                            val unitY = size.height / 680f
                            val cornerUnit = minOf(unitX, unitY)
                            val panelSize = Size(584f * unitX, 176f * unitY)
                            val panelCorner = CornerRadius(44f * cornerUnit)
                            val lineCorner = CornerRadius(12f * cornerUnit)
                            val lineX = 112f * unitX
                            val lineH = 24f * unitY
                            for (i in ThemeIllustrationRowTops.indices) {
                                val top = ThemeIllustrationRowTops[i]
                                val rowLineColor =
                                    if (i == 0) accentLineColor else lineColor
                                drawRoundRect(
                                    color = if (i == 0) {
                                        accentPanelColor
                                    } else {
                                        panelColor
                                    },
                                    topLeft = Offset(
                                        48f * unitX,
                                        top * unitY,
                                    ),
                                    size = panelSize,
                                    cornerRadius = panelCorner,
                                )
                                for (j in
                                    ThemeIllustrationLineOffsets.indices) {
                                    drawRoundRect(
                                        color = rowLineColor,
                                        topLeft = Offset(
                                            lineX,
                                            (top +
                                                ThemeIllustrationLineOffsets[j]) *
                                                unitY,
                                        ),
                                        size = Size(
                                            ThemeIllustrationLineWidths[j] * unitX,
                                            lineH,
                                        ),
                                        cornerRadius = lineCorner,
                                    )
                                }
                            }
                        }
                    },
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = if (isSelected) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceSecondary
            },
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

private val ThemeIllustrationRowTops = floatArrayOf(148f, 356f)
private val ThemeIllustrationLineOffsets = floatArrayOf(52f, 100f)
private val ThemeIllustrationLineWidths = floatArrayOf(460f, 312f)
