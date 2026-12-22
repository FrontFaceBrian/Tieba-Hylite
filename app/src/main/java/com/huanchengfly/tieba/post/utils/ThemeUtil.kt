package com.huanchengfly.tieba.post.utils

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.Preferences
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.github.panpf.sketch.fetch.newFileUri
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.execute
import com.github.panpf.sketch.resize.Scale
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.App.Companion.INSTANCE
import com.huanchengfly.tieba.post.App.Companion.translucentBackground
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.BaseActivity
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.getString
import com.huanchengfly.tieba.post.interfaces.BackgroundTintable
import com.huanchengfly.tieba.post.putBoolean
import com.huanchengfly.tieba.post.putString
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.widgets.theme.TintAppBarLayout
import com.huanchengfly.tieba.post.ui.widgets.theme.TintSwipeRefreshLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

object ThemeUtil {
    // Phase 90: the theme selection lives in the Miuix theme
    // engine state below; themeState is only the *effective* theme
    // name, kept for the legacy XML layer (activity setTheme, attr
    // color resolution, status-bar logic). It is written together
    // with the selection in one atomic DataStore edit, through a
    // mutex-ordered scope -- the old fire-and-forget putString
    // writes could land out of order or get lost, which is how the
    // stored theme could silently diverge from the shown one.
    val themeState: MutableState<String> by lazy(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        mutableStateOf(
            if (App.isInitialized) effectiveThemeName(themeSelectionState.value)
            else THEME_DEFAULT
        )
    }

    /** How the light/dark choice is resolved. */
    const val APPEARANCE_SYSTEM = 0
    const val APPEARANCE_LIGHT = 1
    const val APPEARANCE_DARK = 2

    const val KEY_THEME_ENGINE = "theme_engine_v2"
    const val KEY_CUSTOM_PRIMARY_COLOR = "custom_primary_color"

    /** Phase 372: user-picked Monet palette style (enum name);
     *  absent/empty = follow the theme's own style. */
    const val KEY_PALETTE_STYLE = "monet_palette_style"

    /** Phase 372: opt into the 2025 Monet color spec. */
    const val KEY_COLOR_SPEC_2025 = "monet_color_spec_2025"

    /** Phase 391: pure-black (AMOLED) background overlay,
     *  independent of the theme selection. */
    const val KEY_PURE_BLACK_BACKGROUND = "pure_black_background"

    data class ThemeSelection(
        val appearance: Int,
        val lightTheme: String,
        val darkTheme: String,
    )

