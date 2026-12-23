package com.huanchengfly.tieba.post.ui.common.prefs.widgets

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.ui.common.prefs.LocalPrefsDataStore
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference

/**
 * Phase 159: a dropdown preference rendered as Miuix's
 * [GlassDropdownPreference] -- the bdFun "色彩风格" row: a
 * BasicComponent row showing the current value plus an arrow;
 * tapping it opens the anchored glass popup menu over the row.
 * The DataStore read/write mirrors DropDownPref/ListPref
 * exactly (same key, same stored value), so existing stored
 * values carry over untouched.
 *
 * The popup registers into the nearest Miuix Scaffold's popup
 * host, so the page must wrap its PrefsScreen in a Miuix
 * Scaffold (the settings pages do). [backdrop] is the page's
 * glass backdrop; null gives the opaque fallback fill.
 */
@Composable
fun GlassDropDownPref(
    key: String,
    title: String,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    defaultValue: String? = null,
    onValueChange: ((String) -> Unit)? = null,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    entries: Map<String, String> = mapOf(),
) {
    val selectionKey = stringPreferencesKey(key)
    val scope = rememberCoroutineScope()
    val datastore = LocalPrefsDataStore.current
    val prefs by remember { datastore.data }.collectAsStateWithLifecycle(initialValue = null)

    var value = defaultValue
    prefs?.get(selectionKey)?.also { value = it }

    val entryList = remember(entries) { entries.entries.toList() }
    val selectedIndex = entryList.indexOfFirst { it.key == value }
        .let { if (it < 0) 0 else it }

    GlassDropdownPreference(
        onSelectedIndexChange = { index ->
            entryList.getOrNull(index)?.let { item ->
                if (item.key != value) {
                    onValueChange?.invoke(item.key)
                    scope.launch {
                        try {
                            datastore.edit { preferences ->
                                preferences[selectionKey] = item.key
                            }
                        } catch (e: Exception) {
                            Log.e(
                                "GlassDropDownPref",
                                "Could not write pref $key. ${e.message}"
                            )
                        }
                    }
                }
            }
        },
        items = entryList.map { it.value },
        selectedIndex = selectedIndex,
        title = title,
        // Phase 572: 关闭模糊 -- opaque popup, no sampling.
        backdrop = rememberBlurGatedBackdrop(backdrop),
        modifier = modifier,
        enabled = enabled,
        showValue = true,
        renderInRootScaffold = false,
        summary = summary,
        startAction = leadingIcon,
    )
}

/** Int-keyed twin of [GlassDropDownPref] (mirrors ListPrefInt). */
@Composable
fun GlassDropDownPrefInt(
    key: String,
    title: String,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    defaultValue: Int? = null,
    onValueChange: ((Int) -> Unit)? = null,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    entries: Map<Int, String> = mapOf(),
) {
    val selectionKey = intPreferencesKey(key)
    val scope = rememberCoroutineScope()
    val datastore = LocalPrefsDataStore.current
    val prefs by remember { datastore.data }.collectAsStateWithLifecycle(initialValue = null)

    var value = defaultValue
    prefs?.get(selectionKey)?.also { value = it }

    val entryList = remember(entries) { entries.entries.toList() }
    val selectedIndex = entryList.indexOfFirst { it.key == value }
        .let { if (it < 0) 0 else it }

    GlassDropdownPreference(
        onSelectedIndexChange = { index ->
            entryList.getOrNull(index)?.let { item ->
                if (item.key != value) {
                    onValueChange?.invoke(item.key)
                    scope.launch {
                        try {
                            datastore.edit { preferences ->
                                preferences[selectionKey] = item.key
                            }
                        } catch (e: Exception) {
                            Log.e(
                                "GlassDropDownPrefInt",
                                "Could not write pref $key. ${e.message}"
                            )
                        }
                    }
                }
            }
        },
        items = entryList.map { it.value },
        selectedIndex = selectedIndex,
        title = title,
        // Phase 572: 关闭模糊 -- opaque popup, no sampling.
        backdrop = rememberBlurGatedBackdrop(backdrop),
        modifier = modifier,
        enabled = enabled,
        showValue = true,
        renderInRootScaffold = false,
        summary = summary,
        startAction = leadingIcon,
    )
}
