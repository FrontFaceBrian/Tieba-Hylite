package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.utils.ThemeUtil

@Stable
data class ExtendedColors(
    val theme: String,
    val isNightMode: Boolean,
    val primary: Color = Color.Unspecified,
    val onPrimary: Color = Color.Unspecified,
    val accent: Color = Color.Unspecified,
    val onAccent: Color = Color.Unspecified,
    val topBar: Color = Color.Unspecified,
    val onTopBar: Color = Color.Unspecified,
    val onTopBarSecondary: Color = Color.Unspecified,
    val onTopBarActive: Color = Color.Unspecified,
    val topBarSurface: Color = Color.Unspecified,
    val onTopBarSurface: Color = Color.Unspecified,
    val bottomBar: Color = Color.Unspecified,
    val bottomBarSurface: Color = Color.Unspecified,
    val onBottomBarSurface: Color = Color.Unspecified,
    val text: Color = Color.Unspecified,
    val textSecondary: Color = Color.Unspecified,
    val textDisabled: Color = Color.Unspecified,
    val background: Color = Color.Unspecified,
    val chip: Color = Color.Unspecified,
    val onChip: Color = Color.Unspecified,
    val unselected: Color = Color.Unspecified,
    val card: Color = Color.Unspecified,
    val floorCard: Color = Color.Unspecified,
    val divider: Color = Color.Unspecified,
    val shadow: Color = Color.Unspecified,
    val indicator: Color = Color.Unspecified,
    val windowBackground: Color = Color.Unspecified,
    val placeholder: Color = Color.Unspecified,
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        ThemeUtil.THEME_DEFAULT,
        false,
    )
}

/**
 * Phase 462: everything a local seed override needs to
 * regenerate a palette the same way [TiebaLiteTheme] does
 * (same dark/light side, palette style and color spec),
 * published by the root theme for [SeedColorThemeOverride].
 */
@Stable
data class ThemeGenerationConfig(
    val themeName: String,
    val dark: Boolean,
    val paletteStyle: ThemePaletteStyle,
    val colorSpec: ThemeColorSpec,
    val pureBlackBackground: Boolean,
)

val LocalThemeGenerationConfig =
    staticCompositionLocalOf<ThemeGenerationConfig?> { null }

/**
 * Phase 464: the forum head-image seed colour (462) as
 * an ARGB long, 0 when the switch is off or no seed has
 * resolved yet. The forum page provides it so its thread
 * lists can hand the seed to the thread page as a
 * navigation argument (destinations do not inherit the
 * forum subtree's composition locals); the thread page
 * re-provides it for thread-to-thread navigation.
 */
val LocalForumSeedColorArgb =
    staticCompositionLocalOf { 0L }

/**
 * Phase 527: the background colour in effect before
 * [SeedColorThemeOverride] re-seeded the subtree (the
 * app theme's neutral background on the forum page),
 * published by the override for the one piece of chrome
 * that must not follow the seed: the forum top bar's
 * progressive-band scrim. Null outside an override.
 * Only the scrim reads it -- buttons, capsules, the tab
 * plate and the content keep the seeded palette.
 */
val LocalAmbientBackground =
    staticCompositionLocalOf<Color?> { null }

/**
 * Phase 580: true while the app theme is the Miuix native
 * default accent (574, Monet off). Chrome that tints
 * itself from primary under a generated palette stays
 * stock under the native scheme -- the segmented tab
 * indicator is the first such piece. SeedColorThemeOverride
 * clears it under a generated ambient palette (a seeded
 * subtree keeps its tint); under the native default the
 * seed only swaps the accent (589), so it stays true and
 * the indicator stays stock there too.
 */
val LocalNativeDefaultAccent =
    staticCompositionLocalOf { false }

/**
 * Phase 580: GlassSegmentedTabRow indicator fill. Under a
 * generated palette (preset / custom / Monet, forum seed
 * included) the 459 theme tint; under the native default
 * accent the stock indicator colour, untinted -- forum
 * seed included since 589 (accent only).
 */
@Composable
fun segmentedIndicatorColor(): Color =
    if (LocalNativeDefaultAccent.current) {
        GlassSegmentedTabRowDefaults.indicatorColor()
    } else {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.22f)
    }

