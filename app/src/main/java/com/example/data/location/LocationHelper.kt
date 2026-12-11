package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.data.weather.ResolvedGpsLocation
import com.example.data.weather.WeatherLocationProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * High-accuracy GPS location helper using Google Play Services FusedLocationProviderClient
 * (`com.google.android.gms:play-services-location:21.3.0`) with lastLocation fallback and
 * permission guards (no automatic permission forcing).
 */
class LocationHelper(context: Context) {

    interface LocationCallback {
        fun onLocation(latitude: Double, longitude: Double)
        fun onError(message: String)
    }

    private val appContext = context.applicationContext
    private val client: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)
    private val geocodeProvider = WeatherLocationProvider(appContext)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getCurrentLocation(callback: LocationCallback) {
        if (!hasLocationPermission()) {
            callback.onError("Location permission required")
            return
        }

        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    callback.onLocation(location.latitude, location.longitude)
                } else {
                    client.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) {
                                callback.onLocation(last.latitude, last.longitude)
                            } else {
                                callback.onError("Location unavailable")
                            }
                        }
                        .addOnFailureListener { error ->
                            callback.onError(error.message ?: "Location unavailable")
                        }
                }
            }
            .addOnFailureListener { error ->
                client.lastLocation
                    .addOnSuccessListener { last ->
                        if (last != null) {
                            callback.onLocation(last.latitude, last.longitude)
                        } else {
                            callback.onError(error.message ?: "Location unavailable")
                        }
                    }
                    .addOnFailureListener {
                        callback.onError(error.message ?: "Location unavailable")
                    }
            }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentResolvedLocation(): Result<ResolvedGpsLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission required"))
        }
        val coords = suspendCancellableCoroutine<Result<Pair<Double, Double>>> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (location != null && cont.isActive) {
                        cont.resume(Result.success(location.latitude to location.longitude))
                    } else {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) {
                                    if (last != null) {
                                        cont.resume(Result.success(last.latitude to last.longitude))
                                    } else {
                                        cont.resume(Result.failure(IllegalStateException("Location unavailable")))
                                    }
                                }
                            }
                            .addOnFailureListener { err ->
                                if (cont.isActive) cont.resume(Result.failure(err))
                            }
                    }
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
        }
        if (coords.isFailure) {
            return Result.failure(coords.exceptionOrNull() ?: IllegalStateException("Location unavailable"))
        }
        val (lat, lon) = coords.getOrThrow()
        return Result.success(geocodeProvider.reverseGeocodeCoordinates(lat, lon))
    }
}
