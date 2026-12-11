package com.example.data.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedGpsLocation(
    val latitude: Double,
    val longitude: Double,
    val locality: String,
    val district: String,
    val state: String,
    val pinCode: String,
    val resolvedFromDeviceGeocoder: Boolean
)

/**
 * Handles optional device GPS acquisition and reverse-geocoding without forcing location permission
 * and without silently substituting a different city.
 */
class WeatherLocationProvider(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentGpsLocation(): Result<ResolvedGpsLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val coords = suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null && cont.isActive) {
                            cont.resume(loc.latitude to loc.longitude)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last ->
                                    if (cont.isActive) {
                                        cont.resume(last?.let { it.latitude to it.longitude })
                                    }
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(null)
                                }
                        }
                    }
                    .addOnFailureListener {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) {
                                    cont.resume(last?.let { it.latitude to it.longitude })
                                }
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
            } ?: return Result.failure(IllegalStateException("GPS coordinates unavailable right now. Please turn on device location or choose a district manually."))

            val roundedLat = WeatherCoordinateValidator.roundGps2Decimals(coords.first)
            val roundedLon = WeatherCoordinateValidator.roundGps2Decimals(coords.second)
            val resolved = reverseGeocodeCoordinates(roundedLat, roundedLon)
            Result.success(resolved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseGeocodeCoordinates(latitude: Double, longitude: Double): ResolvedGpsLocation {
        val roundedLat = WeatherCoordinateValidator.roundGps2Decimals(latitude)
        val roundedLon = WeatherCoordinateValidator.roundGps2Decimals(longitude)
        return withContext(Dispatchers.IO) {
            val address = try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.ENGLISH)
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(roundedLat, roundedLon, 1)?.firstOrNull()
                } else null
            } catch (_: Exception) {
                null
            }

            if (address != null) {
                val locality = listOf(address.locality, address.subLocality, address.featureName)
                    .firstOrNull { !it.isNullOrBlank() }
                    .orEmpty()
                val district = address.subAdminArea?.takeIf { it.isNotBlank() }
                    ?: locality.ifBlank { formatCoordLabel(roundedLat, roundedLon) }
                val state = address.adminArea?.takeIf { it.isNotBlank() }.orEmpty()
                val pin = address.postalCode?.takeIf { it.isNotBlank() }.orEmpty()
                ResolvedGpsLocation(
                    latitude = roundedLat,
                    longitude = roundedLon,
                    locality = locality.ifBlank { formatCoordLabel(roundedLat, roundedLon) },
                    district = district,
                    state = state.ifBlank { "India" },
                    pinCode = pin,
                    resolvedFromDeviceGeocoder = true
                )
            } else {
                // Keep exact GPS coordinates (2-decimal privacy precision) and never pretend to be a distant city
                val coordName = formatCoordLabel(roundedLat, roundedLon)
                ResolvedGpsLocation(
                    latitude = roundedLat,
                    longitude = roundedLon,
                    locality = coordName,
                    district = coordName,
                    state = "GPS Coordinates",
                    pinCode = "",
                    resolvedFromDeviceGeocoder = false
                )
            }
        }
    }

    private fun formatCoordLabel(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.2f°N, %.2f°E", lat, lon)
}
