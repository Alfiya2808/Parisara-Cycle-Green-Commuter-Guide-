package com.parisara.cycle.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.parisara.cycle.domain.model.LatLng
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Battery-conscious location stream:
 * - Balanced priority by default (saves battery vs HIGH_ACCURACY)
 * - Caller can opt into HIGH for active ride tracking
 * - Caller decides when to start/stop the flow (lifecycle-bound)
 */
class LocationTracker(
    private val context: Context,
    private val client: FusedLocationProviderClient,
) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun lastKnown(): LatLng? {
        if (!hasPermission()) return null
        val loc = runCatching { client.lastLocation.await() }.getOrNull() ?: return null
        return LatLng(loc.latitude, loc.longitude)
    }

    /**
     * @param highAccuracy true while a ride is active, false for casual map idle.
     * @param intervalMs minimum time between updates.
     */
    @SuppressLint("MissingPermission")
    fun stream(
        highAccuracy: Boolean = false,
        intervalMs: Long = if (highAccuracy) 3_000L else 10_000L,
    ): Flow<LatLng> = callbackFlow {
        if (!hasPermission()) {
            close()
            return@callbackFlow
        }
        val priority = if (highAccuracy) Priority.PRIORITY_HIGH_ACCURACY
        else Priority.PRIORITY_BALANCED_POWER_ACCURACY

        val request = LocationRequest.Builder(priority, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let {
                    trySend(LatLng(it.latitude, it.longitude))
                }
            }
        }

        client.requestLocationUpdates(request, callback, Looper.getMainLooper())

        awaitClose { client.removeLocationUpdates(callback) }
    }
}
