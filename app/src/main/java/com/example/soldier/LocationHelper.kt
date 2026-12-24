package com.example.soldier

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.protection.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class DetectedLocationResult(
    val city: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun detectCoarseLocation(context: Context): DetectedLocationResult? =
        withContext(Dispatchers.IO) {
            if (!PermissionHelper.isCoarseLocationGranted(context)) return@withContext null
            val lm = context.getSystemService(LocationManager::class.java) ?: return@withContext null

            val location = getBestCachedLocation(lm) ?: requestFreshCoarseLocation(context, lm) ?: return@withContext null
            val lat = location.latitude
            val lon = location.longitude
            val tzId = TimeZone.getDefault().id

            var city = ""
            var country = ""
            var countryCode = Locale.getDefault().country.ifBlank { "BD" }

            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.ENGLISH)
                    val addr = resolveAddress(geocoder, lat, lon)
                    if (addr != null) {
                        city = addr.locality
                            ?: addr.subAdminArea
                            ?: addr.adminArea
                            ?: ""
                        country = addr.countryName ?: ""
                        if (!addr.countryCode.isNullOrBlank()) {
                            countryCode = addr.countryCode
                        }
                    }
                }
            } catch (_: Exception) {
            }

            if (city.isBlank()) {
                val nearest = PrayerTimeEngine.worldCities.minByOrNull { preset ->
                    val dLat = preset.latitude - lat
                    val dLon = preset.longitude - lon
                    dLat * dLat + dLon * dLon
                }
                if (nearest != null) {
                    city = nearest.city
                    if (country.isBlank()) country = nearest.country
                    countryCode = nearest.countryCode
                } else {
                    city = String.format(Locale.US, "%.2f, %.2f", lat, lon)
                }
            }

            DetectedLocationResult(
                city = city,
                country = country,
                countryCode = countryCode.uppercase(Locale.US),
                latitude = lat,
                longitude = lon,
                timezoneId = tzId
            )
        }

    @SuppressLint("MissingPermission")
    private fun getBestCachedLocation(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshCoarseLocation(context: Context, lm: LocationManager): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = when {
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) }.getOrDefault(false) ->
                LocationManager.PASSIVE_PROVIDER
            else -> return null
        }
        return withTimeoutOrNull(4500L) {
            suspendCancellableCoroutine { cont ->
                try {
                    lm.getCurrentLocation(
                        provider,
                        null,
                        context.mainExecutor
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveAddress(geocoder: Geocoder, lat: Double, lon: Double): Address? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
        }
    }
}