    private val themeWriteMutex = Mutex()
    // Phase 591: single-threaded so queued theme writes land
    // in call order (Dispatchers.IO alone does not guarantee
    // FIFO, and mutex acquisition order is unspecified) --
    // e.g. turning Monet on and then saving a custom accent
    // must end with Monet off, never with the earlier
    // dynamic=true write landing after the custom save.
    private val themeScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO.limitedParallelism(1)
    )

    val themeSelectionState: MutableState<ThemeSelection> by lazy(
        mode = LazyThreadSafetyMode.SYNCHRONIZED
    ) {
        mutableStateOf(loadInitialSelection())
    }

    private fun sanitizeLightTheme(name: String?): String? {
        val n = name?.lowercase(Locale.getDefault()) ?: return null
        if (isTranslucentTheme(n) || isNightMode(n)) return null
        return when (n) {
            THEME_DEFAULT, THEME_BLUE, THEME_BLACK, THEME_PINK,
            THEME_RED, THEME_PURPLE, THEME_CUSTOM -> n
            else -> null
        }
    }

    private fun sanitizeDarkTheme(name: String?): String? {
        return when (name?.lowercase(Locale.getDefault())) {
            // Phase 413: the custom seed occupies both slots;
            // TiebaLiteTheme generates its dark palette from
            // the same seed via MonetDark.
            THEME_BLUE_DARK, THEME_GREY_DARK, THEME_AMOLED_DARK,
            THEME_CUSTOM ->
                name.lowercase(Locale.getDefault())
            else -> null
        }
    }

    private fun loadInitialSelection(): ThemeSelection {
        if (!App.isInitialized) {
            return ThemeSelection(APPEARANCE_LIGHT, THEME_DEFAULT, THEME_GREY_DARK)
        }
        val stored = dataStore.getString(KEY_THEME_ENGINE, "")
        val parts = stored?.split("|") ?: emptyList()
        if (parts.size == 3) {
            val appearance = parts[0].toIntOrNull()
            val light = sanitizeLightTheme(parts[1])
            val dark = sanitizeDarkTheme(parts[2])
            if (appearance != null && appearance in 0..2 && light != null && dark != null) {
                return ThemeSelection(appearance, light, dark)
            }
        }
        // First run of the engine: migrate the legacy keys. The
        // translucent names sanitize to null and fall back to the
        // defaults, which also covers the phase 88 migration.
        val legacy = dataStore.getString(KEY_THEME, THEME_DEFAULT)
        val light = sanitizeLightTheme(dataStore.getString(KEY_OLD_THEME, THEME_DEFAULT))
            ?: sanitizeLightTheme(legacy)
            ?: THEME_DEFAULT
        val dark = sanitizeDarkTheme(dataStore.getString(KEY_DARK_THEME, THEME_GREY_DARK))
            ?: sanitizeDarkTheme(legacy)
            ?: THEME_GREY_DARK
        val appearance = when {
            INSTANCE.appPreferences.followSystemNight -> APPEARANCE_SYSTEM
            isNightMode(legacy) -> APPEARANCE_DARK
            else -> APPEARANCE_LIGHT
        }
        return ThemeSelection(appearance, light, dark)
    }

    fun effectiveThemeName(selection: ThemeSelection): String {
        val dark = selection.appearance == APPEARANCE_DARK ||
            (selection.appearance == APPEARANCE_SYSTEM && App.isInitialized && App.isSystemNight)
        return if (dark) selection.darkTheme else selection.lightTheme
    }

    private fun encodeSelection(selection: ThemeSelection): String =
        "${selection.appearance}|${selection.lightTheme}|${selection.darkTheme}"

    /**
     * Single funnel for every theme change: updates both states
     * synchronously, then persists the selection and the effective
     * legacy theme name in ONE edit, serialized by a mutex.
     */
    private fun persistSelection(
        selection: ThemeSelection,
        extra: (androidx.datastore.preferences.core.MutablePreferences) -> Unit = {},
    ) {
        themeSelectionState.value = selection
        val effective = effectiveThemeName(selection)
        themeState.value = effective
        themeScope.launch {
            themeWriteMutex.withLock {
                dataStore.edit {
                    it[stringPreferencesKey(KEY_THEME_ENGINE)] = encodeSelection(selection)
                    it[stringPreferencesKey(KEY_THEME)] = effective
                    extra(it)
                }
            }
        }
    }

    /**
     * Called from the Compose theme when the effective theme name
     * changes under APPEARANCE_SYSTEM (system dark flip): mirrors
     * the new effective name into the legacy key + state so the
     * XML layer follows too.
     */
    fun syncEffectiveTheme() {
        if (!App.isInitialized) return
        val selection = themeSelectionState.value
        if (selection.appearance != APPEARANCE_SYSTEM) return
        val effective = effectiveThemeName(selection)
        if (themeState.value == effective) return
        themeState.value = effective
        themeScope.launch {
            themeWriteMutex.withLock {
                dataStore.edit {
                    it[stringPreferencesKey(KEY_THEME)] = effective
                }
            }
        }
    }

    const val TAG = "ThemeUtil"

    const val KEY_THEME = "theme"
    const val KEY_DARK_THEME = "dark_theme"
    const val KEY_OLD_THEME = "old_theme"
    const val KEY_USE_DYNAMIC_THEME = "useDynamicColorTheme"
    // Phase 574: accent "default" = Miuix native blue, no
    // Monet generation (see TiebaLiteTheme).
    const val KEY_USE_MIUIX_DEFAULT_ACCENT =
        "useMiuixDefaultAccent"
    const val KEY_SWITCH_REASON = "switch_reason"
    const val KEY_TRANSLUCENT_PRIMARY_COLOR = "translucent_primary_color"
    const val KEY_CUSTOM_STATUS_BAR_FONT_DARK = "custom_status_bar_font_dark"
    const val KEY_CUSTOM_TOOLBAR_PRIMARY_COLOR = "custom_toolbar_primary_color"
    const val KEY_TRANSLUCENT_THEME_BACKGROUND_PATH = "translucent_theme_background_path"
    const val KEY_USE_DYNAMIC_COLOR_THEME = "useDynamicColorTheme"

    const val THEME_TRANSLUCENT = "translucent"
    const val THEME_TRANSLUCENT_LIGHT = "translucent_light"
    const val THEME_TRANSLUCENT_DARK = "translucent_dark"
    const val THEME_CUSTOM = "custom"
    const val THEME_DEFAULT = "tieba"
    const val THEME_BLACK = "black"
    const val THEME_BLUE = "blue"
    const val THEME_PURPLE = "purple"
    const val THEME_PINK = "pink"
    const val THEME_RED = "red"
    const val THEME_BLUE_DARK = "blue_dark"
    const val THEME_GREY_DARK = "grey_dark"
    const val THEME_AMOLED_DARK = "amoled_dark"

    const val TRANSLUCENT_THEME_LIGHT = 0
    const val TRANSLUCENT_THEME_DARK = 1

    private val context: Context
        get() = INSTANCE

    val dataStore: DataStore<Preferences>
        get() = INSTANCE.dataStore

    fun getTextColor(context: Context?): Int {
        return ThemeUtils.getColorByAttr(context, R.attr.colorText)
    }

    @JvmStatic
    fun getSecondaryTextColor(context: Context?): Int {
        return ThemeUtils.getColorByAttr(context, R.attr.colorTextSecondary)
    }

    fun switchToNightMode(context: Activity) {
        switchToNightMode(context, true)
    }

    private fun refreshUI(activity: Activity?) {
        if (activity is BaseActivity<*>) {
            activity.refreshUIIfNeed()
            return
        }
        ThemeUtils.refreshUI(activity)
    }

    /**
     * Phase 114: whether the CURRENT selection is effectively
     * showing a dark theme (fixed dark, or system-following
     * while the system itself is dark).
     */
    private fun isEffectivelyDark(selection: ThemeSelection): Boolean =
        selection.appearance == APPEARANCE_DARK ||
            (selection.appearance == APPEARANCE_SYSTEM &&
                App.isInitialized && App.isSystemNight)

    /**
     * Phase 114: the appearance a theme pick should leave
     * behind. Picking a theme means "show me this now": when
     * its brightness differs from what is currently effective,
     * the appearance becomes that brightness explicitly --
     * including leaving APPEARANCE_SYSTEM, which phase 90
     * used to preserve (a dark pick under a light system then
     * waited for the system to flip). The theme page's
     * appearance selector is the way back to following the
     * system.
     */
    private fun appearanceAfterPick(
        selection: ThemeSelection,
        pickedDark: Boolean,
    ): Int = when {
        pickedDark && !isEffectivelyDark(selection) -> APPEARANCE_DARK
        !pickedDark && isEffectivelyDark(selection) -> APPEARANCE_LIGHT
        else -> selection.appearance
    }

    /**
     * Phase 391: pure-black background toggle on the theme
     * page. Per user clarification it is NOT a theme switch:
     * an independent preference that, in dark mode, only
     * overrides the background tokens of the CURRENT palette
     * to AMOLED black (see TiebaLiteTheme); primary, cards
     * and every other token stay with the current theme, and
     * the appearance is untouched, so turning it on in light
     * mode takes effect when dark mode arrives.
     *
     * Phase 384 mapped the toggle onto the AMOLED dark-theme
     * slot instead. A selection still sitting on that slot is
     * normalized back to the default grey_dark on the first
     * toggle either way, so turning the switch off actually
     * restores a non-black background instead of leaving the
     * whole AMOLED theme behind (a blue_dark pick from
     * before 384 is not restored, as in 384).
     */
    fun setPureBlackBackground(enabled: Boolean) {
        dataStore.putBoolean(KEY_PURE_BLACK_BACKGROUND, enabled)
        val selection = themeSelectionState.value
        if (selection.darkTheme == THEME_AMOLED_DARK) {
            persistSelection(
                selection.copy(darkTheme = THEME_GREY_DARK)
            )
        }
    }

    /** Phase 114: the theme page's explicit appearance row. */
    fun setAppearance(appearance: Int) {
        val selection = themeSelectionState.value
        if (selection.appearance == appearance) return
        persistSelection(selection.copy(appearance = appearance))
    }

    fun switchTheme(newTheme: String, recordOldTheme: Boolean = true) {
        // Phase 90: recordOldTheme is kept only for signature
        // compatibility -- the KEY_OLD_THEME restore slot is
        // retired. The picked theme becomes the light or dark
        // selection of the engine, and the appearance follows
        // the pick (phase 114, see appearanceAfterPick). A
        // translucent target still degrades to the default
        // theme (phase 88).
        val target = if (isTranslucentTheme(newTheme)) THEME_DEFAULT else newTheme
        val selection = themeSelectionState.value
        val next = if (isNightMode(target)) {
            selection.copy(
                darkTheme = sanitizeDarkTheme(target) ?: selection.darkTheme,
                appearance = appearanceAfterPick(selection, pickedDark = true),
            )
        } else {
            selection.copy(
                lightTheme = sanitizeLightTheme(target) ?: THEME_DEFAULT,
                appearance = appearanceAfterPick(selection, pickedDark = false),
            )
        }
        // Phase 574: an explicit theme pick leaves the
        // Miuix-native default accent.
        persistSelection(next) {
            it[booleanPreferencesKey(
                KEY_USE_MIUIX_DEFAULT_ACCENT
            )] = false
        }
    }

    /**
     * Phase 90: picking a custom color is one atomic engine write
     * (color + selection + legacy mirror), so the stored color can
     * never diverge from the active theme.
     *
     * Phase 413: the custom seed takes BOTH slots (it used to
     * write only the light slot, so dark mode fell back to the
     * previous dark theme and the custom color vanished). The
     * appearance is left untouched -- picking a color while in
     * dark mode now shows its dark palette immediately instead
     * of forcing light. Picking a preset theme afterwards
     * replaces only that preset's slot, as before.
     *
     * Phase 591: saving a custom accent also turns Monet
     * (dynamic theme) off in the same atomic edit below, so
     * the picked colour is what shows instead of staying
     * hidden under the dynamic overlay; the Monet switch
     * writes through the same ordered queue
     * (setUseDynamicTheme), so a just-toggled Monet-on write
     * cannot land after this save and resurrect it.
     */
    fun switchToCustomTheme(customColorHex: String) {
        val selection = themeSelectionState.value
        val next = selection.copy(
            lightTheme = THEME_CUSTOM,
            darkTheme = THEME_CUSTOM,
        )
        persistSelection(next) {
            it[stringPreferencesKey(KEY_CUSTOM_PRIMARY_COLOR)] = customColorHex
            it[booleanPreferencesKey(KEY_USE_DYNAMIC_THEME)] = false
            it[booleanPreferencesKey(
                KEY_USE_MIUIX_DEFAULT_ACCENT
            )] = false
        }
    }

    fun switchDynamicTheme() {
        // Phase 591: through the ordered theme queue, reading
        // the current value inside the edit itself.
        themeScope.launch {
            themeWriteMutex.withLock {
                dataStore.edit {
                    val key = booleanPreferencesKey(
                        KEY_USE_DYNAMIC_THEME
                    )
                    it[key] = !(it[key] ?: false)
                }
            }
        }
    }

    fun setUseDynamicTheme(useDynamicTheme: Boolean) {
        // Phase 591: was a fire-and-forget putBoolean on its
        // own MainScope/IO launch, unordered against
        // persistSelection -- toggling Monet on and then
        // saving a custom accent (which turns Monet off,
        // switchToCustomTheme) could leave Monet on when the
        // earlier write landed last. Same queue as every
        // other theme write now, so call order decides.
        themeScope.launch {
            themeWriteMutex.withLock {
                dataStore.edit {
                    it[booleanPreferencesKey(
                        KEY_USE_DYNAMIC_THEME
                    )] = useDynamicTheme
                }
            }
        }
    }

    /**
     * Phase 574: accent "default" pick. Stores the native
     * accent and turns Monet (dynamic theme) off in one
     * edit -- default means no Monet, Miuix native blue.
     * The theme slots are left untouched. Phase 576: the
     * Monet switch's off path also lands here, so turning
     * Monet off returns straight to the default theme
     * instead of the preset/custom accent underneath;
     * picking a preset or a custom colour clears the flag
     * (switchTheme / switchToCustomTheme).
     */
    fun setUseMiuixDefaultAccent() {
        themeScope.launch {
            themeWriteMutex.withLock {
                dataStore.edit {
                    it[booleanPreferencesKey(
                        KEY_USE_MIUIX_DEFAULT_ACCENT
                    )] = true
                    it[booleanPreferencesKey(
                        KEY_USE_DYNAMIC_THEME
                    )] = false
                }
            }
        }
    }

    fun isUsingDynamicTheme(): Boolean {
        return context.appPreferences.useDynamicColorTheme
    }

    fun switchNightMode() {
        // Phase 90: the manual night toggle flips the fixed
        // appearance; the light/dark selections stay untouched.
        val selection = themeSelectionState.value
        val next = if (isNightMode()) {
            selection.copy(appearance = APPEARANCE_LIGHT)
        } else {
            selection.copy(appearance = APPEARANCE_DARK)
        }
        persistSelection(next)
    }

    fun switchToNightMode(context: Activity, recreate: Boolean) {
        // Phase 90: under APPEARANCE_SYSTEM the engine already
        // follows the system; this only re-syncs the legacy mirror.
        // A fixed appearance flips to dark.
        val selection = themeSelectionState.value
        val next = if (selection.appearance == APPEARANCE_SYSTEM) {
            selection
        } else {
            selection.copy(appearance = APPEARANCE_DARK)
        }
        persistSelection(next)
        if (recreate) {
            refreshUI(context)
        }
    }

    @JvmOverloads
    fun switchFromNightMode(context: Activity, recreate: Boolean = true) {
        // Phase 90: restores the *light selection* -- the old
        // KEY_OLD_THEME slot that could resurrect a stale theme
        // (e.g. a long-forgotten custom color) is gone.
        val selection = themeSelectionState.value
        val next = if (selection.appearance == APPEARANCE_SYSTEM) {
            selection
        } else {
            selection.copy(appearance = APPEARANCE_LIGHT)
        }
        persistSelection(next)
        if (recreate) {
            refreshUI(context)
        }
    }

    @JvmStatic
    fun setChipThemeByLevel(level: String?, parent: View, vararg textViews: TextView) {
        setChipTheme(Util.getIconColorByLevel(level), parent, *textViews)
    }

    fun setChipTheme(@ColorInt color: Int, parent: View, vararg textViews: TextView) {
        parent.backgroundTintList = ColorStateList.valueOf(color)
        for (textView in textViews) {
            textView.setTextColor(ThemeUtils.getColorByAttr(parent.context, R.attr.colorOnAccent))
        }
    }

    @JvmStatic
    fun setThemeForSwipeRefreshLayout(swipeRefreshLayout: SwipeRefreshLayout) {
        if (swipeRefreshLayout is TintSwipeRefreshLayout) {
            swipeRefreshLayout.tint()
            return
        }
        val context = swipeRefreshLayout.context
        val resources = context.resources
        if (resources != null) {
            swipeRefreshLayout.setProgressBackgroundColorSchemeColor(resources.getColor(R.color.color_swipe_refresh_bg))
            swipeRefreshLayout.setColorSchemeColors(
                ThemeUtils.getColorByAttr(
                    context,
                    R.attr.colorAccent
                )
            )
        }
    }

    /**
     * Phase 413: effective night state from the selection,
     * not the effective theme NAME -- the custom theme now
     * occupies both slots, so its name no longer says which
     * side is showing. The name-based overload stays for
     * classifying a specific theme value. Guarded like
     * themeState so an early call cannot freeze the lazy
     * selection on its pre-init default.
     */
    @JvmStatic
    fun isNightMode(): Boolean {
        return if (App.isInitialized) {
            isEffectivelyDark(themeSelectionState.value)
        } else {
            isNightMode(getRawTheme())
        }
    }

    @JvmStatic
    fun isNightMode(theme: String): Boolean {
        return theme.lowercase(Locale.getDefault()).contains("dark") && !theme.contains(
            THEME_TRANSLUCENT,
            ignoreCase = true
        )
    }

    fun isTranslucentTheme(): Boolean {
        return isTranslucentTheme(getRawTheme())
    }

    @JvmStatic
    fun isTranslucentTheme(theme: String): Boolean {
        return theme.equals(
            THEME_TRANSLUCENT,
            ignoreCase = true
        ) || theme.contains(
            THEME_TRANSLUCENT,
            ignoreCase = true
        )
    }

    fun isDynamicTheme(theme: String): Boolean {
        return theme.endsWith("_dynamic")
    }

    fun isStatusBarFontDark(): Boolean {
        val theme = getRawTheme()
        val isToolbarPrimaryColor: Boolean = INSTANCE.appPreferences.toolbarPrimaryColor
        return if (theme == THEME_CUSTOM) {
            // Phase 413: in dark mode the toolbar surface is
            // dark, so the status-bar font is light regardless
            // of the custom light-mode preference.
            !isNightMode() &&
                INSTANCE.appPreferences.customStatusBarFontDark
        } else if (isTranslucentTheme(theme)) {
            theme.contains("dark", ignoreCase = true)
        } else if (!isToolbarPrimaryColor) {
            !isNightMode(theme)
        } else {
            false
        }
    }

    fun isNavigationBarFontDark(): Boolean {
        return !isNightMode()
    }

    fun setTheme(context: Activity) {
        val nowTheme = getCurrentTheme()
        context.setTheme(getThemeByName(nowTheme))
    }

    @JvmOverloads
    fun getCurrentTheme(
        theme: String = getRawTheme(),
        checkDynamic: Boolean = false,
    ): String {
        var nowTheme = theme
        if (isTranslucentTheme(nowTheme)) {
            val colorTheme =
                dataStore.getInt("translucent_background_theme", TRANSLUCENT_THEME_LIGHT)
            nowTheme = if (colorTheme == TRANSLUCENT_THEME_DARK) {
                THEME_TRANSLUCENT_DARK
            } else {
                THEME_TRANSLUCENT_LIGHT
            }
        } else if (checkDynamic && isUsingDynamicTheme() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            nowTheme = "${nowTheme}_dynamic"
        }
        return nowTheme
    }

    @JvmStatic
    fun setTranslucentThemeWebViewBackground(webView: WebView?) {
        if (webView == null) {
            return
        }
        if (!isTranslucentTheme()) {
            return
        }
        webView.setBackgroundColor(Color.WHITE)
    }

    private fun setAppBarFitsSystemWindow(view: View?, appBarFitsSystemWindow: Boolean) {
        if (view == null) return
        if (view is TintAppBarLayout) {
            view.setFitsSystemWindows(appBarFitsSystemWindow)
            view.clipToPadding = !appBarFitsSystemWindow
            return
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                setAppBarFitsSystemWindow(view.getChildAt(i), appBarFitsSystemWindow)
            }
        }
    }

    fun setTranslucentBackground(view: View?) {
        if (view == null) {
            return
        }
        if (!isTranslucentTheme()) {
            return
        }
        view.backgroundTintList = null
        view.setBackgroundColor(Color.TRANSPARENT)
    }

    @JvmStatic
    fun setTranslucentDialogBackground(view: View?) {
        if (view == null) {
            return
        }
        if (!isTranslucentTheme()) {
            return
        }
        view.backgroundTintList = null
        view.setBackgroundColor(
            ThemeUtils.getColorById(
                view.context,
                R.color.theme_color_card_grey_dark
            )
        )
    }

    fun setTranslucentThemeBackground(
        activity: BaseActivity<*>,
        view: View?,
        setFitsSystemWindow: Boolean = true,
        useCache: Boolean = false,
    ) {
        if (view == null) {
            return
        }
        if (!isTranslucentTheme()) {
            if (setFitsSystemWindow) {
                setAppBarFitsSystemWindow(view, false)
                view.fitsSystemWindows = false
                (view as ViewGroup).clipToPadding = true
            }
            return
        }
        if (setFitsSystemWindow) {
            if (view is CoordinatorLayout) {
                setAppBarFitsSystemWindow(view, true)
                view.setFitsSystemWindows(false)
                (view as ViewGroup).clipToPadding = true
            } else {
                setAppBarFitsSystemWindow(view, false)
                view.fitsSystemWindows = true
                (view as ViewGroup).clipToPadding = false
            }
        }
        view.backgroundTintList = null
        if (view is BackgroundTintable) {
            (view as BackgroundTintable).setBackgroundTintResId(0)
        }
        val backgroundFilePath = dataStore.getString(KEY_TRANSLUCENT_THEME_BACKGROUND_PATH)
        if (backgroundFilePath == null) {
            view.setBackgroundColor(Color.BLACK)
            return
        }
        if (useCache && translucentBackground != null &&
            (translucentBackground !is BitmapDrawable || !(translucentBackground as BitmapDrawable).bitmap.isRecycled)
        ) {
            view.background = translucentBackground
            return
        }
        activity.launch {
            val result = DisplayRequest(activity, newFileUri(backgroundFilePath)) {
                resizeScale(Scale.CENTER_CROP)
            }.execute()
            if (result is DisplayResult.Success) {
                if (useCache) {
                    translucentBackground = result.drawable
                }
                view.background = result.drawable
            } else {
                view.setBackgroundColor(Color.BLACK)
            }
        }
    }

    @StyleRes
    private fun getThemeByName(themeName: String): Int {
        return when (themeName.lowercase(Locale.getDefault())) {
            THEME_TRANSLUCENT, THEME_TRANSLUCENT_LIGHT -> R.style.TiebaLite_Translucent_Light
            THEME_TRANSLUCENT_DARK -> R.style.TiebaLite_Translucent_Dark
            THEME_DEFAULT -> R.style.TiebaLite_Tieba
            THEME_BLACK -> R.style.TiebaLite_Black
            THEME_PURPLE -> R.style.TiebaLite_Purple
            THEME_PINK -> R.style.TiebaLite_Pink
            THEME_RED -> R.style.TiebaLite_Red
            THEME_BLUE_DARK -> R.style.TiebaLite_Dark_Blue
            THEME_GREY_DARK -> R.style.TiebaLite_Dark_Grey
            THEME_AMOLED_DARK -> R.style.TiebaLite_Dark_Amoled
            THEME_CUSTOM -> if (isNightMode()) {
                R.style.TiebaLite_Custom_Dark
            } else {
                R.style.TiebaLite_Custom
            }
            else -> R.style.TiebaLite_Tieba
        }
    }

    @JvmStatic
    fun getRawTheme(): String {
        val theme = themeState.value
        return when (theme.lowercase(Locale.getDefault())) {
            THEME_TRANSLUCENT,
            THEME_TRANSLUCENT_LIGHT,
            THEME_TRANSLUCENT_DARK,
            THEME_CUSTOM,
            THEME_DEFAULT,
            THEME_BLACK,
            THEME_PURPLE,
            THEME_PINK,
            THEME_RED,
            THEME_BLUE_DARK,
            THEME_GREY_DARK,
            THEME_AMOLED_DARK,
            -> theme.lowercase(Locale.getDefault())

            else -> THEME_DEFAULT
        }
    }
}