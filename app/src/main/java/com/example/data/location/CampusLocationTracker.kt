package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

sealed class CampusLocationResult {
    data class Success(val latitude: Double, val longitude: Double) : CampusLocationResult()
    data class PermissionMissing(val message: String) : CampusLocationResult()
    data class Error(val message: String) : CampusLocationResult()
}

class CampusLocationTracker(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): CampusLocationResult {
        if (!hasLocationPermission()) {
            return CampusLocationResult.PermissionMissing("Location permission is needed to detect your campus.")
        }
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            runCatching {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { current ->
                        if (current != null && cont.isActive) {
                            cont.resume(CampusLocationResult.Success(current.latitude, current.longitude))
                        } else if (cont.isActive) {
                            // Fall back to last cached location if GPS fix is momentarily unavailable
                            fusedClient.lastLocation
                                .addOnSuccessListener { last ->
                                    if (!cont.isActive) return@addOnSuccessListener
                                    if (last != null) {
                                        cont.resume(CampusLocationResult.Success(last.latitude, last.longitude))
                                    } else {
                                        cont.resume(CampusLocationResult.Error("Turn on device GPS and try again."))
                                    }
                                }
                                .addOnFailureListener { e ->
                                    if (cont.isActive) {
                                        cont.resume(CampusLocationResult.Error(e.localizedMessage ?: "Unable to read location."))
                                    }
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) {
                            cont.resume(CampusLocationResult.Error(e.localizedMessage ?: "Location lookup failed."))
                        }
                    }
            }.onFailure { e ->
                if (cont.isActive) {
                    cont.resume(CampusLocationResult.Error(e.localizedMessage ?: "Location services unavailable."))
                }
            }
        }
    }

    fun distanceMetersBetween(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Float {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, out)
        return out[0]
    }

    fun formatDistance(meters: Float): String {
        return if (meters < 1000f) {
            "${meters.toInt()} m"
        } else {
            String.format(Locale.US, "%.1f km", meters / 1000f)
        }
    }

    fun formatCoords(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.4f, %.4f", lat, lon)
}
