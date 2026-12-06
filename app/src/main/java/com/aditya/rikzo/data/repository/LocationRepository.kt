package com.aditya.rikzo.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.aditya.rikzo.data.model.LocationDto
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationRepository(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val finePermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarsePermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return finePermission || coarsePermission
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationDto? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null

        suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()

            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { location ->
                if (location != null) {
                    val addressStr = reverseGeocodeSync(location.latitude, location.longitude)
                    continuation.resume(
                        LocationDto(
                            lat = location.latitude,
                            lng = location.longitude,
                            address = addressStr
                        )
                    )
                } else {
                    continuation.resume(null)
                }
            }.addOnFailureListener {
                continuation.resume(null)
            }

            continuation.invokeOnCancellation {
                cancellationTokenSource.cancel()
            }
        }
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        reverseGeocodeSync(lat, lng)
    }

    private fun reverseGeocodeSync(lat: Double, lng: Double): String? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var addressString: String? = null
                val listener = Geocoder.GeocodeListener { addresses ->
                    if (!addresses.isNullOrEmpty()) {
                        addressString = formatAddress(addresses[0])
                    }
                }
                geocoder.getFromLocation(lat, lng, 1, listener)
                addressString
            } else {
                @Suppress("DEPRECATION")
                val addresses: List<Address>? = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    formatAddress(addresses[0])
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun searchLocations(query: String): List<LocationDto> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocationName(query, 5) ?: emptyList()
            addresses.map { address ->
                LocationDto(
                    lat = address.latitude,
                    lng = address.longitude,
                    address = formatAddress(address)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun formatAddress(address: Address): String {
        val sb = StringBuilder()
        val featureName = address.featureName
        val thouroughfare = address.thoroughfare
        val subLocality = address.subLocality
        val locality = address.locality

        if (!featureName.isNullOrBlank() && featureName != thouroughfare) {
            sb.append(featureName).append(", ")
        }
        if (!thouroughfare.isNullOrBlank()) {
            sb.append(thouroughfare).append(", ")
        }
        if (!subLocality.isNullOrBlank()) {
            sb.append(subLocality).append(", ")
        }
        if (!locality.isNullOrBlank()) {
            sb.append(locality)
        }

        val result = sb.toString().trimEnd(' ', ',')
        return result.ifBlank { address.getAddressLine(0) ?: "${address.latitude}, ${address.longitude}" }
    }

    fun isApiKeyConfigured(): Boolean {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            val key = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
            !key.isNullOrBlank() && key != "DEFAULT_UNCONFIGURED_KEY"
        } catch (e: Exception) {
            false
        }
    }
}
