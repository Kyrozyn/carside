package me.kyrozyn.carside.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import me.kyrozyn.carside.domain.model.CompassHeading
import me.kyrozyn.carside.domain.model.TripTrackerPhase
import me.kyrozyn.carside.domain.model.TripTrackerState

private val OfflineSurfaceBase = Color(0xFF0E131B)
private val OfflineCardSurface = Color(0xFF131A24)
private val OfflineAccentCyan = Color(0xFF2CE8FF)
private val OfflineWarningAmber = Color(0xFFFFB74D)
private val OfflineSpeedAlertRed = Color(0xFFFF5252)
private val OfflineMutedText = Color(0xFF9AA7B8)
private val OfflineHairlineBorder = Color.White.copy(alpha = 0.10f)

private const val SPEED_GAUGE_MAX_KMH = 160f
private const val SPEED_ALERT_THRESHOLD_KMH = 90f

/**
 * Cockpit ringkas yang menggantikan peta saat perangkat offline.
 * Menampilkan speedometer besar, kompas, info trip aktif, cuaca terakhir yang tersimpan,
 * dan tombol untuk tetap menampilkan peta bila pengguna menginginkannya.
 */
@Composable
fun OfflineDashboardPane(
    gpsSpeedMps: Float?,
    compass: CompassHeading,
    activeTrip: TripTrackerState,
    weather: WeatherUi,
    onWeatherClick: () -> Unit,
    onShowMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rawSpeedKmh = (gpsSpeedMps?.coerceAtLeast(0f) ?: 0f) * 3.6f
    val speedKmh = rawSpeedKmh.roundToInt()
    val isSpeedAlert = rawSpeedKmh > SPEED_ALERT_THRESHOLD_KMH
    val accentColor = if (isSpeedAlert) OfflineSpeedAlertRed else OfflineAccentCyan

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(OfflineSurfaceBase),
    ) {
        val compact = maxHeight < 430.dp
        val outerPadding = if (compact) 12.dp else 18.dp
        val gaugeSize = minOf(
            maxHeight * (if (compact) 0.56f else 0.54f),
            maxWidth * 0.44f,
        ).coerceIn(136.dp, 252.dp)

        // Latar radial halus mengikuti warna aksen dashboard
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isSpeedAlert) 0.16f else 0.11f),
                            OfflineSurfaceBase.copy(alpha = 0f),
                        ),
                        center = Offset(constraints.maxWidth * 0.5f, constraints.maxHeight * 0.46f),
                        radius = (maxOf(constraints.maxWidth, constraints.maxHeight) * 0.62f).coerceAtLeast(1f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // ── BARIS ATAS: Badge Offline + Cuaca Terakhir ─────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OfflineWarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, OfflineWarningAmber.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 10.dp else 12.dp,
                            vertical = if (compact) 5.dp else 6.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WifiOff,
                            contentDescription = "Offline",
                            tint = OfflineWarningAmber,
                            modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                        )
                        Text(
                            text = "Mode Offline",
                            color = OfflineWarningAmber,
                            fontSize = if (compact) 11.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                OfflineWeatherPill(
                    weather = weather,
                    compact = compact,
                    onClick = onWeatherClick,
                )
            }

            // ── TENGAH: Speedometer Besar + Kompas ────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                OfflineSpeedGauge(
                    speedKmh = speedKmh,
                    rawSpeedKmh = rawSpeedKmh,
                    accentColor = accentColor,
                    isSpeedAlert = isSpeedAlert,
                    gaugeSize = gaugeSize,
                    compact = compact,
                )

                Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, OfflineHairlineBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 10.dp else 14.dp,
                            vertical = if (compact) 4.dp else 6.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = "Kompas",
                            tint = OfflineAccentCyan,
                            modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                        )
                        Text(
                            text = "${compass.cardinal} • ${compass.degrees.roundToInt()}°",
                            color = Color.White,
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // ── BAWAH: Info Trip Aktif + Tombol Tampilkan Peta ────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OfflineTripSummaryCard(
                    activeTrip = activeTrip,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )

                Button(
                    onClick = onShowMap,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OfflineAccentCyan,
                        contentColor = Color(0xFF061318),
                    ),
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 14.dp else 18.dp,
                        vertical = if (compact) 10.dp else 14.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tampilkan Peta",
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineSpeedGauge(
    speedKmh: Int,
    rawSpeedKmh: Float,
    accentColor: Color,
    isSpeedAlert: Boolean,
    gaugeSize: Dp,
    compact: Boolean,
) {
    val targetFraction = (rawSpeedKmh / SPEED_GAUGE_MAX_KMH).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "offlineSpeedArc",
    )

    val speedTextSize = (gaugeSize.value * 0.30f).coerceIn(38f, 76f).sp

    Box(
        modifier = Modifier.size(gaugeSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (size.minDimension * 0.068f).coerceIn(8f, 18f)
            val inset = strokePx / 2f + 4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val startAngle = 145f
            val sweepTotal = 250f

            // Track dasar arc
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Tick mark halus di sepanjang arc
            val center = Offset(size.width / 2f, size.height / 2f)
            val tickOuterR = arcSize.width / 2f - strokePx * 0.85f
            val tickInnerR = tickOuterR - strokePx * 0.55f
            val tickCount = 8
            for (i in 0..tickCount) {
                val angleDeg = startAngle + (sweepTotal * i / tickCount)
                val angleRad = angleDeg * (PI / 180.0)
                val p1 = Offset(
                    center.x + (cos(angleRad) * tickInnerR).toFloat(),
                    center.y + (sin(angleRad) * tickInnerR).toFloat(),
                )
                val p2 = Offset(
                    center.x + (cos(angleRad) * tickOuterR).toFloat(),
                    center.y + (sin(angleRad) * tickOuterR).toFloat(),
                )
                drawLine(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.24f else 0.12f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 2 == 0) 2.5f else 1.5f,
                    cap = StrokeCap.Round,
                )
            }

            // Arc aktif kecepatan
            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentColor.copy(alpha = 0.65f),
                        0.5f to accentColor,
                        1.0f to accentColor,
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = speedKmh.toString(),
                color = if (isSpeedAlert) OfflineSpeedAlertRed else Color.White,
                fontSize = speedTextSize,
                fontWeight = FontWeight.Bold,
                lineHeight = speedTextSize,
            )
            Text(
                text = "km/h",
                color = OfflineMutedText,
                fontSize = if (compact) 12.sp else 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun OfflineWeatherPill(
    weather: WeatherUi,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = weather is WeatherUi.Ready, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, OfflineHairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (weather) {
                is WeatherUi.Ready -> {
                    Text(
                        text = offlineWeatherEmoji(weather.summary.weatherCode),
                        fontSize = if (compact) 13.sp else 14.sp,
                    )
                    Text(
                        text = "${weather.summary.temperatureCelsius.roundToInt()}°C",
                        color = Color.White,
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        text = weather.summary.description,
                        color = OfflineMutedText,
                        fontSize = if (compact) 11.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                else -> {
                    Text(
                        text = "Cuaca tidak tersedia",
                        color = OfflineMutedText,
                        fontSize = if (compact) 11.sp else 12.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineTripSummaryCard(
    activeTrip: TripTrackerState,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val statusLabel: String
    val statusColor: Color
    when (activeTrip.phase) {
        TripTrackerPhase.Active -> {
            statusLabel = "Merekam trip"
            statusColor = Color(0xFF4ADE80)
        }
        TripTrackerPhase.Cooldown -> {
            statusLabel = "Jeda macet"
            statusColor = OfflineWarningAmber
        }
        TripTrackerPhase.Arming -> {
            statusLabel = "Menyiapkan trip"
            statusColor = OfflineAccentCyan
        }
        TripTrackerPhase.Idle -> {
            statusLabel = "Siap berkendara"
            statusColor = OfflineMutedText
        }
    }

    val distanceText = formatTripDistance(activeTrip.currentDistanceMeters)
    val durationText = formatTripDuration(activeTrip.currentDurationSeconds)
    val maxSpeedText = activeTrip.maxSpeedMps
        ?.let { "${(it * 3.6f).roundToInt()} km/h" }
        ?: "—"

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OfflineCardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, OfflineHairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 10.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Text(
                    text = statusLabel,
                    color = statusColor,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OfflineTripStat(label = "Jarak", value = distanceText, compact = compact)
                OfflineTripStat(label = "Durasi", value = durationText, compact = compact)
                OfflineTripStat(label = "Kec. Maks", value = maxSpeedText, compact = compact)
            }
        }
    }
}

@Composable
private fun OfflineTripStat(
    label: String,
    value: String,
    compact: Boolean,
) {
    Column {
        Text(
            text = label,
            color = OfflineMutedText,
            fontSize = if (compact) 10.sp else 11.sp,
            maxLines = 1,
        )
        Text(
            text = value,
            color = Color.White,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private fun formatTripDistance(meters: Double): String {
    val safeMeters = meters.coerceAtLeast(0.0)
    return if (safeMeters >= 1_000.0) {
        String.format(Locale.US, "%.1f km", safeMeters / 1_000.0)
    } else {
        "${safeMeters.roundToInt()} m"
    }
}

private fun formatTripDuration(seconds: Long): String {
    val safeSec = seconds.coerceAtLeast(0L)
    val hours = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d", hours, mins)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

private fun offlineWeatherEmoji(code: Int): String = when (code) {
    0 -> "☀️"
    1 -> "🌤️"
    2 -> "⛅"
    3 -> "☁️"
    45, 48 -> "🌫️"
    51, 53, 55 -> "🌦️"
    56, 57, 61, 63, 65 -> "🌧️"
    66, 67, 77, 85, 86 -> "🌨️"
    71, 73, 75 -> "❄️"
    80, 81, 82 -> "🌦️"
    95, 96, 99 -> "⛈️"
    else -> "🌡️"
}
