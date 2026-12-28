package me.kyrozyn.carside.data.trip

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.kyrozyn.carside.core.geo.haversineMeters
import me.kyrozyn.carside.data.db.dao.TripDao
import me.kyrozyn.carside.data.db.entity.TripEntity
import me.kyrozyn.carside.data.db.entity.TripPointEntity
import me.kyrozyn.carside.domain.model.GeoLocation
import me.kyrozyn.carside.domain.model.TripTrackerPhase
import me.kyrozyn.carside.domain.model.TripTrackerState
import me.kyrozyn.carside.domain.repository.LocationProvider

/**
 * Deteksi trip otomatis: mulai setelah kecepatan ≥ ambang ~10 detik; berakhir setelah diam ~15 menit (macet).
 */
class TripTracker(
    private val locationProvider: LocationProvider,
    private val tripDao: TripDao,
    private val scope: CoroutineScope,
) {
    private val _activeTripState = MutableStateFlow(
        TripTrackerState(
            phase = TripTrackerPhase.Idle,
            currentDistanceMeters = 0.0,
            currentDurationSeconds = 0L,
            maxSpeedMps = null,
        ),
    )
    val activeTripState: StateFlow<TripTrackerState> = _activeTripState.asStateFlow()

    private val mutex = Mutex()
    private var collectionJob: Job? = null
    private var watchdogJob: Job? = null
    @Volatile
    private var trackingEnabled: Boolean = false

    private var phase: TripTrackerPhase = TripTrackerPhase.Idle
    private var armingStartMs: Long = 0L
    private var cooldownStartMs: Long = 0L
    private var tripStartMs: Long = 0L
    private var tripStartLat: Double = 0.0
    private var tripStartLon: Double = 0.0
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private var lastPointEpochMs: Long = 0L
    private var distanceMeters: Double = 0.0
    private var maxSpeedMps: Float = 0f
    private var lastKnownLocation: GeoLocation? = null
    private val routePoints: MutableList<RoutePoint> = mutableListOf()

    private data class RoutePoint(
        val epochMs: Long,
        val lat: Double,
        val lon: Double,
        val speedMps: Float?,
    )

    @Synchronized
    fun setTrackingEnabled(enabled: Boolean) {
        trackingEnabled = enabled
        if (enabled) {
            startCollecting()
            startCooldownWatchdog()
        } else {
            collectionJob?.cancel()
            collectionJob = null
            watchdogJob?.cancel()
            watchdogJob = null
            scope.launch {
                val snapshot = mutex.withLock {
                    if (phase == TripTrackerPhase.Active || phase == TripTrackerPhase.Cooldown) {
                        val now = System.currentTimeMillis()
                        val endLat = lastLat ?: tripStartLat
                        val endLon = lastLon ?: tripStartLon
                        buildTripSnapshotAndResetLocked(now, GeoLocation(latitude = endLat, longitude = endLon))
                    } else {
                        resetIdleLocked()
                        null
                    }
                }
                persistTripSnapshot(snapshot)
            }
        }
    }

    private fun startCollecting() {
        if (collectionJob?.isActive == true) return
        collectionJob = scope.launch {
            locationProvider.locationUpdates
                .catch { /* ignore */ }
                .collect { loc ->
                    if (loc != null) onLocation(loc)
                }
        }
    }

    private fun startCooldownWatchdog() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = scope.launch {
            while (isActive && trackingEnabled) {
                delay(COOLDOWN_WATCHDOG_INTERVAL_MS)
                val snapshot = mutex.withLock {
                    if (phase != TripTrackerPhase.Cooldown) return@withLock null
                    val now = System.currentTimeMillis()
                    if (now - cooldownStartMs < STOP_HOLD_MS) return@withLock null
                    val fallbackLoc = lastKnownLocation ?: GeoLocation(
                        latitude = lastLat ?: tripStartLat,
                        longitude = lastLon ?: tripStartLon,
                    )
                    buildTripSnapshotAndResetLocked(now, fallbackLoc)
                }
                persistTripSnapshot(snapshot)
            }
        }
    }

    private fun resetIdleLocked() {
        phase = TripTrackerPhase.Idle
        clearTripBuffers()
        emitState()
    }

    private suspend fun onLocation(loc: GeoLocation) {
        val snapshot = mutex.withLock {
            if (!trackingEnabled) return@withLock null
            val acc = loc.accuracyMeters
            if (acc != null && acc > MAX_ACCURACY_METERS) return@withLock null
            val now = System.currentTimeMillis()
            if ((phase == TripTrackerPhase.Active || phase == TripTrackerPhase.Cooldown) &&
                isUnrealisticJumpLocked(now, loc)
            ) {
                return@withLock null
            }
            lastKnownLocation = loc

            val speed = loc.speedMps ?: 0f
            val fastEnough = speed >= MIN_START_SPEED_MPS

            when (phase) {
                TripTrackerPhase.Idle -> {
                    if (fastEnough) {
                        phase = TripTrackerPhase.Arming
                        armingStartMs = now
                    }
                    emitState()
                    null
                }
                TripTrackerPhase.Arming -> {
                    if (!fastEnough) {
                        phase = TripTrackerPhase.Idle
                        emitState()
                        return@withLock null
                    }
                    if (now - armingStartMs >= START_HOLD_MS) {
                        beginTrip(now, loc)
                        phase = TripTrackerPhase.Active
                        addPointIfNeeded(now, loc, speed)
                    }
                    emitState()
                    null
                }
                TripTrackerPhase.Active -> {
                    if (!fastEnough) {
                        phase = TripTrackerPhase.Cooldown
                        cooldownStartMs = now
                    } else {
                        addPointIfNeeded(now, loc, speed)
                    }
                    emitState()
                    null
                }
                TripTrackerPhase.Cooldown -> {
                    if (fastEnough) {
                        phase = TripTrackerPhase.Active
                        addPointIfNeeded(now, loc, speed)
                        emitState()
                        null
                    } else if (now - cooldownStartMs >= STOP_HOLD_MS) {
                        buildTripSnapshotAndResetLocked(now, loc)
                    } else {
                        emitState()
                        null
                    }
                }
            }
        }
        persistTripSnapshot(snapshot)
    }

    private fun beginTrip(now: Long, loc: GeoLocation) {
        tripStartMs = now
        tripStartLat = loc.latitude
        tripStartLon = loc.longitude
        lastLat = loc.latitude
        lastLon = loc.longitude
        lastPointEpochMs = now
        distanceMeters = 0.0
        val sp = loc.speedMps ?: 0f
        maxSpeedMps = if (sp in 0f..MAX_REALISTIC_SPEED_MPS) sp else 0f
        routePoints.clear()
        routePoints.add(
            RoutePoint(
                epochMs = now,
                lat = loc.latitude,
                lon = loc.longitude,
                speedMps = loc.speedMps,
            ),
        )
    }

    private fun isUnrealisticJumpLocked(now: Long, loc: GeoLocation): Boolean {
        val prevLat = lastLat ?: return false
        val prevLon = lastLon ?: return false
        val d = haversineMeters(prevLat, prevLon, loc.latitude, loc.longitude)
        val dtSec = ((now - lastPointEpochMs).coerceAtLeast(1_000L)) / 1000.0
        return d > MAX_SINGLE_JUMP_METERS && (d / dtSec) > MAX_REALISTIC_SPEED_MPS
    }

    private fun addPointIfNeeded(now: Long, loc: GeoLocation, speed: Float) {
        val prevLat = lastLat ?: return
        val prevLon = lastLon ?: return
        if (isUnrealisticJumpLocked(now, loc)) {
            return
        }
        val d = haversineMeters(prevLat, prevLon, loc.latitude, loc.longitude)

        val sp = loc.speedMps ?: speed
        if (sp in 0f..MAX_REALISTIC_SPEED_MPS && sp > maxSpeedMps) maxSpeedMps = sp

        if (d >= MIN_POINT_DISTANCE_METERS) {
            distanceMeters += d
            lastLat = loc.latitude
            lastLon = loc.longitude
            lastPointEpochMs = now
            routePoints.add(
                RoutePoint(
                    epochMs = now,
                    lat = loc.latitude,
                    lon = loc.longitude,
                    speedMps = loc.speedMps,
                ),
            )
            if (routePoints.size >= MAX_ROUTE_POINTS) {
                val lastIdx = routePoints.lastIndex
                val reduced = routePoints.filterIndexed { idx, _ -> idx % 2 == 0 || idx == lastIdx }
                routePoints.clear()
                routePoints.addAll(reduced)
            }
        }
    }

    private fun buildTripSnapshotAndResetLocked(
        now: Long,
        loc: GeoLocation,
    ): Pair<TripEntity, List<TripPointEntity>>? {
        if (tripStartMs == 0L) {
            phase = TripTrackerPhase.Idle
            clearTripBuffers()
            emitState()
            return null
        }
        val endLat = loc.latitude
        val endLon = loc.longitude
        val durationSec = ((now - tripStartMs) / 1000L).coerceAtLeast(1L)
        val avgSpeed = (distanceMeters / durationSec.toDouble()).toFloat()
        val trip = TripEntity(
            startedAtEpochMs = tripStartMs,
            endedAtEpochMs = now,
            distanceMeters = distanceMeters,
            durationSeconds = durationSec,
            maxSpeedMps = maxSpeedMps.takeIf { it > 0f },
            avgSpeedMps = avgSpeed.takeIf { it > 0f },
            startLat = tripStartLat,
            startLon = tripStartLon,
            endLat = endLat,
            endLon = endLon,
        )
        val points = routePoints.map {
            TripPointEntity(
                tripId = 0L,
                epochMs = it.epochMs,
                lat = it.lat,
                lon = it.lon,
                speedMps = it.speedMps,
            )
        }
        phase = TripTrackerPhase.Idle
        clearTripBuffers()
        emitState()
        return trip to points
    }

    private suspend fun persistTripSnapshot(snapshot: Pair<TripEntity, List<TripPointEntity>>?) {
        if (snapshot == null) return
        withContext(NonCancellable) {
            runCatching { tripDao.insertTripWithPoints(snapshot.first, snapshot.second) }
        }
    }

    private fun clearTripBuffers() {
        tripStartMs = 0L
        armingStartMs = 0L
        cooldownStartMs = 0L
        lastLat = null
        lastLon = null
        lastPointEpochMs = 0L
        distanceMeters = 0.0
        maxSpeedMps = 0f
        routePoints.clear()
        lastKnownLocation = null
    }

    private fun emitState() {
        val now = System.currentTimeMillis()
        val durationSec = if (tripStartMs > 0L && (phase == TripTrackerPhase.Active || phase == TripTrackerPhase.Cooldown)) {
            (now - tripStartMs) / 1000L
        } else {
            0L
        }
        _activeTripState.value = TripTrackerState(
            phase = phase,
            currentDistanceMeters = distanceMeters,
            currentDurationSeconds = durationSec,
            maxSpeedMps = maxSpeedMps.takeIf { it > 0f },
        )
    }

    suspend fun stopActiveTrip() {
        val snapshot = mutex.withLock {
            if (phase != TripTrackerPhase.Active && phase != TripTrackerPhase.Cooldown) return@withLock null
            val now = System.currentTimeMillis()
            val endLat = lastLat ?: tripStartLat
            val endLon = lastLon ?: tripStartLon
            buildTripSnapshotAndResetLocked(now, GeoLocation(latitude = endLat, longitude = endLon))
        }
        persistTripSnapshot(snapshot)
    }

    private companion object {
        const val MIN_START_SPEED_MPS: Float = 1.4f
        const val START_HOLD_MS: Long = 10_000L
        /** Berhenti / pelan lama (mis. macet) sebelum trip dianggap selesai. */
        const val STOP_HOLD_MS: Long = 900_000L
        const val COOLDOWN_WATCHDOG_INTERVAL_MS: Long = 5_000L
        const val MIN_POINT_DISTANCE_METERS: Double = 5.0
        const val MAX_ACCURACY_METERS: Float = 50f
        const val MAX_SINGLE_JUMP_METERS: Double = 500.0
        const val MAX_REALISTIC_SPEED_MPS: Float = 75.0f
        const val MAX_ROUTE_POINTS: Int = 5_000
    }
}
