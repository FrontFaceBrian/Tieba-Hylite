package com.huanchengfly.tieba.post.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.huanchengfly.tieba.post.App
import kotlinx.collections.immutable.persistentListOf

/**
 * Phase 275: launcher icon picker restored (removed in 136).
 * The bear stays the default on MainActivityV2 itself; the
 * other choices are activity-aliases targeting it.
 */
object LauncherIcons {
    const val BEAR_ICON = "com.huanchengfly.tieba.post.MainActivityV2"
    const val NEW_ICON = "com.huanchengfly.tieba.post.MainActivityIconNew"
    const val NEW_ICON_INVERT = "com.huanchengfly.tieba.post.MainActivityIconInvert"
    const val OLD_ICON = "com.huanchengfly.tieba.post.MainActivityIconOld"
    const val BEAR_ICON_THEMED = "com.huanchengfly.tieba.post.MainActivityIconBearThemed"
    const val NEW_ICON_THEMED = "com.huanchengfly.tieba.post.MainActivityIconThemed"

    val SUPPORT_THEMED_ICON = persistentListOf(BEAR_ICON, NEW_ICON)
    val THEMED_ICON_MAPPING = mapOf(
        BEAR_ICON to BEAR_ICON_THEMED,
        NEW_ICON to NEW_ICON_THEMED,
    )

    const val DEFAULT_ICON = BEAR_ICON

    val ICONS = persistentListOf(BEAR_ICON, NEW_ICON, NEW_ICON_INVERT, OLD_ICON, BEAR_ICON_THEMED, NEW_ICON_THEMED)
}

object AppIconUtil {
    const val PREF_KEY_APP_ICON = "app_icon"

    private val context: Context
        get() = App.INSTANCE

    fun setIcon(icon: String, isThemed: Boolean = false) {
        var newIcon = if (LauncherIcons.ICONS.contains(icon)) {
            icon
        } else LauncherIcons.DEFAULT_ICON
        if (isThemed && LauncherIcons.SUPPORT_THEMED_ICON.contains(newIcon)) {
            newIcon = LauncherIcons.THEMED_ICON_MAPPING[newIcon] ?: newIcon
        }
        LauncherIcons.ICONS.forEach {
            if (it == newIcon) {
                context.packageManager.enableComponent(ComponentName(context, it))
            } else {
                context.packageManager.disableComponent(ComponentName(context, it))
            }
        }
    }

    fun PackageManager.enableComponent(componentName: ComponentName) {
        setComponentEnabledSetting(
            componentName,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    fun PackageManager.disableComponent(componentName: ComponentName) {
        setComponentEnabledSetting(
            componentName,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
