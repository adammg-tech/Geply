package com.adammg.geply.data

data class DeviceContact(
    val lookupKey: String,
    val displayName: String,
    val phoneNumbers: List<String>,
    val photoUri: String? = null,
    val isTrusted: Boolean = false,
    val allowFreshLocation: Boolean = true,
    val allowLastKnownLocation: Boolean = true
)

enum class ActivityStatus {
    SUCCESS,
    FAILED,
    PENDING
}

data class ActivityItem(
    val id: String,
    val contactName: String,
    val phoneNumber: String,
    val requestType: String,
    val timestamp: Long,
    val status: ActivityStatus,
    val coordinatesStr: String? = null,
    val accuracyMeters: Float? = null,
    val batteryPct: Int? = null,
    val simSlot: Int = 1,
    val failureReason: String? = null
)

data class SmsLogMessage(
    val id: String,
    val contactName: String,
    val phoneNumber: String,
    val command: String,
    val replyText: String,
    val status: String,
    val simSlot: Int = 1,
    val timestamp: Long,
    val isIncoming: Boolean
)

data class SimCardInfo(
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val phoneNumber: String? = null,
    val isDefault: Boolean = false,
    val isActive: Boolean = true
)

data class StoredLocationRecord(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestamp: Long,
    val sourceCommand: String
)

data class AppSettings(
    val autoReplyEnabled: Boolean = true,
    val remoteRingEnabled: Boolean = true,
    val masterPassword: String = "Geply123",
    val darkThemeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val locationAccuracy: String = "HIGH", // HIGH, BALANCED, COARSE
    val locationTimeoutSeconds: Int = 12,
    val locationHistoryEnabled: Boolean = true,
    val ringDurationSeconds: Int = 30,
    val ringCooldownSeconds: Int = 30,
    val replyFormat: String = "STANDARD",
    val includeBatteryLevel: Boolean = true,
    val includeTimestamp: Boolean = true,
    val dataRetentionDays: Int = 30
)
