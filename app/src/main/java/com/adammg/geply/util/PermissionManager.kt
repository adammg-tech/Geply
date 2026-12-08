package com.adammg.geply.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.adammg.geply.data.PermissionActionType
import com.adammg.geply.data.PermissionCategory
import com.adammg.geply.data.PermissionItemState

object PermissionManager {

    fun isPermissionGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isBatteryOptimizationExempt(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    fun isBackgroundLocationGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            isPermissionGranted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            isPermissionGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                    isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun getAllPermissionsStatus(context: Context): List<PermissionItemState> {
        val fineGranted = isPermissionGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarseGranted = isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        val backgroundGranted = isBackgroundLocationGranted(context)

        val receiveSmsGranted = isPermissionGranted(context, Manifest.permission.RECEIVE_SMS)
        val sendSmsGranted = isPermissionGranted(context, Manifest.permission.SEND_SMS)
        val readSmsGranted = isPermissionGranted(context, Manifest.permission.READ_SMS)

        val contactsGranted = isPermissionGranted(context, Manifest.permission.READ_CONTACTS)
        val batteryExempt = isBatteryOptimizationExempt(context)

        return listOf(
            PermissionItemState(
                id = "coarse_location",
                title = "Approximate Location",
                permissionKey = Manifest.permission.ACCESS_COARSE_LOCATION,
                description = "Allows Geply to estimate phone coordinates via cellular and Wi-Fi networks.",
                category = PermissionCategory.LOCATION,
                isGranted = coarseGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "fine_location",
                title = "Precise Location",
                permissionKey = Manifest.permission.ACCESS_FINE_LOCATION,
                description = "Allows Geply to retrieve exact GPS location coordinates for accurate SMS responses.",
                category = PermissionCategory.LOCATION,
                isGranted = fineGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "background_location",
                title = "Background Location (Always)",
                permissionKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACCESS_BACKGROUND_LOCATION else Manifest.permission.ACCESS_FINE_LOCATION,
                description = "Allows Geply to respond to SMS location requests even when the app interface is closed.",
                category = PermissionCategory.LOCATION,
                isGranted = backgroundGranted,
                actionType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) PermissionActionType.BACKGROUND_LOCATION_SETTING else PermissionActionType.RUNTIME_PERMISSION,
                requiresManualSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            ),
            PermissionItemState(
                id = "receive_sms",
                title = "Receive SMS",
                permissionKey = Manifest.permission.RECEIVE_SMS,
                description = "Allows Geply to detect incoming SMS location request commands in real time.",
                category = PermissionCategory.SMS,
                isGranted = receiveSmsGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "send_sms",
                title = "Send SMS",
                permissionKey = Manifest.permission.SEND_SMS,
                description = "Allows Geply to automatically reply with location coordinates via SMS.",
                category = PermissionCategory.SMS,
                isGranted = sendSmsGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "read_sms",
                title = "Read SMS",
                permissionKey = Manifest.permission.READ_SMS,
                description = "Used to read incoming SMS command details and status.",
                category = PermissionCategory.SMS,
                isGranted = readSmsGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "read_contacts",
                title = "Read Contacts",
                permissionKey = Manifest.permission.READ_CONTACTS,
                description = "Displays phonebook contacts so you can choose whom to authorize as a trusted requester.",
                category = PermissionCategory.CONTACTS,
                isGranted = contactsGranted,
                actionType = PermissionActionType.RUNTIME_PERMISSION
            ),
            PermissionItemState(
                id = "battery_optimization",
                title = "Battery Optimization Exemption",
                permissionKey = Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                description = "Ensures background SMS location processing is not halted by system Doze mode.",
                category = PermissionCategory.BATTERY,
                isGranted = batteryExempt,
                actionType = PermissionActionType.BATTERY_OPTIMIZATION_SETTING
            )
        )
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Fallback to general battery saver settings if direct intent fails
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }
}
