package com.huanchengfly.tieba.post.ui.common.prefs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.ElasticCollapseState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberLazyBottomPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.elasticCollapse
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberCardPressFeedbackType

lateinit var LocalPrefsDataStore: ProvidableCompositionLocal<DataStore<Preferences>>

/**
 * Main preference screen which holds [PrefsListItem]s
 *
 * @param dataStore DataStore which will be used to save all the preferences
 * @param modifier Modifier applied to the [LazyColumn] holding the list of Prefs
 *
 */
@Composable
fun PrefsScreen(
    dataStore: DataStore<Preferences>,
    modifier: Modifier = Modifier,
    dividerThickness: Dp = 1.dp, // 0 for no divider
    dividerIndent: Dp = 0.dp, // indents on both sides
    // Phase 102: callers that drive a collapsing top bar
    // hoist the list state; everyone else gets the default.
    listState: LazyListState = rememberLazyListState(),
    // Phase 102.1: top inset INSIDE the list (contentPadding),
    // so items scroll up under the collapsing bar's blur zone
    // instead of leaving an empty band above the viewport.
    topContentPadding: Dp = 0.dp,
    content: PrefsScope.() -> Unit
) {
    LocalPrefsDataStore = staticCompositionLocalOf { dataStore }
    val prefsScope = PrefsScopeImpl().apply(content)

    // Now the dataStore can be accessed by calling LocalPrefsDataStore.current from any child Pref
    CompositionLocalProvider(LocalPrefsDataStore provides dataStore) {
        Container {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                // Phase 34: prefs are grouped into HyperOS cards — each
                // prefsGroup becomes one Miuix card under its header,
                // loose items form a card of their own; the old flat
                // divider list is gone.
                val segments = buildPrefsSegments(prefsScope)
                val bottomPadding = rememberLazyBottomPadding(listState)
                LazyColumn(state = listState, modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(top = topContentPadding, bottom = bottomPadding)) {
                    segments.forEach { (headerIndex, itemIndexes) ->
                        item {
                            if (headerIndex != null) {
                                prefsScope.getPrefsItem(headerIndex)()
                            }
                            if (itemIndexes.isNotEmpty()) {
                                MiuixCard(pressFeedbackType = rememberCardPressFeedbackType(),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    insideMargin = PaddingValues(0.dp),
                                    colors = hyperCardColors(),
                                ) {
                                    Column {
                                        itemIndexes.forEach { idx ->
                                            prefsScope.getPrefsItem(idx)()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 34: splits the flat PrefsScope item list into (header, items)
 * segments at prefsGroup boundaries. Group spacers are dropped (the
 * cards provide the spacing); a group's last item closes its segment.
 */
private fun buildPrefsSegments(scope: PrefsScopeImpl): List<Pair<Int?, List<Int>>> {
    val headers = scope.headerIndexes.toSet()
    val spacerIndexes = scope.footerIndexes.filterIndexed { i, _ -> i % 2 == 1 }.toSet()
    val endIndexes = scope.footerIndexes.filterIndexed { i, _ -> i % 2 == 0 }.toSet()
    val segments = mutableListOf<Pair<Int?, List<Int>>>()
    var header: Int? = null
    var current = mutableListOf<Int>()
    fun flush() {
        if (current.isNotEmpty() || header != null) {
            segments.add(header to current)
            current = mutableListOf()
            header = null
        }
    }
    for (i in scope.prefsItems.indices) {
        when {
            i in headers -> {
                flush()
                header = i
            }
            i in spacerIndexes -> Unit
            i in endIndexes -> {
                current.add(i)
                flush()
            }
            else -> current.add(i)
        }
    }
    flush()
    return segments
}
