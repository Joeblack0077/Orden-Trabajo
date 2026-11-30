package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun requestCurrentLocation(
        context: Context,
        onSuccess: (latitude: Double, longitude: Double, accuracy: Float, address: String?, district: String?, province: String?, department: String?) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onError("Permiso de ubicación no concedido")
            return
        }

        val fusedClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    val lat = location.latitude
                    val lng = location.longitude
                    val acc = location.accuracy

                    // Attempt reverse geocoding in background
                    var resolvedAddress: String? = null
                    var resolvedDistrict: String? = null
                    var resolvedProvince: String? = null
                    var resolvedDept: String? = null

                    try {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(lat, lng, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val addr = addresses[0]
                            resolvedAddress = addr.getAddressLine(0)
                            resolvedDistrict = addr.locality ?: addr.subLocality ?: addr.subAdminArea
                            resolvedProvince = addr.subAdminArea ?: addr.locality
                            resolvedDept = addr.adminArea
                        }
                    } catch (_: Exception) {
                        // Offline or geocoder service unavailable; coordinates remain valid
                    }

                    onSuccess(lat, lng, acc, resolvedAddress, resolvedDistrict, resolvedProvince, resolvedDept)
                } else {
                    // Fallback to last known location
                    fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            onSuccess(lastLoc.latitude, lastLoc.longitude, lastLoc.accuracy, null, null, null, null)
                        } else {
                            onError("No se pudo obtener señal GPS en este momento.")
                        }
                    }.addOnFailureListener {
                        onError("Error al consultar sensor de ubicación: ${it.message}")
                    }
                }
            }
            .addOnFailureListener { e ->
                onError("Fallo al obtener ubicación: ${e.message}")
            }
    }
}
