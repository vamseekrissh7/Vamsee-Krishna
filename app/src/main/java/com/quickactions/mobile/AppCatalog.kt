package com.quickactions.mobile

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val icon: Drawable,
)

fun queryLaunchableApps(packageManager: PackageManager): List<LaunchableApp> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packageManager.queryIntentActivities(launcherIntent, 0)
        .mapNotNull { result ->
            val activityInfo = result.activityInfo ?: return@mapNotNull null
            LaunchableApp(
                packageName = activityInfo.packageName,
                label = activityInfo.loadLabel(packageManager).toString(),
                icon = activityInfo.loadIcon(packageManager),
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
