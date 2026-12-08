package com.adammg.geply.engine

import android.content.Context
import android.os.BatteryManager
import android.content.Intent
import android.content.IntentFilter
import com.adammg.geply.data.ActivityItem
import com.adammg.geply.data.ActivityStatus
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.data.SmsLogMessage
import com.adammg.geply.data.StoredLocationRecord
import com.adammg.geply.util.PhoneNumberUtils
import java.text.SimpleDateFormat
import java.util.*

object SmsCommandDispatcher {

    private val COMMAND_REGEX = Regex("^GEPLY\\s+(\\S+)\\s+(.+)$", RegexOption.IGNORE_CASE)

    suspend fun handleIncomingSms(context: Context, senderRaw: String, fullBody: String) {
        val repository = GeplyRepository(context.applicationContext)
        val settings = repository.appSettings.value
        val normalizedSender = PhoneNumberUtils.normalize(senderRaw)

        val trimmedBody = fullBody.trim()
        val match = COMMAND_REGEX.find(trimmedBody)

        if (match == null) {
            if (trimmedBody.uppercase().startsWith("GEPLY")) {
                logRejected(repository, senderRaw, "UNKNOWN", "Malformed syntax. Format: GEPLY <password> <command>")
            }
            return
        }

        val password = match.groupValues[1]
        val command = match.groupValues[2].trim().uppercase()

        val allContacts = repository.getAllContactsSync()
        val matchingContact = allContacts.firstOrNull { contact ->
            contact.phoneNumbers.any { num -> PhoneNumberUtils.isSameNumber(num, normalizedSender) }
        }

        val contactName = matchingContact?.displayName ?: "Unknown ($senderRaw)"

        if (matchingContact == null || !matchingContact.isTrusted) {
            // Untrusted senders receive no response
            logRejected(repository, senderRaw, command, "Unauthorized sender (not a trusted contact)")
            return
        }

        // Verify master password
        val isPasswordValid = password.trim() == settings.masterPassword
        if (!isPasswordValid) {
            val errId = UUID.randomUUID().toString()
            val errReply = "Geply: Access denied · Invalid password"
            SmsSenderEngine.sendSms(context, senderRaw, errReply, errId)
            logRejected(repository, senderRaw, command, "Authentication failed (Invalid password)")
            repository.addSmsLog(
                SmsLogMessage(
                    id = errId,
                    contactName = contactName,
                    phoneNumber = senderRaw,
                    command = "GEPLY *** $command",
                    replyText = errReply,
                    status = "Sent",
                    timestamp = System.currentTimeMillis(),
                    isIncoming = false
                )
            )
            return
        }

        // Master Auto-Reply Check
        if (!settings.autoReplyEnabled) {
            logRejected(repository, senderRaw, command, "Master Auto-Reply switch is OFF")
            return
        }

        val msgId = UUID.randomUUID().toString()
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val (batteryPct, chargingStatus) = getBatteryInfo(context)

        val replyText = when (command) {
            "PING" -> {
                "Geply: Online · Ready"
            }
            "VERSION" -> {
                "Geply: v1.0.0 (Build 1)"
            }
            "HELP" -> {
                "Geply: LOCATE LASTLOC STATUS PING HELP BATTERY COORDS VERSION WIFI BLUETOOTH RING"
            }
            "WIFI" -> {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                val isEnabled = wifiManager?.isWifiEnabled == true
                val connManager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                val network = connManager?.activeNetwork
                val caps = connManager?.getNetworkCapabilities(network)
                val isConnected = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
                val ssid = try {
                    wifiManager?.connectionInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"")
                } catch (e: Exception) {
                    null
                }
                val wifiState = if (isEnabled) "Wi-Fi ON" else "Wi-Fi OFF"
                val connState = if (isConnected) "Connected" else "Disconnected"
                val ssidText = if (!ssid.isNullOrBlank() && ssid != "<unknown ssid>") ssid else "SSID unavailable"
                "Geply: $wifiState · $connState · $ssidText"
            }
            "BLUETOOTH" -> {
                val bluetoothManager = context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
                val adapter = bluetoothManager?.adapter
                val isEnabled = adapter?.isEnabled == true
                val btState = if (isEnabled) "Bluetooth ON" else "Bluetooth OFF"
                "Geply: $btState · Available"
            }
            "RING" -> {
                if (!settings.remoteRingEnabled) {
                    "Geply: Ring disabled"
                } else {
                    val ringResult = RingManager.playRingAlert(context)
                    if (ringResult.isSuccess) {
                        "Geply: Ringing · 30s"
                    } else {
                        val errMsg = ringResult.exceptionOrNull()?.message ?: ""
                        if (errMsg.contains("cooldown", ignoreCase = true)) {
                            "Geply: Ring unavailable · Cooldown active"
                        } else {
                            "Geply: Ring failed · ${errMsg.ifBlank { "Unknown error" }}"
                        }
                    }
                }
            }
            "BATTERY" -> {
                "Geply: $batteryPct% · $chargingStatus"
            }
            "STATUS" -> {
                "Geply: Active · Battery $batteryPct% ($chargingStatus) · GPS Ready"
            }
            "COORDS" -> {
                val locResult = LocationEngine.fetchFreshLocation(context)
                if (locResult.isSuccess) {
                    val loc = locResult.getOrThrow()
                    val mapUrl = "https://www.google.com/maps?q=${loc.latitude},${loc.longitude}"
                    String.format(Locale.US, "Geply: %.6f, %.6f · Fresh · ±%dm\nMap: %s", loc.latitude, loc.longitude, loc.accuracyMeters.toInt(), mapUrl)
                } else {
                    val cachedResult = LocationEngine.fetchLastKnownLocation(context)
                    if (cachedResult.isSuccess) {
                        val loc = cachedResult.getOrThrow()
                        val mapUrl = "https://www.google.com/maps?q=${loc.latitude},${loc.longitude}"
                        String.format(Locale.US, "Geply: %.6f, %.6f · Cached · ±%dm\nMap: %s", loc.latitude, loc.longitude, loc.accuracyMeters.toInt(), mapUrl)
                    } else {
                        "Geply: Location unavailable · Try again"
                    }
                }
            }
            "LASTLOC" -> {
                if (!matchingContact.allowLastKnownLocation) {
                    "Geply: Location unavailable · Try again"
                } else {
                    val locResult = LocationEngine.fetchLastKnownLocation(context)
                    if (locResult.isSuccess) {
                        val loc = locResult.getOrThrow()
                        val mapUrl = "https://www.google.com/maps?q=${loc.latitude},${loc.longitude}"
                        buildString {
                            append("Geply: Last location · ")
                            append(String.format(Locale.US, "%.6f, %.6f", loc.latitude, loc.longitude))
                            append(" · ±${loc.accuracyMeters.toInt()}m")
                            append(" · Bat $batteryPct%")
                            append(" · $timeStr")
                            append("\nMap: $mapUrl")
                        }
                    } else {
                        "Geply: No saved location"
                    }
                }
            }
            "LOCATE" -> {
                if (!matchingContact.allowFreshLocation) {
                    "Geply: Location unavailable · Try again"
                } else {
                    val locResult = LocationEngine.fetchFreshLocation(context)
                    if (locResult.isSuccess) {
                        val loc = locResult.getOrThrow()
                        val mapUrl = "https://www.google.com/maps?q=${loc.latitude},${loc.longitude}"

                        repository.addStoredLocation(
                            StoredLocationRecord(
                                id = UUID.randomUUID().toString(),
                                latitude = loc.latitude,
                                longitude = loc.longitude,
                                accuracyMeters = loc.accuracyMeters,
                                timestamp = System.currentTimeMillis(),
                                sourceCommand = "LOCATE"
                            )
                        )

                        buildString {
                            append("Geply: ")
                            append(String.format(Locale.US, "%.6f, %.6f", loc.latitude, loc.longitude))
                            append(" · ±${loc.accuracyMeters.toInt()}m")
                            loc.altitudeMeters?.let { append(" · Alt ${it.toInt()}m") }
                            append(" · Bat $batteryPct%")
                            append(" · $timeStr")
                            append("\nMap: $mapUrl")
                        }
                    } else {
                        "Geply: Location unavailable · Try again"
                    }
                }
            }
            else -> {
                "Geply: Unsupported command · Send HELP"
            }
        }

