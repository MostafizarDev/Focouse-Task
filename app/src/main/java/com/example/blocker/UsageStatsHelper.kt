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
        "settings", "systemui", "permissioncontroller", "packageinstaller",
        "launcher", "trebuchet", "miui.home", "nexuslauncher", "inputmethod",
        "gboard", "swiftkey", "latinime", "deskclock", "camera"
    )

    private val essentialCommunicationPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b"
    )

    private val bankAndFinancialSubstrings = listOf(
        "bkash", "nagad", "rocket", "upay", "cellfin", "ibbl", "islami", "brac",
        "astha", "dutchbangla", "dachbangla", "dbbl", "nexuspay", "citytouch", "citybank",
        "ebl", "skybanking", "easternbank", "pubali", "sonali", "janata", "agrani", "rupali",
        "primebank", "myprime", "trustbank", "okwallet", "surecash", "mcash", "tcash",
        "telecash", "mycash", "firstpay", "dmoney", "ific", "amarbank", "mutualtrust",
        "smartbanking", "bankasia", "southeast", "mercantile", "nccbank", "onebank",
        "jamunabank", "abbank", "alarafah", "modhumoti", "meghna", "midland", "shimanto",
        "sbac", "nrbbank", "nrbc", "padma", "uttarabank", "unionbank", "globalislami",
        "citizensbank", "communitybank", "bengalbank", "basicbank", "krishibank", "probashi",
        "karmasangsthan", "grameenbank", "standardchartered", "hsbc", "citibank",
        "bank", "banking", "bangk", "wallet", "paypal", "payoneer", "wise", "transferwise",
        "stripe", "revolut", "binance", "coinbase", "paisa", "gpay", "googlepay",
        "phonepe", "paytm", "venmo", "cashapp", "chase", "wellsfargo", "hdfc", "icici",
        "axisbank", "remit", "remittance", "fintech", "finance", "biniyog", "ebanking",
        "ibanking", "netbanking", "easypay", "sslcommerz", "shurjopay", "portwallet",
        "scmobile", "thecitybank", "unitedcommercial"
    )

    // Short codes matched on word/package-segment boundaries to avoid false positives
    private val bankTokenKeywords = setOf(
        "ucb", "ucbl", "unet", "cbl", "dbbl", "ibbl", "ebl", "mtb", "tbl",
        "sibl", "aibl", "fsibl", "sbac", "bdbl", "scb", "tap", "ipay"
    )

    private val productiveWorkPackages = setOf(
        "com.openai.chatgpt",
        "com.google.android.gm",
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.calendar",
        "com.google.android.apps.meetings",
        "com.google.android.apps.translate",
        "com.google.android.keep",
        "com.Slack",
        "notion.id",
        "us.zoom.videomeetings",
        "com.microsoft.teams",
        "com.microsoft.office.outlook",
        "com.github.android"
    )

    fun isEssentialCommunicationPackage(packageName: String): Boolean {
        return packageName in essentialCommunicationPackages
    }

    fun isBankOrFinancialPackage(packageName: String, label: String = ""): Boolean {
        val rawPkg = packageName.lowercase()
        val rawLbl = label.lowercase()
        val compactPkg = rawPkg.replace("-", "").replace("_", "").replace(" ", "").replace(".", "")
        val compactLbl = rawLbl.replace("-", "").replace("_", "").replace(" ", "")

        if (bankAndFinancialSubstrings.any { kw ->
                rawPkg.contains(kw) || compactPkg.contains(kw) ||
                    (rawLbl.isNotBlank() && (rawLbl.contains(kw) || compactLbl.contains(kw)))
            }
        ) {
            return true
        }

        val tokens = (rawPkg + " " + rawLbl)
            .split('.', '-', '_', ' ', '/', ':')
            .filter { it.isNotBlank() }
        return tokens.any { it in bankTokenKeywords }
    }

    fun isBankOrFinancialApp(context: Context, packageName: String, knownLabel: String = ""): Boolean {
        if (isBankOrFinancialPackage(packageName, knownLabel)) return true
        val resolvedLabel = runCatching {
            val ai = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault("")
        return resolvedLabel.isNotBlank() && isBankOrFinancialPackage(packageName, resolvedLabel)
    }

    fun isProductiveWorkToolPackage(packageName: String): Boolean {
        return packageName in productiveWorkPackages
    }

    fun isEssentialProtectedPackage(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = runCatching { telecom?.defaultDialerPackage }.getOrNull()
        if (packageName == defaultDialer) return true

        val defaultHomePkg = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )?.activityInfo?.packageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName
            }
        }.getOrNull()
        if (packageName == defaultHomePkg) return true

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
                if (isBankOrFinancialPackage(pkg, label)) return@mapNotNull null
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

    fun detectCurrentForegroundPackage(
        context: Context,
        windowMillis: Long = 120_000L,
        fallbackPkg: String? = null
    ): String? {
        if (!EnforcementHealthEvaluator.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val begin = end - windowMillis
        val events = usm.queryEvents(begin, end) ?: return fallbackPkg
        val event = UsageEvents.Event()
        var currentPkg: String? = fallbackPkg
        var latestEventTime = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val isPausedOrStopped = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                    event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            }

            if (isResumed && event.timeStamp >= latestEventTime) {
                latestEventTime = event.timeStamp
                currentPkg = event.packageName
            } else if (isPausedOrStopped && event.packageName == currentPkg && event.timeStamp > latestEventTime) {
                latestEventTime = event.timeStamp
                currentPkg = null
            }
        }
        return currentPkg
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
                if (isBankOrFinancialPackage(pkg, label)) return@mapNotNull null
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