/**
 * Phase 611: tab-switch haptic for the segmented tracks,
 * the forum tab row, the thread nav and the explore
 * capsule -- the bottom bar's rule (NavigationComponents):
 * LongPress feedback only when the selection actually
 * changes, never on a re-tap. rc06 GlassSegmentedTabRow
 * has no haptic of its own, so call sites fire this
 * inside their change guard.
 */
@Composable
fun rememberTabSwitchHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
}

@Composable
fun TiebaLiteTheme(
    content: @Composable () -> Unit
) {
    val selection by remember { ThemeUtil.themeSelectionState }
    // Phase 90.2: read-only collection here. The mutable-state
    // helpers write their (default) value back on first
    // composition, which wiped the stored custom color to "" and
    // crashed the theme page in Color.parseColor.
    val dataStore = LocalContext.current.dataStore
    val isDynamicTheme by dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("useDynamicColorTheme"),
        defaultValue = false
    )
    // Phase 574: accent "default" (read-only, 359 lesson).
    val useMiuixDefaultAccent by dataStore
        .collectPreferenceAsState(
            key = booleanPreferencesKey(
                ThemeUtil.KEY_USE_MIUIX_DEFAULT_ACCENT
            ),
            defaultValue = false
        )
    val customColorHex by dataStore.collectPreferenceAsState(
        key = stringPreferencesKey(ThemeUtil.KEY_CUSTOM_PRIMARY_COLOR),
        defaultValue = ""
    )
    // Phase 372: read-only like the two above (359 lesson).
    val paletteStyleKey by dataStore.collectPreferenceAsState(
        key = stringPreferencesKey(ThemeUtil.KEY_PALETTE_STYLE),
        defaultValue = ""
    )
    val useSpec2025 by dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(ThemeUtil.KEY_COLOR_SPEC_2025),
        defaultValue = false
    )
    // Phase 391: pure-black background overlay, independent
    // of the theme selection (read-only, 359 lesson).
    val pureBlackBackground by dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(
            ThemeUtil.KEY_PURE_BLACK_BACKGROUND
        ),
        defaultValue = false
    )
    val systemDark = isSystemInDarkTheme()
    val dark = when (selection.appearance) {
        ThemeUtil.APPEARANCE_LIGHT -> false
        ThemeUtil.APPEARANCE_DARK -> true
        else -> systemDark
    }
    val themeName = if (dark) selection.darkTheme else selection.lightTheme

    // Keep the legacy mirror (themeState + stored theme key) in
    // sync when the system appearance flips under
    // APPEARANCE_SYSTEM, so the XML layer follows too.
    LaunchedEffect(themeName) {
        ThemeUtil.syncEffectiveTheme()
    }

    val useDynamicTheme = isDynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Phase 374/376: dynamic theme always regenerates
    // (KernelSU approach): take the platform dynamic
    // palette's primary (system_accent1_500, the same
    // resource Miuix's platformDynamicColors builds its
    // primary palette from) as the keyColor seed and
    // generate with the effective style/spec -- follow
    // theme + 2021 included, per user request. The
    // platform palette is never served as-is, so
    // secondary/tertiary/neutral hues come from the
    // accent seed, not the wallpaper-derived platform
    // values, and may shift slightly from stock dynamic.
    // LocalConfiguration subscribes to overlay/wallpaper
    // changes so the seed re-reads when they flip.
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val dynamicSeed = remember(configuration, useDynamicTheme) {
        if (useDynamicTheme) {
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
    val seed: Color? = when {
        useDynamicTheme -> dynamicSeed
        themeName == ThemeUtil.THEME_CUSTOM -> parseCustomSeed(customColorHex)
        else -> themeSeedColor(themeName)
    }
    // Phase 372: an explicit user style overrides the
    // per-theme style everywhere, grey/amoled included --
    // grey_dark is the default dark theme, so exempting it
    // would make the setting look broken in dark mode. The
    // grey/amoled primary/background overrides below still
    // apply.
    val paletteStyle = userPaletteStyle(paletteStyleKey)
        ?: themePaletteStyle(themeName)
    val colorSpec = if (useSpec2025) {
        ThemeColorSpec.Spec2025
    } else {
        ThemeColorSpec.Spec2021
    }
    val lightController = remember(seed, paletteStyle, colorSpec) {
        ThemeController(
            colorSchemeMode = ColorSchemeMode.MonetLight,
            keyColor = seed,
            colorSpec = colorSpec,
            paletteStyle = paletteStyle,
        )
    }
    val darkController = remember(seed, paletteStyle, colorSpec) {
        ThemeController(
            colorSchemeMode = ColorSchemeMode.MonetDark,
            keyColor = seed,
            colorSpec = colorSpec,
            paletteStyle = paletteStyle,
        )
    }
    var miuixColors = if (dark) {
        darkController.currentColors()
    } else {
        lightController.currentColors()
    }
    // Phase 574: accent "default" is the Miuix native
    // scheme (stock blue primary, rc06 lightColorScheme /
    // darkColorScheme), NOT a Monet generation -- the
    // user reversed the 376 seed path for this entry.
    // It only applies while Monet (dynamic theme) is off:
    // the Monet switch overlays dynamic colour, and
    // turning it off returns straight here (576).
    // Palette style / colour spec do not touch the native
    // scheme (they still govern the forum seed override).
    val useNativeDefaultAccent =
        useMiuixDefaultAccent && !useDynamicTheme
    if (useNativeDefaultAccent) {
        // Phase 575: page background follows the native
        // layering (see withNativePageBackground).
        miuixColors = if (dark) {
            darkColorScheme()
        } else {
            lightColorScheme()
        }.withNativePageBackground()
    }
    // Phase 90.2: with the dynamic theme on, the palette is the
    // regenerated dynamic palette of the current mode --
    // no seed-name overrides and no light-palette borrowing, so
    // dark mode shows the dynamic palette's own dark version.
    if (!useDynamicTheme && !useNativeDefaultAccent) when (themeName) {
        ThemeUtil.THEME_GREY_DARK -> {
            // A neutral scheme generates a muted primary; the
            // original grey_dark keeps the Tieba blue primary over
            // neutral surfaces. Phase 690: onPrimary must follow
            // the overridden primary -- the generated dark palette
            // pairs its light primary with a dark onPrimary, so
            // keeping it put near-black text (send/reply buttons)
            // on the mid-blue TiebaSeed, the reverse of light mode.
            // The stock Miuix onPrimary (white in both schemes)
            // is the pair for a saturated blue primary.
            miuixColors = miuixColors.copy(
                primary = TiebaSeed,
                onPrimary = darkColorScheme().onPrimary,
            )
        }
        ThemeUtil.THEME_AMOLED_DARK -> {
            miuixColors = miuixColors.copy(
                primary = TiebaSeed,
                // Phase 690: same onPrimary pairing as grey_dark.
                onPrimary = darkColorScheme().onPrimary,
                background = Color.Black,
                surface = Color.Black,
                surfaceContainer = Color(0xFF101010),
                surfaceContainerHigh = Color(0xFF1A1A1A),
                surfaceContainerHighest = Color(0xFF242424),
            )
        }
    }

    // Phase 391: pure-black background is an overlay on the
    // CURRENT palette, not a theme switch (user
    // clarification; 384 swapped in the whole AMOLED theme).
    // In dark mode only the background tokens go AMOLED
    // black; primary, surfaceContainer (cards) and every
    // other token keep the current theme's values, dynamic
    // theme included. ExtendedColors derives background /
    // topBar / bottomBar / windowBackground from
    // colors.background, so those follow automatically.
    // Light mode is untouched: the switch arms the overlay
    // for when dark mode arrives.
    if (dark && pureBlackBackground) {
        miuixColors = miuixColors.copy(
            background = Color.Black,
            surface = Color.Black,
        )
    }

    // Phase 581: the phase-573 card-surface tint is
    // retired at user request; cards are back to the
    // stock neutral surfaceContainer layering.

    // Phase 371: the phase-344 secondaryContainer ->
    // primaryContainer mapping is retired. Theme-tinted
    // badges (home level pill, ProfileChip, Lz chip) now use
    // primaryContainer explicitly; secondaryContainer keeps
    // its rc06 native neutral grey for unselected capsules
    // and secondary actions. Phase 377: ExtendedColors.chip
    // is themed again (primaryContainer) -- forum-name and
    // type (pinned/rules) chips lost their tint in 371;
    // neutral downstream uses secondaryContainer explicitly.

    val extendedColors = remember(miuixColors, themeName, dark) {
        extendedColorsFromMiuix(miuixColors, themeName, dark)
    }
    // Material removal batch 3: the old MaterialTheme wrapper also
    // provided the foundation text-selection colors derived from
    // its primary (== extendedColors.accent == miuix primary).
    // MiuixTheme does not provide them, so keep providing the same
    // values directly or BasicTextField selection handles fall
    // back to the foundation default blue.
    val textSelectionColors = remember(miuixColors.primary) {
        TextSelectionColors(
            handleColor = miuixColors.primary,
            backgroundColor = miuixColors.primary.copy(alpha = 0.4f),
        )
    }

    val generationConfig = remember(
        themeName,
        dark,
        paletteStyle,
        colorSpec,
        pureBlackBackground,
    ) {
        ThemeGenerationConfig(
            themeName = themeName,
            dark = dark,
            paletteStyle = paletteStyle,
            colorSpec = colorSpec,
            pureBlackBackground = pureBlackBackground,
        )
    }

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalTextSelectionColors provides textSelectionColors,
        LocalThemeGenerationConfig provides generationConfig,
        LocalNativeDefaultAccent provides useNativeDefaultAccent,
    ) {
        MiuixTheme(colors = miuixColors, content = content)
    }
}

