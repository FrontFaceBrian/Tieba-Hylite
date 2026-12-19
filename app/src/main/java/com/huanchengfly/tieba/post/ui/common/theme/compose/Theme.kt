package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.material.Colors
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.compose.darken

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


@SuppressLint("ConflictingOnColor")
fun getColorPalette(
    darkTheme: Boolean,
    extendedColors: ExtendedColors
): Colors {
    val primaryColor = extendedColors.accent
    val secondaryColor = extendedColors.primary
    return if (darkTheme) {
        darkColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            secondary = secondaryColor,
            secondaryVariant = Color(0xFF3F310A),
            onSecondary = Color(0xFFFFFFFF),
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
        )
    } else {
        lightColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            secondary = secondaryColor,
            secondaryVariant = Color(0xFF000000),
            onSecondary = Color(0xFFFFFFFF),
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
        )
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
    val customColorHex by dataStore.collectPreferenceAsState(
        key = stringPreferencesKey(ThemeUtil.KEY_CUSTOM_PRIMARY_COLOR),
        defaultValue = ""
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
    val seed: Color? = when {
        useDynamicTheme -> null
        themeName == ThemeUtil.THEME_CUSTOM -> parseCustomSeed(customColorHex)
        else -> themeSeedColor(themeName)
    }
    val paletteStyle = themePaletteStyle(themeName)
    val lightController = remember(seed, paletteStyle) {
        ThemeController(
            colorSchemeMode = ColorSchemeMode.MonetLight,
            keyColor = seed,
            paletteStyle = paletteStyle,
        )
    }
    val darkController = remember(seed, paletteStyle) {
        ThemeController(
            colorSchemeMode = ColorSchemeMode.MonetDark,
            keyColor = seed,
            paletteStyle = paletteStyle,
        )
    }
    var miuixColors = if (dark) {
        darkController.currentColors()
    } else {
        lightController.currentColors()
    }
    // Phase 90.2: with the dynamic theme on, the palette is the
    // pure Miuix platform dynamic palette of the current mode --
    // no seed-name overrides and no light-palette borrowing, so
    // dark mode shows the dynamic palette's own dark version.
    if (!useDynamicTheme) when (themeName) {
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

    // Phase 344: rc06 reworked the Monet mapping and
    // secondaryContainer became neutral grey, so chips/badges
    // (level pill, signed button) lost the theme tint they had
    // on rc02. Map it back to the primary container pair.
    miuixColors = miuixColors.copy(
        secondaryContainer = miuixColors.primaryContainer,
        onSecondaryContainer = miuixColors.onPrimaryContainer,
        secondaryContainerVariant = miuixColors.primaryContainer,
        onSecondaryContainerVariant = miuixColors.onPrimaryContainer,
    )

    val extendedColors = remember(miuixColors, themeName, dark) {
        extendedColorsFromMiuix(miuixColors, themeName, dark)
    }
    val colors = getColorPalette(dark, extendedColors)

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colors = colors,
            typography = Typography,
            shapes = Shapes,
            content = {
                MiuixTheme(colors = miuixColors, content = content)
            }
        )
    }
}

// Phase 90: the Miuix theme engine. Every app theme is a seed
// color fed to Miuix's ThemeController in a Monet mode, which
// generates the whole palette; the dynamic theme is the same
// pipeline with no seed (platform dynamic colors), and the
// custom color theme is the user's own seed. ExtendedColors are
// derived FROM the generated Miuix colors, so the Compose UI has
// exactly one color source (the old per-attribute XML resolution
// in getThemeColorForTheme is retired).
internal val TiebaSeed = Color(0xFF4477E0)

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
    chip = colors.secondaryContainer,
    onChip = colors.onSecondaryContainer,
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
