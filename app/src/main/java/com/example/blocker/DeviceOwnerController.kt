package com.example.blocker

import android.accounts.AccountManager
import android.app.Activity
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onLockTaskModeEntering(context: Context, intent: Intent, pkg: String) {
        super.onLockTaskModeEntering(context, intent, pkg)
        val dpm = getManager(context)
        val admin = getWho(context)
        if (dpm.isDeviceOwnerApp(context.packageName)) {
            runCatching { dpm.addUserRestriction(admin, UserManager.DISALLOW_CREATE_WINDOWS) }
        }
    }

    override fun onLockTaskModeExiting(context: Context, intent: Intent) {
        super.onLockTaskModeExiting(context, intent)
        val dpm = getManager(context)
        val admin = getWho(context)
        if (dpm.isDeviceOwnerApp(context.packageName)) {
            runCatching { dpm.clearUserRestriction(admin, UserManager.DISALLOW_CREATE_WINDOWS) }
        }
    }
}

data class DeviceOwnerEligibility(
    val isDeviceOwner: Boolean,
    val isAdminActive: Boolean,
    val existingAccountsCount: Int,
    val adbProvisionCommand: String,
    val canAttemptAdbProvisionCleanly: Boolean,
    val statusNote: String
)

object DeviceOwnerController {
    fun adminComponent(context: Context): ComponentName =
        ComponentName(context.packageName, FocusDeviceAdminReceiver::class.java.name)

    fun checkEligibility(context: Context): DeviceOwnerEligibility {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = adminComponent(context)
        val isOwner = dpm.isDeviceOwnerApp(context.packageName)
        val isAdmin = dpm.isAdminActive(admin)
        val accountsCount = runCatching { AccountManager.get(context).accounts.size }.getOrDefault(0)
        val adbCmd = "adb shell dpm set-device-owner ${context.packageName}/${FocusDeviceAdminReceiver::class.java.name}"

        val note = when {
            isOwner -> "Device Owner privilege is active. Hard app suspension and Lock Task Mode are available upon confirmation."
            accountsCount > 0 -> "Regular APKs cannot obtain Device Owner automatically. To provision via ADB, first back up data, remove the $accountsCount existing device account(s), run the ADB command below, and re-add accounts afterward."
            else -> "No blocking user accounts detected. You may provision Device Owner via ADB with the command below if desired."
        }

        return DeviceOwnerEligibility(
            isDeviceOwner = isOwner,
            isAdminActive = isAdmin,
            existingAccountsCount = accountsCount,
            adbProvisionCommand = adbCmd,
            canAttemptAdbProvisionCleanly = !isOwner && accountsCount == 0,
            statusNote = note
        )
    }

    fun setPackagesSuspended(context: Context, packages: List<String>, suspended: Boolean): Result<Int> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (!dpm.isDeviceOwnerApp(context.packageName)) {
            return Result.failure(IllegalStateException("Device Owner privilege is not provisioned."))
        }
        val safePackages = packages.filterNot { UsageStatsHelper.isEssentialProtectedPackage(context, it) }
        if (safePackages.isEmpty()) return Result.success(0)
        return runCatching {
            val failed = dpm.setPackagesSuspended(adminComponent(context), safePackages.toTypedArray(), suspended)
            safePackages.size - failed.size
        }
    }

    fun startDeepFocusLockTask(activity: Activity): Result<Unit> {
        val dpm = activity.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (!dpm.isDeviceOwnerApp(activity.packageName)) {
            return Result.failure(IllegalStateException("Lock Task requires Device Owner provisioning."))
        }
        return runCatching {
            val admin = adminComponent(activity)
            dpm.setLockTaskPackages(admin, arrayOf(activity.packageName))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dpm.setLockTaskFeatures(
                    admin,
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                        DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO
                )
            }
            activity.startLockTask()
        }
    }

    fun stopDeepFocusLockTask(activity: Activity) {
        runCatching { activity.stopLockTask() }
    }

    @Suppress("DEPRECATION")
    fun safelyClearDeviceOwner(context: Context): Result<Unit> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (!dpm.isDeviceOwnerApp(context.packageName)) {
            return Result.failure(IllegalStateException("Focus Commander is not currently Device Owner."))
        }
        return runCatching {
            dpm.clearDeviceOwnerApp(context.packageName)
        }
    }
}
