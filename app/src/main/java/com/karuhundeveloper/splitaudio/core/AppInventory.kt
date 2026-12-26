package com.karuhundeveloper.splitaudio.core

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.karuhundeveloper.splitaudio.engine.RuleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Scans installed user apps and launchable media/social apps for per-app rule management. */
object AppInventory {

    suspend fun loadApps(context: Context): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchablePackages = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        val allApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        allApps
            .asSequence()
            .filter { info ->
                info.packageName != selfPkg && (
                    info.packageName in launchablePackages ||
                        (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                    )
            }
            .map { info ->
                val label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(info.packageName)
                val icon = runCatching { pm.getApplicationIcon(info) }.getOrNull()
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppItem(
                    packageName = info.packageName,
                    label = label,
                    uid = info.uid,
                    category = RuleEngine.categorize(info.packageName, label),
                    icon = icon,
                    isSystem = isSystem,
                )
            }
            .filter { item ->
                item.category != com.karuhundeveloper.splitaudio.engine.AppCategory.OTHER ||
                    !item.isSystem ||
                    item.packageName in launchablePackages
            }
            .distinctBy { it.packageName }
            .toList()
    }
}