        // Send SMS Reply
        SmsSenderEngine.sendSms(context, senderRaw, replyText, msgId)

        // Log Activity & SMS
        val isSuccess = !replyText.contains("Error") && !replyText.contains("unavailable") && !replyText.contains("failed") && !replyText.contains("disabled")
        repository.addActivityLog(
            ActivityItem(
                id = UUID.randomUUID().toString(),
                contactName = contactName,
                phoneNumber = senderRaw,
                requestType = command,
                timestamp = System.currentTimeMillis(),
                status = if (isSuccess) ActivityStatus.SUCCESS else ActivityStatus.FAILED,
                coordinatesStr = if (replyText.contains("°") || replyText.contains("Lat:") || replyText.contains("Geply:")) replyText.take(50) else null,
                failureReason = if (!isSuccess) replyText else null
            )
        )

        repository.addSmsLog(
            SmsLogMessage(
                id = msgId,
                contactName = contactName,
                phoneNumber = senderRaw,
                command = "GEPLY *** $command",
                replyText = replyText,
                status = "Sent",
                timestamp = System.currentTimeMillis(),
                isIncoming = false
            )
        )
    }

    private fun logRejected(repository: GeplyRepository, senderRaw: String, command: String, reason: String) {
        repository.addActivityLog(
            ActivityItem(
                id = UUID.randomUUID().toString(),
                contactName = "Sender ($senderRaw)",
                phoneNumber = senderRaw,
                requestType = command,
                timestamp = System.currentTimeMillis(),
                status = ActivityStatus.FAILED,
                failureReason = reason
            )
        )
    }

    private fun getBatteryInfo(context: Context): Pair<Int, String> {
        return try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val status = context.registerReceiver(null, filter)
            val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 50
            val plugged = status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val isCharging = plugged > 0
            Pair(pct, if (isCharging) "Charging" else "Discharging")
        } catch (e: Exception) {
            Pair(50, "Discharging")
        }
    }
}
