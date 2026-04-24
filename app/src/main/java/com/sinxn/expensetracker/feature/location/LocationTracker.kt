package com.sinxn.expensetracker.feature.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

@Singleton
class LocationTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedClient: FusedLocationProviderClient
) {
    /**
     * Retrieves the device's last known location.
     *
     * Uses FusedLocationProviderClient.lastLocation for minimal battery impact.
     * Returns null if location permissions are not granted or no location is available.
     */
    suspend fun getLastKnownLocation(): Location? = withContext(Dispatchers.IO) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) return@withContext null

        return@withContext try {
            @SuppressWarnings("MissingPermission")
            val task = fusedClient.lastLocation
            Tasks.await(task)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Actively requests the current location.
     * 
     * Uses FusedLocationProviderClient.getCurrentLocation which turns on location
     * providers to get a fresh location. Uses Priority.PRIORITY_BALANCED_POWER_ACCURACY.
     * Wraps the task in a timeout so it doesn't block indefinitely.
     */
    suspend fun getCurrentLocation(): Location? = withContext(Dispatchers.IO) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) return@withContext null

        return@withContext try {
            withTimeoutOrNull(10000L) { // 10 seconds timeout
                @SuppressWarnings("MissingPermission")
                val task = fusedClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    CancellationTokenSource().token
                )
                Tasks.await(task)
            }
        } catch (_: Exception) {
            null
        }
    }
}