/**
 * Phase 462: re-themes [content] from a local seed colour
 * (the forum page, seeded by its head image) without
 * touching the app theme. The palette is generated with
 * the root theme's own style/spec/dark side, so the page
 * keeps the user's Monet settings and only the hue
 * follows the seed; the AMOLED theme's black surfaces and
 * the pure-black overlay (391) still apply on top. The
 * grey-dark primary override deliberately does not: it
 * exists to keep the app blue over neutral surfaces, and
 * here the seed IS the point.
 *
 * Phase 583: whether cards follow the seed is decided
 * by the palette style and colour spec, not blanket
 * on/off (user correction to 582, which restored the
 * ambient card tokens unconditionally). The generated
 * neutral palette's chroma is style-defined -- Neutral
 * and Monochrome keep surfaceContainer cards near
 * neutral, TonalSpot dyes them lightly, Vibrant /
 * Expressive / Fidelity / Content / Cmf dye them
 * stronger -- and the spec (2021 / 2025 / Cmf's 2026)
 * sets the surface tone mapping, so serving the
 * generated palette as-is is exactly "depends on the
 * style and spec", the same rule the global cards
 * already follow after the 581 tint revert.
 *
 * Phase 585: the card DEPTH, though, matches the
 * no-seed page (user: seeded cards were hard to make
 * out). The generated container tones sit on the
 * opposite side of the background from the native
 * default's layering (575: light grey page / white
 * card, dark black page / #242424 card), so under
 * the default accent the seeded card-to-background
 * step shrank or flipped and cards washed out.
 * withSeededCardDepth keeps the seeded hue/chroma
 * (style/spec still decide the tint, 583) and only
 * re-steps surfaceContainer/High/Highest so each
 * tier's luminance offset from the background equals
 * the ambient (no-seed) offset. Under a Monet
 * ambient the offsets already match and it is a
 * no-op; the AMOLED black surfaces and the
 * pure-black overlay still apply.
 *
 * Phase 586: the seeded BACKGROUND depth likewise
 * matches the no-seed page (user: it also looked
 * deeper than without head-image seeding). The
 * generated background/surface tones are not the
 * ambient page tones -- under the native default
 * the page is #F7F7F7 light / pure black dark
 * (575), while the generated palette sits at its
 * own Monet tones with the seed's chroma on top,
 * reading deeper. withSeededBackgroundDepth keeps
 * the seeded hue/chroma (style/spec still decide
 * the tint, 583) and only moves background and
 * surface to the ambient luminance, so the page
 * depth is the no-seed depth with the seed tint.
 * It runs before withSeededCardDepth, so the card
 * step is then measured from the corrected
 * background and cards land at the ambient card
 * luminance too. AMOLED / pure-black backgrounds
 * are already black on both sides: no-op.
 *
 * Phase 589: under the native default accent (574)
 * the seed changes ONLY the accent (user: default
 * mode + head-image seeding = accent only). The
 * whole generated palette no longer replaces the
 * native scheme; withSeededAccentOnly swaps the
 * primary family (primary / variant / container,
 * their on* and disabled forms, slider key-point
 * foreground) into the ambient native colours, so
 * background, cards, text and every neutral token
 * keep the stock Miuix layering (575) untouched --
 * 585/586 depth correction is then unnecessary on
 * this path. The accent itself is still generated
 * with the user's style/spec (583). Preset /
 * custom / Monet ambients keep the full generated
 * palette above.
 *
 * A null [seed] serves the ambient theme unchanged. The
 * provider structure is identical either way (the
 * controller is always created and read), so the seed
 * arriving asynchronously -- or the controlling switch
 * flipping -- recolours the subtree in place instead of
 * resetting its remembered state (pager, list positions).
 */
