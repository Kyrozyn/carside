package me.kyrozyn.carside.ui.map

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoundaboutLeft
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.TurnSharpLeft
import androidx.compose.material.icons.filled.TurnSharpRight
import androidx.compose.material.icons.filled.TurnSlightLeft
import androidx.compose.material.icons.filled.TurnSlightRight
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.UTurnRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import me.kyrozyn.carside.core.geo.haversineMeters
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory as GmsCameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView as GmsMapView
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition as GmsCameraPosition
import com.google.android.gms.maps.model.JointType as GmsJointType
import com.google.android.gms.maps.model.LatLng as GmsLatLng
import com.google.android.gms.maps.model.LatLngBounds as GmsLatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions as GmsMapStyleOptions
import com.google.android.gms.maps.model.Marker as GmsMarker
import com.google.android.gms.maps.model.MarkerOptions as GmsMarkerOptions
import com.google.android.gms.maps.model.Polyline as GmsPolyline
import com.google.android.gms.maps.model.PolylineOptions as GmsPolylineOptions
import com.google.android.gms.maps.model.RoundCap as GmsRoundCap
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import me.kyrozyn.carside.core.AppLogger
import me.kyrozyn.carside.core.AutoPlaceResult
import me.kyrozyn.carside.core.AutoRouteResult
import me.kyrozyn.carside.core.GoogleMapsHelper
import me.kyrozyn.carside.core.RouteTrafficSpeed
import me.kyrozyn.carside.data.navigation.AutoNavState
import me.kyrozyn.carside.data.navigation.AutoNavigationManager
import me.kyrozyn.carside.data.settings.AutoMapEngine
import me.kyrozyn.carside.domain.model.GeoLocation
import org.maplibre.android.camera.CameraPosition as MlCameraPosition
import org.maplibre.android.camera.CameraUpdateFactory as MlCameraUpdateFactory
import org.maplibre.android.geometry.LatLng as MlLatLng
import org.maplibre.android.geometry.LatLngBounds as MlLatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView as MlMapView
import org.maplibre.android.maps.Style as MlStyle
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val SOURCE_ACTIVE_ROUTE = "auto-active-route-source"
private const val LAYER_ACTIVE_ROUTE = "auto-active-route-layer"
private const val SOURCE_TRAFFIC_SLOW = "auto-traffic-slow-source"
private const val LAYER_TRAFFIC_SLOW = "auto-traffic-slow-layer"
private const val SOURCE_TRAFFIC_JAM = "auto-traffic-jam-source"
private const val LAYER_TRAFFIC_JAM = "auto-traffic-jam-layer"
private const val SOURCE_PASSED_ROUTE = "auto-passed-route-source"
private const val LAYER_PASSED_ROUTE = "auto-passed-route-layer"
private const val SOURCE_ALT_ROUTE_PREFIX = "auto-alt-route-source-"
private const val LAYER_ALT_ROUTE_PREFIX = "auto-alt-route-layer-"
private const val SOURCE_VEHICLE = "auto-vehicle-source"
private const val LAYER_VEHICLE = "auto-vehicle-layer"
private const val LAYER_VEHICLE_CIRCLE = "auto-vehicle-circle-layer"
private const val SOURCE_DEST = "auto-dest-source"
private const val LAYER_DEST = "auto-dest-layer"
private const val ICON_NAV_ARROW = "icon-nav-arrow"
private const val ICON_LOCATION_DOT = "icon-location-dot"
private const val ICON_DEST_PIN = "icon-dest-pin"

private const val COLOR_ROUTE_NORMAL = "#1A73E8"
private const val COLOR_ROUTE_SLOW = "#F9AB00"
private const val COLOR_ROUTE_JAM = "#D93025"

private enum class AutoMapVisualMode {
    LIGHT,
    DARK,
    SATELLITE,
}

private fun defaultAutoMapVisualMode(): AutoMapVisualMode {
    val hour = try {
        LocalTime.now().hour
    } catch (_: Exception) {
        12
    }
    return if (hour in 6..17) AutoMapVisualMode.LIGHT else AutoMapVisualMode.DARK
}

// Style Google Maps dengan lalu lintas (Traffic)
private val GOOGLE_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles"
  }]
}
""".trimIndent()

private val GOOGLE_NO_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=m&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles"
  }]
}
""".trimIndent()

private val GOOGLE_DARK_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=m@221097413,traffic&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles",
    "paint": {
      "raster-brightness-min": 0.0,
      "raster-brightness-max": 0.58,
      "raster-contrast": 0.18,
      "raster-saturation": -0.25
    }
  }]
}
""".trimIndent()

private val GOOGLE_DARK_NO_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=m&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=m&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles",
    "paint": {
      "raster-brightness-min": 0.0,
      "raster-brightness-max": 0.58,
      "raster-contrast": 0.18,
      "raster-saturation": -0.25
    }
  }]
}
""".trimIndent()

