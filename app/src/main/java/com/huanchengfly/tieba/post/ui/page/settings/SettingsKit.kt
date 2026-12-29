package com.huanchengfly.tieba.post.ui.page.settings

import com.huanchengfly.tieba.post.ui.common.AppIcons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.animateTopOffset
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.rememberScrollChromeState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalPaneEmbedded
import com.huanchengfly.tieba.post.ui.common.prefs.LocalPrefsDataStore
import com.huanchengfly.tieba.post.ui.widgets.compose.GlassCollapsingTopBar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGlassTopBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.LargeTitleSpacer
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideTeakMorphBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideDialogBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.glassRecord
import com.huanchengfly.tieba.post.ui.widgets.compose.glassTopClearance
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDualGlassBackdrops
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

/**
 * Phase 236: the rebuilt settings kit. Every settings page
 * is composed from these pieces only -- Miuix scaffold host,
 * collapsing large-title glass bar, grouped Miuix cards and
 * HyperOS-style rows (title, summary; phase 516 dropped
 * the leading option icons on settings pages, the icon
 * parameter stays for the Me page rows).
 * Preference keys and stored values are untouched; only the
 * rendering layer is new.
 */

@Composable
fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.(Backdrop?) -> Unit,
) {
    val context = LocalContext.current
    val dualBackdrops = rememberDualGlassBackdrops()
    ProvideTeakMorphBackdrop(dualBackdrops.miuix)
    val topClearance = glassTopClearance()
    val scrollState = rememberScrollState()
    // Phase 373: stock GlassTopAppBar scroll behavior,
    // fed to the bar and the scroll column alike.
    val topBarScrollBehavior = rememberGlassTopBarScrollBehavior()
    // Phase 727: scroll chrome for the settings suite --
    // swiping up retracts the top bar with its
    // progressive band, one swipe down recalls; back
    // at the top it always shows.
    val chromeState = rememberScrollChromeState(
        canHide = { scrollState.value > 0 },
    )
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }
            .collect { if (it == 0) chromeState.show() }
    }
    val chromeTopOffset by chromeState.animateTopOffset()
    // GlassDropdownPreference rows read the store through
    // this local (same contract PrefsScreen provided).
    LocalPrefsDataStore = staticCompositionLocalOf { context.dataStore }
    CompositionLocalProvider(LocalPrefsDataStore provides context.dataStore) {
      // Phase 364: settings dialogs sample the recorded scroll
      // column for true glass. The panel is drawn by the root
      // host outside the recording subtree (362), so no
      // self-sampling; recording still covers only the column.
      ProvideDialogBackdrop(dualBackdrops.miuix) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val viewportH = maxHeight
            // Material 2 purge: the old material Scaffold only
            // wrapped this Miuix one (transparent, no bars, so
            // its paddingValues were zero); the Miuix Scaffold
            // alone is the glass-dropdown popup host.
            MiuixScaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    GlassCollapsingTopBar(
                        backdrop = dualBackdrops.miuix,
                        title = title,
                        scrollBehavior = topBarScrollBehavior,
                        // Phase 694: embedded as a two-pane
                        // detail, no back button (selection in
                        // the list pane drives this page).
                        onBack = if (LocalPaneEmbedded.current) {
                            null
                        } else {
                            onBack
                        },
                        isContentScrolled = scrollState.value > 0,
                        modifier = Modifier.offset(
                            y = chromeTopOffset
                        ),
                    )
                },
            ) { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassRecord(dualBackdrops)
                        .nestedScroll(
                            topBarScrollBehavior.nestedScrollConnection,
                        )
                        .nestedScroll(
                            chromeState.nestedScrollConnection,
                        )
                        .verticalScroll(scrollState)
                        .heightIn(min = viewportH + 96.dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(modifier = Modifier.height(topClearance))
                    LargeTitleSpacer()
                    content(dualBackdrops.miuix)
                }
            }
        }
      }
    }
}

