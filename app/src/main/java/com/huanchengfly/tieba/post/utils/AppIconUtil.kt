package com.huanchengfly.tieba.post.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.huanchengfly.tieba.post.App
import kotlinx.collections.immutable.persistentListOf

/**
 * Phase 275: launcher icon picker restored (removed in 136).
 * Phase 664 (FluxTie-style root fix): MainActivityV2 is a
 * plain host that carries no launcher icon and is never
 * disabled; every icon -- the default bear included -- is
 * an activity-alias targeting it, and every alias carries
 * the VIEW tblite filter. Before 664 the bear lived on
 * MainActivityV2 itself, so picking any other icon
 * disabled the host and notification taps / tblite deep
 * links resolved to a disabled component (644/648/652).
 */
object LauncherIcons {
    const val HOST = "com.huanchengfly.tieba.post.MainActivityV2"
    const val BEAR_ICON = "com.huanchengfly.tieba.post.MainActivityIconDefault"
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

    /**
     * Pre-664 installs stored the host component name as the
     * bear choice; map it onto the new default alias.
     */
    fun normalize(icon: String?): String = when (icon) {
        null, HOST -> BEAR_ICON
        in ICONS -> icon
        else -> DEFAULT_ICON
    }
}

object AppIconUtil {
    const val PREF_KEY_APP_ICON = "app_icon"

    private val context: Context
        get() = App.INSTANCE

    fun setIcon(icon: String, isThemed: Boolean = false) {
        var newIcon = LauncherIcons.normalize(icon)
        if (isThemed && LauncherIcons.SUPPORT_THEMED_ICON.contains(newIcon)) {
            newIcon = LauncherIcons.THEMED_ICON_MAPPING[newIcon] ?: newIcon
        }
        // Phase 664: only aliases toggle; the host is never
        // in ICONS, so it can no longer be disabled here.
        LauncherIcons.ICONS.forEach {
            if (it == newIcon) {
                context.packageManager.enableComponent(ComponentName(context, it))
            } else {
                context.packageManager.disableComponent(ComponentName(context, it))
            }
        }
    }

    /**
     * Phase 664 migration, run once per process start from
     * App.onCreate; no-ops once state is consistent.
     * Component enabled settings persist across updates, so
     * pre-664 installs arrive in one of two states:
     *  - non-default icon chosen: that alias is ENABLED and
     *    the host is DISABLED at runtime, while the new
     *    default alias is manifest-enabled -- two launcher
     *    entries until this runs. Keep the chosen alias,
     *    disable the default alias, re-enable the host.
     *  - default bear: host ENABLED, all old aliases
     *    DISABLED, new default alias manifest-enabled.
     *    Keep the default alias and disable the rest.
     * Fresh installs land in the second shape already.
     * Desktop shortcuts pinned to the old host component
     * keep working (explicit component, host stays
     * enabled); launchers may additionally surface the new
     * default alias in the drawer.
     */
    fun migrateIconComponents() {
        val pm = context.packageManager
        fun state(icon: String) =
            pm.getComponentEnabledSetting(ComponentName(context, icon))
        val chosen = LauncherIcons.ICONS.firstOrNull {
            it != LauncherIcons.DEFAULT_ICON &&
                state(it) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: LauncherIcons.DEFAULT_ICON
        if (state(LauncherIcons.HOST) ==
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        ) {
            pm.enableComponent(ComponentName(context, LauncherIcons.HOST))
        }
        LauncherIcons.ICONS.forEach { icon ->
            val component = ComponentName(context, icon)
            if (icon == chosen) {
                if (state(icon) !=
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                ) {
                    pm.enableComponent(component)
                }
            } else if (state(icon) !=
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ) {
                pm.disableComponent(component)
            }
        }
    }

    /**
     * Phase 648/652: the component a notification tap
     * targets -- whichever MAIN/LAUNCHER alias is currently
     * enabled at runtime. Since 664 the host is always
     * enabled and every alias carries the VIEW tblite
     * filter, so this is now belt-and-braces: even an
     * implicit deep link resolves to the enabled alias.
     * Query without MATCH_DISABLED_COMPONENTS and do not
     * trust activityInfo.enabled (static manifest value,
     * the 648 bug).
     */
    fun enabledLauncherComponent(context: Context): ComponentName {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        val enabled = pm.queryIntentActivities(query, 0)
            .firstOrNull { resolveInfo ->
                val name = resolveInfo.activityInfo.name
                name in LauncherIcons.ICONS &&
                    pm.getComponentEnabledSetting(
                        ComponentName(context.packageName, name)
                    ) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            ?.activityInfo
        if (enabled != null) {
            return ComponentName(enabled.packageName, enabled.name)
        }
        val runtimeEnabled = LauncherIcons.ICONS.firstOrNull { icon ->
            pm.getComponentEnabledSetting(ComponentName(context, icon)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        return ComponentName(context, runtimeEnabled ?: LauncherIcons.DEFAULT_ICON)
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
