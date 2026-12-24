package me.kyrozyn.carside.data.compass

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.kyrozyn.carside.domain.model.CompassHeading
import me.kyrozyn.carside.domain.repository.CompassProvider
import me.kyrozyn.carside.domain.repository.LocationProvider

/**
 * Compass berbasis GPS bearing (course over ground).
 * Saat bergerak (ada bearing dari GPS), heading diambil dari GPS.
 * Saat diam / GPS tidak punya bearing, heading menggunakan nilai GPS terakhir.
 */
class GpsCompassProvider(private val locationProvider: LocationProvider) : CompassProvider {

    private var lastKnownDegrees: Float = 0f
    private var hasInitialBearing: Boolean = false

    override val heading: Flow<CompassHeading> = locationProvider.locationUpdates
        .map { loc ->
            val bearing = loc?.bearingDegrees
            val speed = loc?.speedMps
            val isFastEnough = speed == null || speed >= MIN_SPEED_MPS
            if (bearing != null && isFastEnough) {
                val target = normalize(bearing)
                if (!hasInitialBearing) {
                    lastKnownDegrees = target
                    hasInitialBearing = true
                } else {
                    val delta = shortestAngleDelta(lastKnownDegrees, target)
                    if (kotlin.math.abs(delta) >= DEADBAND_DEGREES) {
                        lastKnownDegrees = normalize(lastKnownDegrees + delta * SMOOTHING_ALPHA)
                    }
                }
            }
            val deg = lastKnownDegrees
            CompassHeading(degrees = deg, cardinal = toCardinal(deg))
        }

    private fun shortestAngleDelta(from: Float, to: Float): Float {
        return ((to - from + 540f) % 360f) - 180f
    }

    private fun normalize(deg: Float): Float {
        val mod = deg % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    companion object {
        private const val MIN_SPEED_MPS = 1.8f
        private const val DEADBAND_DEGREES = 3.0f
        private const val SMOOTHING_ALPHA = 0.25f
    }

    private fun toCardinal(deg: Float): String {
        val d = ((deg % 360f) + 360f) % 360f
        return when {
            d < 22.5f || d >= 337.5f -> "Utara"
            d < 67.5f  -> "Timur Laut"
            d < 112.5f -> "Timur"
            d < 157.5f -> "Tenggara"
            d < 202.5f -> "Selatan"
            d < 247.5f -> "Barat Daya"
            d < 292.5f -> "Barat"
            else       -> "Barat Laut"
        }
    }
}