@Composable
fun SettingsGroup(
    title: String? = null,
    // Phase 384: the theme page's interface group carries a
    // primary-coloured title (Miuix example screenshot).
    titleColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        if (title != null) {
            if (titleColor != null) {
                SmallTitle(text = title, textColor = titleColor)
            } else {
                SmallTitle(text = title)
            }
        }
        Card(
            pressFeedbackType = rememberCardPressFeedbackType(),
            insideMargin = PaddingValues(0.dp),
            colors = hyperCardColors(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun SettingsIconChip(
    icon: ImageVector,
) {
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            // Phase 240: icons carry the theme colour, not
            // the per-row palette (user's call).
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    summary: String?,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable { onClick() }
                } else Modifier
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            SettingsIconChip(icon = icon)
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
}

@Composable
fun SettingsArrowRow(
    icon: ImageVector? = null,
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    SettingsRow(
        icon = icon,
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
    ) {
        Icon(
            imageVector = AppIcons.ChevronRightIcon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun SettingsSwitchRow(
    key: String,
    icon: ImageVector? = null,
    title: String,
    summary: (Boolean) -> String? = { null },
    defaultChecked: Boolean = false,
    enabled: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectionKey = remember(key) { booleanPreferencesKey(key) }
    val prefs by remember { context.dataStore.data }
        .collectAsStateWithLifecycle(initialValue = null)
    val checked = prefs?.get(selectionKey) ?: defaultChecked

    fun edit(newState: Boolean) {
        onCheckedChange?.invoke(newState)
        scope.launch {
            context.dataStore.edit { preferences ->
                preferences[selectionKey] = newState
            }
        }
    }

    SettingsRow(
        icon = icon,
        title = title,
        summary = summary(checked),
        enabled = enabled,
        onClick = { edit(!checked) },
    ) {
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { edit(it) },
        )
    }
}

/**
 * Legacy leading-icon wrapper, kept for the settings pages
 * not yet rebuilt (account / block / oksign / more) and the
 * user profile page. Phase 236 moved it here from
 * SettingsPage.kt; delete once every page is on the kit.
 */
@Composable
internal fun LeadingIcon(
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalContentColor provides
            com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme.colors.primary
    ) {
        content()
        Spacer(modifier = Modifier.width(56.dp))
    }
}

/**
 * Phase 238: text-editing row (the little-tail pattern).
 * Same DataStore string key as the old EditTextPref; the
 * dialog is the app's PromptDialog with its Miuix field.
 */
@Composable
fun SettingsEditRow(
    key: String,
    icon: ImageVector? = null,
    title: String,
    summary: (String?) -> String?,
    dialogTitle: String,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectionKey = remember(key) {
        androidx.datastore.preferences.core.stringPreferencesKey(key)
    }
    val prefs by remember { context.dataStore.data }
        .collectAsStateWithLifecycle(initialValue = null)
    val value = prefs?.get(selectionKey)
    val dialogState =
        com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState()
    SettingsRow(
        icon = icon,
        title = title,
        summary = summary(value),
        enabled = enabled,
        onClick = { dialogState.show() },
    ) {
        Icon(
            imageVector = AppIcons.ChevronRightIcon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(20.dp),
        )
    }
    if (dialogState.show) {
        com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog(
            onConfirm = { text ->
                scope.launch {
                    context.dataStore.edit { preferences ->
                        preferences[selectionKey] = text
                    }
                }
            },
            dialogState = dialogState,
            initialValue = value ?: "",
            title = {
                Text(
                    text = dialogTitle,
                    color = MiuixTheme.colorScheme.onSurface,
                    style = MiuixTheme.textStyles.title3.copy(
                        fontWeight = FontWeight.Bold
                    ),
                )
            },
        )
    }
}

/**
 * Phase 239: read another boolean pref for row dependency
 * (the old depend/dependNot, defaults preserved by caller).
 */
@Composable
fun rememberPrefBoolean(
    key: String,
    defaultValue: Boolean,
): Boolean {
    val context = LocalContext.current
    val selectionKey = remember(key) { booleanPreferencesKey(key) }
    val prefs by remember { context.dataStore.data }
        .collectAsStateWithLifecycle(initialValue = null)
    return prefs?.get(selectionKey) ?: defaultValue
}

/**
 * Phase 239: time-picker row (auto-sign time). Same
 * DataStore string key and TimePickerDialog as the old
 * TimePickerPerf.
 */
@Composable
fun SettingsTimeRow(
    key: String,
    icon: ImageVector? = null,
    title: String,
    summary: (String) -> String?,
    defaultValue: String,
    dialogTitle: String,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectionKey = remember(key) {
        androidx.datastore.preferences.core.stringPreferencesKey(key)
    }
    val prefs by remember { context.dataStore.data }
        .collectAsStateWithLifecycle(initialValue = null)
    val value = prefs?.get(selectionKey) ?: defaultValue
    val dialogState =
        com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState()
    SettingsRow(
        icon = icon,
        title = title,
        summary = summary(value),
        enabled = enabled,
        onClick = { dialogState.show() },
    ) {
        Icon(
            imageVector = AppIcons.ChevronRightIcon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(20.dp),
        )
    }
    if (dialogState.show) {
        com.huanchengfly.tieba.post.ui.widgets.compose.TimePickerDialog(
            title = {
                Text(
                    text = dialogTitle,
                    color = MiuixTheme.colorScheme.onSurface,
                    style = MiuixTheme.textStyles.title3.copy(
                        fontWeight = FontWeight.Bold
                    ),
                )
            },
            currentTime = value,
            onConfirm = { time ->
                scope.launch {
                    context.dataStore.edit { preferences ->
                        preferences[selectionKey] = time
                    }
                }
            },
            dialogState = dialogState,
        )
    }
}

/**
 * Phase 240: row with caller-supplied trailing content
 * (the Me page's theme row with its night-mode switch).
 */
@Composable
fun SettingsCustomRow(
    icon: ImageVector? = null,
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    SettingsRow(
        icon = icon,
        title = title,
        summary = summary,
        onClick = onClick,
        trailing = trailing,
    )
}