@Composable
fun SeedColorThemeOverride(
    seed: Color?,
    content: @Composable () -> Unit,
) {
    val ambientColors = MiuixTheme.colorScheme
    val ambientExtended = ExtendedTheme.colors
    val config = LocalThemeGenerationConfig.current
        ?: ThemeGenerationConfig(
            themeName = ambientExtended.theme,
            dark = ambientColors.background.luminance() < 0.5f,
            paletteStyle = ThemePaletteStyle.TonalSpot,
            colorSpec = ThemeColorSpec.Spec2021,
            pureBlackBackground = false,
        )
    val controller = remember(seed, ambientColors.primary, config) {
        ThemeController(
            colorSchemeMode = if (config.dark) {
                ColorSchemeMode.MonetDark
            } else {
                ColorSchemeMode.MonetLight
            },
            keyColor = seed ?: ambientColors.primary,
            colorSpec = config.colorSpec,
            paletteStyle = config.paletteStyle,
        )
    }
    val generated = controller.currentColors()
    // Phase 589: native default accent + seed = accent
    // only (see the doc above).
    val nativeDefaultAccent = LocalNativeDefaultAccent.current
    val accentOnly = seed != null && nativeDefaultAccent
    val colors = if (seed == null) {
        ambientColors
    } else if (accentOnly) {
        ambientColors.withSeededAccentOnly(generated)
    } else {
        // Phase 583: generated palette as-is; card tint
        // follows the style/spec (see the doc above).
        var seeded = generated
        if (config.themeName == ThemeUtil.THEME_AMOLED_DARK) {
            seeded = seeded.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainer = Color(0xFF101010),
                surfaceContainerHigh = Color(0xFF1A1A1A),
                surfaceContainerHighest = Color(0xFF242424),
            )
        }
        if (config.dark && config.pureBlackBackground) {
            seeded = seeded.copy(
                background = Color.Black,
                surface = Color.Black,
            )
        }
        // Phase 586: background depth matches the
        // no-seed page first, then 585 card depth
        // steps from the corrected background (see
        // the doc above); both applied last so the
        // AMOLED / pure-black backgrounds above are
        // the ones measured from.
        seeded
            .withSeededBackgroundDepth(ambientColors)
            .withSeededCardDepth(ambientColors)
    }
    val seededExtended = remember(colors, config) {
        extendedColorsFromMiuix(
            colors,
            config.themeName,
            config.dark,
        )
    }
    val extendedColors = if (seed == null) {
        ambientExtended
    } else {
        seededExtended
    }
    val textSelectionColors = remember(colors.primary) {
        TextSelectionColors(
            handleColor = colors.primary,
            backgroundColor = colors.primary.copy(alpha = 0.4f),
        )
    }
    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalTextSelectionColors provides textSelectionColors,
        // Phase 527: pre-override (app-theme) background
        // for the forum top bar's band scrim; null while
        // no seed is active, so the seed-off page keeps
        // the stock band untouched.
        LocalAmbientBackground provides
            if (seed == null) null
            else ambientColors.background,
        // Phase 580: a seeded subtree under a generated
        // ambient is a generated palette, not the native
        // default (see LocalNativeDefaultAccent). Phase
        // 589: accent-only seeding keeps the native
        // scheme, so the flag (and the stock segmented
        // indicator, 580) survives the seed.
        LocalNativeDefaultAccent provides
            if (seed == null || accentOnly) nativeDefaultAccent
            else false,
    ) {
        MiuixTheme(colors = colors, content = content)
    }
}

