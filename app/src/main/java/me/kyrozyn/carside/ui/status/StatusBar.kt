package me.kyrozyn.carside.ui.status

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import me.kyrozyn.carside.domain.model.CompassHeading
import me.kyrozyn.carside.media.IncomingMessageHint
import me.kyrozyn.carside.ui.dashboard.WeatherUi

private val CompassColor = Color(0xFFFFB300)
private val SpeedAccent = Color(0xFF4DD0E1)
private val RailBackground = Color(0xFF0A0C10)
private val CardDarkBackground = Color(0xFF101319)
private val PillPrimaryTint = Color(0xFFC6D6FF)
private val PillDarkTint = Color(0xFF232730)

private const val SPEED_KMH_HIGHLIGHT = 90f

/**
 * Dock vertikal sisi kiri bergaya Android Auto Coolwalk:
 * Jam lokal di atas, shortcut aplikasi berbentuk lingkaran di tengah, serta Pengaturan & App Drawer di bawah.
 */
@Composable
fun CoolwalkNavigationRail(
    clockText: String,
    shortcuts: List<String?>,
    onShortcutClick: (Int) -> Unit,
    onShortcutLongPress: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(68.dp)
            .fillMaxHeight(),
        color = RailBackground,
        shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Bagian atas: status dot & jam
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4ADE80)),
                    )
                    Text(
                        text = "GPS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
                Text(
                    text = clockText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                )
            }

            // Bagian tengah: shortcut aplikasi berbentuk lingkaran (tekan lama untuk ganti)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(4) { index ->
                    RailShortcutIcon(
                        packageName = shortcuts.getOrNull(index),
                        onClick = { onShortcutClick(index) },
                        onLongClick = { onShortcutLongPress(index) },
                    )
                }
            }

            // Bagian bawah: Pengaturan & App Drawer (9-dot grid ala Coolwalk)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                ) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    IconButton(onClick = onOpenAppDrawer) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Semua Aplikasi",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun RailShortcutIcon(
    packageName: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val appIcon = remember(packageName) {
        if (packageName.isNullOrBlank()) return@remember null
        val pkg = packageName.substringBefore("/")
        runCatching {
            context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
        }.getOrNull()
    }

    Surface(
        shape = CircleShape,
        color = if (appIcon != null) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.10f),
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = "Pilih aplikasi shortcut",
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Kartu kanan atas bergaya Android Auto Coolwalk:
 * - Jika ada notifikasi pesan masuk -> tampilkan kartu pesan (nama pengirim, pratinjau, badge jumlah, tombol buka & tutup).
 * - Jika tidak ada pesan -> tampilkan Info Berkendara (Kecepatan GPS, Cuaca, Kompas, serta tombol cepat Garage / Radio / Lirik).
 */
@Composable
fun CoolwalkTopRightCard(
    incomingMessage: IncomingMessageHint?,
    gpsSpeedMps: Float?,
    compass: CompassHeading,
    weather: WeatherUi,
    hasLyrics: Boolean,
    onOpenMessageApp: (String) -> Unit,
    onDismissMessage: () -> Unit,
    onWeatherClick: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenInternetRadio: () -> Unit,
    onOpenLyricsFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardDarkBackground.copy(alpha = 0.94f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    ) {
        AnimatedContent(
            targetState = incomingMessage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "topRightCardContent",
        ) { msg ->
            if (msg != null) {
                IncomingMessageCardContent(
                    message = msg,
                    onOpen = { onOpenMessageApp(msg.packageName) },
                    onDismiss = onDismissMessage,
                )
            } else {
                DrivingInfoCardContent(
                    gpsSpeedMps = gpsSpeedMps,
                    compass = compass,
                    weather = weather,
                    hasLyrics = hasLyrics,
                    onWeatherClick = onWeatherClick,
                    onOpenGarage = onOpenGarage,
                    onOpenInternetRadio = onOpenInternetRadio,
                    onOpenLyricsFullscreen = onOpenLyricsFullscreen,
                )
            }
        }
    }
}

@Composable
private fun IncomingMessageCardContent(
    message: IncomingMessageHint,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appIcon = remember(message.packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(message.packageName).toBitmap(96, 96).asImageBitmap()
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Message,
                        contentDescription = null,
                        tint = PillPrimaryTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message.sender,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = message.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (message.count > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(PillPrimaryTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = message.count.coerceAtMost(99).toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A1428),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpen),
                shape = RoundedCornerShape(50),
                color = PillPrimaryTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Buka pesan",
                        tint = Color(0xFF0A1428),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(50),
                color = PillDarkTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup notifikasi",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrivingInfoCardContent(
    gpsSpeedMps: Float?,
    compass: CompassHeading,
    weather: WeatherUi,
    hasLyrics: Boolean,
    onWeatherClick: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenInternetRadio: () -> Unit,
    onOpenLyricsFullscreen: () -> Unit,
) {
    val kmh = gpsSpeedMps?.let { it * 3.6f }
    val overLimit = kmh != null && kmh > SPEED_KMH_HIGHLIGHT
    val speedColor = if (overLimit) Color(0xFFFF5252) else Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Baris atas: Kecepatan GPS + Cuaca (klik cuaca untuk detail)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Kecepatan
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (kmh != null) "${kmh.toInt()}" else "0",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = speedColor,
                    lineHeight = 30.sp,
                )
                Text(
                    text = "km/h",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (overLimit) Color(0xFFFF8A80) else SpeedAccent,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            // Cuaca
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onWeatherClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val (emoji, tempText, descText) = when (weather) {
                    WeatherUi.Idle -> Triple("🌤️", "—", "Cuaca")
                    WeatherUi.Loading -> Triple("⏳", "…", "Memuat")
                    is WeatherUi.Ready -> Triple(
                        weatherEmoji(weather.summary.weatherCode),
                        "${weather.summary.temperatureCelsius.toInt()}°C",
                        weather.summary.description,
                    )
                    is WeatherUi.Error -> Triple("☁️", "—", "Offline")
                }
                Text(text = emoji, fontSize = 22.sp)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = tempText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = descText,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Baris bawah: Pill kompas + tombol cepat Garage / Radio / Lirik
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(50),
                color = PillDarkTint,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Explore,
                        contentDescription = null,
                        tint = CompassColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${compass.cardinal} • ${compass.degrees.toInt()}°",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }

            if (hasLyrics) {
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenLyricsFullscreen),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Lirik lagu",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenGarage),
                shape = CircleShape,
                color = PillDarkTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocalGasStation,
                        contentDescription = "Garage",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenInternetRadio),
                shape = CircleShape,
                color = PillDarkTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Podcasts,
                        contentDescription = "Radio Internet",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun weatherEmoji(code: Int): String = when (code) {
    0            -> "☀️"
    1            -> "🌤️"
    2            -> "⛅"
    3            -> "☁️"
    45, 48       -> "🌫️"
    51, 53, 55   -> "🌦️"
    56, 57       -> "🌧️"
    61, 63, 65   -> "🌧️"
    66, 67       -> "🌨️"
    71, 73, 75   -> "❄️"
    77           -> "🌨️"
    80, 81, 82   -> "🌦️"
    85, 86       -> "🌨️"
    95           -> "⛈️"
    96, 99       -> "⛈️"
    else         -> "🌡️"
}