private val GOOGLE_HYBRID_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=y,traffic&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=y,traffic&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=y,traffic&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=y,traffic&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles"
  }]
}
""".trimIndent()

private val GOOGLE_HYBRID_NO_TRAFFIC_STYLE_JSON = """
{
  "version": 8,
  "sources": {
    "google-tiles": {
      "type": "raster",
      "tiles": [
        "https://mt0.google.com/vt/lyrs=y&x={x}&y={y}&z={z}",
        "https://mt1.google.com/vt/lyrs=y&x={x}&y={y}&z={z}",
        "https://mt2.google.com/vt/lyrs=y&x={x}&y={y}&z={z}",
        "https://mt3.google.com/vt/lyrs=y&x={x}&y={y}&z={z}"
      ],
      "tileSize": 256
    }
  },
  "layers": [{
    "id": "google-tiles-layer",
    "type": "raster",
    "source": "google-tiles"
  }]
}
""".trimIndent()

/**
 * Tampilan Peta Google Maps bergaya Android Auto (Coolwalk UI).
 * Mendukung pemilihan engine antara MapLibre (Bebas GMS / Google Tiles) dan Google Maps SDK Resmi.
 */
@Composable
fun AutoMapPane(
    hasLocationPermission: Boolean,
    userLocation: GeoLocation?,
    bearing: Float,
    apiKey: String?,
    onOpenSettings: () -> Unit,
    autoMapEngine: AutoMapEngine = AutoMapEngine.MAPLIBRE,
    autoNavigationManager: AutoNavigationManager? = null,
    onSwitchToMapLibre: () -> Unit = {},
    onRoutePreviewChanged: (Boolean) -> Unit = {},
    rightOverlayWidthDp: androidx.compose.ui.unit.Dp = 316.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val effectiveApiKey = apiKey?.ifBlank { null } ?: remember(context) { GoogleMapsHelper.getApiKey(context) }

    // Sesi navigasi terpusat (persisten saat navigasi antar halaman)
    val fallbackNavState = remember { MutableStateFlow(AutoNavState()) }
    val navState by (autoNavigationManager?.navState ?: fallbackNavState).collectAsStateWithLifecycle()
    val isNavigating = navState.isNavigating
    val selectedPlace = navState.selectedPlace
    val availableRoutes = navState.availableRoutes
    val selectedRouteIndex = navState.selectedRouteIndex
    val activeRoute = navState.activeRoute
    val currentStepIndex = navState.currentStepIndex
    val passedPointIndex = navState.passedPointIndex
    val isRoutePreview = selectedPlace != null && !isNavigating
    val latestOnRoutePreviewChanged by rememberUpdatedState(onRoutePreviewChanged)
    LaunchedEffect(isRoutePreview) {
        if (isRoutePreview) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        latestOnRoutePreviewChanged(isRoutePreview)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnRoutePreviewChanged(false) }
    }

    // Mode tampilan peta otomatis mengikuti jam lokal (06:00–17:59 Terang, 18:00–05:59 Gelap),
    // dan dapat di-override manual lewat tombol Layers (Terang → Gelap → Satelit).
    var isTrafficEnabled by remember { mutableStateOf(true) }
    var visualMode by remember { mutableStateOf(defaultAutoMapVisualMode()) }
    var hasManualVisualOverride by remember { mutableStateOf(false) }
    LaunchedEffect(hasManualVisualOverride) {
        if (hasManualVisualOverride) return@LaunchedEffect
        while (true) {
            visualMode = defaultAutoMapVisualMode()
            kotlinx.coroutines.delay(5 * 60_000L)
        }
    }
    val isDark = visualMode == AutoMapVisualMode.DARK
    val isSatellite = visualMode == AutoMapVisualMode.SATELLITE
    val cycleVisualMode: () -> Unit = {
        hasManualVisualOverride = true
        visualMode = when (visualMode) {
            AutoMapVisualMode.LIGHT -> AutoMapVisualMode.DARK
            AutoMapVisualMode.DARK -> AutoMapVisualMode.SATELLITE
            AutoMapVisualMode.SATELLITE -> AutoMapVisualMode.LIGHT
        }
    }
    var recenterTrigger by remember { mutableStateOf(0L) }
    var zoomEvent by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    var isCameraFollowingUser by remember { mutableStateOf(true) }
    var lastRerouteAtMs by remember { mutableStateOf(0L) }

    // Saat navigasi dimulai, aktifkan kembali fokus kamera ke kendaraan
    LaunchedEffect(isNavigating) {
        if (isNavigating) {
            isCameraFollowingUser = true
        }
    }

    // Saat pratinjau rute muncul sebelum mulai jalan, jangan paksa kunci kamera ke pengguna
    LaunchedEffect(availableRoutes.isNotEmpty()) {
        if (availableRoutes.isNotEmpty() && !isNavigating) {
            isCameraFollowingUser = false
        }
    }

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<AutoPlaceResult>>(emptyList()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var isCalculatingRoute by remember { mutableStateOf(false) }

    // Koordinat tengah kamera terakhir untuk fallback pencarian rute
    var cameraCenterTarget by remember { mutableStateOf<GmsLatLng?>(null) }

    // Hitung progres rute dinamis saat navigasi berjalan
    val routeProgress = remember(isNavigating, activeRoute, userLocation, currentStepIndex, passedPointIndex) {
        if (isNavigating && activeRoute != null) {
            computeRouteProgress(
                route = activeRoute,
                userLocation = userLocation,
                currentStepIndex = currentStepIndex,
                passedPointIndex = passedPointIndex,
            )
        } else null
    }

    var isRerouting by remember { mutableStateOf(false) }
    var offRouteConsecutiveCount by remember { mutableStateOf(0) }
    var wrongWayConsecutiveCount by remember { mutableStateOf(0) }
    LaunchedEffect(activeRoute, isNavigating) {
        offRouteConsecutiveCount = 0
        wrongWayConsecutiveCount = 0
    }

    // Sinkronkan progres titik polyline & step secara otomatis ketika posisi GPS maju,
    // hentikan navigasi bila sudah sampai di tujuan (< 20m), serta reroute moderat (hemat kuota)
    // bila keluar jalur (> 50m selama 2 fix berturut-turut / > 90m langsung) atau melawan arah.
    // PENTING: Panggilan jaringan reroute dijalankan di coroutineScope terpisah agar tidak ter-cancel
    // saat LaunchedEffect restart karena update userLocation tiap 1 detik.
    LaunchedEffect(isNavigating, activeRoute, userLocation, routeProgress) {
        val progress = routeProgress ?: return@LaunchedEffect
        val route = activeRoute ?: return@LaunchedEffect
        if (userLocation != null) {
            val destTarget = selectedPlace?.latLng ?: route.points.lastOrNull()
            val directDistanceMeters = destTarget?.let {
                haversineMeters(
                    userLocation.latitude,
                    userLocation.longitude,
                    it.latitude,
                    it.longitude,
                )
            } ?: Double.MAX_VALUE
            val arrivedAlongRoute =
                progress.remainingDistanceMeters < 100.0 &&
                    progress.offRouteDistanceMeters < 120.0 &&
                    (progress.segmentIndex > 0 || route.distanceMeters <= 120L)
            val arrivedDirectToDest =
                directDistanceMeters <= 100.0 &&
                    (progress.segmentIndex > 0 || route.distanceMeters <= 120L || directDistanceMeters <= 50.0)
            if (arrivedAlongRoute || arrivedDirectToDest) {
                android.widget.Toast.makeText(context, "Anda telah tiba di tujuan", android.widget.Toast.LENGTH_SHORT).show()
                autoNavigationManager?.stopNavigation()
                return@LaunchedEffect
            }
            if (progress.offRouteDistanceMeters <= 45.0) {
                autoNavigationManager?.updateProgress(
                    passedPointIndex = progress.segmentIndex,
                    stepIndex = progress.stepIndex,
                )
            }

            val acc = userLocation.accuracyMeters ?: 0f
            val hasUsableFix = acc <= 45f || progress.offRouteDistanceMeters > 100.0
            if (hasUsableFix && progress.offRouteDistanceMeters > 50.0) {
                offRouteConsecutiveCount++
            } else if (progress.offRouteDistanceMeters <= 40.0) {
                offRouteConsecutiveCount = 0
            }

            val speedMps = userLocation.speedMps ?: 0f
            val gpsBearing = userLocation.bearingDegrees
            val headingDelta = if (gpsBearing != null) {
                kotlin.math.abs(((gpsBearing - progress.segmentBearing + 540f) % 360f) - 180f)
            } else {
                0f
            }
            if (hasUsableFix && speedMps >= 3.0f && gpsBearing != null && headingDelta > 125f && progress.offRouteDistanceMeters > 15.0) {
                wrongWayConsecutiveCount++
            } else {
                wrongWayConsecutiveCount = 0
            }

            val now = System.currentTimeMillis()
            val destLatLng = selectedPlace?.latLng ?: route.points.lastOrNull()
            val shouldReroute = offRouteConsecutiveCount >= 2 ||
                progress.offRouteDistanceMeters > 90.0 ||
                wrongWayConsecutiveCount >= 4
            if (
                shouldReroute &&
                destLatLng != null &&
                now - lastRerouteAtMs > 8_000L &&
                !isCalculatingRoute &&
                !isRerouting
            ) {
                lastRerouteAtMs = now
                isRerouting = true
                val origin = GmsLatLng(userLocation.latitude, userLocation.longitude)
                val originHeading = userLocation.bearingDegrees?.takeIf { speedMps >= 2.0f }
                val offDistInt = progress.offRouteDistanceMeters.toInt()
                coroutineScope.launch {
                    try {
                        AppLogger.i("AutoNav", "Keluar jalur (${offDistInt}m, salahArah=$wrongWayConsecutiveCount), menghitung rute ulang...")
                        val newRoutes = GoogleMapsHelper.getRoutes(
                            origin = origin,
                            destination = destLatLng,
                            apiKey = effectiveApiKey,
                            originHeadingDegrees = originHeading,
                            computeAlternatives = false,
                        )
                        if (newRoutes.isNotEmpty()) {
                            offRouteConsecutiveCount = 0
                            wrongWayConsecutiveCount = 0
                            autoNavigationManager?.updateReroutedNavigation(newRoutes)
                            AppLogger.i("AutoNav", "Rute ulang berhasil diterapkan.")
                        } else {
                            AppLogger.w("AutoNav", "Rute ulang mengembalikan hasil kosong, akan mencoba lagi setelah cooldown.")
                        }
                    } finally {
                        isRerouting = false
                    }
                }
            }
        }
    }

    val remainingRoutePoints = remember(isNavigating, activeRoute, routeProgress) {
        if (isNavigating && routeProgress != null) {
            routeProgress.remainingPoints
        } else {
            activeRoute?.points.orEmpty()
        }
    }

    val passedRoutePoints = remember(isNavigating, routeProgress) {
        if (isNavigating && routeProgress != null) {
            routeProgress.passedPoints
        } else {
            emptyList()
        }
    }

    val trafficSegments = remember(activeRoute, isNavigating, routeProgress) {
        extractTrafficSegments(activeRoute, isNavigating, routeProgress)
    }

    // Snap-to-road: saat kendaraan berada di jalur (< 25m dari polyline), kunci posisi visual panah
    // ke titik proyeksi di atas garis biru agar mulus seperti Google Maps.
    val snappedUserLocation = remember(isNavigating, userLocation, routeProgress) {
        val loc = userLocation ?: return@remember null
        val progress = routeProgress
        if (isNavigating && progress != null && progress.offRouteDistanceMeters < 25.0) {
            val snapped = progress.remainingPoints.firstOrNull()
            if (snapped != null) {
                loc.copy(latitude = snapped.latitude, longitude = snapped.longitude)
            } else loc
        } else {
            loc
        }
    }

    // Hitung arah hadap kendaraan (heading) yang efektif:
    // Saat navigasi & mobil pelan/diam di atas jalur, hadapkan ke arah jalan di depan (routeHeading)
    // seperti Google Maps; saat melaju (>= 2 m/s), ikuti heading GPS aktual.
    val effectiveBearing = remember(isNavigating, activeRoute, routeProgress, userLocation, bearing) {
        if (isNavigating && activeRoute != null) {
            val routeHeading = routeProgress?.segmentBearing ?: calculateInitialRouteBearing(activeRoute.points)
            val speedMps = userLocation?.speedMps ?: 0f
            val gpsBearing = userLocation?.bearingDegrees
            val onRoute = (routeProgress?.offRouteDistanceMeters ?: 0.0) < 35.0
            when {
                speedMps >= 2.0f && gpsBearing != null -> gpsBearing
                onRoute -> routeHeading
                else -> bearing
            }
        } else {
            bearing
        }
    }

    LaunchedEffect(autoMapEngine) {
        AppLogger.i("AutoMap", "Engine Peta aktif: ${autoMapEngine.name}")
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Tampilan Peta Sesuai Engine Pilihan Pengguna
        if (autoMapEngine == AutoMapEngine.GOOGLE_MAPS_OFFICIAL) {
            GoogleMapsOfficialEngine(
                hasLocationPermission = hasLocationPermission,
                userLocation = snappedUserLocation,
                bearing = bearing,
                effectiveBearing = effectiveBearing,
                isNavigating = isNavigating,
                selectedPlace = selectedPlace,
                availableRoutes = availableRoutes,
                selectedRouteIndex = selectedRouteIndex,
                activeRoute = activeRoute,
                remainingRoutePoints = remainingRoutePoints,
                passedRoutePoints = passedRoutePoints,
                trafficSegments = trafficSegments,
                currentStepIndex = currentStepIndex,
                isTrafficEnabled = isTrafficEnabled,
                isSatellite = isSatellite,
                isDark = isDark,
                onCameraCenterChanged = { cameraCenterTarget = it },
                onSelectRoute = { autoNavigationManager?.selectRoute(it) },
                onSwitchToMapLibre = onSwitchToMapLibre,
                recenterTrigger = recenterTrigger,
                zoomEvent = zoomEvent,
                isCameraFollowingUser = isCameraFollowingUser,
                onUserGesture = { isCameraFollowingUser = false },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            MapLibreEngine(
                hasLocationPermission = hasLocationPermission,
                userLocation = snappedUserLocation,
                bearing = bearing,
                effectiveBearing = effectiveBearing,
                isNavigating = isNavigating,
                selectedPlace = selectedPlace,
                availableRoutes = availableRoutes,
                selectedRouteIndex = selectedRouteIndex,
                activeRoute = activeRoute,
                remainingRoutePoints = remainingRoutePoints,
                passedRoutePoints = passedRoutePoints,
                trafficSegments = trafficSegments,
                currentStepIndex = currentStepIndex,
                isTrafficEnabled = isTrafficEnabled,
                isSatellite = isSatellite,
                isDark = isDark,
                onCameraCenterChanged = { cameraCenterTarget = it },
                recenterTrigger = recenterTrigger,
                zoomEvent = zoomEvent,
                isCameraFollowingUser = isCameraFollowingUser,
                onUserGesture = { isCameraFollowingUser = false },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // ── TOP BAR: Search + Kategori Cepat dalam 1 baris (responsif) ──
        if (!isNavigating && !isRoutePreview) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, end = rightOverlayWidthDp + 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val searchBarWidthMod = if (!effectiveApiKey.isNullOrBlank()) {
                    Modifier.width(176.dp)
                } else {
                    Modifier.widthIn(min = 180.dp, max = 300.dp)
                }
                Surface(
                    modifier = searchBarWidthMod.height(42.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF13171F).copy(alpha = 0.88f),
                    shadowElevation = 1.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.11f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { query ->
                                    searchQuery = query
                                    searchJob?.cancel()
                                    val trimmed = query.trim()
                                    if (trimmed.length < 2) {
                                        isSearching = false
                                        searchResults = emptyList()
                                    } else {
                                        searchJob = coroutineScope.launch {
                                            isSearching = true
                                            try {
                                                delay(350L)
                                                val results = GoogleMapsHelper.searchPlaces(
                                                    context,
                                                    trimmed,
                                                    userLocation,
                                                    effectiveApiKey,
                                                )
                                                searchResults = results
                                                isSearching = false
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Throwable) {
                                                isSearching = false
                                            }
                                        }
                                    }
                                },
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                ),
                                cursorBrush = SolidColor(Color(0xFF2CE8FF)),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                "Cari tujuan...",
                                                fontSize = 13.sp,
                                                lineHeight = 16.sp,
                                                color = Color.White.copy(alpha = 0.55f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                            )
                        }
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    searchJob?.cancel()
                                    searchJob = null
                                    isSearching = false
                                    searchQuery = ""
                                    searchResults = emptyList()
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Chips Kategori Cepat sejajar di sebelah kanan search bar
                if (!effectiveApiKey.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QuickCategoryChip(Icons.Default.LocalGasStation, "SPBU") {
                            searchQuery = "SPBU terdekat"
                            searchJob?.cancel()
                            searchJob = coroutineScope.launch {
                                isSearching = true
                                try {
                                    searchResults = GoogleMapsHelper.searchPlaces(context, "SPBU", userLocation, effectiveApiKey)
                                    isSearching = false
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    isSearching = false
                                }
                            }
                        }
                        QuickCategoryChip(Icons.Default.Restaurant, "Restoran") {
                            searchQuery = "Restoran terdekat"
                            searchJob?.cancel()
                            searchJob = coroutineScope.launch {
                                isSearching = true
                                try {
                                    searchResults = GoogleMapsHelper.searchPlaces(context, "Restoran", userLocation, effectiveApiKey)
                                    isSearching = false
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    isSearching = false
                                }
                            }
                        }
                        QuickCategoryChip(Icons.Default.LocalParking, "Parkir") {
                            searchQuery = "Tempat parkir"
                            searchJob?.cancel()
                            searchJob = coroutineScope.launch {
                                isSearching = true
                                try {
                                    searchResults = GoogleMapsHelper.searchPlaces(context, "Parkir", userLocation, effectiveApiKey)
                                    isSearching = false
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    isSearching = false
                                }
                            }
                        }
                        QuickCategoryChip(Icons.Default.LocalCafe, "Kafe") {
                            searchQuery = "Kafe terdekat"
                            searchJob?.cancel()
                            searchJob = coroutineScope.launch {
                                isSearching = true
                                try {
                                    searchResults = GoogleMapsHelper.searchPlaces(context, "Kafe", userLocation, effectiveApiKey)
                                    isSearching = false
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    isSearching = false
                                }
                            }
                        }
                    }
                }
            }

            // Banner pemberitahuan jika API Key belum diisi
            if (effectiveApiKey.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 112.dp, end = rightOverlayWidthDp + 8.dp)
                        .clickable { onOpenSettings() },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Mode Auto aktif. Masukkan Google Maps API Key di Pengaturan untuk rute & navigasi akurat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Pengaturan", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Hasil Pencarian Floating
            AnimatedVisibility(
                visible = searchResults.isNotEmpty() || isSearching,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 60.dp, end = rightOverlayWidthDp + 8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF13171F).copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.11f),
                    ),
                ) {
                    if (isSearching) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = Color(0xFF2CE8FF),
                            )
                        }
                    } else {
                        LazyColumn {
                            items(searchResults) { place ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            searchJob?.cancel()
                                            searchJob = null
                                            isSearching = false
                                            searchResults = emptyList()
                                            searchQuery = place.name
                                            val startLatLng = userLocation?.let { GmsLatLng(it.latitude, it.longitude) }
                                                ?: cameraCenterTarget
                                                ?: GmsLatLng(-6.1754, 106.8272)
                                            isCalculatingRoute = true
                                            coroutineScope.launch {
                                                val routes = GoogleMapsHelper.getRoutes(
                                                    startLatLng,
                                                    place.latLng,
                                                    effectiveApiKey,
                                                    originHeadingDegrees = userLocation?.let { loc -> loc.bearingDegrees?.takeIf { (loc.speedMps ?: 0f) >= 2.0f } },
                                                )
                                                autoNavigationManager?.setPreviewRoutes(place, routes)
                                                isCalculatingRoute = false
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        tint = Color(0xFF2CE8FF),
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = place.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = place.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            }
                        }
                    }
                }
            }
        }

        // ── KONTROL PETA: Vertikal di tepi kiri saat navigasi (anti-ketutup kartu hijau),
        //    Horizontal di bawah search bar saat standby ──
        if (isNavigating) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FloatingControlIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Pengaturan",
                    isActive = false,
                    onClick = onOpenSettings,
                )
                FloatingControlIconButton(
                    icon = Icons.Default.Traffic,
                    contentDescription = "Lalu Lintas",
                    isActive = isTrafficEnabled,
                    onClick = { isTrafficEnabled = !isTrafficEnabled },
                )
                FloatingControlIconButton(
                    icon = Icons.Default.MyLocation,
                    contentDescription = "Lokasi Saya",
                    isActive = !isCameraFollowingUser,
                    onClick = {
                        isCameraFollowingUser = true
                        recenterTrigger = System.currentTimeMillis()
                    },
                )
                FloatingControlIconButton(
                    icon = Icons.Default.Layers,
                    contentDescription = "Tipe Peta (Terang / Gelap / Satelit)",
                    isActive = visualMode != AutoMapVisualMode.LIGHT,
                    onClick = cycleVisualMode,
                )
            }
        } else if (!isRoutePreview && searchResults.isEmpty() && !isSearching) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 62.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingControlIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Pengaturan",
                    isActive = false,
                    onClick = onOpenSettings,
                )
                FloatingControlIconButton(
                    icon = Icons.Default.Traffic,
                    contentDescription = "Lalu Lintas",
                    isActive = isTrafficEnabled,
                    onClick = { isTrafficEnabled = !isTrafficEnabled },
                )
                FloatingControlIconButton(
                    icon = Icons.Default.MyLocation,
                    contentDescription = "Lokasi Saya",
                    isActive = !isCameraFollowingUser,
                    onClick = {
                        isCameraFollowingUser = true
                        recenterTrigger = System.currentTimeMillis()
                    },
                )
                FloatingControlIconButton(
                    icon = Icons.Default.Layers,
                    contentDescription = "Tipe Peta (Terang / Gelap / Satelit)",
                    isActive = visualMode != AutoMapVisualMode.LIGHT,
                    onClick = cycleVisualMode,
                )
            }
        }

        // ── PILL ZOOM + / - (Kiri bawah saat normal, kanan bawah saat preview rute) ──
        Surface(
            modifier = Modifier
                .align(if (isRoutePreview) Alignment.BottomEnd else Alignment.BottomStart)
                .padding(
                    start = if (isRoutePreview) 0.dp else 16.dp,
                    end = if (isRoutePreview) 16.dp else 0.dp,
                    bottom = 16.dp,
                )
                .width(42.dp),
            shape = RoundedCornerShape(21.dp),
            color = Color(0xFF13171F).copy(alpha = 0.90f),
            shadowElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { zoomEvent = System.currentTimeMillis() to 1f },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Perbesar",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = Color.White.copy(alpha = 0.14f),
                )
                IconButton(
                    onClick = { zoomEvent = System.currentTimeMillis() to -1f },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Perkecil",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // ── PANEL RUTE SAMPING KIRI (Gaya Google Maps Landscape — Peta Kanan Terbuka Penuh) ──
        if (selectedPlace != null && !isNavigating) {
            val place = selectedPlace
            val chipAccent = Color(0xFF2CE8FF)

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(286.dp)
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF10171F).copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color.White.copy(alpha = 0.14f),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Header Asal -> Tujuan + Tombol Tutup
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4DA3FF)),
                                    )
                                    Text(
                                        text = "Lokasi Anda",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF9AA7B8),
                                        maxLines = 1,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF5252)),
                                    )
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = place.address,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7D8B9E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 16.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    isCameraFollowingUser = true
                                    autoNavigationManager?.stopNavigation()
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Tutup",
                                    tint = Color(0xFFCBD5E1),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = Color.White.copy(alpha = 0.10f),
                        )
                    }

                    // Tengah: Daftar Pilihan Rute Vertikal (Scrollable)
                    if (isCalculatingRoute) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = chipAccent,
                                )
                                Text(
                                    text = "Mencari rute terbaik...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                )
                            }
                        }
                    } else if (availableRoutes.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            availableRoutes.forEachIndexed { idx, r ->
                                val isSelected = idx == selectedRouteIndex
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { autoNavigationManager?.selectRoute(idx) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        chipAccent.copy(alpha = 0.16f)
                                    } else {
                                        Color.White.copy(alpha = 0.05f)
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            chipAccent
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        },
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = r.durationText,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) chipAccent else Color.White,
                                                    maxLines = 1,
                                                )
                                                if (idx == 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = Color(0xFF4ADE80).copy(alpha = 0.18f),
                                                    ) {
                                                        Text(
                                                            text = "Tercepat",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF4ADE80),
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = r.distanceText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFCBD5E1),
                                                maxLines = 1,
                                            )
                                        }
                                        val viaLabel = if (r.summary.isNotBlank()) "via ${r.summary}" else "Rute ${idx + 1}"
                                        Text(
                                            text = viaLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF9AA7B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = {
                                isCameraFollowingUser = true
                                recenterTrigger = System.currentTimeMillis()
                                autoNavigationManager?.startNavigation()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = chipAccent,
                                contentColor = Color(0xFF061318),
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                        ) {
                            Icon(
                                Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Mulai Navigasi",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Button(
                                onClick = {
                                    val startLatLng = userLocation?.let { GmsLatLng(it.latitude, it.longitude) }
                                        ?: cameraCenterTarget
                                        ?: GmsLatLng(-6.1754, 106.8272)
                                    isCalculatingRoute = true
                                    coroutineScope.launch {
                                        val routes = GoogleMapsHelper.getRoutes(
                                            startLatLng,
                                            place.latLng,
                                            effectiveApiKey,
                                            originHeadingDegrees = userLocation?.let { loc -> loc.bearingDegrees?.takeIf { (loc.speedMps ?: 0f) >= 2.0f } },
                                        )
                                        autoNavigationManager?.setPreviewRoutes(place, routes)
                                        isCalculatingRoute = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = chipAccent,
                                    contentColor = Color(0xFF061318),
                                ),
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Dapatkan Petunjuk Arah", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ── MODE NAVIGASI AKTIF: Tampilan Resmi Android Auto Coolwalk ────────
        if (isNavigating && activeRoute != null) {
            val route = activeRoute
            val steps = route.steps
            val activeSegStepIndex = routeProgress?.stepIndex ?: currentStepIndex
            // Pada Google Directions API, saat kendaraan berada di segmen jalan ke-s (antara start..end step[s]),
            // manuver belok yang akan dihadapi di ujung segmen ini adalah step[s + 1] (kecuali sudah di segmen terakhir).
            val displayStepIndex = if (steps.size > 1 && activeSegStepIndex < steps.lastIndex) {
                activeSegStepIndex + 1
            } else {
                activeSegStepIndex
            }
            val currentStep = steps.getOrNull(displayStepIndex) ?: steps.firstOrNull()
            val nextStep = steps.getOrNull(displayStepIndex + 1)
            val stepDistanceText = routeProgress?.let { formatDistanceMeters(it.distanceToManeuverMeters) }
                ?: currentStep?.distanceText.orEmpty()
            val dynamicDurationSeconds = routeProgress?.remainingDurationSeconds ?: route.durationSeconds
            val dynamicDurationText = routeProgress?.let { formatDurationSeconds(it.remainingDurationSeconds) }
                ?: route.durationText
            val dynamicDistanceText = routeProgress?.let { formatDistanceMeters(it.remainingDistanceMeters) }
                ?: route.distanceText

            // 1. KARTU MANUVER HIJAU (Pojok Kiri Atas ala Android Auto Coolwalk)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 62.dp, top = 12.dp)
                    .widthIn(max = 320.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (nextStep != null) 0.dp else 20.dp,
                        bottomEnd = 20.dp,
                    ),
                    color = Color(0xFF0B6B46),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ManeuverIcon(
                            maneuver = currentStep?.maneuver,
                            instruction = currentStep?.instruction,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (stepDistanceText.isNotBlank()) {
                                Text(
                                    text = stepDistanceText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                            Text(
                                text = currentStep?.instruction?.ifBlank { "Ikuti jalan terus" } ?: "Ikuti rute ke ${selectedPlace?.name ?: route.endAddress}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Sub-Box "Then" jika ada langkah rute selanjutnya
                if (nextStep != null) {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                        color = Color(0xFF074C32),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Then",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Spacer(Modifier.width(6.dp))
                            ManeuverIcon(
                                maneuver = nextStep.maneuver,
                                instruction = nextStep.instruction,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                if (isRerouting) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF13171F).copy(alpha = 0.94f),
                        shadowElevation = 2.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color(0xFF2CE8FF).copy(alpha = 0.45f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF2CE8FF),
                            )
                            Text(
                                text = "Menghitung ulang rute...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 2. KARTU STATUS PERJALANAN / ETA CARD (Pojok Kiri Bawah ala Android Auto Coolwalk)
            var etaMinuteTick by remember { mutableStateOf(0L) }
            LaunchedEffect(isNavigating) {
                while (isNavigating) {
                    kotlinx.coroutines.delay(30_000L)
                    etaMinuteTick++
                }
            }
            val etaTimeText = remember(dynamicDurationSeconds, userLocation, etaMinuteTick) {
                try {
                    LocalTime.now()
                        .plusSeconds(dynamicDurationSeconds)
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                } catch (e: Exception) {
                    ""
                }
            }
            val trafficRatio = if (route.staticDurationSeconds > 0L) {
                route.durationSeconds.toDouble() / route.staticDurationSeconds.toDouble()
            } else {
                1.0
            }
            val etaDurationColor = when {
                trafficRatio >= 1.60 -> Color(0xFFF87171)
                trafficRatio >= 1.25 -> Color(0xFFFBBF24)
                else -> Color(0xFF34D399)
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 62.dp, bottom = 12.dp)
                    .widthIn(min = 240.dp, max = 300.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0D1016).copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color.White.copy(alpha = 0.10f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dynamicDurationText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = etaDurationColor,
                        )
                        val metaLine = buildString {
                            append(dynamicDistanceText)
                            if (etaTimeText.isNotBlank()) {
                                append(" • ")
                                append(etaTimeText)
                            }
                        }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Tombol keluar navigasi
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                        ) {
                            IconButton(
                                onClick = {
                                    isCameraFollowingUser = true
                                    recenterTrigger = System.currentTimeMillis()
                                    autoNavigationManager?.stopNavigation()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Keluar Navigasi",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Tombol pusatkan lokasi
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                        ) {
                            IconButton(
                                onClick = {
                                    isCameraFollowingUser = true
                                    recenterTrigger = System.currentTimeMillis()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Pusatkan Lokasi",
                                    tint = Color(0xFF2CE8FF),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Nama tujuan ringkas
                        val destName = selectedPlace?.name ?: route.endAddress
                        if (destName.isNotBlank()) {
                            Text(
                                text = destName,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ENGINE 1: MapLibre Engine (Google Tiles - Rekomendasi Bebas GMS)
// ---------------------------------------------------------------------------

@Composable
private fun MapLibreEngine(
    hasLocationPermission: Boolean,
    userLocation: GeoLocation?,
    bearing: Float,
    effectiveBearing: Float,
    isNavigating: Boolean,
    selectedPlace: AutoPlaceResult?,
    availableRoutes: List<AutoRouteResult>,
    selectedRouteIndex: Int,
    activeRoute: AutoRouteResult?,
    remainingRoutePoints: List<GmsLatLng>,
    passedRoutePoints: List<GmsLatLng>,
    trafficSegments: TrafficColoredSegments = TrafficColoredSegments(),
    currentStepIndex: Int,
    isTrafficEnabled: Boolean,
    isSatellite: Boolean,
    isDark: Boolean,
    onCameraCenterChanged: (GmsLatLng) -> Unit,
    recenterTrigger: Long = 0L,
    zoomEvent: Pair<Long, Float>? = null,
    isCameraFollowingUser: Boolean = true,
    onUserGesture: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var isStyleLoaded by remember { mutableStateOf(false) }
    var resumeEpoch by remember { mutableStateOf(0L) }
    val latestUserLocation by rememberUpdatedState(userLocation)
    val isRoutePreview = !isNavigating && availableRoutes.isNotEmpty()
    val latestIsRoutePreview by rememberUpdatedState(isRoutePreview)
    var lastFramedRoutesKey by remember { mutableStateOf<String?>(null) }

    val mapView = remember(context) {
        org.maplibre.android.MapLibre.getInstance(context)
        MlMapView(context).apply {
            addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                applyAutoMapPadding(v, latestIsRoutePreview) { l, t, r, b ->
                    mapRef?.setPadding(l, t, r, b)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START   -> mapView.onStart()
                Lifecycle.Event.ON_RESUME  -> {
                    mapView.onResume()
                    resumeEpoch++
                }
                Lifecycle.Event.ON_PAUSE   -> mapView.onPause()
                Lifecycle.Event.ON_STOP    -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onCreate(null)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapRef, isDark, isSatellite, isTrafficEnabled) {
        val map = mapRef ?: return@LaunchedEffect
        isStyleLoaded = false
        val styleJson = getStyleJson(isDark, isSatellite, isTrafficEnabled)
        map.setStyle(MlStyle.Builder().fromJson(styleJson)) { loadedStyle ->
            setupMapLibreStyleLayers(loadedStyle, context, latestUserLocation)
            isStyleLoaded = true
            AppLogger.i("MapLibre", "MapLibre style berhasil dimuat (satelit=$isSatellite, dark=$isDark, traffic=$isTrafficEnabled)")
        }
    }

    LaunchedEffect(zoomEvent) {
        val ev = zoomEvent ?: return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        val newZoom = (map.cameraPosition.zoom + ev.second).coerceIn(3.0, 20.0)
        map.animateCamera(MlCameraUpdateFactory.zoomTo(newZoom), 300)
    }

    // Re-center kamera secara manual saat tombol MyLocation diklik atau mulai navigasi
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger == 0L) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        val loc = userLocation ?: return@LaunchedEffect
        applyAutoMapPadding(mapView, latestIsRoutePreview) { l, t, r, b ->
            map.setPadding(l, t, r, b)
        }
        val latLng = MlLatLng(loc.latitude, loc.longitude)
        val targetZoom = if (isNavigating) 18.0 else 17.0
        val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
        val targetTilt = if (isLowEnd) 0.0 else if (isNavigating) 50.0 else (if (bearing > 0f) 25.0 else 0.0)
        val targetBearing = if (isNavigating) effectiveBearing.toDouble() else bearing.toDouble()
        val cameraPosition = MlCameraPosition.Builder()
            .target(latLng)
            .zoom(targetZoom)
            .bearing(targetBearing)
            .tilt(targetTilt)
            .build()
        map.animateCamera(MlCameraUpdateFactory.newCameraPosition(cameraPosition), 600)
        onCameraCenterChanged(GmsLatLng(loc.latitude, loc.longitude))
        AppLogger.i("MapLibre", "Re-center ke lokasi pengguna: (${loc.latitude}, ${loc.longitude})")
    }

    // Saat baru masuk mode navigasi, langsung terapkan padding navigasi dan zoom dekat seperti tombol Pusatkan
    LaunchedEffect(mapRef, isNavigating) {
        if (!isNavigating) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        applyAutoMapPadding(mapView, isRoutePreview = false) { l, t, r, b ->
            map.setPadding(l, t, r, b)
        }
        val loc = latestUserLocation ?: return@LaunchedEffect
        val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
        val targetTilt = if (isLowEnd) 0.0 else 50.0
        val cameraPosition = MlCameraPosition.Builder()
            .target(MlLatLng(loc.latitude, loc.longitude))
            .zoom(18.0)
            .bearing(effectiveBearing.toDouble())
            .tilt(targetTilt)
            .build()
        map.animateCamera(MlCameraUpdateFactory.newCameraPosition(cameraPosition), 600)
        onCameraCenterChanged(GmsLatLng(loc.latitude, loc.longitude))
    }

    var lastCameraBearing by remember { mutableStateOf(0f) }
    var lastCameraLatLng by remember { mutableStateOf<GmsLatLng?>(null) }

    // Kamera mengikuti lokasi & rute (hanya saat isCameraFollowingUser aktif)
    LaunchedEffect(mapRef, isStyleLoaded, userLocation, isNavigating, activeRoute, currentStepIndex, bearing, effectiveBearing, isCameraFollowingUser) {
        val map = mapRef ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        if (!isCameraFollowingUser) return@LaunchedEffect

        if (!isNavigating && activeRoute == null) {
            val loc = userLocation
            if (loc != null) {
                val movedMeters = lastCameraLatLng?.let {
                    distanceMetersBetween(it.latitude, it.longitude, loc.latitude, loc.longitude)
                } ?: Double.MAX_VALUE
                val angleDiff = kotlin.math.abs(((bearing - lastCameraBearing + 540f) % 360f) - 180f)
                if (movedMeters < 3.0 && angleDiff < 6.0f) return@LaunchedEffect

                val targetBearing = if (angleDiff >= 6.0f) bearing else lastCameraBearing
                lastCameraBearing = targetBearing
                lastCameraLatLng = GmsLatLng(loc.latitude, loc.longitude)

                val currentZoom = map.cameraPosition.zoom.coerceIn(10.0, 18.5)
                val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
                val cameraPosition = MlCameraPosition.Builder()
                    .target(MlLatLng(loc.latitude, loc.longitude))
                    .zoom(currentZoom)
                    .bearing(targetBearing.toDouble())
                    .tilt(if (!isLowEnd && targetBearing > 0f) 25.0 else 0.0)
                    .build()
                map.animateCamera(MlCameraUpdateFactory.newCameraPosition(cameraPosition), 800)
                onCameraCenterChanged(GmsLatLng(loc.latitude, loc.longitude))
            }
        } else if (isNavigating && activeRoute != null) {
            val route = activeRoute
            val steps = route.steps
            val currentStep = steps.getOrNull(currentStepIndex)

            val navTarget = if (userLocation != null) {
                GmsLatLng(userLocation.latitude, userLocation.longitude)
            } else if (currentStep != null && currentStepIndex > 0) {
                currentStep.latLng
            } else {
                route.points.firstOrNull() ?: GmsLatLng(-6.1754, 106.8272)
            }

            val movedMeters = lastCameraLatLng?.let {
                distanceMetersBetween(it.latitude, it.longitude, navTarget.latitude, navTarget.longitude)
            } ?: Double.MAX_VALUE
            val angleDiff = kotlin.math.abs(((effectiveBearing - lastCameraBearing + 540f) % 360f) - 180f)
            if (movedMeters < 2.5 && angleDiff < 4.0f) return@LaunchedEffect

            lastCameraBearing = effectiveBearing
            lastCameraLatLng = navTarget
            val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
            val navZoom = map.cameraPosition.zoom.coerceIn(16.0, 19.0)
            val cameraPosition = MlCameraPosition.Builder()
                .target(MlLatLng(navTarget.latitude, navTarget.longitude))
                .zoom(navZoom)
                .bearing(effectiveBearing.toDouble())
                .tilt(if (isLowEnd) 20.0 else 50.0)
                .build()
            map.animateCamera(MlCameraUpdateFactory.newCameraPosition(cameraPosition), if (isLowEnd) 400 else 750)
            onCameraCenterChanged(navTarget)
        }
    }

    // Perbarui penanda kendaraan dan pin tujuan
    LaunchedEffect(mapRef, isStyleLoaded, userLocation, isNavigating, activeRoute, currentStepIndex, effectiveBearing, selectedPlace, resumeEpoch) {
        val map = mapRef ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        // Destination Marker
        val destSource = style.getSource(SOURCE_DEST) as? GeoJsonSource
        val place = selectedPlace
        if (place != null) {
            destSource?.setGeoJson(Feature.fromGeometry(Point.fromLngLat(place.latLng.longitude, place.latLng.latitude)))
        } else {
            destSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        }

        // Vehicle Marker
        val navTarget = if (isNavigating && activeRoute != null) {
            val steps = activeRoute.steps
            val currentStep = steps.getOrNull(currentStepIndex)
            if (userLocation != null) {
                GmsLatLng(userLocation.latitude, userLocation.longitude)
            } else if (currentStep != null && currentStepIndex > 0) {
                currentStep.latLng
            } else {
                activeRoute.points.firstOrNull() ?: GmsLatLng(-6.1754, 106.8272)
            }
        } else if (userLocation != null) {
            GmsLatLng(userLocation.latitude, userLocation.longitude)
        } else null

        val vehicleSource = style.getSource(SOURCE_VEHICLE) as? GeoJsonSource
        val vehicleLayer = style.getLayer(LAYER_VEHICLE) as? SymbolLayer
        val vehicleCircleLayer = style.getLayer(LAYER_VEHICLE_CIRCLE) as? CircleLayer
        if (navTarget != null) {
            vehicleSource?.setGeoJson(Feature.fromGeometry(Point.fromLngLat(navTarget.longitude, navTarget.latitude)))
            if (isNavigating) {
                vehicleCircleLayer?.setProperties(PropertyFactory.circleOpacity(0f))
                vehicleLayer?.setProperties(
                    PropertyFactory.iconImage(ICON_NAV_ARROW),
                    PropertyFactory.iconRotate(effectiveBearing),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                )
            } else {
                vehicleCircleLayer?.setProperties(
                    PropertyFactory.circleOpacity(0.35f),
                    PropertyFactory.circleRadius(12f),
                )
                vehicleLayer?.setProperties(
                    PropertyFactory.iconImage(ICON_LOCATION_DOT),
                    PropertyFactory.iconRotate(0f),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                )
            }
        } else {
            vehicleCircleLayer?.setProperties(PropertyFactory.circleOpacity(0f))
            vehicleSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        }
    }

    // Perbarui garis aktif, segmen macet (kuning/merah), & garis abu-abu redup yang sudah dilewati saat navigasi
    LaunchedEffect(mapRef, isStyleLoaded, availableRoutes, selectedRouteIndex, isNavigating, remainingRoutePoints, passedRoutePoints, trafficSegments) {
        val map = mapRef ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        val activeSource = style.getSource(SOURCE_ACTIVE_ROUTE) as? GeoJsonSource
        val slowSource = style.getSource(SOURCE_TRAFFIC_SLOW) as? GeoJsonSource
        val jamSource = style.getSource(SOURCE_TRAFFIC_JAM) as? GeoJsonSource
        val passedSource = style.getSource(SOURCE_PASSED_ROUTE) as? GeoJsonSource
        val pointsToDraw = if (isNavigating) {
            remainingRoutePoints
        } else {
            availableRoutes.getOrNull(selectedRouteIndex)?.points.orEmpty()
        }

        if (pointsToDraw.size >= 2) {
            val coords = pointsToDraw.map { Point.fromLngLat(it.longitude, it.latitude) }
            activeSource?.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(coords)))
        } else {
            activeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        }

        fun toLineFeatures(segments: List<List<GmsLatLng>>): FeatureCollection {
            val features = segments.mapNotNull { seg ->
                if (seg.size < 2) null
                else Feature.fromGeometry(LineString.fromLngLats(seg.map { Point.fromLngLat(it.longitude, it.latitude) }))
            }
            return FeatureCollection.fromFeatures(features)
        }
        slowSource?.setGeoJson(toLineFeatures(trafficSegments.slowSegments))
        jamSource?.setGeoJson(toLineFeatures(trafficSegments.jamSegments))

        if (isNavigating && passedRoutePoints.size >= 2) {
            val passedCoords = passedRoutePoints.map { Point.fromLngLat(it.longitude, it.latitude) }
            passedSource?.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(passedCoords)))
        } else {
            passedSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        }
    }

    // Perbarui rute alternatif dan zoom out saat pratinjau rute
    LaunchedEffect(mapRef, isStyleLoaded, availableRoutes, selectedRouteIndex, isNavigating) {
        val map = mapRef ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        for (i in 0 until 5) {
            val srcId = "$SOURCE_ALT_ROUTE_PREFIX$i"
            val altSource = style.getSource(srcId) as? GeoJsonSource
            if (!isNavigating && i < availableRoutes.size && i != selectedRouteIndex) {
                val r = availableRoutes[i]
                val coords = r.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                altSource?.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(coords)))
            } else {
                altSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            }
        }

        if (!isNavigating && availableRoutes.isNotEmpty()) {
            applyAutoMapPadding(mapView, isRoutePreview = true) { l, t, r, b ->
                map.setPadding(l, t, r, b)
            }
            val routesKey = availableRoutes.joinToString("|") { r ->
                "${r.durationSeconds}:${r.distanceMeters}:${r.points.size}"
            }
            if (routesKey != lastFramedRoutesKey) {
                try {
                    val boundsBuilder = MlLatLngBounds.Builder()
                    var count = 0
                    availableRoutes.forEach { r ->
                        r.points.forEach { pt ->
                            boundsBuilder.include(MlLatLng(pt.latitude, pt.longitude))
                            count++
                        }
                    }
                    if (count > 0) {
                        val padPx = (28f * mapView.resources.displayMetrics.density).toInt()
                        map.easeCamera(MlCameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), padPx))
                        lastFramedRoutesKey = routesKey
                    }
                } catch (_: Exception) {}
            }
        } else {
            lastFramedRoutesKey = null
            applyAutoMapPadding(mapView, isRoutePreview = false) { l, t, r, b ->
                map.setPadding(l, t, r, b)
            }
        }
    }

    AndroidView(
        factory = {
            mapView.getMapAsync { map ->
                mapRef = map
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.isLogoEnabled = false
                map.uiSettings.isAttributionEnabled = false
                applyAutoMapPadding(mapView, latestIsRoutePreview) { l, t, r, b ->
                    map.setPadding(l, t, r, b)
                }

                val currentLoc = latestUserLocation
                val startPos = if (currentLoc != null) {
                    MlLatLng(currentLoc.latitude, currentLoc.longitude)
                } else {
                    MlLatLng(-6.1754, 106.8272)
                }
                map.addOnCameraMoveStartedListener { reason ->
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                        onUserGesture()
                    }
                }
                map.addOnCameraIdleListener {
                    val target = map.cameraPosition.target
                    if (target != null) {
                        onCameraCenterChanged(GmsLatLng(target.latitude, target.longitude))
                    }
                }
                val initialCamera = MlCameraPosition.Builder()
                    .target(startPos)
                    .zoom(16.5)
                    .bearing(bearing.toDouble())
                    .tilt(if (bearing > 0f) 25.0 else 0.0)
                    .build()
                map.moveCamera(MlCameraUpdateFactory.newCameraPosition(initialCamera))
            }
            mapView
        },
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------
// ENGINE 2: Google Maps Resmi (SDK)
// ---------------------------------------------------------------------------

@Composable
private fun GoogleMapsOfficialEngine(
    hasLocationPermission: Boolean,
    userLocation: GeoLocation?,
    bearing: Float,
    effectiveBearing: Float,
    isNavigating: Boolean,
    selectedPlace: AutoPlaceResult?,
    availableRoutes: List<AutoRouteResult>,
    selectedRouteIndex: Int,
    activeRoute: AutoRouteResult?,
    remainingRoutePoints: List<GmsLatLng>,
    passedRoutePoints: List<GmsLatLng>,
    trafficSegments: TrafficColoredSegments = TrafficColoredSegments(),
    currentStepIndex: Int,
    isTrafficEnabled: Boolean,
    isSatellite: Boolean,
    isDark: Boolean,
    onCameraCenterChanged: (GmsLatLng) -> Unit,
    onSelectRoute: (Int) -> Unit,
    onSwitchToMapLibre: () -> Unit,
    recenterTrigger: Long = 0L,
    zoomEvent: Pair<Long, Float>? = null,
    isCameraFollowingUser: Boolean = true,
    onUserGesture: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var routePolylines by remember { mutableStateOf<List<GmsPolyline>>(emptyList()) }
    var trafficOverlayPolylines by remember { mutableStateOf<List<GmsPolyline>>(emptyList()) }
    var lastDrawnTrafficSegments by remember { mutableStateOf<TrafficColoredSegments?>(null) }
    var passedRoutePolyline by remember { mutableStateOf<GmsPolyline?>(null) }
    var destinationMarker by remember { mutableStateOf<GmsMarker?>(null) }
    var routeCalloutMarkers by remember { mutableStateOf<List<GmsMarker>>(emptyList()) }
    var userNavMarker by remember { mutableStateOf<GmsMarker?>(null) }
    var resumeEpoch by remember { mutableStateOf(0L) }
    var lastMarkerResumeEpoch by remember { mutableStateOf(-1L) }
    val latestUserLocation by rememberUpdatedState(userLocation)
    val isRoutePreview = !isNavigating && availableRoutes.isNotEmpty()
    val latestIsRoutePreview by rememberUpdatedState(isRoutePreview)
    var lastFramedRoutesKey by remember { mutableStateOf<String?>(null) }

    val gmsStatus = remember {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
    }
    val isGmsAvailable = gmsStatus == ConnectionResult.SUCCESS

    val manifestApiKey = remember {
        try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    context.packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(
                    context.packageName,
                    PackageManager.GET_META_DATA,
                )
            }
            appInfo.metaData?.getString("com.google.android.geo.API_KEY")?.trim()
        } catch (_: Exception) {
            null
        }
    }

    LaunchedEffect(isGmsAvailable, manifestApiKey) {
        if (!isGmsAvailable) {
            AppLogger.e("GoogleMapsSDK", "Google Play Services tidak tersedia / status error: kode $gmsStatus")
        } else if (manifestApiKey.isNullOrBlank()) {
            AppLogger.e(
                "GoogleMapsSDK",
                "API Key di AndroidManifest.xml KOSONG. Google Maps SDK tidak dapat memuat tiles dari Google Play Services jika key hanya dimasukkan di Pengaturan aplikasi! Gunakan engine 'MapLibre (Google Tiles)' di Pengaturan."
            )
        } else {
            AppLogger.i("GoogleMapsSDK", "Google Play Services siap & API Key ditemukan di AndroidManifest (${manifestApiKey.take(6)}...).")
        }
    }

    // Tangani perubahan Lalu Lintas (Traffic), Satelit (Layers), dan Dark Mode secara real-time
    LaunchedEffect(googleMap, isTrafficEnabled, isSatellite, isDark) {
        val map = googleMap ?: return@LaunchedEffect
        map.isTrafficEnabled = isTrafficEnabled
        map.mapType = if (isSatellite) GoogleMap.MAP_TYPE_HYBRID else GoogleMap.MAP_TYPE_NORMAL
        if (isDark && !isSatellite) {
            applyGoogleMapDarkStyle(map)
        } else if (!isDark && !isSatellite) {
            map.setMapStyle(null)
        }
        AppLogger.i("GoogleMapsSDK", "GoogleMap state diperbarui (traffic=$isTrafficEnabled, satellite=$isSatellite, dark=$isDark)")
    }

    val mapView = remember {
        GmsMapView(context).apply {
            onCreate(null)
        }
    }

    // Re-center kamera secara manual saat tombol MyLocation diklik atau mulai navigasi
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger == 0L) return@LaunchedEffect
        val map = googleMap ?: return@LaunchedEffect
        val loc = userLocation ?: return@LaunchedEffect
        applyAutoMapPadding(mapView, latestIsRoutePreview) { l, t, r, b ->
            map.setPadding(l, t, r, b)
        }
        val latLng = GmsLatLng(loc.latitude, loc.longitude)
        val targetZoom = if (isNavigating) 18.5f else 17.0f
        val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
        val targetTilt = if (isLowEnd) 0f else if (isNavigating) 55f else (if (bearing > 0f) 25f else 0f)
        val targetBearing = if (isNavigating) effectiveBearing else bearing
        val cameraPosition = GmsCameraPosition.Builder()
            .target(latLng)
            .zoom(targetZoom)
            .bearing(targetBearing)
            .tilt(targetTilt)
            .build()
        map.animateCamera(GmsCameraUpdateFactory.newCameraPosition(cameraPosition), 600, null)
        onCameraCenterChanged(latLng)
        AppLogger.i("GoogleMapsSDK", "Re-center ke lokasi pengguna: (${loc.latitude}, ${loc.longitude})")
    }

    // Saat baru masuk mode navigasi, langsung terapkan padding navigasi dan zoom dekat seperti tombol Pusatkan
    LaunchedEffect(googleMap, isNavigating) {
        if (!isNavigating) return@LaunchedEffect
        val map = googleMap ?: return@LaunchedEffect
        applyAutoMapPadding(mapView, isRoutePreview = false) { l, t, r, b ->
            map.setPadding(l, t, r, b)
        }
        val loc = latestUserLocation ?: return@LaunchedEffect
        val latLng = GmsLatLng(loc.latitude, loc.longitude)
        val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
        val targetTilt = if (isLowEnd) 0f else 55f
        val cameraPosition = GmsCameraPosition.Builder()
            .target(latLng)
            .zoom(18.5f)
            .bearing(effectiveBearing)
            .tilt(targetTilt)
            .build()
        map.animateCamera(GmsCameraUpdateFactory.newCameraPosition(cameraPosition), 600, null)
        onCameraCenterChanged(latLng)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START   -> mapView.onStart()
                Lifecycle.Event.ON_RESUME  -> {
                    mapView.onResume()
                    resumeEpoch++
                }
                Lifecycle.Event.ON_PAUSE   -> mapView.onPause()
                Lifecycle.Event.ON_STOP    -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    // Tangani status izin lokasi secara reaktif + rebind MyLocation layer setelah headunit bangun dari sleep.
    // Saat navigasi aktif, matikan titik biru bawaan GMS agar tidak muncul ganda di samping panah snap-to-road.
    LaunchedEffect(googleMap, hasLocationPermission, isNavigating, resumeEpoch) {
        val map = googleMap ?: return@LaunchedEffect
        if (hasLocationPermission) {
            runCatching {
                if (isNavigating) {
                    map.isMyLocationEnabled = false
                } else {
                    if (resumeEpoch > 0L) {
                        map.isMyLocationEnabled = false
                    }
                    map.isMyLocationEnabled = true
                }
            }
        }
    }

    var lastCameraBearing by remember { mutableStateOf(0f) }
    var lastCameraLatLng by remember { mutableStateOf<GmsLatLng?>(null) }
    var lastMarkerWasNavigating by remember { mutableStateOf<Boolean?>(null) }
    val cachedNavArrowBitmap = remember(context) { createNavArrowBitmap(context) }
    val cachedLocationDotBitmap = remember(context) { createLocationDotBitmap(context) }

    // Kamera & penanda lokasi mengikuti lokasi & rute pada Google Maps SDK
    LaunchedEffect(googleMap, userLocation, isNavigating, activeRoute, currentStepIndex, bearing, effectiveBearing, isCameraFollowingUser, resumeEpoch) {
        val map = googleMap ?: return@LaunchedEffect

        val navTarget = if (isNavigating && activeRoute != null) {
            val steps = activeRoute.steps
            val currentStep = steps.getOrNull(currentStepIndex)
            if (userLocation != null) {
                GmsLatLng(userLocation.latitude, userLocation.longitude)
            } else if (currentStep != null && currentStepIndex > 0) {
                currentStep.latLng
            } else {
                activeRoute.points.firstOrNull() ?: GmsLatLng(-6.1754, 106.8272)
            }
        } else if (userLocation != null) {
            GmsLatLng(userLocation.latitude, userLocation.longitude)
        } else null

        if (isCameraFollowingUser) {
            if (!isNavigating && activeRoute == null) {
                val loc = userLocation
                if (loc != null) {
                    val movedMeters = lastCameraLatLng?.let {
                        distanceMetersBetween(it.latitude, it.longitude, loc.latitude, loc.longitude)
                    } ?: Double.MAX_VALUE
                    val angleDiff = kotlin.math.abs(((bearing - lastCameraBearing + 540f) % 360f) - 180f)
                    if (movedMeters >= 3.0 || angleDiff >= 6.0f) {
                        val targetBearing = if (angleDiff >= 6.0f) bearing else lastCameraBearing
                        lastCameraBearing = targetBearing
                        val latLng = GmsLatLng(loc.latitude, loc.longitude)
                        lastCameraLatLng = latLng
                        val currentZoom = map.cameraPosition.zoom.coerceIn(10f, 18.5f)
                        val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
                        val cameraPosition = GmsCameraPosition.Builder()
                            .target(latLng)
                            .zoom(currentZoom)
                            .bearing(targetBearing)
                            .tilt(if (!isLowEnd && targetBearing > 0f) 25f else 0f)
                            .build()
                        map.animateCamera(GmsCameraUpdateFactory.newCameraPosition(cameraPosition), if (isLowEnd) 400 else 750, null)
                        onCameraCenterChanged(latLng)
                    }
                }
            } else if (isNavigating && activeRoute != null && navTarget != null) {
                val movedMeters = lastCameraLatLng?.let {
                    distanceMetersBetween(it.latitude, it.longitude, navTarget.latitude, navTarget.longitude)
                } ?: Double.MAX_VALUE
                val angleDiff = kotlin.math.abs(((effectiveBearing - lastCameraBearing + 540f) % 360f) - 180f)
                if (movedMeters >= 2.5 || angleDiff >= 4.0f) {
                    lastCameraBearing = effectiveBearing
                    lastCameraLatLng = navTarget
                    val isLowEnd = me.kyrozyn.carside.core.DevicePerf.isLowEndDevice(context)
                    val navZoom = map.cameraPosition.zoom.coerceIn(16.0f, 19.0f)
                    val cameraPosition = GmsCameraPosition.Builder()
                        .target(navTarget)
                        .zoom(navZoom)
                        .bearing(effectiveBearing)
                        .tilt(if (isLowEnd) 20f else 55f)
                        .build()
                    map.animateCamera(GmsCameraUpdateFactory.newCameraPosition(cameraPosition), if (isLowEnd) 400 else 750, null)
                    onCameraCenterChanged(navTarget)
                }
            }
        }

        // Tampilkan / perbarui marker posisi pengguna (panah saat navigasi, titik biru saat standby/awal masuk).
        // Bitmap di-cache agar tidak terjadi alokasi ulang & kedip tiap detik.
        if (navTarget != null) {
            val rot = if (isNavigating) effectiveBearing else 0f
            val needsRecreate = lastMarkerResumeEpoch != resumeEpoch
            if (needsRecreate) {
                userNavMarker?.remove()
                userNavMarker = null
                lastMarkerResumeEpoch = resumeEpoch
                lastMarkerWasNavigating = null
            }
            val existing = userNavMarker
            if (existing == null) {
                val iconDesc = BitmapDescriptorFactory.fromBitmap(
                    if (isNavigating) cachedNavArrowBitmap else cachedLocationDotBitmap,
                )
                lastMarkerWasNavigating = isNavigating
                userNavMarker = map.addMarker(
                    GmsMarkerOptions()
                        .position(navTarget)
                        .icon(iconDesc)
                        .rotation(rot)
                        .flat(true)
                        .anchor(0.5f, 0.5f)
                        .zIndex(10f),
                )
            } else {
                existing.position = navTarget
                if (lastMarkerWasNavigating != isNavigating) {
                    existing.setIcon(
                        BitmapDescriptorFactory.fromBitmap(
                            if (isNavigating) cachedNavArrowBitmap else cachedLocationDotBitmap,
                        ),
                    )
                    lastMarkerWasNavigating = isNavigating
                }
                existing.rotation = rot
                existing.isVisible = true
            }
        } else {
            userNavMarker?.remove()
            userNavMarker = null
            lastMarkerWasNavigating = null
        }
    }

    fun redrawTrafficOverlays(map: GoogleMap, segments: TrafficColoredSegments) {
        trafficOverlayPolylines.forEach { it.remove() }
        val overlays = mutableListOf<GmsPolyline>()
        segments.slowSegments.forEach { segPts ->
            if (segPts.size >= 2) {
                overlays.add(
                    map.addPolyline(
                        GmsPolylineOptions()
                            .addAll(segPts)
                            .width(10f)
                            .color(AndroidColor.parseColor(COLOR_ROUTE_SLOW))
                            .startCap(GmsRoundCap())
                            .endCap(GmsRoundCap())
                            .jointType(GmsJointType.ROUND)
                            .geodesic(true)
                            .zIndex(3f),
                    ),
                )
            }
        }
        segments.jamSegments.forEach { segPts ->
            if (segPts.size >= 2) {
                overlays.add(
                    map.addPolyline(
                        GmsPolylineOptions()
                            .addAll(segPts)
                            .width(10f)
                            .color(AndroidColor.parseColor(COLOR_ROUTE_JAM))
                            .startCap(GmsRoundCap())
                            .endCap(GmsRoundCap())
                            .jointType(GmsJointType.ROUND)
                            .geodesic(true)
                            .zIndex(4f),
                    ),
                )
            }
        }
        trafficOverlayPolylines = overlays
        lastDrawnTrafficSegments = segments
    }

    // Polylines, Callout Durasi & Destination Marker pada Google Maps SDK (ikut dipulihkan saat resumeEpoch berubah)
    LaunchedEffect(googleMap, availableRoutes, selectedRouteIndex, isNavigating, selectedPlace, resumeEpoch) {
        val map = googleMap ?: return@LaunchedEffect
        routePolylines.forEach { it.remove() }
        routePolylines = emptyList()
        routeCalloutMarkers.forEach { it.remove() }
        routeCalloutMarkers = emptyList()
        trafficOverlayPolylines.forEach { it.remove() }
        trafficOverlayPolylines = emptyList()
        lastDrawnTrafficSegments = null
        passedRoutePolyline?.remove()
        passedRoutePolyline = null
        destinationMarker?.remove()
        destinationMarker = null

        val place = selectedPlace
        if (place != null) {
            destinationMarker = map.addMarker(
                GmsMarkerOptions()
                    .position(place.latLng)
                    .title(place.name),
            )
        }

        if (availableRoutes.isEmpty()) {
            lastFramedRoutesKey = null
            applyAutoMapPadding(mapView, isRoutePreview = false) { l, t, r, b ->
                map.setPadding(l, t, r, b)
            }
            return@LaunchedEffect
        }

        val newPolylines = mutableListOf<GmsPolyline>()
        val newCallouts = mutableListOf<GmsMarker>()
        if (isNavigating) {
            lastFramedRoutesKey = null
            applyAutoMapPadding(mapView, isRoutePreview = false) { l, t, r, b ->
                map.setPadding(l, t, r, b)
            }
            val initialPts = if (remainingRoutePoints.size >= 2) remainingRoutePoints else (activeRoute ?: availableRoutes.getOrNull(selectedRouteIndex))?.points.orEmpty()
            if (initialPts.isEmpty()) return@LaunchedEffect
            val passedOptions = GmsPolylineOptions()
                .addAll(if (passedRoutePoints.size >= 2) passedRoutePoints else emptyList())
                .width(8.5f)
                .color(AndroidColor.parseColor("#8C80868B"))
                .startCap(GmsRoundCap())
                .endCap(GmsRoundCap())
                .jointType(GmsJointType.ROUND)
                .geodesic(true)
                .zIndex(1f)
            passedRoutePolyline = map.addPolyline(passedOptions)

            val polyOptions = GmsPolylineOptions()
                .addAll(initialPts)
                .width(10f)
                .color(AndroidColor.parseColor(COLOR_ROUTE_NORMAL))
                .startCap(GmsRoundCap())
                .endCap(GmsRoundCap())
                .jointType(GmsJointType.ROUND)
                .geodesic(true)
                .zIndex(2f)
            newPolylines.add(map.addPolyline(polyOptions))
            redrawTrafficOverlays(map, trafficSegments)
        } else {
            applyAutoMapPadding(mapView, isRoutePreview = true) { l, t, r, b ->
                map.setPadding(l, t, r, b)
            }

            val anchorFractions = floatArrayOf(0.50f, 0.36f, 0.64f, 0.28f, 0.72f)
            availableRoutes.forEachIndexed { index, route ->
                val isSelected = index == selectedRouteIndex
                val colorHex = if (isSelected) COLOR_ROUTE_NORMAL else "#6C8AA8"
                val width = if (isSelected) 10f else 7f
                val zIndex = if (isSelected) 3f else 1f

                val polyOptions = GmsPolylineOptions()
                    .addAll(route.points)
                    .width(width)
                    .color(AndroidColor.parseColor(colorHex))
                    .startCap(GmsRoundCap())
                    .endCap(GmsRoundCap())
                    .jointType(GmsJointType.ROUND)
                    .geodesic(true)
                    .zIndex(zIndex)
                    .clickable(true)

                newPolylines.add(map.addPolyline(polyOptions))

                if (route.points.size >= 2) {
                    val frac = anchorFractions[index % anchorFractions.size]
                    val midIdx = ((route.points.size - 1) * frac).toInt().coerceIn(0, route.points.lastIndex)
                    val label = route.durationText
                        .replace(" menit", " mnt")
                        .replace(" jam", " j")
                    val calloutBmp = createRouteCalloutBitmap(context, label, isSelected)
                    val marker = map.addMarker(
                        GmsMarkerOptions()
                            .position(route.points[midIdx])
                            .icon(BitmapDescriptorFactory.fromBitmap(calloutBmp))
                            .anchor(0.5f, 1.0f)
                            .zIndex(if (isSelected) 6f else 4f)
                            .flat(false),
                    )
                    if (marker != null) {
                        marker.tag = index
                        newCallouts.add(marker)
                    }
                }
            }
            redrawTrafficOverlays(map, trafficSegments)

            val routesKey = availableRoutes.joinToString("|") { r ->
                "${r.durationSeconds}:${r.distanceMeters}:${r.points.size}"
            }
            if (routesKey != lastFramedRoutesKey) {
                try {
                    val boundsBuilder = GmsLatLngBounds.builder()
                    var count = 0
                    availableRoutes.forEach { r ->
                        r.points.forEach { pt ->
                            boundsBuilder.include(pt)
                            count++
                        }
                    }
                    if (count > 0) {
                        val padPx = (28f * mapView.resources.displayMetrics.density).toInt()
                        map.animateCamera(GmsCameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), padPx))
                        lastFramedRoutesKey = routesKey
                    }
                } catch (_: Exception) {}
            }
        }
        routePolylines = newPolylines
        routeCalloutMarkers = newCallouts
    }

    // Perbarui garis biru (sisa rute), overlay macet (kuning/merah), & garis abu-abu redup secara real-time pada Google Maps SDK
    LaunchedEffect(googleMap, isNavigating, remainingRoutePoints, passedRoutePoints, trafficSegments, routePolylines, passedRoutePolyline) {
        val map = googleMap ?: return@LaunchedEffect
        if (isNavigating && routePolylines.isNotEmpty()) {
            routePolylines.firstOrNull()?.points = if (remainingRoutePoints.size >= 2) remainingRoutePoints else emptyList()
            passedRoutePolyline?.points = if (passedRoutePoints.size >= 2) passedRoutePoints else emptyList()
            if (trafficSegments != lastDrawnTrafficSegments) {
                redrawTrafficOverlays(map, trafficSegments)
            }
        }
    }

    // Zoom manual dari tombol + / - Coolwalk
    LaunchedEffect(zoomEvent) {
        val ev = zoomEvent ?: return@LaunchedEffect
        val map = googleMap ?: return@LaunchedEffect
        val update = if (ev.second > 0f) GmsCameraUpdateFactory.zoomIn() else GmsCameraUpdateFactory.zoomOut()
        map.animateCamera(update, 300, null)
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                mapView.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    applyAutoMapPadding(v, latestIsRoutePreview) { l, t, r, b ->
                        googleMap?.setPadding(l, t, r, b)
                    }
                }
                mapView.getMapAsync { map ->
                    googleMap = map
                    AppLogger.i("GoogleMapsSDK", "GoogleMap instance berhasil siap (onMapReady)")
                    map.uiSettings.isCompassEnabled = false
                    map.uiSettings.isMapToolbarEnabled = false
                    map.uiSettings.isMyLocationButtonEnabled = false
                    map.isTrafficEnabled = isTrafficEnabled
                    map.mapType = if (isSatellite) GoogleMap.MAP_TYPE_HYBRID else GoogleMap.MAP_TYPE_NORMAL

                    map.setOnCameraMoveStartedListener { reason ->
                        if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                            onUserGesture()
                        }
                    }
                    map.setOnCameraIdleListener {
                        val target = map.cameraPosition.target
                        target?.let { onCameraCenterChanged(it) }
                    }

                    applyAutoMapPadding(mapView, latestIsRoutePreview) { l, t, r, b ->
                        map.setPadding(l, t, r, b)
                    }

                    if (hasLocationPermission) {
                        try {
                            map.isMyLocationEnabled = true
                        } catch (_: SecurityException) {}
                    }

                    map.setOnPolylineClickListener { clickedPolyline ->
                        val clickedIdx = routePolylines.indexOf(clickedPolyline)
                        if (clickedIdx >= 0) {
                            onSelectRoute(clickedIdx)
                        }
                    }

                    map.setOnMarkerClickListener { marker ->
                        val routeIdx = marker.tag as? Int
                        if (routeIdx != null) {
                            onSelectRoute(routeIdx)
                            true
                        } else {
                            false
                        }
                    }

                    if (isDark) {
                        applyGoogleMapDarkStyle(map)
                    }

                    val currentLoc = latestUserLocation
                    val startPos = if (currentLoc != null) {
                        GmsLatLng(currentLoc.latitude, currentLoc.longitude)
                    } else {
                        GmsLatLng(-6.1754, 106.8272)
                    }
                    val initialCamera = GmsCameraPosition.Builder()
                        .target(startPos)
                        .zoom(16.5f)
                        .bearing(bearing)
                        .tilt(if (bearing > 0f) 25f else 0f)
                        .build()
                    map.moveCamera(GmsCameraUpdateFactory.newCameraPosition(initialCamera))

                    if (currentLoc != null && userNavMarker == null) {
                        val iconBmp = createLocationDotBitmap(context)
                        val iconDesc = BitmapDescriptorFactory.fromBitmap(iconBmp)
                        userNavMarker = map.addMarker(
                            GmsMarkerOptions()
                                .position(startPos)
                                .icon(iconDesc)
                                .flat(true)
                                .anchor(0.5f, 0.5f)
                                .zIndex(10f),
                        )
                    }
                }
                mapView
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// ---------------------------------------------------------------------------
// Helpers & Bitmaps
// ---------------------------------------------------------------------------

private fun getStyleJson(isDark: Boolean, isSatellite: Boolean, isTraffic: Boolean): String {
    return when {
        isSatellite -> if (isTraffic) GOOGLE_HYBRID_TRAFFIC_STYLE_JSON else GOOGLE_HYBRID_NO_TRAFFIC_STYLE_JSON
        isDark -> if (isTraffic) GOOGLE_DARK_TRAFFIC_STYLE_JSON else GOOGLE_DARK_NO_TRAFFIC_STYLE_JSON
        isTraffic -> GOOGLE_TRAFFIC_STYLE_JSON
        else -> GOOGLE_NO_TRAFFIC_STYLE_JSON
    }
}

private fun setupMapLibreStyleLayers(style: MlStyle, context: Context, userLocation: GeoLocation? = null) {
    style.addImage(ICON_NAV_ARROW, createNavArrowBitmap(context))
    style.addImage(ICON_LOCATION_DOT, createLocationDotBitmap(context))
    style.addImage(ICON_DEST_PIN, createDestinationPinBitmap(context))

    for (i in 0 until 5) {
        val srcId = "$SOURCE_ALT_ROUTE_PREFIX$i"
        val layerId = "$LAYER_ALT_ROUTE_PREFIX$i"
        if (style.getSource(srcId) == null) {
            style.addSource(GeoJsonSource(srcId))
        }
        if (style.getLayer(layerId) == null) {
            val layer = LineLayer(layerId, srcId).withProperties(
                PropertyFactory.lineColor(AndroidColor.parseColor("#6C8AA8")),
                PropertyFactory.lineWidth(4.0f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
            style.addLayer(layer)
        }
    }

    if (style.getSource(SOURCE_PASSED_ROUTE) == null) {
        style.addSource(GeoJsonSource(SOURCE_PASSED_ROUTE))
    }
    if (style.getLayer(LAYER_PASSED_ROUTE) == null) {
        val layer = LineLayer(LAYER_PASSED_ROUTE, SOURCE_PASSED_ROUTE).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor("#80868B")),
            PropertyFactory.lineOpacity(0.55f),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
        style.addLayer(layer)
    }

    if (style.getSource(SOURCE_ACTIVE_ROUTE) == null) {
        style.addSource(GeoJsonSource(SOURCE_ACTIVE_ROUTE))
    }
    if (style.getLayer(LAYER_ACTIVE_ROUTE) == null) {
        val layer = LineLayer(LAYER_ACTIVE_ROUTE, SOURCE_ACTIVE_ROUTE).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor(COLOR_ROUTE_NORMAL)),
            PropertyFactory.lineWidth(6.0f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
        style.addLayer(layer)
    }

    if (style.getSource(SOURCE_TRAFFIC_SLOW) == null) {
        style.addSource(GeoJsonSource(SOURCE_TRAFFIC_SLOW))
    }
    if (style.getLayer(LAYER_TRAFFIC_SLOW) == null) {
        val layer = LineLayer(LAYER_TRAFFIC_SLOW, SOURCE_TRAFFIC_SLOW).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor(COLOR_ROUTE_SLOW)),
            PropertyFactory.lineWidth(6.0f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
        style.addLayer(layer)
    }

    if (style.getSource(SOURCE_TRAFFIC_JAM) == null) {
        style.addSource(GeoJsonSource(SOURCE_TRAFFIC_JAM))
    }
    if (style.getLayer(LAYER_TRAFFIC_JAM) == null) {
        val layer = LineLayer(LAYER_TRAFFIC_JAM, SOURCE_TRAFFIC_JAM).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor(COLOR_ROUTE_JAM)),
            PropertyFactory.lineWidth(6.0f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
        style.addLayer(layer)
    }

    if (style.getSource(SOURCE_DEST) == null) {
        style.addSource(GeoJsonSource(SOURCE_DEST))
    }
    if (style.getLayer(LAYER_DEST) == null) {
        val layer = SymbolLayer(LAYER_DEST, SOURCE_DEST).withProperties(
            PropertyFactory.iconImage(ICON_DEST_PIN),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconOptional(false),
        )
        style.addLayer(layer)
    }

    if (style.getSource(SOURCE_VEHICLE) == null) {
        val src = GeoJsonSource(SOURCE_VEHICLE)
        if (userLocation != null) {
            src.setGeoJson(Feature.fromGeometry(Point.fromLngLat(userLocation.longitude, userLocation.latitude)))
        }
        style.addSource(src)
    } else if (userLocation != null) {
        (style.getSource(SOURCE_VEHICLE) as? GeoJsonSource)?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(userLocation.longitude, userLocation.latitude))
        )
    }

    if (style.getLayer(LAYER_VEHICLE_CIRCLE) == null) {
        val circleLayer = CircleLayer(LAYER_VEHICLE_CIRCLE, SOURCE_VEHICLE).withProperties(
            PropertyFactory.circleColor("#1A73E8"),
            PropertyFactory.circleRadius(10f),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleOpacity(0.35f),
            PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
        )
        style.addLayer(circleLayer)
    }

    if (style.getLayer(LAYER_VEHICLE) == null) {
        val layer = SymbolLayer(LAYER_VEHICLE, SOURCE_VEHICLE).withProperties(
            PropertyFactory.iconImage(ICON_LOCATION_DOT),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconOptional(false),
            PropertyFactory.iconKeepUpright(false),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
            PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
        )
        style.addLayer(layer)
    }
}

private fun applyGoogleMapDarkStyle(map: GoogleMap) {
    val darkJson = """
    [
      { "elementType": "geometry", "stylers": [{ "color": "#18222d" }] },
      { "elementType": "labels.text.stroke", "stylers": [{ "color": "#18222d" }] },
      { "elementType": "labels.text.fill", "stylers": [{ "color": "#8c9ba5" }] },
      { "featureType": "administrative.locality", "elementType": "labels.text.fill", "stylers": [{ "color": "#c4d1db" }] },
      { "featureType": "poi", "elementType": "labels.text.fill", "stylers": [{ "color": "#8c9ba5" }] },
      { "featureType": "poi.park", "elementType": "geometry", "stylers": [{ "color": "#1a2c30" }] },
      { "featureType": "poi.park", "elementType": "labels.text.fill", "stylers": [{ "color": "#5b8c74" }] },
      { "featureType": "road", "elementType": "geometry", "stylers": [{ "color": "#283747" }] },
      { "featureType": "road", "elementType": "geometry.stroke", "stylers": [{ "color": "#1e2a36" }] },
      { "featureType": "road", "elementType": "labels.text.fill", "stylers": [{ "color": "#94a3b8" }] },
      { "featureType": "road.highway", "elementType": "geometry", "stylers": [{ "color": "#33475b" }] },
      { "featureType": "road.highway", "elementType": "geometry.stroke", "stylers": [{ "color": "#202e3b" }] },
      { "featureType": "road.highway", "elementType": "labels.text.fill", "stylers": [{ "color": "#cbd5e1" }] },
      { "featureType": "transit", "elementType": "geometry", "stylers": [{ "color": "#223243" }] },
      { "featureType": "transit.station", "elementType": "labels.text.fill", "stylers": [{ "color": "#94a3b8" }] },
      { "featureType": "water", "elementType": "geometry", "stylers": [{ "color": "#101923" }] },
      { "featureType": "water", "elementType": "labels.text.fill", "stylers": [{ "color": "#516375" }] },
      { "featureType": "water", "elementType": "labels.text.stroke", "stylers": [{ "color": "#101923" }] }
    ]
    """.trimIndent()
    try {
        map.setMapStyle(GmsMapStyleOptions(darkJson))
    } catch (_: Exception) {}
}

@Composable
private fun QuickCategoryChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFF13171F).copy(alpha = 0.88f),
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingControlIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    val containerColor = if (isActive) {
        Color(0xFF132E38).copy(alpha = 0.95f)
    } else {
        Color(0xFF0E1117).copy(alpha = 0.90f)
    }
    val contentColor = if (isActive) {
        Color(0xFF18E0FF)
    } else {
        Color.White.copy(alpha = 0.92f)
    }

    Surface(
        modifier = Modifier.size(42.dp),
        shape = CircleShape,
        color = containerColor,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) Color(0xFF18E0FF).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
        ),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ManeuverIcon(maneuver: String?, instruction: String? = null, modifier: Modifier = Modifier) {
    val m = maneuver?.lowercase()?.replace('_', '-') ?: ""
    val inst = instruction?.lowercase() ?: ""
    val icon = when {
        m.contains("uturn-right") -> Icons.Default.UTurnRight
        m.contains("uturn") || m.contains("u-turn") || inst.contains("putar balik") -> Icons.Default.UTurnLeft
        m.contains("roundabout-right") -> Icons.Default.RoundaboutRight
        m.contains("roundabout") || inst.contains("bundaran") -> Icons.Default.RoundaboutLeft
        m.contains("sharp-left") || inst.contains("tajam ke kiri") -> Icons.Default.TurnSharpLeft
        m.contains("sharp-right") || inst.contains("tajam ke kanan") -> Icons.Default.TurnSharpRight
        m.contains("slight-left") || m.contains("keep-left") || m.contains("fork-left") || m.contains("ramp-left") -> Icons.Default.TurnSlightLeft
        m.contains("slight-right") || m.contains("keep-right") || m.contains("fork-right") || m.contains("ramp-right") -> Icons.Default.TurnSlightRight
        m.contains("left") || inst.contains("belok kiri") || inst.contains("ambil kiri") || inst.contains("ke kiri") -> Icons.Default.TurnLeft
        m.contains("right") || inst.contains("belok kanan") || inst.contains("ambil kanan") || inst.contains("ke kanan") -> Icons.Default.TurnRight
        else -> Icons.Default.Straight
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = modifier,
    )
}

private fun createNavArrowBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val sizePx = (44 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val center = sizePx / 2f
    val strokeWidth = 2.5f * density
    val radius = center - strokeWidth

    val paintCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1A73E8")
        style = Paint.Style.FILL
    }
    val paintBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
    }
    canvas.drawCircle(center, center, radius, paintCircle)
    canvas.drawCircle(center, center, radius, paintBorder)

    val paintArrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val path = Path().apply {
        val top = center - radius * 0.62f
        val bottom = center + radius * 0.50f
        val left = center - radius * 0.50f
        val right = center + radius * 0.50f
        val indent = center + radius * 0.22f

        moveTo(center, top)
        lineTo(right, bottom)
        lineTo(center, indent)
        lineTo(left, bottom)
        close()
    }
    canvas.drawPath(path, paintArrow)

    return bitmap
}

private fun applyAutoMapPadding(
    view: android.view.View,
    isRoutePreview: Boolean,
    apply: (left: Int, top: Int, right: Int, bottom: Int) -> Unit,
) {
    val h = view.height
    val w = view.width
    if (h <= 0 || w <= 0) return
    val d = view.resources.displayMetrics.density
    if (isRoutePreview) {
        // Panel rute berada di sisi kiri (286dp + padding 12dp); kartu kanan, top bar, dan toolbar disembunyikan.
        val leftPadding = (302f * d).toInt().coerceAtMost((w * 0.44f).toInt())
        val topPadding = (28f * d).toInt()
        val rightPadding = (32f * d).toInt()
        val bottomPadding = (28f * d).toInt()
        apply(leftPadding, topPadding, rightPadding, bottomPadding)
    } else {
        val rightPadding = (310f * d).toInt().coerceAtMost((w * 0.36f).toInt())
        val topPadding = (h * 0.44f).toInt()
        apply(0, topPadding, rightPadding, 0)
    }
}

private fun createRouteCalloutBitmap(
    context: Context,
    label: String,
    isSelected: Boolean,
): Bitmap {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) AndroidColor.WHITE else AndroidColor.parseColor("#E2E8F0")
        textSize = 12f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val textWidth = textPaint.measureText(label)
    val padH = 9f * density
    val padV = 5f * density
    val pointerH = 5f * density
    val borderStroke = 1.2f * density
    val fontMetrics = textPaint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent

    val pillW = textWidth + padH * 2f
    val pillH = textHeight + padV * 2f
    val totalW = (pillW + borderStroke * 2f).toInt().coerceAtLeast(1)
    val totalH = (pillH + pointerH + borderStroke * 2f).toInt().coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val rect = RectF(
        borderStroke,
        borderStroke,
        borderStroke + pillW,
        borderStroke + pillH,
    )
    val radius = pillH / 2f

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (isSelected) {
            AndroidColor.parseColor(COLOR_ROUTE_NORMAL)
        } else {
            AndroidColor.parseColor("#18212E")
        }
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderStroke
        color = if (isSelected) {
            AndroidColor.parseColor("#7CC0FF")
        } else {
            AndroidColor.parseColor("#64748B")
        }
    }

    canvas.drawRoundRect(rect, radius, radius, bgPaint)
    canvas.drawRoundRect(rect, radius, radius, strokePaint)

    val cx = totalW / 2f
    val pointerTopY = borderStroke + pillH - 1f
    val pointerPath = Path().apply {
        moveTo(cx - pointerH * 0.9f, pointerTopY)
        lineTo(cx + pointerH * 0.9f, pointerTopY)
        lineTo(cx, pointerTopY + pointerH)
        close()
    }
    canvas.drawPath(pointerPath, bgPaint)

    val textY = rect.centerY() - (fontMetrics.ascent + fontMetrics.descent) / 2f
    canvas.drawText(label, cx, textY, textPaint)
    return bitmap
}

private fun createLocationDotBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val sizePx = (32 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f
    val radius = center * 0.72f
    val haloRadius = center * 0.95f

    val paintHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#334285F4")
        style = Paint.Style.FILL
    }
    val paintWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val paintBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1A73E8")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, haloRadius, paintHalo)
    canvas.drawCircle(center, center, radius, paintWhite)
    canvas.drawCircle(center, center, radius * 0.70f, paintBlue)
    return bitmap
}

private fun createDestinationPinBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val widthPx = (30 * density).toInt()
    val heightPx = (40 * density).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paintRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#EA4335")
        style = Paint.Style.FILL
    }
    val paintWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }

    val r = widthPx / 2f
    canvas.drawCircle(r, r, r - 2f, paintRed)
    val path = Path().apply {
        moveTo(2f, r)
        lineTo(widthPx - 2f, r)
        lineTo(r, heightPx.toFloat())
        close()
    }
    canvas.drawPath(path, paintRed)
    canvas.drawCircle(r, r, r * 0.45f, paintWhite)

    return bitmap
}

private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
    val rLat1 = Math.toRadians(lat1)
    val rLon1 = Math.toRadians(lon1)
    val rLat2 = Math.toRadians(lat2)
    val rLon2 = Math.toRadians(lon2)
    val dLon = rLon2 - rLon1
    val y = Math.sin(dLon) * Math.cos(rLat2)
    val x = Math.cos(rLat1) * Math.sin(rLat2) - Math.sin(rLat1) * Math.cos(rLat2) * Math.cos(dLon)
    val brng = Math.toDegrees(Math.atan2(y, x)).toFloat()
    return (brng + 360f) % 360f
}

private fun calculateInitialRouteBearing(points: List<GmsLatLng>): Float {
    if (points.size < 2) return 0f
    val start = points[0]
    for (i in 1 until points.size) {
        val next = points[i]
        val results = FloatArray(1)
        android.location.Location.distanceBetween(
            start.latitude, start.longitude,
            next.latitude, next.longitude,
            results,
        )
        if (results[0] >= 15f || i == points.lastIndex) {
            return calculateBearing(start.latitude, start.longitude, next.latitude, next.longitude)
        }
    }
    return calculateBearing(points[0].latitude, points[0].longitude, points[1].latitude, points[1].longitude)
}

private data class RouteProgressSnapshot(
    val remainingPoints: List<GmsLatLng>,
    val passedPoints: List<GmsLatLng>,
    val segmentIndex: Int,
    val stepIndex: Int,
    val distanceToManeuverMeters: Double,
    val remainingDistanceMeters: Double,
    val remainingDurationSeconds: Long,
    val offRouteDistanceMeters: Double,
    val segmentBearing: Float,
)

private fun computeRouteProgress(
    route: AutoRouteResult,
    userLocation: GeoLocation?,
    currentStepIndex: Int,
    passedPointIndex: Int,
): RouteProgressSnapshot {
    val points = route.points
    val steps = route.steps
    if (points.size < 2) {
        return RouteProgressSnapshot(
            remainingPoints = points,
            passedPoints = emptyList(),
            segmentIndex = 0,
            stepIndex = currentStepIndex,
            distanceToManeuverMeters = steps.getOrNull(currentStepIndex)?.distanceMeters?.toDouble() ?: 0.0,
            remainingDistanceMeters = route.distanceMeters.toDouble(),
            remainingDurationSeconds = route.durationSeconds,
            offRouteDistanceMeters = 0.0,
            segmentBearing = 0f,
        )
    }

    // Jika tidak ada sinyal GPS (misal simulasi manual tombol panah step), potong berdasarkan step saat ini
    if (userLocation == null) {
        val safeStepIdx = if (steps.isNotEmpty()) currentStepIndex.coerceIn(0, steps.lastIndex) else 0
        val startPtIdx = steps.getOrNull(safeStepIdx)?.startPointIndex?.coerceIn(0, points.lastIndex) ?: 0
        val remPts = points.subList(startPtIdx, points.size)
        val passedPts = if (startPtIdx > 0) points.subList(0, startPtIdx + 1) else emptyList()
        val stepDist = steps.getOrNull(safeStepIdx)?.distanceMeters?.toDouble() ?: polylineLengthMeters(remPts)
        val remDist = if (steps.isNotEmpty()) {
            (safeStepIdx..steps.lastIndex).sumOf { steps[it].distanceMeters }.toDouble()
        } else polylineLengthMeters(remPts)
        val remDur = if (steps.isNotEmpty()) {
            (safeStepIdx..steps.lastIndex).sumOf { steps[it].durationSeconds }
        } else route.durationSeconds
        return RouteProgressSnapshot(
            remainingPoints = remPts,
            passedPoints = passedPts,
            segmentIndex = startPtIdx,
            stepIndex = safeStepIdx,
            distanceToManeuverMeters = stepDist,
            remainingDistanceMeters = remDist,
            remainingDurationSeconds = remDur,
            offRouteDistanceMeters = 0.0,
            segmentBearing = calculateInitialRouteBearing(remPts),
        )
    }

    val uLat = userLocation.latitude
    val uLng = userLocation.longitude
    val startSearchIdx = passedPointIndex.coerceIn(0, points.lastIndex - 1)
    val localEndIdx = (startSearchIdx + 25).coerceAtMost(points.lastIndex - 1)
    val windowEndIdx = (startSearchIdx + 120).coerceAtMost(points.lastIndex - 1)

    var bestIdx = startSearchIdx
    var bestProjLat = points[startSearchIdx].latitude
    var bestProjLng = points[startSearchIdx].longitude
    var bestDist = Double.MAX_VALUE

    fun findClosestInRange(range: IntRange, onCandidate: (idx: Int, projLat: Double, projLng: Double, dist: Double) -> Unit) {
        val cosLat = kotlin.math.cos(Math.toRadians(uLat)).coerceAtLeast(0.01)
        for (i in range) {
            val a = points[i]
            val b = points[i + 1]
            val dx = (b.longitude - a.longitude) * cosLat
            val dy = b.latitude - a.latitude
            val lenSq = dx * dx + dy * dy
            val t = if (lenSq > 1e-12) {
                (((uLng - a.longitude) * cosLat * dx + (uLat - a.latitude) * dy) / lenSq).coerceIn(0.0, 1.0)
            } else 0.0
            val projLat = a.latitude + t * (b.latitude - a.latitude)
            val projLng = a.longitude + t * (b.longitude - a.longitude)
            val d = distanceMetersBetween(uLat, uLng, projLat, projLng)
            onCandidate(i, projLat, projLng, d)
        }
    }

    // Cari dulu pada jendela pendek di depan kendaraan agar tidak melompat ke jalur balik pada U-turn rapat
    findClosestInRange(startSearchIdx..localEndIdx) { i, projLat, projLng, d ->
        if (d < bestDist) {
            bestDist = d
            bestIdx = i
            bestProjLat = projLat
            bestProjLng = projLng
        }
    }
    if (bestDist > 35.0 && localEndIdx < windowEndIdx) {
        findClosestInRange((localEndIdx + 1)..windowEndIdx) { i, projLat, projLng, d ->
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
                bestProjLat = projLat
                bestProjLng = projLng
            }
        }
    }
    // Hanya terima lompatan jauh ke depan jika kendaraan benar-benar kembali menempel di jalur (< 35m),
    // supaya saat keluar jalur tidak salah menempel ke segmen jauh yang menahan auto-reroute.
    if (bestDist > 50.0 && windowEndIdx < points.lastIndex - 1) {
        var farBestIdx = bestIdx
        var farProjLat = bestProjLat
        var farProjLng = bestProjLng
        var farBestDist = Double.MAX_VALUE
        findClosestInRange((windowEndIdx + 1) until points.lastIndex) { i, projLat, projLng, d ->
            if (d < farBestDist) {
                farBestDist = d
                farBestIdx = i
                farProjLat = projLat
                farProjLng = projLng
            }
        }
        if (farBestDist < 35.0) {
            bestDist = farBestDist
            bestIdx = farBestIdx
            bestProjLat = farProjLat
            bestProjLng = farProjLng
        }
    }

    val projectedLatLng = GmsLatLng(bestProjLat, bestProjLng)
    val passedPoints = buildList(bestIdx + 2) {
        for (k in 0..bestIdx) {
            add(points[k])
        }
        add(projectedLatLng)
    }
    val remainingPoints = buildList(points.size - bestIdx) {
        add(projectedLatLng)
        for (k in (bestIdx + 1) until points.size) {
            add(points[k])
        }
    }

    // Tentukan step aktif berdasarkan posisi titik pada polyline
    var activeStepIdx = if (steps.isNotEmpty()) {
        val found = steps.indexOfFirst { bestIdx < it.endPointIndex }
        if (found >= 0) found else steps.lastIndex
    } else 0

    // Jika sudah sangat dekat (< 18 m) dengan titik belok ujung step saat ini, majukan ke step berikutnya
    if (steps.isNotEmpty() && activeStepIdx < steps.lastIndex) {
        val stepEnd = steps[activeStepIdx].endLatLng
        val distToTurn = distanceMetersBetween(uLat, uLng, stepEnd.latitude, stepEnd.longitude)
        if (distToTurn < 18.0) {
            activeStepIdx++
        }
    }

    // Hitung sisa jarak menuju belokan berikutnya (ujung dari step aktif saat ini)
    val stepEndPtIdx = steps.getOrNull(activeStepIdx)?.endPointIndex?.coerceIn(bestIdx + 1, points.lastIndex)
        ?: points.lastIndex
    var distToManeuver = distanceMetersBetween(
        projectedLatLng.latitude,
        projectedLatLng.longitude,
        points[bestIdx + 1].latitude,
        points[bestIdx + 1].longitude,
    )
    for (k in (bestIdx + 1) until stepEndPtIdx) {
        distToManeuver += distanceMetersBetween(
            points[k].latitude,
            points[k].longitude,
            points[k + 1].latitude,
            points[k + 1].longitude,
        )
    }

    val remainingDist = polylineLengthMeters(remainingPoints)
    val remainingDur = if (steps.isNotEmpty()) {
        val curStep = steps[activeStepIdx]
        val curFraction = if (curStep.distanceMeters > 0L) {
            (distToManeuver / curStep.distanceMeters.toDouble()).coerceIn(0.0, 1.0)
        } else 0.0
        val curRemSec = (curStep.durationSeconds * curFraction).toLong()
        val nextSec = ((activeStepIdx + 1)..steps.lastIndex).sumOf { steps[it].durationSeconds }
        (curRemSec + nextSec).coerceAtLeast(0L)
    } else if (route.distanceMeters > 0L) {
        ((remainingDist / route.distanceMeters.toDouble()).coerceIn(0.0, 1.0) * route.durationSeconds).toLong()
    } else {
        route.durationSeconds
    }

    val segBearing = calculateInitialRouteBearing(remainingPoints)

    return RouteProgressSnapshot(
        remainingPoints = remainingPoints,
        passedPoints = passedPoints,
        segmentIndex = bestIdx,
        stepIndex = activeStepIdx,
        distanceToManeuverMeters = distToManeuver,
        remainingDistanceMeters = remainingDist,
        remainingDurationSeconds = remainingDur,
        offRouteDistanceMeters = bestDist,
        segmentBearing = segBearing,
    )
}

private fun distanceMetersBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val results = FloatArray(1)
    android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, results)
    return results[0].toDouble()
}

private fun polylineLengthMeters(points: List<GmsLatLng>): Double {
    if (points.size < 2) return 0.0
    var total = 0.0
    for (i in 0 until points.lastIndex) {
        total += distanceMetersBetween(
            points[i].latitude,
            points[i].longitude,
            points[i + 1].latitude,
            points[i + 1].longitude,
        )
    }
    return total
}

private fun formatDistanceMeters(meters: Double): String {
    val m = meters.coerceAtLeast(0.0)
    return when {
        m < 1000.0 -> {
            val rounded = if (m >= 50.0) ((m / 10.0).toInt() * 10) else m.toInt()
            "$rounded m"
        }
        m < 10_000.0 -> String.format( java.util.Locale("id", "ID"), "%.1f km", m / 1000.0)
        else -> "${(m / 1000.0).toInt()} km"
    }
}

private fun formatDurationSeconds(seconds: Long): String {
    val sec = seconds.coerceAtLeast(0L)
    val totalMinutes = ((sec + 30L) / 60L).coerceAtLeast(1L)
    return if (totalMinutes < 60L) {
        "$totalMinutes mnt"
    } else {
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        if (mins > 0L) "$hours j $mins mnt" else "$hours j"
    }
}

private data class TrafficColoredSegments(
    val slowSegments: List<List<GmsLatLng>> = emptyList(),
    val jamSegments: List<List<GmsLatLng>> = emptyList(),
)

private fun extractTrafficSegments(
    route: AutoRouteResult?,
    isNavigating: Boolean,
    routeProgress: RouteProgressSnapshot?,
): TrafficColoredSegments {
    if (route == null || route.points.size < 2 || route.trafficIntervals.isEmpty()) {
        return TrafficColoredSegments()
    }
    val pts = route.points
    val slowList = mutableListOf<List<GmsLatLng>>()
    val jamList = mutableListOf<List<GmsLatLng>>()
    val segIdx = if (isNavigating && routeProgress != null) routeProgress.segmentIndex else -1
    val projectedStart = if (isNavigating && routeProgress != null) routeProgress.remainingPoints.firstOrNull() else null

    for (interval in route.trafficIntervals) {
        if (interval.speed == RouteTrafficSpeed.NORMAL) continue
        val start = interval.startPointIndex.coerceIn(0, pts.lastIndex)
        val end = interval.endPointIndex.coerceIn(0, pts.lastIndex)
        if (end <= start) continue

        val segmentPoints: List<GmsLatLng> = if (segIdx >= 0) {
            if (end <= segIdx) continue
            if (start <= segIdx) {
                buildList(end - segIdx + 1) {
                    if (projectedStart != null) add(projectedStart)
                    for (k in (segIdx + 1)..end) {
                        add(pts[k])
                    }
                }
            } else {
                pts.subList(start, end + 1)
            }
        } else {
            pts.subList(start, end + 1)
        }

        if (segmentPoints.size >= 2) {
            when (interval.speed) {
                RouteTrafficSpeed.SLOW -> slowList.add(segmentPoints)
                RouteTrafficSpeed.TRAFFIC_JAM -> jamList.add(segmentPoints)
                RouteTrafficSpeed.NORMAL -> Unit
            }
        }
    }
    return TrafficColoredSegments(slowSegments = slowList, jamSegments = jamList)
}