// Phase 90: the Miuix theme engine. Every app theme is a seed
// color fed to Miuix's ThemeController in a Monet mode, which
// generates the whole palette; the dynamic theme is the
// same pipeline seeded by the platform accent (374/376),
// and the
// custom color theme is the user's own seed. ExtendedColors are
// derived FROM the generated Miuix colors, so the Compose UI has
// exactly one color source (the old per-attribute XML resolution
// in getThemeColorForTheme is retired).
internal val TiebaSeed = Color(0xFF4477E0)

/**
 * Phase 575: the native scheme's page layering. Stock
 * Miuix paints pages with `surface` (Scaffold's default
 * containerColor, the GlassTopAppBar band likewise) and
 * cards with `surfaceContainer` one step lighter --
 * light #F7F7F7 page / white card, dark black page /
 * #242424 card (rc06 Colors). This app paints pages
 * with `background` everywhere (root Surface,
 * ExtendedColors, per-page fills), which is equivalent
 * for Monet palettes (background/surface tones 98/97
 * light, 6/7 dark) but NOT for the native scheme,
 * where background == surfaceContainer (white / white,
 * #242424 / #242424) and cards vanished into the page
 * (user report after 574). Aligning the native
 * scheme's background token to its surface restores
 * the stock layering at every page paint at once;
 * cards keep the stock surfaceContainer, untinted
 * (574). Shared by [TiebaLiteTheme] and the theme
 * page previews so the preview layering matches.
 */
