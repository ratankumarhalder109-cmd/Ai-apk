package com.yesmin.ai.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

class AndroidActionExecutor(private val context: Context) {

    private val knownPackages = mapOf(
        "youtube" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "camera" to "com.android.camera",
        "settings" to "com.android.settings"
    )

    fun openAppByName(appName: String): Boolean {
        val normalized = appName.trim().lowercase()
        val pm = context.packageManager

        val mappedPkg = knownPackages.entries.firstOrNull { normalized.contains(it.key) }?.value
        val targetPackage = mappedPkg ?: findInstalledPackageByLabel(pm, normalized)

        if (targetPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                return true
            }
        }
        return false
    }

    private fun findInstalledPackageByLabel(pm: PackageManager, query: String): String? {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
        return apps.firstOrNull { resolveInfo ->
            val label = resolveInfo.loadLabel(pm).toString().lowercase()
            label.contains(query)
        }?.activityInfo?.packageName
    }
}
