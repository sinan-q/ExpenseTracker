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
import javax.inject.Inject
import javax.inject.Singleton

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
}
