package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import com.huanchengfly.tieba.post.LocalDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TiebaRoute
import kotlin.reflect.KClass

/**
 * Back handler that only arms while [currentScreen] is the
 * top route (covered entries stay composed under miuix-nav,
 * as they did under NavHost). Null arms unconditionally.
 */
@Composable
fun MyBackHandler(
    enabled: Boolean,
    currentScreen: KClass<out TiebaRoute>? = null,
    onBack: () -> Unit,
) {
    val currentDestination = LocalDestination.current

    val shouldEnable =
        enabled && (currentScreen == null || currentDestination?.let { it::class } == currentScreen)

    BackHandler(enabled = shouldEnable, onBack = onBack)
}
