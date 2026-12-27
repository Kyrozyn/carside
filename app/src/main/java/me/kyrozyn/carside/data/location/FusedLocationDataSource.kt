package me.kyrozyn.carside.data.location

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.shareIn
import me.kyrozyn.carside.core.AppLogger
import me.kyrozyn.carside.domain.model.GeoLocation
import me.kyrozyn.carside.domain.repository.LocationProvider

@OptIn(ExperimentalCoroutinesApi::class)
class FusedLocationDataSource(context: Context) : LocationProvider {

    private val appContext = context.applicationContext
    private val client = LocationServices.getFusedLocationProviderClient(appContext)
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sharingScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val restartEpoch = MutableStateFlow(0L)

    override fun refresh() {
        AppLogger.i("Location", "Memuat ulang listener lokasi (refresh / wake)")
        restartEpoch.value = restartEpoch.value + 1L
    }

    @SuppressLint("MissingPermission")
    override val locationUpdates: Flow<GeoLocation?> = restartEpoch.flatMapLatest {
        callbackFlow {
            var prevLocation: Location? = null
            var prevTimeMs: Long = 0L
            var lastHighAccuracyTimeMs: Long = 0L
            var currentLocationCts: CancellationTokenSource? = null

            fun emitLocation(loc: Location, isNetworkProvider: Boolean = false) {
                val nowMs = System.currentTimeMillis()
                val isHighAccuracySource = !isNetworkProvider &&
                    loc.provider != LocationManager.NETWORK_PROVIDER &&
                    (!loc.hasAccuracy() || loc.accuracy <= 35f)

                // Abaikan update NETWORK_PROVIDER jika GPS/Fused baru saja memberi fix (< 12 detik),
                // agar posisi tidak bolak-balik dan memicu lonjakan bearing 180°.
                if (isNetworkProvider && lastHighAccuracyTimeMs > 0L && (nowMs - lastHighAccuracyTimeMs) < 12_000L) {
                    return
                }
                if (isHighAccuracySource) {
                    lastHighAccuracyTimeMs = nowMs
                }

                val prev = prevLocation
                val dist = if (prev != null) prev.distanceTo(loc) else 0f
                val dtSec = if (prevTimeMs > 0L) ((nowMs - prevTimeMs) / 1000f).coerceAtLeast(0.1f) else 0f

                val computedSpeed = when {
                    loc.hasSpeed() && loc.speed > 0f -> loc.speed
                    !isNetworkProvider && prev != null && dtSec in 0.4f..15f && dist >= 4.0f -> (dist / dtSec)
                    loc.hasSpeed() -> loc.speed
                    else -> null
                }

                val isMoving = (computedSpeed != null && computedSpeed >= 1.5f) ||
                    (!isNetworkProvider && prev != null && dtSec in 0.4f..15f && dist >= 8.0f && (dist / dtSec) >= 1.5f)

                // Hanya hitung/terima bearing dari sumber GPS/Fused saat kendaraan benar-benar bergerak,
                // bukan dari GPS drift saat diam atau lompatan NETWORK_PROVIDER.
                val computedBearing = when {
                    isNetworkProvider -> null
                    !isMoving -> null
                    loc.hasBearing() && loc.bearing != 0f -> (loc.bearing + 360f) % 360f
                    prev != null && dist >= 8.0f -> (prev.bearingTo(loc) + 360f) % 360f
                    else -> null
                }

                if (!isNetworkProvider && (prev == null || dist >= 3.0f)) {
                    prevLocation = Location(loc)
                    prevTimeMs = nowMs
                }

                trySend(
                    GeoLocation(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        bearingDegrees = computedBearing,
                        speedMps = computedSpeed,
                        accuracyMeters = loc.accuracy.takeIf { loc.hasAccuracy() },
                    ),
                )
            }

            fun requestImmediateFix() {
                runCatching {
                    client.lastLocation.addOnSuccessListener { loc ->
                        if (loc != null) emitLocation(loc)
                    }
                }
                runCatching {
                    currentLocationCts?.cancel()
                    val cts = CancellationTokenSource()
                    currentLocationCts = cts
                    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                        .addOnSuccessListener { loc ->
                            if (loc != null) emitLocation(loc)
                        }
                }
                runCatching {
                    val providers = listOf(
                        LocationManager.GPS_PROVIDER,
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER,
                    )
                    val bestLast = providers.mapNotNull { p ->
                        runCatching { locationManager?.getLastKnownLocation(p) }.getOrNull()
                    }.maxByOrNull { it.time }
                    if (bestLast != null) {
                        emitLocation(bestLast, isNetworkProvider = bestLast.provider == LocationManager.NETWORK_PROVIDER)
                    }
                }
            }

            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
                .setMinUpdateIntervalMillis(500L)
                .setWaitForAccurateLocation(false)
                .build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    emitLocation(loc, isNetworkProvider = loc.provider == LocationManager.NETWORK_PROVIDER)
                }
            }

            val gpsListener = LocationListener { loc ->
                emitLocation(loc, isNetworkProvider = false)
            }

            val networkListener = LocationListener { loc ->
                emitLocation(loc, isNetworkProvider = true)
            }

            fun registerListeners() {
                runCatching {
                    client.removeLocationUpdates(callback)
                    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                }
                runCatching {
                    locationManager?.removeUpdates(gpsListener)
                    locationManager?.removeUpdates(networkListener)
                    if (locationManager?.allProviders?.contains(LocationManager.GPS_PROVIDER) == true) {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            1_000L,
                            2f,
                            gpsListener,
                            Looper.getMainLooper(),
                        )
                    }
                    if (locationManager?.allProviders?.contains(LocationManager.NETWORK_PROVIDER) == true) {
                        locationManager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER,
                            5_000L,
                            10f,
                            networkListener,
                            Looper.getMainLooper(),
                        )
                    }
                }
            }

            requestImmediateFix()
            registerListeners()

            // Headunit ACC sleep/wake atau GPS provider aktif kembali: re-register otomatis
            val wakeReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    AppLogger.i("Location", "Event sistem diterima (${intent?.action}), memuat ulang GPS")
                    requestImmediateFix()
                    registerListeners()
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
                addAction(LocationManager.MODE_CHANGED_ACTION)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    appContext,
                    wakeReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
            }

            awaitClose {
                currentLocationCts?.cancel()
                runCatching { appContext.unregisterReceiver(wakeReceiver) }
                runCatching { client.removeLocationUpdates(callback) }
                runCatching { locationManager?.removeUpdates(gpsListener) }
                runCatching { locationManager?.removeUpdates(networkListener) }
            }
        }
    }.distinctUntilChanged { old, new ->
        old?.latitude == new?.latitude &&
            old?.longitude == new?.longitude &&
            old?.speedMps == new?.speedMps &&
            old?.bearingDegrees == new?.bearingDegrees
    }.shareIn(
        scope = sharingScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L, replayExpirationMillis = 0L),
        replay = 1,
    )
}
