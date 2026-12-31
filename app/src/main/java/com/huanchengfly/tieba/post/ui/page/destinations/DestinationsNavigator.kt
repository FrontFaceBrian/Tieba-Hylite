package com.huanchengfly.tieba.post.ui.page.destinations

import androidx.compose.runtime.Stable
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * Phase 758: the navigation surface every page already
 * speaks (`navigate` / `navigateUp`), kept as an interface
 * so the miuix-nav migration does not rewrite ~150 call
 * sites. [TiebaNavigator] is the only implementation.
 */
interface DestinationsNavigator {
    fun navigate(route: TiebaRoute)
    fun navigateUp(): Boolean
}

@Stable
class TiebaNavigator(
    val backStack: NavBackStack,
) : DestinationsNavigator {

    val currentRoute: TiebaRoute?
        get() = backStack.lastOrNull() as? TiebaRoute

    val canGoBack: Boolean
        get() = backStack.size > 1

    override fun navigate(route: TiebaRoute) {
        // Double-tap guard: the same value already on top is
        // the tap that just landed, not a second page.
        if (backStack.lastOrNull() == route) return
        when {
            route !in backStack -> backStack.add(route)
            route is TiebaRoute.InstanceRoute ->
                // Same page deeper in the stack (forum ->
                // thread -> same forum): miuix-nav rejects
                // duplicate contentKeys, so re-stamp the
                // instance id and stack a second copy, as
                // androidx NavHost used to.
                backStack.add(route.withInstanceId(newInstanceId()))
            else -> {
                // Object routes (settings, login, ...) cannot
                // be re-stamped; return to the existing
                // instance instead of stacking a duplicate.
                while (backStack.size > 1 && backStack.last() != route) {
                    backStack.removeAt(backStack.lastIndex)
                }
            }
        }
    }

    override fun navigateUp(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    /** Pop everything above the root (notification taps, phase 663). */
    fun popToRoot() {
        while (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    private fun newInstanceId(): Long {
        // Nano-time based so ids stay unique across process
        // death, when restored routes keep their old ids.
        var id = System.nanoTime()
        if (id == 0L) id = 1L
        while (backStack.any {
                (it as? TiebaRoute.InstanceRoute)?.instanceId == id
            }
        ) {
            id++
        }
        return id
    }
}
