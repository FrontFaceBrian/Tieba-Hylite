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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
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
    // the Monet switch overlays dynamic colour without
    // clearing the pick, and turning it off returns here.
    // Palette style / colour spec do not touch the native
    // scheme (they still govern the forum seed override).
    val useNativeDefaultAccent =
        useMiuixDefaultAccent && !useDynamicTheme
    if (useNativeDefaultAccent) {
        miuixColors = if (dark) {
            darkColorScheme()
        } else {
            lightColorScheme()
        }
    }
    // Phase 90.2: with the dynamic theme on, the palette is the
    // regenerated dynamic palette of the current mode --
    // no seed-name overrides and no light-palette borrowing, so
    // dark mode shows the dynamic palette's own dark version.
    if (!useDynamicTheme && !useNativeDefaultAccent) when (themeName) {
        ThemeUtil.THEME_GREY_DARK -> {
            // A neutral scheme generates a muted primary; the
            // original grey_dark keeps the Tieba blue primary over
            // neutral surfaces.
            miuixColors = miuixColors.copy(primary = TiebaSeed)
        }
        ThemeUtil.THEME_AMOLED_DARK -> {
            miuixColors = miuixColors.copy(
                primary = TiebaSeed,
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

    // Phase 573: tint the card surfaces with the colour
    // theme. Miuix maps surfaceContainer* from the
    // NEUTRAL palette (rc06 MonetMapping), so home /
    // explore / message cards stayed near-grey whatever
    // accent the user picked -- only the forum page
    // looked tinted, because its head-image seed shifts
    // the whole subtree's hue (462). Blend the card
    // tokens toward primaryContainer (the primary
    // palette at card tone) so every MiuixCard and every
    // ExtendedColors.card / floorCard / topBarSurface
    // derived below carries the theme hue, the same
    // effect the seeded forum page shows. The blend
    // target is style-generated, so a Neutral /
    // Monochrome palette pick still reads muted and a
    // Vibrant / Expressive pick tints stronger -- the
    // user's style choice keeps governing. AMOLED's
    // explicit grey surfaces are exempt (black intent);
    // pure-black (391) only owns background/surface, so
    // its cards tint with the current theme like the
    // rest. SeedColorThemeOverride is deliberately NOT
    // blended: the forum page is the reference look,
    // not a surface to push further.
    // Phase 574: the native default scheme stays stock,
    // card tint included.
    if (!useNativeDefaultAccent &&
        (useDynamicTheme ||
            themeName != ThemeUtil.THEME_AMOLED_DARK)
    ) {
        miuixColors = miuixColors.withTintedCardSurfaces()
    }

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
    val colors = if (seed == null) {
        ambientColors
    } else {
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
        seeded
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
 * Phase 573: how far the card surfaces
 * (surfaceContainer*) move toward primaryContainer.
 * Enough to read as theme-tinted at a glance like the
 * seeded forum page, short of turning cards into
 * primaryContainer badges (chips keep that token).
 */
private const val CARD_TINT_FRACTION = 0.38f

/**
 * Phase 573: the card-surface tint, shared by
 * [TiebaLiteTheme] and the theme page's light/dark
 * previews so the preview cards match the real ones.
 * Callers own the AMOLED exemption.
 */
internal fun MiuixColors.withTintedCardSurfaces(): MiuixColors =
    copy(
        surfaceContainer = lerp(
            surfaceContainer,
            primaryContainer,
            CARD_TINT_FRACTION,
        ),
        surfaceContainerHigh = lerp(
            surfaceContainerHigh,
            primaryContainer,
            CARD_TINT_FRACTION,
        ),
        surfaceContainerHighest = lerp(
            surfaceContainerHighest,
            primaryContainer,
            CARD_TINT_FRACTION,
        ),
    )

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
