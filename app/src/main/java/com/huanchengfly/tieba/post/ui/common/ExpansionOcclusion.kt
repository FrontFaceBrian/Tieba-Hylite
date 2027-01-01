package com.huanchengfly.tieba.post.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

/**
 * Phase 790: expansion sources must not bind while a
 * floating chrome bar (bottom navigation bar, glass top
 * bar with its sticky tab row) covers part of the card.
 *
 * miuix-nav draws the expanding/shrinking container in
 * the destination entry's layer, which sits above the
 * whole origin entry -- including the origin's floating
 * bars, which are siblings drawn over the list inside
 * that entry. The library's visible-bounds calculation
 * only accounts for ancestor clipping, not sibling
 * overlays, so a card half under the navigation bar
 * shrinks back on top of the bar and only drops under
 * it when the transition settles and the real card
 * takes over (user report: card first sits above the
 * navigation bar, then snaps to normal).
 *
 * There is no library hook to clip the container to the
 * unoccluded part or to raise origin chrome above the
 * transition layer, so the correct contract on our side
 * is: only bind a source that is fully clear of floating
 * chrome. A partially covered card falls back to the
 * entry's slide transition (no anchor captured), which
 * has no layer flip. Scrolling it fully clear rebinds.
 *
 * Chrome registers its window bounds via
 * [expansionOccluder]; sources read them through
 * [tiebaNavTransitionSource]. The registry is provided
 * per navigation entry (TiebaNavHost entryOf), so bars
 * in the destination entry never unbind a source in the
 * origin entry while it is covered or returning.
 */
class ExpansionOccluderRegistry {
    val rects = mutableStateMapOf<Any, Rect>()
}

val LocalExpansionOccluders =
    compositionLocalOf<ExpansionOccluderRegistry?> { null }

@Composable
fun ProvideExpansionOccluders(content: @Composable () -> Unit) {
    val registry = remember { ExpansionOccluderRegistry() }
    CompositionLocalProvider(
        LocalExpansionOccluders provides registry,
        content = content,
    )
}

/**
 * Marks this floating chrome element as an occluder for
 * expansion sources in the same entry. Attach to the
 * bar's own layout (not a full-screen container) so the
 * registered bounds are the bar's visual bounds; scroll
 * -hide offsets move the bounds with the bar, and
 * leaving composition unregisters it.
 */
@Composable
fun Modifier.expansionOccluder(): Modifier {
    val registry = LocalExpansionOccluders.current ?: return this
    val key = remember { Any() }
    DisposableEffect(registry, key) {
        onDispose { registry.rects.remove(key) }
    }
    return onGloballyPositioned { coordinates ->
        registry.rects[key] = coordinates.boundsInWindow()
    }
}

/**
 * [navTransitionSource] gated on the card being fully
 * clear of registered floating chrome (see file doc).
 * While covered, no source is bound and navigation uses
 * the entry's slide fallback; once clear, the source
 * binds with the same route/corner/colour/key semantics
 * as the stock modifier.
 */
@Composable
fun Modifier.tiebaNavTransitionSource(
    route: NavKey,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = Color.Unspecified,
    sourceKey: String? = null,
): Modifier {
    val registry = LocalExpansionOccluders.current
        ?: return navTransitionSource(
            route = route,
            cornerRadius = cornerRadius,
            containerColor = containerColor,
            sourceKey = sourceKey,
        )
    var bounds by remember { mutableStateOf<Rect?>(null) }
    // Derived so scrolling only recomposes the card when
    // the clear/covered verdict flips, not per frame;
    // chrome moving (scroll-hide) re-evaluates through
    // the registry snapshot map.
    val clear by remember(registry) {
        derivedStateOf {
            val card = bounds
            card == null || registry.rects.values.none { bar ->
                bar.overlaps(card)
            }
        }
    }
    return onGloballyPositioned { coordinates ->
        bounds = coordinates.boundsInWindow()
    }.then(
        if (clear) {
            Modifier.navTransitionSource(
                route = route,
                cornerRadius = cornerRadius,
                containerColor = containerColor,
                sourceKey = sourceKey,
            )
        } else {
            Modifier
        }
    )
}
