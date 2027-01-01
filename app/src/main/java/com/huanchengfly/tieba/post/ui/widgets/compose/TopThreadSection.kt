package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.AppIcons
import com.huanchengfly.tieba.post.ui.common.hyperCardColors
import com.huanchengfly.tieba.post.ui.common.onPressPrefetch
import com.huanchengfly.tieba.post.ui.page.destinations.TiebaRoute
import com.huanchengfly.tieba.post.utils.appPreferences
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.huanchengfly.tieba.post.ui.common.tiebaNavTransitionSource
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Phase 463: one forum-rule / pinned-thread entry in the
// collapsible section at the top of a forum thread list.
data class TopThreadEntry(
    val title: String,
    val type: String,
    val blocked: Boolean = false,
    val onClick: () -> Unit,
    // Phase 784: component-expansion source for this row
    // (the section is one card of rows, like the hot-page
    // topic rows in 783: each row binds its own source
    // instead of recording the whole card per entry).
    // sourceRoute must equal the route onClick pushes,
    // expandSource marker included; null = no expansion.
    val sourceRoute: TiebaRoute? = null,
    val sourceKey: String? = null,
    val onPressPrefetch: (() -> Unit)? = null,
)

@Composable
private fun TopThreadItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: String,
    sourceRoute: TiebaRoute? = null,
    sourceKey: String? = null,
    onPressPrefetch: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .then(
                if (onPressPrefetch != null) {
                    Modifier.onPressPrefetch(onPressPrefetch)
                } else {
                    Modifier
                }
            )
            .then(
                if (sourceRoute != null && sourceKey != null) {
                    Modifier.tiebaNavTransitionSource(
                        route = sourceRoute,
                        cornerRadius = 12.dp,
                        containerColor = MiuixTheme.colorScheme.surfaceContainer,
                        sourceKey = sourceKey,
                    )
                } else {
                    Modifier
                }
            )
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Phase 453: pinned / forum-rule badge as a full
        // capsule in the theme tint (primaryContainer via
        // ExtendedColors.chip), replacing the square 3dp
        // block; tighter padding hugs the two-char label.
        Chip(
            text = type,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
        )
        Text(
            text = title,
            style = MiuixTheme.textStyles.headline2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

// Phase 463: forum-rule and pinned entries fold into one
// card, collapsed by default; tapping the header expands
// or collapses the entries (each still opens as before).
// The header keeps the type badges and the entry count so
// the folded card still says what is inside.
@Composable
fun CollapsibleTopThreadSection(
    entries: List<TopThreadEntry>,
    modifier: Modifier = Modifier,
) {
    // Blocked entries the user chose to hide entirely must
    // not keep an otherwise empty section alive.
    val hideBlockedContent = LocalContext.current.appPreferences.hideBlockedContent
    val visibleEntries = entries.filter { !it.blocked || !hideBlockedContent }
    if (visibleEntries.isEmpty()) return

    var expanded by rememberSaveable { mutableStateOf(false) }
    MiuixCard(
        pressFeedbackType = rememberCardPressFeedbackType(),
        modifier = modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        insideMargin = PaddingValues(0.dp),
        colors = hyperCardColors(),
    ) {
        // Phase 480: keep the expand/collapse animation,
        // anchored to the top so the entries unfold
        // uniformly downward from under the header. The
        // animated height is this LazyColumn item's height,
        // so the posts below are pushed down (or pulled up)
        // in the same layout pass, in step with the card.
        Column(
            modifier = Modifier.animateContentSize(
                alignment = Alignment.TopStart
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Phase 469: plain clickable, no debounce --
                    // the 500ms cooldown (which re-arms on every
                    // rejected tap) made quick expand/collapse
                    // toggles feel dead. Entries keep debounce
                    // (they navigate).
                    .clickable(onClick = { expanded = !expanded })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                visibleEntries.map { it.type }.distinct().forEach { type ->
                    Chip(
                        text = type,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = stringResource(
                        id = R.string.forum_top_section_count,
                        visibleEntries.size
                    ),
                    style = MiuixTheme.textStyles.headline2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) {
                        AppIcons.ExpandLessIcon
                    } else {
                        AppIcons.ExpandMoreIcon
                    },
                    contentDescription = stringResource(
                        id = if (expanded) {
                            R.string.button_collapse_top_section
                        } else {
                            R.string.button_expand_top_section
                        }
                    ),
                    modifier = Modifier.size(18.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            if (expanded) {
                visibleEntries.forEach { entry ->
                    // VerticalDivider is the horizontal rule
                    // in this codebase (naming is swapped).
                    VerticalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    BlockableContent(
                        blocked = entry.blocked,
                        blockedTip = {
                            BlockTip(
                                text = {
                                    Text(
                                        text = stringResource(id = R.string.tip_blocked_thread),
                                        style = MiuixTheme.textStyles.footnote1
                                    )
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        TopThreadItem(
                            title = entry.title,
                            onClick = entry.onClick,
                            modifier = Modifier.fillMaxWidth(),
                            type = entry.type,
                            sourceRoute = entry.sourceRoute,
                            sourceKey = entry.sourceKey,
                            onPressPrefetch = entry.onPressPrefetch
                        )
                    }
                }
            }
        }
    }
}
