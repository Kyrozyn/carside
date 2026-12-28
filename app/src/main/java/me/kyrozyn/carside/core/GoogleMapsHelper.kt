package me.kyrozyn.carside.core

import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import com.google.android.gms.maps.model.LatLng
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.kyrozyn.carside.core.geo.haversineMeters
import me.kyrozyn.carside.domain.model.GeoLocation
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class AutoPlaceResult(
    val name: String,
    val address: String,
    val latLng: LatLng,
)

enum class RouteTrafficSpeed {
    NORMAL,
    SLOW,
    TRAFFIC_JAM,
}

data class RouteTrafficInterval(
    val startPointIndex: Int,
    val endPointIndex: Int,
    val speed: RouteTrafficSpeed,
)

data class AutoRouteStep(
    val instruction: String,
    val distanceText: String,
    val maneuver: String?,
    val latLng: LatLng,
    val endLatLng: LatLng = latLng,
    val distanceMeters: Long = 0L,
    val durationSeconds: Long = 0L,
    val startPointIndex: Int = 0,
    val endPointIndex: Int = 0,
)

data class AutoRouteResult(
    val points: List<LatLng>,
    val distanceText: String,
    val distanceMeters: Long,
    val durationText: String,
    val durationSeconds: Long,
    val staticDurationSeconds: Long = durationSeconds,
    val startAddress: String,
    val endAddress: String,
    val summary: String = "",
    val steps: List<AutoRouteStep>,
    val trafficIntervals: List<RouteTrafficInterval> = emptyList(),
)

object GoogleMapsHelper {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedApiKey: String? = null

    @Volatile
    private var routesApiDisabledForKey: String? = null

    /**
     * Membaca API Key dari AndroidManifest (ditambahkan saat build / GitHub Actions).
     */
    fun getApiKey(context: Context): String? {
        val cached = cachedApiKey
        if (!cached.isNullOrBlank()) return cached
        return try {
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
            val key = appInfo.metaData?.getString("com.google.android.geo.API_KEY")?.trim()?.ifEmpty { null }
            cachedApiKey = key
            key
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Inisialisasi awal GoogleMapsHelper pada saat aplikasi dimulai.
     */
    fun init(context: Context) {
        val key = getApiKey(context)
        if (!key.isNullOrBlank()) {
            AppLogger.i("GoogleMaps", "API Key AndroidManifest terdeteksi: ${key.take(6)}...")
        } else {
            AppLogger.i("GoogleMaps", "API Key AndroidManifest belum terisi (kosong).")
        }
    }

    /**
     * Menyimpan API Key ke memory jika diberikan secara dinamis.
     */
    fun applyApiKey(context: Context, apiKey: String?) {
        if (!apiKey.isNullOrBlank()) {
            cachedApiKey = apiKey.trim()
        }
    }

    /**
     * Mencari tempat/alamat menggunakan Google Places Text Search API.
     * Menggunakan API Key dari AndroidManifest atau parameter, lalu fallback ke Android Geocoder jika kosong.
     */
    suspend fun searchPlaces(
        context: Context,
        query: String,
        location: GeoLocation?,
        apiKey: String? = null,
    ): List<AutoPlaceResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val effectiveKey = apiKey?.ifBlank { null } ?: getApiKey(context)
        AppLogger.i("PlacesSearch", "Mencari alamat: '$query' (API Key: ${if (effectiveKey.isNullOrBlank()) "Kosong" else "Ada"})")

        if (!effectiveKey.isNullOrBlank()) {
            val fromApi = searchPlacesWithGoogleApi(query, location, effectiveKey)
            if (fromApi.isNotEmpty()) return@withContext fromApi
        }

        // Fallback: Geocoder bawaan Android
        searchWithGeocoderFallback(context, query)
    }

    private fun searchPlacesWithGoogleApi(
        query: String,
        location: GeoLocation?,
        apiKey: String,
    ): List<AutoPlaceResult> {
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val urlBuilder = StringBuilder(
            "https://maps.googleapis.com/maps/api/place/textsearch/json?query=$encodedQuery&language=id&key=$apiKey",
        )
        if (location != null) {
            urlBuilder.append("&location=${location.latitude},${location.longitude}&radius=50000")
        }

        val request = Request.Builder().url(urlBuilder.toString()).build()
        return try {
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                AppLogger.w("PlacesSearch", "Google Places API gagal: HTTP ${response.code} $body")
                return emptyList()
            }
            val json = JSONObject(body)
            val status = json.optString("status", "")
            if (status != "OK" && status != "ZERO_RESULTS") {
                AppLogger.e("PlacesSearch", "Google Places API status=$status, pesan: ${json.optString("error_message")}")
            }
            val resultsArr = json.optJSONArray("results") ?: return emptyList()

            val list = mutableListOf<AutoPlaceResult>()
            for (i in 0 until resultsArr.length()) {
                val item = resultsArr.optJSONObject(i) ?: continue
                val name = item.optString("name", "Tempat")
                val formattedAddress = item.optString("formatted_address", "")
                val geometry = item.optJSONObject("geometry")
                val locObj = geometry?.optJSONObject("location")
                if (locObj != null) {
                    val lat = locObj.optDouble("lat", 0.0)
                    val lng = locObj.optDouble("lng", 0.0)
                    if (lat != 0.0 && lng != 0.0) {
                        list.add(
                            AutoPlaceResult(
                                name = name,
                                address = formattedAddress.ifBlank { name },
                                latLng = LatLng(lat, lng),
                            ),
                        )
                    }
                }
            }
            AppLogger.i("PlacesSearch", "Ditemukan ${list.size} tempat via Google Places API")
            list
        } catch (e: Exception) {
            AppLogger.e("PlacesSearch", "Exception Google Places API: ${e.message}", e)
            emptyList()
        }
    }