internal fun MiuixColors.withNativePageBackground(): MiuixColors =
    copy(background = surface)

/**
 * Phase 589: swap only the accent (primary family)
 * of this -- the ambient native scheme -- for the
 * seeded palette's, keeping every neutral token
 * (background, surface, cards, text, secondary /
 * tertiary, error, outline, divider) stock. The
 * disabled primary forms and the slider key-point
 * foreground are primary-derived, so they follow
 * the accent instead of staying native blue.
 * ExtendedColors.accent/chip/onChip derive from
 * primary/primaryContainer, so they follow too.
 * Idempotent for nested overrides.
 */
private fun MiuixColors.withSeededAccentOnly(
    seeded: MiuixColors,
): MiuixColors = copy(
    primary = seeded.primary,
    onPrimary = seeded.onPrimary,
    primaryVariant = seeded.primaryVariant,
    onPrimaryVariant = seeded.onPrimaryVariant,
    disabledPrimary = seeded.disabledPrimary,
    disabledOnPrimary = seeded.disabledOnPrimary,
    disabledPrimaryButton = seeded.disabledPrimaryButton,
    disabledOnPrimaryButton = seeded.disabledOnPrimaryButton,
    disabledPrimarySlider = seeded.disabledPrimarySlider,
    primaryContainer = seeded.primaryContainer,
    onPrimaryContainer = seeded.onPrimaryContainer,
    sliderKeyPointForeground = seeded.sliderKeyPointForeground,
)

/**
 * Phase 586: move the seeded page tokens to the
 * ambient (no-seed) luminance, keeping the seeded
 * tint. background is what this app paints pages
 * with (575); surface is the stock Miuix page
 * token (Scaffold container, top-bar band), so
 * both move, each to its ambient counterpart, or
 * the two page paints would disagree in depth.
 * ExtendedColors.background/topBar/bottomBar/
 * windowBackground derive from background.
 * Idempotent for nested overrides.
 */
private fun MiuixColors.withSeededBackgroundDepth(
    ambient: MiuixColors,
): MiuixColors = copy(
    background = background.withLuminance(
        ambient.background.luminance()
    ),
    surface = surface.withLuminance(
        ambient.surface.luminance()
    ),
)

/**
 * Phase 585: re-step the seeded card tiers so each
 * one's luminance offset from the (seeded) background
 * equals the ambient palette's offset -- the card
 * depth of the no-seed page, with the seeded tint
 * kept. ExtendedColors.card/floorCard/topBarSurface/
 * bottomBarSurface derive from surfaceContainer and
 * indicator from surfaceContainerHigh, so the three
 * tiers are the whole card layering. Idempotent for
 * nested overrides (the ambient step already matches).
 */
private fun MiuixColors.withSeededCardDepth(
    ambient: MiuixColors,
): MiuixColors {
    val seededBackground = background.luminance()
    val ambientBackground = ambient.background.luminance()
    fun depth(seeded: Color, ambientCard: Color): Color =
        seeded.withLuminance(
            seededBackground +
                (ambientCard.luminance() - ambientBackground)
        )
    return copy(
        surfaceContainer = depth(
            surfaceContainer,
            ambient.surfaceContainer,
        ),
        surfaceContainerHigh = depth(
            surfaceContainerHigh,
            ambient.surfaceContainerHigh,
        ),
        surfaceContainerHighest = depth(
            surfaceContainerHighest,
            ambient.surfaceContainerHighest,
        ),
    )
}

