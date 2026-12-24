package com.example.engine

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin Offline Spherical Trigonometry Qibla Bearing & Distance Engine.
 */
object QiblaEngine {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    data class QiblaInfo(
        val bearingDegrees: Double,
        val cardinalLabel: String,
        val distanceKm: Int
    )

    /**
     * Computes clockwise true-north bearing [0, 360) toward the Holy Kaaba in Makkah.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val dLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return ((theta % 360.0) + 360.0) % 360.0
    }

    /**
     * Computes Haversine great-circle distance in kilometers to Makkah.
     */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt().coerceAtLeast(0)
    }

    fun getQiblaInfo(latitude: Double, longitude: Double): QiblaInfo {
        val bearing = calculateQiblaBearing(latitude, longitude)
        return QiblaInfo(
            bearingDegrees = bearing,
            cardinalLabel = cardinalDirection(bearing),
            distanceKm = distanceToKaabaKm(latitude, longitude)
        )
    }

    fun relativeNeedleAngle(qiblaBearingDeg: Double, deviceAzimuthDeg: Double): Float {
        return (((qiblaBearingDeg - deviceAzimuthDeg) % 360.0 + 360.0) % 360.0).toFloat()
    }

    fun isAlignedToQibla(qiblaBearingDeg: Double, deviceAzimuthDeg: Double, toleranceDeg: Double = 6.0): Boolean {
        val diff = kotlin.math.abs((((qiblaBearingDeg - deviceAzimuthDeg + 540.0) % 360.0) - 180.0))
        return diff <= toleranceDeg
    }

    private fun cardinalDirection(deg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
        return dirs[idx]
    }
}