    private fun searchWithGeocoderFallback(context: Context, query: String): List<AutoPlaceResult> {
        return try {
            AppLogger.i("PlacesSearch", "Mencari via Android Geocoder bawaan (offline/tanpa key)...")
            val geocoder = Geocoder(context, Locale("id", "ID"))
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocationName(query, 8) ?: emptyList()
            val list = addresses.mapNotNull { addr ->
                val title = addr.featureName ?: addr.thoroughfare ?: query
                val fullAddress = (0..addr.maxAddressLineIndex).joinToString(", ") { addr.getAddressLine(it) }
                AutoPlaceResult(
                    name = title,
                    address = fullAddress.ifBlank { title },
                    latLng = LatLng(addr.latitude, addr.longitude),
                )
            }
            AppLogger.i("PlacesSearch", "Geocoder selesai: ${list.size} hasil")
            list
        } catch (e: Exception) {
            AppLogger.e("PlacesSearch", "Exception Geocoder: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Mengambil rute perjalanan menggunakan Google Routes API v2 (traffic-aware polyline per ruas jalan)
     * dengan fallback otomatis ke Google Directions API lama bila Routes API belum aktif di GCP.
     */
    suspend fun getRoutes(
        origin: LatLng,
        destination: LatLng,
        apiKey: String? = null,
        originHeadingDegrees: Float? = null,
        computeAlternatives: Boolean = true,
    ): List<AutoRouteResult> = withContext(Dispatchers.IO) {
        val effectiveKey = apiKey?.ifBlank { null } ?: cachedApiKey
        if (effectiveKey.isNullOrBlank()) {
            AppLogger.w("Directions", "Tidak dapat meminta rute: Google Maps API Key kosong!")
            return@withContext emptyList()
        }

        if (routesApiDisabledForKey != effectiveKey) {
            val v2Routes = fetchRoutesWithRoutesApiV2(
                origin = origin,
                destination = destination,
                apiKey = effectiveKey,
                originHeadingDegrees = originHeadingDegrees,
                computeAlternatives = computeAlternatives,
            )
            if (v2Routes.isNotEmpty()) {
                return@withContext v2Routes
            }
        }

        fetchRoutesWithLegacyDirections(
            origin = origin,
            destination = destination,
            apiKey = effectiveKey,
            computeAlternatives = computeAlternatives,
        )
    }

    private fun fetchRoutesWithRoutesApiV2(
        origin: LatLng,
        destination: LatLng,
        apiKey: String,
        originHeadingDegrees: Float?,
        computeAlternatives: Boolean,
    ): List<AutoRouteResult> {
        AppLogger.i(
            "RoutesAPI",
            "Meminta rute Routes API v2 dari (${origin.latitude}, ${origin.longitude}) ke (${destination.latitude}, ${destination.longitude})",
        )

        val originLatLng = JSONObject()
            .put("latitude", origin.latitude)
            .put("longitude", origin.longitude)
        val originLocation = JSONObject().put("latLng", originLatLng)
        if (originHeadingDegrees != null && !originHeadingDegrees.isNaN()) {
            val normalizedHeading = (((originHeadingDegrees % 360f) + 360f) % 360f).toInt() % 360
            originLocation.put("heading", normalizedHeading)
        }
        val destLatLng = JSONObject()
            .put("latitude", destination.latitude)
            .put("longitude", destination.longitude)
        val payload = JSONObject()
            .put("origin", JSONObject().put("location", originLocation))
            .put("destination", JSONObject().put("location", JSONObject().put("latLng", destLatLng)))
            .put("travelMode", "DRIVE")
            .put("routingPreference", "TRAFFIC_AWARE_OPTIMAL")
            .put("polylineQuality", "HIGH_QUALITY")
            .put("polylineEncoding", "ENCODED_POLYLINE")
            .put("computeAlternativeRoutes", computeAlternatives)
            .put("extraComputations", JSONArray().put("TRAFFIC_ON_POLYLINE"))
            .put("languageCode", "id")
            .put("units", "METRIC")

        val fieldMask = listOf(
            "routes.description",
            "routes.distanceMeters",
            "routes.duration",
            "routes.staticDuration",
            "routes.polyline.encodedPolyline",
            "routes.travelAdvisory.speedReadingIntervals",
            "routes.localizedValues",
            "routes.legs.distanceMeters",
            "routes.legs.duration",
            "routes.legs.staticDuration",
            "routes.legs.polyline.encodedPolyline",
            "routes.legs.travelAdvisory.speedReadingIntervals",
            "routes.legs.localizedValues",
            "routes.legs.steps.distanceMeters",
            "routes.legs.steps.staticDuration",
            "routes.legs.steps.polyline.encodedPolyline",
            "routes.legs.steps.startLocation",
            "routes.legs.steps.endLocation",
            "routes.legs.steps.navigationInstruction",
            "routes.legs.steps.localizedValues",
        ).joinToString(",")

        val request = Request.Builder()
            .url("https://routes.googleapis.com/directions/v2:computeRoutes")
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Key", apiKey)
            .header("X-Goog-FieldMask", fieldMask)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    if (response.code == 403 && (
                            body.contains("SERVICE_DISABLED", ignoreCase = true) ||
                                body.contains("PERMISSION_DENIED", ignoreCase = true) ||
                                body.contains("API_KEY_SERVICE_BLOCKED", ignoreCase = true)
                            )
                    ) {
                        routesApiDisabledForKey = apiKey
                        AppLogger.w(
                            "RoutesAPI",
                            "Routes API v2 belum aktif di Google Cloud Console (HTTP 403). Fallback ke Directions API. Aktifkan 'Routes API' di GCP untuk warna macet per ruas jalan.",
                        )
                    } else {
                        AppLogger.w("RoutesAPI", "Routes API v2 gagal: HTTP ${response.code} $body")
                    }
                    return emptyList()
                }

                val json = JSONObject(body)
                val routesArr = json.optJSONArray("routes") ?: return emptyList()
                val routeResults = mutableListOf<AutoRouteResult>()

                for (i in 0 until routesArr.length()) {
                    val route = routesArr.optJSONObject(i) ?: continue
                    val legs = route.optJSONArray("legs")
                    val leg = if (legs != null && legs.length() > 0) legs.optJSONObject(0) else null

                    val legEncoded = leg?.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                    val routeEncoded = route.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                    val encodedPoly = legEncoded.ifBlank { routeEncoded }
                    val finalPoints = if (encodedPoly.isNotEmpty()) decodePolyline(encodedPoly) else emptyList()
                    if (finalPoints.size < 2) continue

                    val intervalsArr = leg?.optJSONObject("travelAdvisory")?.optJSONArray("speedReadingIntervals")
                        ?: route.optJSONObject("travelAdvisory")?.optJSONArray("speedReadingIntervals")
                    val trafficIntervals = mutableListOf<RouteTrafficInterval>()
                    if (intervalsArr != null) {
                        for (t in 0 until intervalsArr.length()) {
                            val item = intervalsArr.optJSONObject(t) ?: continue
                            val startIdx = item.optInt("startPolylinePointIndex", 0).coerceIn(0, finalPoints.lastIndex)
                            val endIdx = item.optInt("endPolylinePointIndex", 0).coerceIn(0, finalPoints.lastIndex)
                            if (endIdx <= startIdx) continue
                            val speed = when (item.optString("speed").uppercase(Locale.US)) {
                                "SLOW" -> RouteTrafficSpeed.SLOW
                                "TRAFFIC_JAM" -> RouteTrafficSpeed.TRAFFIC_JAM
                                else -> RouteTrafficSpeed.NORMAL
                            }
                            trafficIntervals.add(
                                RouteTrafficInterval(
                                    startPointIndex = startIdx,
                                    endPointIndex = endIdx,
                                    speed = speed,
                                ),
                            )
                        }
                    }

                    val distanceMeters = leg?.optLong("distanceMeters", route.optLong("distanceMeters", 0L))
                        ?: route.optLong("distanceMeters", 0L)
                    val durationRaw = leg?.optString("duration").orEmpty().ifBlank { route.optString("duration") }
                    val durationSeconds = parseProtoDurationSeconds(durationRaw)
                    val staticDurationRaw = leg?.optString("staticDuration").orEmpty().ifBlank { route.optString("staticDuration") }
                    val parsedStatic = parseProtoDurationSeconds(staticDurationRaw)
                    val staticDurationSeconds = if (parsedStatic > 0L) parsedStatic else durationSeconds

                    val localized = leg?.optJSONObject("localizedValues") ?: route.optJSONObject("localizedValues")
                    val distanceText = localized?.optJSONObject("distance")?.optString("text").orEmpty()
                        .ifBlank { formatDistanceFallback(distanceMeters) }
                    val durationText = localized?.optJSONObject("duration")?.optString("text").orEmpty()
                        .ifBlank { formatDurationFallback(durationSeconds) }
                    val summary = route.optString("description", "")

                    val rawSteps = mutableListOf<AutoRouteStep>()
                    val stepStaticDurations = mutableListOf<Long>()
                    val stepsArr = leg?.optJSONArray("steps")
                    var cursor = 0
                    if (stepsArr != null) {
                        for (s in 0 until stepsArr.length()) {
                            val stepObj = stepsArr.optJSONObject(s) ?: continue
                            val navInst = stepObj.optJSONObject("navigationInstruction")
                            val rawInstruction = navInst?.optString("instructions").orEmpty()
                            val cleanInstruction = rawInstruction
                                .replace("<[^>]*>".toRegex(), " ")
                                .replace("&nbsp;", " ")
                                .replace("\\s+".toRegex(), " ")
                                .trim()
                            val maneuverRaw = navInst?.optString("maneuver").orEmpty()
                            val maneuver = maneuverRaw.takeIf { it.isNotBlank() && it != "MANEUVER_UNSPECIFIED" }

                            val stepDistMeters = stepObj.optLong("distanceMeters", 0L)
                            val stepStaticSec = parseProtoDurationSeconds(stepObj.optString("staticDuration"))
                            val stepDistText = stepObj.optJSONObject("localizedValues")
                                ?.optJSONObject("distance")
                                ?.optString("text").orEmpty()
                                .ifBlank { formatDistanceFallback(stepDistMeters) }

                            val startLatLngObj = stepObj.optJSONObject("startLocation")?.optJSONObject("latLng")
                            val stepLatLng = if (startLatLngObj != null) {
                                LatLng(startLatLngObj.optDouble("latitude", 0.0), startLatLngObj.optDouble("longitude", 0.0))
                            } else finalPoints[cursor]

                            val endLatLngObj = stepObj.optJSONObject("endLocation")?.optJSONObject("latLng")
                            val stepEndLatLng = if (endLatLngObj != null) {
                                LatLng(endLatLngObj.optDouble("latitude", 0.0), endLatLngObj.optDouble("longitude", 0.0))
                            } else stepLatLng

                            val startPtIdx = cursor
                            val endPtIdx = if (s == stepsArr.length() - 1) {
                                finalPoints.lastIndex
                            } else {
                                val stepPolyEnc = stepObj.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                                val stepPtsSize = if (stepPolyEnc.isNotEmpty()) decodePolyline(stepPolyEnc).size else 0
                                val windowEnd = maxOf(cursor + stepPtsSize + 10, cursor + 30).coerceAtMost(finalPoints.lastIndex)
                                var bestIdx = startPtIdx
                                var bestDist = Double.MAX_VALUE
                                for (k in startPtIdx..windowEnd) {
                                    val pt = finalPoints[k]
                                    val d = haversineMeters(pt.latitude, pt.longitude, stepEndLatLng.latitude, stepEndLatLng.longitude)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = k
                                    }
                                }
                                if (bestDist > 35.0 && windowEnd < finalPoints.lastIndex) {
                                    for (k in (windowEnd + 1)..finalPoints.lastIndex) {
                                        val pt = finalPoints[k]
                                        val d = haversineMeters(pt.latitude, pt.longitude, stepEndLatLng.latitude, stepEndLatLng.longitude)
                                        if (d < bestDist) {
                                            bestDist = d
                                            bestIdx = k
                                            if (bestDist <= 15.0) break
                                        }
                                    }
                                }
                                bestIdx.coerceAtLeast(startPtIdx)
                            }
                            cursor = endPtIdx

                            rawSteps.add(
                                AutoRouteStep(
                                    instruction = cleanInstruction,
                                    distanceText = stepDistText,
                                    maneuver = maneuver,
                                    latLng = stepLatLng,
                                    endLatLng = stepEndLatLng,
                                    distanceMeters = stepDistMeters,
                                    durationSeconds = stepStaticSec,
                                    startPointIndex = startPtIdx,
                                    endPointIndex = endPtIdx,
                                ),
                            )
                            stepStaticDurations.add(stepStaticSec)
                        }
                    }

                    val sumStaticSec = stepStaticDurations.sum()
                    val stepsList = if (sumStaticSec > 0L && durationSeconds > 0L) {
                        rawSteps.mapIndexed { idx, step ->
                            val scaled = ((stepStaticDurations[idx].toDouble() / sumStaticSec.toDouble()) * durationSeconds)
                                .toLong()
                                .coerceAtLeast(1L)
                            step.copy(durationSeconds = scaled)
                        }
                    } else {
                        rawSteps
                    }

                    routeResults.add(
                        AutoRouteResult(
                            points = finalPoints,
                            distanceText = distanceText,
                            distanceMeters = distanceMeters,
                            durationText = durationText,
                            durationSeconds = durationSeconds,
                            staticDurationSeconds = staticDurationSeconds,
                            startAddress = "",
                            endAddress = "",
                            summary = summary,
                            steps = stepsList,
                            trafficIntervals = trafficIntervals,
                        ),
                    )
                }

                AppLogger.i("RoutesAPI", "Berhasil mendapatkan ${routeResults.size} rute via Routes API v2.")
                routeResults
            }
        } catch (e: Exception) {
            AppLogger.w("RoutesAPI", "Exception Routes API v2 (fallback ke Directions API): ${e.message}")
            emptyList()
        }
    }

    private fun fetchRoutesWithLegacyDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String,
        computeAlternatives: Boolean,
    ): List<AutoRouteResult> {
        AppLogger.i("Directions", "Meminta rute navigasi dari (${origin.latitude}, ${origin.longitude}) ke (${destination.latitude}, ${destination.longitude})")

        val url = "https://maps.googleapis.com/maps/api/directions/json" +
            "?origin=${origin.latitude},${origin.longitude}" +
            "&destination=${destination.latitude},${destination.longitude}" +
            "&mode=driving" +
            "&alternatives=$computeAlternatives" +
            "&departure_time=now" +
            "&traffic_model=best_guess" +
            "&language=id" +
            "&key=$apiKey"

        val request = Request.Builder().url(url).build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    AppLogger.e("Directions", "Directions API gagal: HTTP ${response.code} $body")
                    return emptyList()
                }
                val json = JSONObject(body)
                val status = json.optString("status", "")
                if (status != "OK") {
                    AppLogger.e("Directions", "Directions API status=$status, pesan: ${json.optString("error_message")}")
                }

                val routesArr = json.optJSONArray("routes")
                if (routesArr == null || routesArr.length() == 0) return emptyList()

                val routeResults = mutableListOf<AutoRouteResult>()

                for (i in 0 until routesArr.length()) {
                    val route = routesArr.getJSONObject(i)
                    val summary = route.optString("summary", "")
                    val overviewPoly = route.optJSONObject("overview_polyline")?.optString("points").orEmpty()
                    val decodedPoints = decodePolyline(overviewPoly)

                    val legs = route.optJSONArray("legs")
                    if (legs == null || legs.length() == 0) continue
                    val leg = legs.getJSONObject(0)

                    val distanceText = leg.optJSONObject("distance")?.optString("text", "—") ?: "—"
                    val distanceMeters = leg.optJSONObject("distance")?.optLong("value", 0L) ?: 0L
                    val staticDurObj = leg.optJSONObject("duration")
                    val trafficDurObj = leg.optJSONObject("duration_in_traffic")
                    val staticDurationSeconds = staticDurObj?.optLong("value", 0L) ?: 0L
                    val durationText = trafficDurObj?.optString("text")?.takeIf { it.isNotBlank() }
                        ?: staticDurObj?.optString("text", "—")
                        ?: "—"
                    val durationSeconds = trafficDurObj?.optLong("value", 0L)?.takeIf { it > 0L }
                        ?: staticDurationSeconds
                    val trafficRatio = if (staticDurationSeconds > 0L && durationSeconds > 0L) {
                        durationSeconds.toDouble() / staticDurationSeconds.toDouble()
                    } else {
                        1.0
                    }
                    val startAddr = leg.optString("start_address", "")
                    val endAddr = leg.optString("end_address", "")

                    val stepsList = mutableListOf<AutoRouteStep>()
                    val detailedPoints = mutableListOf<LatLng>()
                    val stepsArr = leg.optJSONArray("steps")
                    if (stepsArr != null) {
                        for (s in 0 until stepsArr.length()) {
                            val stepObj = stepsArr.optJSONObject(s) ?: continue
                            val rawInstruction = stepObj.optString("html_instructions", "")
                            val cleanInstruction = rawInstruction
                                .replace("<[^>]*>".toRegex(), " ")
                                .replace("&nbsp;", " ")
                                .replace("\\s+".toRegex(), " ")
                                .trim()
                            val stepDist = stepObj.optJSONObject("distance")?.optString("text", "").orEmpty()
                            val stepDistMeters = stepObj.optJSONObject("distance")?.optLong("value", 0L) ?: 0L
                            val baseStepDurSeconds = stepObj.optJSONObject("duration")?.optLong("value", 0L) ?: 0L
                            val stepDurSeconds = if (trafficDurObj != null && baseStepDurSeconds > 0L) {
                                (baseStepDurSeconds * trafficRatio).toLong().coerceAtLeast(1L)
                            } else {
                                baseStepDurSeconds
                            }
                            val maneuver = stepObj.optString("maneuver").takeIf { it.isNotBlank() }
                            val startLoc = stepObj.optJSONObject("start_location")
                            val stepLatLng = if (startLoc != null) {
                                LatLng(startLoc.optDouble("lat", 0.0), startLoc.optDouble("lng", 0.0))
                            } else LatLng(0.0, 0.0)
                            val endLoc = stepObj.optJSONObject("end_location")
                            val stepEndLatLng = if (endLoc != null) {
                                LatLng(endLoc.optDouble("lat", 0.0), endLoc.optDouble("lng", 0.0))
                            } else stepLatLng

                            val stepPolyEncoded = stepObj.optJSONObject("polyline")?.optString("points").orEmpty()
                            val stepPts = if (stepPolyEncoded.isNotEmpty()) decodePolyline(stepPolyEncoded) else listOf(stepLatLng, stepEndLatLng)
                            val startPtIdx = detailedPoints.size.let { if (it > 0) it - 1 else 0 }
                            if (detailedPoints.isEmpty()) {
                                detailedPoints.addAll(stepPts)
                            } else if (stepPts.isNotEmpty()) {
                                val first = stepPts.first()
                                val last = detailedPoints.last()
                                if (first.latitude == last.latitude && first.longitude == last.longitude) {
                                    detailedPoints.addAll(stepPts.drop(1))
                                } else {
                                    detailedPoints.addAll(stepPts)
                                }
                            }
                            val endPtIdx = (detailedPoints.size - 1).coerceAtLeast(startPtIdx)

                            stepsList.add(
                                AutoRouteStep(
                                    instruction = cleanInstruction,
                                    distanceText = stepDist,
                                    maneuver = maneuver,
                                    latLng = stepLatLng,
                                    endLatLng = stepEndLatLng,
                                    distanceMeters = stepDistMeters,
                                    durationSeconds = stepDurSeconds,
                                    startPointIndex = startPtIdx,
                                    endPointIndex = endPtIdx,
                                ),
                            )
                        }
                    }

                    val finalPoints = if (detailedPoints.size >= 2) detailedPoints else decodedPoints
                    val trafficIntervals = if (finalPoints.size >= 2 && durationSeconds > 0L && staticDurationSeconds > 0L) {
                        when {
                            trafficRatio >= 1.65 -> listOf(
                                RouteTrafficInterval(0, finalPoints.lastIndex, RouteTrafficSpeed.TRAFFIC_JAM),
                            )
                            trafficRatio >= 1.25 -> listOf(
                                RouteTrafficInterval(0, finalPoints.lastIndex, RouteTrafficSpeed.SLOW),
                            )
                            else -> emptyList()
                        }
                    } else {
                        emptyList()
                    }

                    routeResults.add(
                        AutoRouteResult(
                            points = finalPoints,
                            distanceText = distanceText,
                            distanceMeters = distanceMeters,
                            durationText = durationText,
                            durationSeconds = durationSeconds,
                            staticDurationSeconds = if (staticDurationSeconds > 0L) staticDurationSeconds else durationSeconds,
                            startAddress = startAddr,
                            endAddress = endAddr,
                            summary = summary,
                            steps = stepsList,
                            trafficIntervals = trafficIntervals,
                        ),
                    )
                }
                AppLogger.i("Directions", "Berhasil mendapatkan ${routeResults.size} rute.")
                routeResults
            }
        } catch (e: Exception) {
            AppLogger.e("Directions", "Exception Directions API: ${e.message}", e)
            emptyList()
        }
    }

    private fun parseProtoDurationSeconds(raw: String): Long =
        raw.trim().removeSuffix("s").toDoubleOrNull()?.toLong()?.coerceAtLeast(0L) ?: 0L

    private fun formatDistanceFallback(meters: Long): String {
        val m = meters.coerceAtLeast(0L)
        return when {
            m < 1000L -> "$m m"
            m < 10_000L -> String.format(Locale("id", "ID"), "%.1f km", m / 1000.0)
            else -> "${m / 1000L} km"
        }
    }

    private fun formatDurationFallback(seconds: Long): String {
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

    /**
     * Mengambil rute perjalanan utama menggunakan Google Directions API / Routes API v2.
     */
    suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        apiKey: String?,
    ): AutoRouteResult? {
        return getRoutes(origin, destination, apiKey).firstOrNull()
    }

    /**
     * Algoritma dekode Google Polyline format (5-bit encoded).
     */
    fun decodePolyline(encoded: String): List<LatLng> {
        val poly = mutableListOf<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            val p = LatLng(lat.toDouble() / 1E5, lng.toDouble() / 1E5)
            poly.add(p)
        }
        return poly
    }
}
