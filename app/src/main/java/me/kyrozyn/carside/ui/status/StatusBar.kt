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
import androidx.compose.material3.HorizontalDivider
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

private val RailBackground = Color(0xFF080A0E)
private val CardDarkBackground = Color(0xFF13171F)
private val CardBorderColor = Color.White.copy(alpha = 0.11f)
private val PillPrimaryTint = Color(0xFFC6D6FF)
private val PillDarkTint = Color(0xFF202632)

private const val SPEED_KMH_HIGHLIGHT = 90f

/**
 * Dock vertikal sisi kiri sesuai desain preview Carside Coolwalk:
 * Indikator hijau + label Carside & jam bold di atas, 4 shortcut bulat di tengah,
 * serta ikon minimalis Pengaturan & App Drawer di bawah.
 */
@Composable
fun CoolwalkNavigationRail(
    clockText: String,
    shortcuts: List<String?>,
    onShortcutClick: (Int) -> Unit,
    onShortcutLongPress: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    railWidth: androidx.compose.ui.unit.Dp = 70.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight(),
        color = RailBackground,
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxHeight < 420.dp
            val shortcutSize = (maxHeight * 0.10f).coerceIn(32.dp, 44.dp)
            val shortcutGap = if (isCompact) 6.dp else 12.dp
            val verticalPad = if (isCompact) 8.dp else 14.dp
            val clockSp = if (isCompact) 16.sp else 19.sp
            val bottomBtnSize = if (isCompact) 34.dp else 40.dp
            val bottomIconSize = if (isCompact) 20.dp else 24.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = verticalPad, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Bagian atas: dot hijau + Carside + jam bold
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    if (!isCompact) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4ADE80)),
                            )
                            Text(
                                text = "Carside",
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.70f),
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = clockText,
                        fontSize = clockSp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }

                // Bagian tengah: 4 shortcut aplikasi berbentuk lingkaran (ukuran adaptif)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(shortcutGap),
                ) {
                    repeat(4) { index ->
                        RailShortcutIcon(
                            packageName = shortcuts.getOrNull(index),
                            iconSize = shortcutSize,
                            onClick = { onShortcutClick(index) },
                            onLongClick = { onShortcutLongPress(index) },
                        )
                    }
                }

                // Bagian bawah: ikon bersih Pengaturan & App Drawer (9-dot grid)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp),
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(bottomBtnSize),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(bottomIconSize),
                        )
                    }
                    IconButton(
                        onClick = onOpenAppDrawer,
                        modifier = Modifier.size(bottomBtnSize),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Semua Aplikasi",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(bottomIconSize + 2.dp),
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
    iconSize: androidx.compose.ui.unit.Dp = 42.dp,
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
        color = if (appIcon != null) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.10f),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(iconSize)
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
                        .size(iconSize * 0.80f)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = "Pilih aplikasi shortcut",
                    tint = Color.White.copy(alpha = 0.48f),
                    modifier = Modifier.size(iconSize * 0.48f),
                )
            }
        }
    }
}

/**
 * Kartu kanan atas responsif sesuai ukuran layar headunit:
 * - Jika ada notifikasi pesan masuk -> tampilkan kartu pesan.
 * - Jika tidak ada pesan -> tampilkan GPS SPEED, cuaca, kompas, serta tombol Garage & Radio (+ Lirik).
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
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = CardDarkBackground.copy(alpha = 0.91f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, CardBorderColor),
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
                    compact = compact,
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
            .padding(16.dp),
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
    compact: Boolean,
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
            .padding(
                horizontal = if (compact) 12.dp else 15.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        // Baris atas: GPS SPEED besar di kiri + Cuaca & ikon di kanan
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "GPS SPEED",
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (kmh != null) "${kmh.toInt()}" else "0",
                        fontSize = if (compact) 26.sp else 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = speedColor,
                        lineHeight = if (compact) 26.sp else 34.sp,
                    )
                    Text(
                        text = "km/h",
                        fontSize = if (compact) 11.sp else 13.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (overLimit) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.padding(bottom = if (compact) 3.dp else 5.dp),
                    )
                }
            }

            // Cuaca (klik untuk detail)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onWeatherClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val (emoji, tempText, descText) = when (weather) {
                    WeatherUi.Idle -> Triple("☀️", "—", "Cuaca")
                    WeatherUi.Loading -> Triple("⏳", "…", "Memuat")
                    is WeatherUi.Ready -> Triple(
                        weatherEmoji(weather.summary.weatherCode),
                        "${weather.summary.temperatureCelsius.toInt()}°C",
                        weather.summary.description,
                    )
                    is WeatherUi.Error -> Triple("☁️", "—", "Offline")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = tempText,
                        fontSize = if (compact) 15.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = descText,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(text = emoji, fontSize = if (compact) 22.sp else 26.sp)
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        // Baris bawah: Pill kompas di kiri + tombol Garage & Radio (+ Lirik) di kanan
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 30.dp else 34.dp),
                shape = RoundedCornerShape(50),
                color = PillDarkTint,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Explore,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${compass.cardinal} • ${compass.degrees.toInt()}°",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasLyrics) {
                    MiniLabeledAction(
                        icon = Icons.Default.MusicNote,
                        label = "Lirik",
                        tint = Color(0xFF2CE8FF),
                        showLabel = !compact,
                        onClick = onOpenLyricsFullscreen,
                    )
                }
                MiniLabeledAction(
                    icon = Icons.Default.LocalGasStation,
                    label = "Garage",
                    tint = Color.White.copy(alpha = 0.85f),
                    showLabel = !compact,
                    onClick = onOpenGarage,
                )
                MiniLabeledAction(
                    icon = Icons.Default.Podcasts,
                    label = "Radio",
                    tint = Color.White.copy(alpha = 0.85f),
                    showLabel = !compact,
                    onClick = onOpenInternetRadio,
                )
            }
        }
    }
}

@Composable
private fun MiniLabeledAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    showLabel: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        if (showLabel) {
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
            )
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
