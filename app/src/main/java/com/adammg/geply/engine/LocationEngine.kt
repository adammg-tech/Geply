package com.adammg.geply.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class LocationPayload(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val altitudeMeters: Double? = null,
    val speedMps: Float? = null,
    val timestamp: Long,
    val batteryPct: Int,
    val isCached: Boolean = false
)

object LocationEngine {

    fun isLocationPermissionGranted(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationProviderEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        return gpsEnabled || networkEnabled
    }

    fun getBatteryPercentage(context: Context): Int {
        return try {
            val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
                context.registerReceiver(null, filter)
            }
            val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                (level * 100 / scale.toFloat()).toInt()
            } else {
                50
            }
        } catch (e: Exception) {
            50
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchFreshLocation(context: Context, timeoutMs: Long = 12000): Result<LocationPayload> {
        if (!isLocationPermissionGranted(context)) {
            return Result.failure(IllegalStateException("Location permission denied."))
        }
        if (!isLocationProviderEnabled(context)) {
            return Result.failure(IllegalStateException("GPS / Location services disabled."))
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cancellationTokenSource = CancellationTokenSource()

        val location: Location? = withTimeoutOrNull(timeoutMs) {
            try {
                val request = CurrentLocationRequest.Builder()
                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                    .setMaxUpdateAgeMillis(5000)
                    .build()
                fusedClient.getCurrentLocation(request, cancellationTokenSource.token).awaitTask()
            } catch (e: Exception) {
                null
            }
        }

        val finalLoc = location ?: getFallbackLocation(context)

        return if (finalLoc != null) {
            Result.success(
                LocationPayload(
                    latitude = finalLoc.latitude,
                    longitude = finalLoc.longitude,
                    accuracyMeters = finalLoc.accuracy,
                    altitudeMeters = if (finalLoc.hasAltitude()) finalLoc.altitude else null,
                    speedMps = if (finalLoc.hasSpeed()) finalLoc.speed else null,
                    timestamp = finalLoc.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    batteryPct = getBatteryPercentage(context),
                    isCached = false
                )
            )
        } else {
            Result.failure(IllegalStateException("Failed to obtain fresh GPS location within timeout."))
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchLastKnownLocation(context: Context): Result<LocationPayload> {
        if (!isLocationPermissionGranted(context)) {
            return Result.failure(IllegalStateException("Location permission denied."))
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val location: Location? = try {
            fusedClient.lastLocation.awaitTask()
        } catch (e: Exception) {
            null
        } ?: getFallbackLocation(context)

        return if (location != null) {
            Result.success(
                LocationPayload(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                    speedMps = if (location.hasSpeed()) location.speed else null,
                    timestamp = location.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    batteryPct = getBatteryPercentage(context),
                    isCached = true
                )
            )
        } else {
            Result.failure(IllegalStateException("No last known location available."))
        }
    }

    @SuppressLint("MissingPermission")
    private fun getFallbackLocation(context: Context): Location? {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        var bestLocation: Location? = null
        for (provider in providers) {
            try {
                if (locationManager.isProviderEnabled(provider)) {
                    val loc = locationManager.getLastKnownLocation(provider)
                    if (loc != null && (bestLocation == null || loc.time > bestLocation.time)) {
                        bestLocation = loc
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        return bestLocation
    }
}

private suspend fun <T> Task<T>.awaitTask(): T? = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        cont.resume(result)
    }
    addOnFailureListener {
        cont.resume(null)
    }
    addOnCanceledListener {
        cont.resume(null)
    }
}
