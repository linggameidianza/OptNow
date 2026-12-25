package com.optnow.app.data

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import com.optnow.app.util.Permissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads every app's cache size via StorageStatsManager (needs Usage access). */
object AppCacheRepository {

    suspend fun load(context: Context): AppCacheInfo = withContext(Dispatchers.IO) {
        if (!Permissions.hasUsageAccess(context)) return@withContext AppCacheInfo(hasUsageAccess = false)

        val ssm = context.getSystemService(StorageStatsManager::class.java)
            ?: return@withContext AppCacheInfo(hasUsageAccess = false)
        val pm = context.packageManager
        val user = Process.myUserHandle()

        val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(0)
        }

        val entries = apps.mapNotNull { ai ->
            try {
                val stats = ssm.queryStatsForPackage(ai.storageUuid, ai.packageName, user)
                if (stats.cacheBytes > 0) {
                    AppCacheEntry(ai.packageName, pm.getApplicationLabel(ai).toString(), stats.cacheBytes)
                } else null
            } catch (e: Exception) {
                null
            }
        }

        AppCacheInfo(
            hasUsageAccess = true,
            totalCache = entries.sumOf { it.cacheBytes },
            appCount = entries.size,
            topApps = entries.sortedByDescending { it.cacheBytes }.take(12),
        )
    }
}
