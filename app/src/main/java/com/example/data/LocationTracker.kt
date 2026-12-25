package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DriverLocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val timestampMs: Long,
)

enum class GpsState {
    IDLE,
    PERMISSION_REQUIRED,
    PROVIDER_DISABLED,
    WAITING_FOR_FIX,
    LIVE,
}

fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

fun Context.isLocationProviderEnabled(): Boolean {
    val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return runCatching {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
}

/**
 * Streams real foreground Android GPS/Network location updates for live driver tracking.
 * Emits nothing when permission is missing or location providers are disabled.
 */
@SuppressLint("MissingPermission")
fun observeDeviceLocation(context: Context): Flow<DriverLocationFix> = callbackFlow {
    if (!context.hasLocationPermission()) {
        close()
        return@callbackFlow
    }
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        close()
        return@callbackFlow
    }

    fun emitLocation(loc: Location) {
        trySend(
            DriverLocationFix(
                latitude = loc.latitude,
                longitude = loc.longitude,
                accuracyMeters = loc.accuracy,
                provider = loc.provider ?: "gps",
                timestampMs = loc.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
        )
    }

    // Seed with the best last-known fix if available so UI updates promptly
    val lastGps = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
    val lastNet = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
    val bestLast = listOfNotNull(lastGps, lastNet).maxByOrNull { it.time }
    if (bestLast != null) {
        emitLocation(bestLast)
    }

    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            emitLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    var registered = false
    if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
        runCatching {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4_000L, 5f, listener, Looper.getMainLooper())
            registered = true
        }
    }
    if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
        runCatching {
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 6_000L, 10f, listener, Looper.getMainLooper())
            registered = true
        }
    }

    if (!registered) {
        close()
        return@callbackFlow
    }

    awaitClose {
        runCatching { lm.removeUpdates(listener) }
    }
}
