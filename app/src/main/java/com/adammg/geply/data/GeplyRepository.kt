package com.adammg.geply.data

import android.content.Context
import android.content.SharedPreferences
import com.adammg.geply.util.ContactsProviderHelper
import com.adammg.geply.util.PermissionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class GeplyRepository(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("geply_prefs", Context.MODE_PRIVATE)

    private val _isOnboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false))
    val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted.asStateFlow()

    private val _appSettings = MutableStateFlow(loadAppSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _activityLogs = MutableStateFlow<List<ActivityItem>>(loadActivityLogs())
    val activityLogs: StateFlow<List<ActivityItem>> = _activityLogs.asStateFlow()

    private val _messageLogs = MutableStateFlow<List<SmsLogMessage>>(loadMessageLogs())
    val messageLogs: StateFlow<List<SmsLogMessage>> = _messageLogs.asStateFlow()

    private val _storedLocations = MutableStateFlow<List<StoredLocationRecord>>(loadStoredLocations())
    val storedLocations: StateFlow<List<StoredLocationRecord>> = _storedLocations.asStateFlow()

    private val _simCardInfos = MutableStateFlow<List<SimCardInfo>>(loadSimCardInfos())
    val simCardInfos: StateFlow<List<SimCardInfo>> = _simCardInfos.asStateFlow()

    init {
        refreshContacts()
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        _isOnboardingCompleted.value = true
    }

    fun resetOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, false).apply()
        _isOnboardingCompleted.value = false
    }

    fun refreshContacts() {
        if (!PermissionManager.isPermissionGranted(context, android.Manifest.permission.READ_CONTACTS)) {
            _contacts.value = getFallbackSampleContacts(loadTrustedContactsMap())
            return
        }

        val deviceContacts = ContactsProviderHelper.loadDeviceContacts(context)
        val trustedMap = loadTrustedContactsMap()

        val merged = if (deviceContacts.isNotEmpty()) {
            deviceContacts.map { contact ->
                val trustInfo = trustedMap[contact.lookupKey]
                if (trustInfo != null) {
                    contact.copy(
                        isTrusted = trustInfo.isTrusted,
                        allowFreshLocation = trustInfo.allowFresh,
                        allowLastKnownLocation = trustInfo.allowLastKnown
                    )
                } else {
                    contact
                }
            }
        } else {
            getFallbackSampleContacts(trustedMap)
        }

        _contacts.value = merged
    }

    fun getAllContactsSync(): List<DeviceContact> {
        if (contacts.value.isNotEmpty()) return contacts.value
        refreshContacts()
        return contacts.value
    }

    fun toggleContactTrust(lookupKey: String, isTrusted: Boolean) {
        val currentList = _contacts.value.toMutableList()
        val index = currentList.indexOfFirst { it.lookupKey == lookupKey }
        if (index != -1) {
            val updated = currentList[index].copy(isTrusted = isTrusted)
            currentList[index] = updated
            _contacts.value = currentList
            saveContactTrustState(updated)
        }
    }

    fun updateContactPermissions(lookupKey: String, allowFresh: Boolean, allowLastKnown: Boolean) {
        val currentList = _contacts.value.toMutableList()
        val index = currentList.indexOfFirst { it.lookupKey == lookupKey }
        if (index != -1) {
            val updated = currentList[index].copy(
                allowFreshLocation = allowFresh,
                allowLastKnownLocation = allowLastKnown
            )
            currentList[index] = updated
            _contacts.value = currentList
            saveContactTrustState(updated)
        }
    }

    fun addActivityLog(item: ActivityItem) {
        val current = _activityLogs.value.toMutableList()
        current.add(0, item)
        _activityLogs.value = current
        saveActivityLogs(current)
    }

    fun addSmsLog(msg: SmsLogMessage) {
        val current = _messageLogs.value.toMutableList()
        current.add(0, msg)
        _messageLogs.value = current
        saveMessageLogs(current)
    }

    fun updateSmsStatus(msgId: String, status: String) {
        val current = _messageLogs.value.map { msg ->
            if (msg.id == msgId) msg.copy(status = status) else msg
        }
        _messageLogs.value = current
        saveMessageLogs(current)
    }

    fun addStoredLocation(record: StoredLocationRecord) {
        if (!_appSettings.value.locationHistoryEnabled) return
        val current = _storedLocations.value.toMutableList()
        // Avoid duplicate concurrent record if exact coords & timestamp are identical within 2 seconds
        if (current.any { Math.abs(it.latitude - record.latitude) < 0.00001 && Math.abs(it.longitude - record.longitude) < 0.00001 && Math.abs(it.timestamp - record.timestamp) < 2000 }) {
            return
        }
        current.add(0, record)
        _storedLocations.value = current
        saveStoredLocations(current)
    }

    fun clearStoredLocations() {
        _storedLocations.value = emptyList()
        prefs.edit().remove(KEY_STORED_LOCATIONS).apply()
    }

    fun clearActivityLogs() {
        _activityLogs.value = emptyList()
        prefs.edit().remove(KEY_ACTIVITY_LOGS).apply()
    }

    fun clearMessageLogs() {
        _messageLogs.value = emptyList()
        prefs.edit().remove(KEY_SMS_LOGS).apply()
    }

    fun toggleAutoReply(enabled: Boolean) {
        val updated = _appSettings.value.copy(autoReplyEnabled = enabled)
        updateSettings(updated)
    }

    fun toggleRemoteRing(enabled: Boolean) {
        val updated = _appSettings.value.copy(remoteRingEnabled = enabled)
        updateSettings(updated)
    }

    fun refreshLogs() {
        _activityLogs.value = loadActivityLogs()
        _messageLogs.value = loadMessageLogs()
        _storedLocations.value = loadStoredLocations()
        refreshContacts()
    }

    fun updateSettings(newSettings: AppSettings) {
        _appSettings.value = newSettings
        prefs.edit().apply {
            putBoolean("setting_auto_reply", newSettings.autoReplyEnabled)
            putBoolean("setting_remote_ring", newSettings.remoteRingEnabled)
            putString("setting_master_password", newSettings.masterPassword)
            putString("setting_dark_theme", newSettings.darkThemeMode)
            putString("setting_accuracy", newSettings.locationAccuracy)
            putInt("setting_location_timeout", newSettings.locationTimeoutSeconds)
            putBoolean("setting_location_history", newSettings.locationHistoryEnabled)
            putInt("setting_ring_duration", newSettings.ringDurationSeconds)
            putInt("setting_ring_cooldown", newSettings.ringCooldownSeconds)
            putString("setting_reply_format", newSettings.replyFormat)
            putBoolean("setting_battery", newSettings.includeBatteryLevel)
            putBoolean("setting_timestamp", newSettings.includeTimestamp)
            putInt("setting_retention", newSettings.dataRetentionDays)
            apply()
        }
    }

    private fun loadAppSettings(): AppSettings {
        return AppSettings(
            autoReplyEnabled = prefs.getBoolean("setting_auto_reply", true),
            remoteRingEnabled = prefs.getBoolean("setting_remote_ring", true),
            masterPassword = prefs.getString("setting_master_password", "Geply123") ?: "Geply123",
            darkThemeMode = prefs.getString("setting_dark_theme", "SYSTEM") ?: "SYSTEM",
            locationAccuracy = prefs.getString("setting_accuracy", "HIGH") ?: "HIGH",
            locationTimeoutSeconds = prefs.getInt("setting_location_timeout", 12),
            locationHistoryEnabled = prefs.getBoolean("setting_location_history", true),
            ringDurationSeconds = prefs.getInt("setting_ring_duration", 30),
            ringCooldownSeconds = prefs.getInt("setting_ring_cooldown", 30),
            replyFormat = prefs.getString("setting_reply_format", "STANDARD") ?: "STANDARD",
            includeBatteryLevel = prefs.getBoolean("setting_battery", true),
            includeTimestamp = prefs.getBoolean("setting_timestamp", true),
            dataRetentionDays = prefs.getInt("setting_retention", 30)
        )
    }

    private fun saveContactTrustState(contact: DeviceContact) {
        val json = JSONObject().apply {
            put("isTrusted", contact.isTrusted)
            put("allowFresh", contact.allowFreshLocation)
            put("allowLastKnown", contact.allowLastKnownLocation)
        }
        prefs.edit().putString(KEY_TRUST_PREFIX + contact.lookupKey, json.toString()).apply()
    }

    private fun loadTrustedContactsMap(): Map<String, TrustState> {
        val map = mutableMapOf<String, TrustState>()
        for ((key, value) in prefs.all) {
            if (key.startsWith(KEY_TRUST_PREFIX) && value is String) {
                try {
                    val lookupKey = key.removePrefix(KEY_TRUST_PREFIX)
                    val json = JSONObject(value)
                    map[lookupKey] = TrustState(
                        isTrusted = json.optBoolean("isTrusted", false),
                        allowFresh = json.optBoolean("allowFresh", true),
                        allowLastKnown = json.optBoolean("allowLastKnown", true)
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        return map
    }

    private fun getFallbackSampleContacts(trustedMap: Map<String, TrustState>): List<DeviceContact> {
        val samples = listOf(
            DeviceContact("sample_1", "Sarah Jenkins", listOf("+1 555-0143", "+1 555-0144")),
            DeviceContact("sample_2", "Marcus Vance", listOf("+1 555-0188")),
            DeviceContact("sample_3", "Elena Rostova", listOf("+1 555-0199")),
            DeviceContact("sample_4", "David K.", listOf("+1 555-0122"))
        )
        return samples.map { contact ->
            val trustInfo = trustedMap[contact.lookupKey]
            if (trustInfo != null) {
                contact.copy(
                    isTrusted = trustInfo.isTrusted,
                    allowFreshLocation = trustInfo.allowFresh,
                    allowLastKnownLocation = trustInfo.allowLastKnown
                )
            } else {
                if (contact.lookupKey == "sample_1") contact.copy(isTrusted = true) else contact
            }
        }
    }

    private fun loadSimCardInfos(): List<SimCardInfo> {
        return listOf(
            SimCardInfo(1, "SIM 1 (Primary)", "Verizon Wireless", "+1 555-0100", isDefault = true),
            SimCardInfo(2, "SIM 2 (Secondary)", "T-Mobile", "+1 555-0101", isDefault = false)
        )
    }

    private fun saveStoredLocations(list: List<StoredLocationRecord>) {
        try {
            val jsonArray = JSONArray()
            list.forEach { rec ->
                val obj = JSONObject().apply {
                    put("id", rec.id)
                    put("latitude", rec.latitude)
                    put("longitude", rec.longitude)
                    put("accuracyMeters", rec.accuracyMeters.toDouble())
                    put("timestamp", rec.timestamp)
                    put("sourceCommand", rec.sourceCommand)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString(KEY_STORED_LOCATIONS, jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadStoredLocations(): List<StoredLocationRecord> {
        val raw = prefs.getString(KEY_STORED_LOCATIONS, null) ?: return emptyList()
        try {
            val jsonArray = JSONArray(raw)
            val list = mutableListOf<StoredLocationRecord>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    StoredLocationRecord(
                        id = obj.getString("id"),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        accuracyMeters = obj.getDouble("accuracyMeters").toFloat(),
                        timestamp = obj.getLong("timestamp"),
                        sourceCommand = obj.optString("sourceCommand", "LOCATE")
                    )
                )
            }
            return list
        } catch (e: Exception) {
            return emptyList()
        }
    }

    private fun saveActivityLogs(list: List<ActivityItem>) {
        try {
            val jsonArray = JSONArray()
            list.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("contactName", item.contactName)
                    put("phoneNumber", item.phoneNumber)
                    put("requestType", item.requestType)
                    put("timestamp", item.timestamp)
                    put("status", item.status.name)
                    put("coordinatesStr", item.coordinatesStr ?: "")
                    put("accuracyMeters", item.accuracyMeters?.toDouble() ?: 0.0)
                    put("batteryPct", item.batteryPct ?: 0)
                    put("simSlot", item.simSlot)
                    put("failureReason", item.failureReason ?: "")
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString(KEY_ACTIVITY_LOGS, jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadActivityLogs(): List<ActivityItem> {
        val raw = prefs.getString(KEY_ACTIVITY_LOGS, null) ?: return emptyList()
        try {
            val jsonArray = JSONArray(raw)
            val list = mutableListOf<ActivityItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    ActivityItem(
                        id = obj.getString("id"),
                        contactName = obj.getString("contactName"),
                        phoneNumber = obj.getString("phoneNumber"),
                        requestType = obj.getString("requestType"),
                        timestamp = obj.getLong("timestamp"),
                        status = try { ActivityStatus.valueOf(obj.getString("status")) } catch (e: Exception) { ActivityStatus.FAILED },
                        coordinatesStr = obj.optString("coordinatesStr").takeIf { it.isNotEmpty() },
                        accuracyMeters = obj.optDouble("accuracyMeters").toFloat().takeIf { it > 0f },
                        batteryPct = obj.optInt("batteryPct").takeIf { it > 0 },
                        simSlot = obj.optInt("simSlot", 1),
                        failureReason = obj.optString("failureReason").takeIf { it.isNotEmpty() }
                    )
                )
            }
            return list
        } catch (e: Exception) {
            return emptyList()
        }
    }

    private fun saveMessageLogs(list: List<SmsLogMessage>) {
        try {
            val jsonArray = JSONArray()
            list.forEach { msg ->
                val obj = JSONObject().apply {
                    put("id", msg.id)
                    put("contactName", msg.contactName)
                    put("phoneNumber", msg.phoneNumber)
                    put("command", msg.command)
                    put("replyText", msg.replyText)
                    put("status", msg.status)
                    put("simSlot", msg.simSlot)
                    put("timestamp", msg.timestamp)
                    put("isIncoming", msg.isIncoming)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString(KEY_SMS_LOGS, jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadMessageLogs(): List<SmsLogMessage> {
        val raw = prefs.getString(KEY_SMS_LOGS, null) ?: return emptyList()
        try {
            val jsonArray = JSONArray(raw)
            val list = mutableListOf<SmsLogMessage>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    SmsLogMessage(
                        id = obj.getString("id"),
                        contactName = obj.getString("contactName"),
                        phoneNumber = obj.getString("phoneNumber"),
                        command = obj.getString("command"),
                        replyText = obj.getString("replyText"),
                        status = obj.getString("status"),
                        simSlot = obj.optInt("simSlot", 1),
                        timestamp = obj.getLong("timestamp"),
                        isIncoming = obj.getBoolean("isIncoming")
                    )
                )
            }
            return list
        } catch (e: Exception) {
            return emptyList()
        }
    }

    private data class TrustState(
        val isTrusted: Boolean,
        val allowFresh: Boolean,
        val allowLastKnown: Boolean
    )

    companion object {
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_TRUST_PREFIX = "trust_"
        private const val KEY_ACTIVITY_LOGS = "activity_logs_json"
        private const val KEY_SMS_LOGS = "sms_logs_json"
        private const val KEY_STORED_LOCATIONS = "stored_locations_json"
    }
}
