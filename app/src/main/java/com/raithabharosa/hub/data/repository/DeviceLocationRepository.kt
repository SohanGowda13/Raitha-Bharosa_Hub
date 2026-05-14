package com.raithabharosa.hub.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

class DeviceLocationRepository(
    private val context: Context,
) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): DeviceLocation? {
        if (!hasLocationPermission()) return null

        val location = getFreshLocation() ?: getLastKnownLocation() ?: return null
        return DeviceLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            label = resolveLocationLabel(location),
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshLocation(): Location? = withTimeoutOrNull(LOCATION_REQUEST_TIMEOUT_MS) {
        suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(FRESH_LOCATION_WINDOW_MS)
                .setDurationMillis(LOCATION_REQUEST_TIMEOUT_MS)
                .build()

            fusedLocationClient
                .getCurrentLocation(request, cancellationTokenSource.token)
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
                .addOnCanceledListener {
                    if (continuation.isActive) continuation.resume(null)
                }

            continuation.invokeOnCancellation { cancellationTokenSource.cancel() }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLocation(): Location? =
        suspendCancellableCoroutine { continuation ->
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
                .addOnCanceledListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }

    private suspend fun resolveLocationLabel(location: Location): String =
        withContext(Dispatchers.IO) {
            val fallback = "%.4f, %.4f".format(Locale.US, location.latitude, location.longitude)
            val geocoder = Geocoder(context, Locale.getDefault())

            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    reverseGeocodeAsync(geocoder, location) ?: fallback
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)
                        ?.firstOrNull()
                        ?.let { address ->
                            listOfNotNull(address.locality, address.subAdminArea, address.adminArea)
                                .distinct()
                                .joinToString(", ")
                                .ifBlank { null }
                        } ?: fallback
                }
            }.getOrDefault(fallback)
        }

    private suspend fun reverseGeocodeAsync(
        geocoder: Geocoder,
        location: Location,
    ): String? = suspendCancellableCoroutine { continuation ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        geocoder.getFromLocation(
            location.latitude,
            location.longitude,
            1,
        ) { addresses ->
            val label = addresses.firstOrNull()?.let { address ->
                listOfNotNull(address.locality, address.subAdminArea, address.adminArea)
                    .distinct()
                    .joinToString(", ")
                    .ifBlank { null }
            }

            if (continuation.isActive) continuation.resume(label)
        }
    }

    private companion object {
        const val FRESH_LOCATION_WINDOW_MS = 5 * 60 * 1000L
        const val LOCATION_REQUEST_TIMEOUT_MS = 12_000L
    }
}