/**
 * Move this colour toward white/black until its
 * relative luminance hits [target], keeping the hue
 * (toward white only desaturates). Luminance is
 * monotonic along that line, so binary search lands
 * on the target; 24 halvings is far below one sRGB
 * step.
 */
private fun Color.withLuminance(target: Float): Color {
    val goal = target.coerceIn(0f, 1f)
    val current = luminance()
    if (kotlin.math.abs(current - goal) < 0.001f) return this
    val endpoint = if (goal > current) Color.White else Color.Black
    var low = 0f
    var high = 1f
    repeat(24) {
        val mid = (low + high) / 2f
        val midLuminance = lerp(this, endpoint, mid).luminance()
        if ((goal > current) == (midLuminance < goal)) {
            low = mid
        } else {
            high = mid
        }
    }
    return lerp(this, endpoint, (low + high) / 2f)
}

internal fun themeSeedColor(themeName: String): Color = when (themeName) {
    ThemeUtil.THEME_PINK -> Color(0xFFFF9A9E)
    ThemeUtil.THEME_RED -> Color(0xFFC51100)
    ThemeUtil.THEME_PURPLE -> Color(0xFF512DA8)
    ThemeUtil.THEME_BLACK -> Color(0xFF000000)
    else -> TiebaSeed
}

/** Phase 114: the palette style a theme generates with. */
internal fun themePaletteStyle(themeName: String): ThemePaletteStyle =
    when (themeName) {
        ThemeUtil.THEME_GREY_DARK, ThemeUtil.THEME_AMOLED_DARK ->
            ThemePaletteStyle.Neutral
        else -> ThemePaletteStyle.TonalSpot
    }

/**
 * Phase 372: the user's palette-style pick, stored as the
 * enum name. Empty/unknown = no pick, follow the theme.
 */
internal fun userPaletteStyle(key: String): ThemePaletteStyle? =
    ThemePaletteStyle.entries.firstOrNull { it.name == key }

/**
 * Phase 372: mirrors rc06 colorsFromSeed -- Spec2025 is
 * honored only for these styles; Cmf always uses the 2026
 * spec and the rest silently downgrade to Spec2021.
 */
internal fun ThemePaletteStyle.supportsSpec2025(): Boolean =
    when (this) {
        ThemePaletteStyle.TonalSpot,
        ThemePaletteStyle.Neutral,
        ThemePaletteStyle.Vibrant,
        ThemePaletteStyle.Expressive -> true
        else -> false
    }

private fun parseCustomSeed(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(TiebaSeed)

fun extendedColorsFromMiuix(
    colors: MiuixColors,
    themeName: String,
    isNight: Boolean,
): ExtendedColors = ExtendedColors(
    theme = themeName,
    isNightMode = isNight,
    primary = colors.primary,
    onPrimary = colors.onPrimary,
    accent = colors.primary,
    onAccent = colors.onPrimary,
    topBar = colors.background,
    onTopBar = colors.onBackground,
    onTopBarSecondary = colors.onSurfaceVariantSummary,
    onTopBarActive = colors.primary,
    topBarSurface = colors.surfaceContainer,
    onTopBarSurface = colors.onSurfaceContainer,
    bottomBar = colors.background,
    bottomBarSurface = colors.surfaceContainer,
    onBottomBarSurface = colors.onSurfaceContainer,
    text = colors.onSurface,
    textSecondary = colors.onSurfaceVariantSummary,
    textDisabled = colors.disabledOnSurface,
    background = colors.background,
    chip = colors.primaryContainer,
    onChip = colors.onPrimaryContainer,
    unselected = colors.onSurfaceVariantSummary,
    card = colors.surfaceContainer,
    floorCard = colors.surfaceContainer,
    divider = colors.dividerLine,
    shadow = if (isNight) Color.Black.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.15f),
    indicator = colors.surfaceContainerHigh,
    windowBackground = colors.background,
    placeholder = colors.surfaceVariant,
)

object ExtendedTheme {
    val colors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}
