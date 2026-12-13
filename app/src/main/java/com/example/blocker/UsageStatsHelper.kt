package com.example.blocker

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import com.example.data.local.AppUsageRecordEntity
import com.example.domain.DateKeys
import java.util.Calendar

data class InstalledLauncherApp(
    val packageName: String,
    val label: String,
    val isSuggestedDistraction: Boolean
)

object UsageStatsHelper {

    private val knownDistractionKeywords = listOf(
        "facebook", "youtube", "instagram", "tiktok", "musically", "snapchat",
        "twitter", "reddit", "netflix", "twitch", "shorts", "reels"
    )

    private val protectedSystemKeywords = listOf(
        "dialer", "telecom", "phone", "emergency", "contacts", "messaging", "mms",
        "settings", "systemui", "permissioncontroller", "packageinstaller"
    )

    fun isEssentialProtectedPackage(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = runCatching { telecom?.defaultDialerPackage }.getOrNull()
        if (packageName == defaultDialer) return true
        val lower = packageName.lowercase()
        return protectedSystemKeywords.any { it in lower }
    }

    fun getInstalledLaunchableApps(context: Context): List<InstalledLauncherApp> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (isEssentialProtectedPackage(context, pkg)) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                val isSuggested = knownDistractionKeywords.any {
                    pkg.lowercase().contains(it) || label.lowercase().contains(it)
                }
                InstalledLauncherApp(
                    packageName = pkg,
                    label = label,
                    isSuggestedDistraction = isSuggested
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<InstalledLauncherApp> { it.isSuggestedDistraction }.thenBy { it.label })
    }

    fun detectCurrentForegroundPackage(context: Context, windowMillis: Long = 15_000L): String? {
        if (!EnforcementHealthEvaluator.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val begin = end - windowMillis
        val events = usm.queryEvents(begin, end) ?: return null
        val event = UsageEvents.Event()
        var lastForegroundPkg: String? = null
        var lastForegroundTime = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isForegroundEvent && event.timeStamp >= lastForegroundTime) {
                lastForegroundTime = event.timeStamp
                lastForegroundPkg = event.packageName
            }
        }
        return lastForegroundPkg
    }

    fun queryTodayAppUsage(
        context: Context,
        socialPackages: Set<String>
    ): List<AppUsageRecordEntity> {
        if (!EnforcementHealthEvaluator.hasUsageStatsPermission(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyList()
        val pm = context.packageManager
        val dateKey = DateKeys.today()

        return stats
            .groupBy { it.packageName }
            .mapNotNull { (pkg, entries) ->
                val totalMs = entries.sumOf { it.totalTimeInForeground }
                val mins = (totalMs / 60_000L).toInt()
                if (mins <= 0 || pkg == context.packageName) return@mapNotNull null
                val label = runCatching {
                    val ai = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg)
                val isSocial = socialPackages.contains(pkg) ||
                    knownDistractionKeywords.any { pkg.lowercase().contains(it) || label.lowercase().contains(it) }
                AppUsageRecordEntity(
                    dateKey = dateKey,
                    packageName = pkg,
                    appLabel = label,
                    foregroundMinutes = mins,
                    isSocialOrEntertainment = isSocial
                )
            }
            .sortedByDescending { it.foregroundMinutes }
    }
}
