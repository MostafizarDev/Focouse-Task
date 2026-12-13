package com.example.blocker

import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.model.EnforcementHealthState

data class PermissionSnapshot(
    val hasUsageAccess: Boolean,
    val hasOverlayPermission: Boolean,
    val hasNotificationPermission: Boolean,
    val isBatteryOptimizationExempt: Boolean,
    val isMonitorServiceRunning: Boolean,
    val isDeviceOwner: Boolean,
    val manufacturer: String,
    val isAggressiveOem: Boolean,
    val oemGuidance: String
)

data class EnforcementHealthReport(
    val state: EnforcementHealthState,
    val headline: String,
    val summary: String,
    val issues: List<String>,
    val snapshot: PermissionSnapshot
)

object EnforcementHealthEvaluator {
    private val aggressiveOems = setOf(
        "xiaomi", "redmi", "poco", "oppo", "realme", "oneplus", "vivo", "iqoo", "huawei", "honor", "samsung"
    )

    fun captureSnapshot(context: Context, isServiceRunning: Boolean): PermissionSnapshot {
        val hasUsage = hasUsageStatsPermission(context)
        val hasOverlay = Settings.canDrawOverlays(context)
        val hasNotifications = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryExempt = pm.isIgnoringBatteryOptimizations(context.packageName)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val isDeviceOwner = dpm.isDeviceOwnerApp(context.packageName)
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val lowerMfg = manufacturer.lowercase()
        val isAggressive = aggressiveOems.any { it in lowerMfg }

        val guidance = when {
            "xiaomi" in lowerMfg || "redmi" in lowerMfg || "poco" in lowerMfg ->
                "MIUI/HyperOS: Enable 'Autostart', 'Display pop-up windows while running in background', and set Battery Saver to 'No restrictions'."
            "samsung" in lowerMfg ->
                "OneUI: Remove Focus Commander from 'Sleeping apps' / 'Deep sleeping apps' and set Battery to 'Unrestricted'."
            "oppo" in lowerMfg || "realme" in lowerMfg || "oneplus" in lowerMfg ->
                "ColorOS/OxygenOS: Allow 'Auto-launch', lock app in Recents, and allow 'Background activity'."
            "vivo" in lowerMfg || "iqoo" in lowerMfg ->
                "FuntouchOS: Enable 'Allow high background power consumption' and Autostart."
            else ->
                "Set Battery usage to Unrestricted so Android 14/15 background restrictions do not throttle monitoring."
        }

        return PermissionSnapshot(
            hasUsageAccess = hasUsage,
            hasOverlayPermission = hasOverlay,
            hasNotificationPermission = hasNotifications,
            isBatteryOptimizationExempt = batteryExempt,
            isMonitorServiceRunning = isServiceRunning,
            isDeviceOwner = isDeviceOwner,
            manufacturer = manufacturer.ifBlank { "Android" },
            isAggressiveOem = isAggressive,
            oemGuidance = guidance
        )
    }

    fun evaluate(snapshot: PermissionSnapshot, protectionExpected: Boolean): EnforcementHealthReport {
        val criticalIssues = mutableListOf<String>()
        val degradedIssues = mutableListOf<String>()

        if (!snapshot.hasUsageAccess) {
            criticalIssues.add("Usage Access permission is missing or revoked.")
        }
        if (!snapshot.hasOverlayPermission) {
            criticalIssues.add("Display Over Other Apps (Overlay) permission is missing or revoked.")
        }
        if (protectionExpected && !snapshot.isMonitorServiceRunning && !snapshot.isDeviceOwner) {
            criticalIssues.add("Foreground Monitor Service is not currently running.")
        }

        if (!snapshot.hasNotificationPermission) {
            degradedIssues.add("Notification permission is disabled; service persistence & reminders may fail.")
        }
        if (!snapshot.isBatteryOptimizationExempt) {
            degradedIssues.add("Battery optimization is active; Android Doze/App Standby may delay or stop polling.")
        }
        if (snapshot.isAggressiveOem) {
            degradedIssues.add("${snapshot.manufacturer} OEM background killers may terminate services unless Autostart/Unrestricted Battery is configured.")
        }

        return when {
            criticalIssues.isNotEmpty() && !snapshot.isDeviceOwner -> EnforcementHealthReport(
                state = EnforcementHealthState.PROTECTION_DISABLED,
                headline = EnforcementHealthState.PROTECTION_DISABLED.badgeText,
                summary = "Distraction blocking is inactive until required Android permissions and monitoring are restored.",
                issues = criticalIssues + degradedIssues,
                snapshot = snapshot
            )
            degradedIssues.isNotEmpty() -> EnforcementHealthReport(
                state = EnforcementHealthState.PROTECTION_DEGRADED,
                headline = EnforcementHealthState.PROTECTION_DEGRADED.badgeText,
                summary = "Core monitoring is active, but background/OEM restrictions can weaken reliability (standard Android cannot guarantee 100% blocking).",
                issues = degradedIssues,
                snapshot = snapshot
            )
            else -> EnforcementHealthReport(
                state = EnforcementHealthState.PROTECTION_ACTIVE,
                headline = EnforcementHealthState.PROTECTION_ACTIVE.badgeText,
                summary = if (snapshot.isDeviceOwner) {
                    "Device Owner Lock Task & UsageStats guard active."
                } else {
                    "UsageStats + Overlay guard active. Note: standard Android overlays cannot cover system security screens."
                },
                issues = emptyList(),
                snapshot = snapshot
            )
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun batteryOptimizationSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun appDetailsSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
