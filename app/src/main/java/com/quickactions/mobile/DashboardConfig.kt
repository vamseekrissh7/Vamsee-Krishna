package com.quickactions.mobile

import android.content.Context
import androidx.core.content.edit

enum class DashboardAction(val label: String) {
    VOLUME("Volume"),
    BRIGHTNESS("Brightness"),
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    FLASHLIGHT("Flashlight"),
    DO_NOT_DISTURB("Do Not Disturb"),
    APPS("Your apps"),
}

data class DashboardConfig(
    val visibleActions: Set<DashboardAction> = DashboardAction.entries.toSet(),
    val pinnedApps: List<String> = emptyList(),
) {
    fun toggleAction(action: DashboardAction): DashboardConfig =
        copy(
            visibleActions = if (action in visibleActions) {
                visibleActions - action
            } else {
                visibleActions + action
            },
        )

    fun toggleApp(packageName: String): DashboardConfig =
        copy(
            pinnedApps = if (packageName in pinnedApps) {
                pinnedApps - packageName
            } else {
                pinnedApps + packageName
            },
        )
}

class DashboardConfigStore(context: Context) {
    private val preferences =
        context.getSharedPreferences("quick_actions_dashboard", Context.MODE_PRIVATE)

    fun load(): DashboardConfig {
        val savedActions = preferences.getStringSet(KEY_ACTIONS, null)
        val visibleActions = DashboardAction.entries
            .filter { savedActions == null || it.name in savedActions }
            .toSet()
        val pinnedApps = preferences.getStringSet(KEY_APPS, emptySet())
            .orEmpty()
            .toList()
            .sorted()
        return DashboardConfig(visibleActions, pinnedApps)
    }

    fun save(config: DashboardConfig) {
        preferences.edit {
            putStringSet(KEY_ACTIONS, config.visibleActions.map { it.name }.toSet())
            putStringSet(KEY_APPS, config.pinnedApps.toSet())
        }
    }

    private companion object {
        const val KEY_ACTIONS = "visible_actions"
        const val KEY_APPS = "pinned_apps"
    }
}
