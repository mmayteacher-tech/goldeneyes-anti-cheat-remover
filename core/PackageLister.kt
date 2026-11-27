package ai.venice.goldeneyes.core

import android.content.Context
import android.content.pm.ApplicationInfo
import ai.venice.goldeneyes.data.InstalledApp

object PackageLister {
    fun installedUserApps(ctx: Context): List<InstalledApp> {
        val pm = ctx.packageManager
        return pm.getInstalledApplications(0)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .mapNotNull { ai ->
                val paths = try {
                    pm.getPackageInfo(ai.packageName, 0).applicationInfo
                        ?.let { info ->
                            if (info.splitSourceDirs != null)
                                listOfNotNull(info.sourceDir) + info.splitSourceDirs.toList()
                            else listOfNotNull(info.sourceDir)
                        } ?: return@mapNotNull null
                } catch (e: Exception) { return@mapNotNull null }

                InstalledApp(
                    label = pm.getApplicationLabel(ai).toString(),
                    packageName = ai.packageName,
                    apkPaths = paths,
                    isSplit = paths.size > 1,
                    versionName = try {
                        pm.getPackageInfo(ai.packageName, 0).versionName
                    } catch (e: Exception) { null }
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
