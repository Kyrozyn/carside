package me.kyrozyn.carside.ui.media

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import me.kyrozyn.carside.domain.model.LyricsState
import me.kyrozyn.carside.domain.repository.MediaPlaybackState

private val CoolwalkCyan = Color(0xFF2CE8FF)
private val CoolwalkCyanContent = Color(0xFF04222B)
private val MediaCardBase = Color(0xFF10171F)

@Composable
fun MediaPlayerPanel(
    state: MediaPlaybackState,
    notificationListenerEnabled: Boolean,
    onBrowseClick: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenBluetoothMusic: () -> Unit = {},
    lyricsState: LyricsState = LyricsState.Idle,
    modifier: Modifier = Modifier,
) {
    val displayPosMs = rememberDisplayedPositionMs(state)
    val accentColor = CoolwalkCyan

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(22.dp),
        color = MediaCardBase.copy(alpha = 0.93f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp)),
        ) {
            val isTight = maxHeight < 185.dp
            val isVeryTight = maxHeight < 145.dp
            val cardPadV = if (isVeryTight) 6.dp else if (isTight) 8.dp else 12.dp
            val cardPadH = if (isTight) 12.dp else 14.dp
            val thumbSize = if (isVeryTight) 44.dp else if (isTight) 54.dp else 72.dp
            val playWidth = if (isTight) 58.dp else 68.dp
            val playHeight = if (isTight) 34.dp else 40.dp
            val playIconSize = if (isTight) 20.dp else 24.dp

            // Ambient teal radial glow di bagian atas kartu (sesuai desain preview)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1F5A68).copy(alpha = 0.55f),
                                Color(0xFF122C36).copy(alpha = 0.35f),
                                Color.Transparent,
                            ),
                            center = Offset(420f, 120f),
                            radius = 520f,
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Banner izin akses notifikasi jika belum aktif (kompak agar tidak memotong kontrol bawah)
                AnimatedVisibility(
                    visible = !notificationListenerEnabled,
                    enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.95f),
                    exit = fadeOut(tween(200)) + scaleOut(tween(200)),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotificationAccessSettings() },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (isTight) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Aktifkan akses notifikasi",
                                fontSize = if (isTight) 10.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable { onOpenNotificationAccessSettings() },
                            ) {
                                Text(
                                    text = "Aktifkan",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Bagian atas: Sumber + Judul + Artis di kiri, Thumbnail Album Art kotak rounded di kanan
                if (state.hasActiveSession) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            if (!isVeryTight) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    AppSourceIcon(
                                        packageName = state.sourcePackageName,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = state.sourceLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Text(
                                text = state.track.title,
                                fontSize = if (isTight) 14.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.track.artist.isNotBlank()) {
                                Text(
                                    text = state.track.artist,
                                    fontSize = if (isTight) 11.sp else 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        AlbumArtThumbnail(
                            albumArtUri = state.track.albumArtUri,
                            modifier = Modifier.size(thumbSize),
                        )
                    }
                } else if (!isVeryTight || notificationListenerEnabled) {
                    // Tampilan standby saat belum ada sesi media aktif
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenBluetoothMusic() },
                        color = Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = if (isTight) 6.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isTight) 28.dp else 34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accentColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.BluetoothAudio,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(if (isTight) 16.dp else 19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Musik Bluetooth",
                                    fontSize = if (isTight) 13.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                )
                                if (!isTight) {
                                    Text(
                                        text = "Putar audio dari HP atau Spotify",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Lirik singkat (hanya tampil jika ruang vertikal cukup lega)
                if (lyricsState is LyricsState.Found && state.hasActiveSession && !isTight) {
                    LyricsDisplay(
                        lyricsState = lyricsState,
                        positionMs = displayPosMs,
                        primaryTextColor = Color.White.copy(alpha = 0.92f),
                        secondaryTextColor = Color.White.copy(alpha = 0.50f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 2.dp),
                    )
                }

                // Bagian bawah: Progress bar bergelombang (saat ada media) + baris kontrol pemutaran
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isTight) 2.dp else 4.dp),
                ) {
                    if (state.hasActiveSession) {
                        val progress = if (state.durationMs > 0L) {
                            (displayPosMs.toFloat() / state.durationMs).coerceIn(0f, 1f)
                        } else if (state.isPlaying) {
                            0.45f
                        } else {
                            0f
                        }

                        WavyMediaProgressBar(
                            progress = progress,
                            isPlaying = state.isPlaying,
                            canSeek = state.canSeek && state.durationMs > 0L,
                            accentColor = accentColor,
                            onSeekFraction = { frac ->
                                if (state.durationMs > 0L) {
                                    onSeekTo((frac * state.durationMs).toLong())
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTight) 14.dp else 18.dp),
                        )

                        if (state.durationMs > 0L && !isVeryTight) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatTrackTime(displayPosMs),
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.62f),
                                )
                                Text(
                                    text = formatTrackTime(state.durationMs),
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.62f),
                                )
                            }
                        }
                    }

                    // Baris kontrol: Pill Cyan Play/Pause di kiri, Prev & Next di tengah, Bluetooth & Settings di kanan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val playPressSource = remember { MutableInteractionSource() }
                        val playIsPressed by playPressSource.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playIsPressed) 0.92f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "playScaleAnim",
                        )

                        Surface(
                            modifier = Modifier
                                .width(playWidth)
                                .height(playHeight)
                                .scale(playScale)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(playHeight / 2),
                                    ambientColor = accentColor.copy(alpha = 0.45f),
                                    spotColor = accentColor.copy(alpha = 0.65f),
                                ),
                            shape = RoundedCornerShape(playHeight / 2),
                            color = accentColor,
                        ) {
                            IconButton(
                                onClick = {
                                    if (state.hasActiveSession) {
                                        onPlayPause()
                                    } else {
                                        onOpenBluetoothMusic()
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                interactionSource = playPressSource,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = state.isPlaying,
                                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                                        exit = scaleOut(tween(150)),
                                    ) {
                                        Icon(
                                            Icons.Default.Pause,
                                            contentDescription = "Jeda",
                                            modifier = Modifier.size(playIconSize),
                                            tint = CoolwalkCyanContent,
                                        )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !state.isPlaying,
                                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                                        exit = scaleOut(tween(150)),
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Putar",
                                            modifier = Modifier.size(playIconSize),
                                            tint = CoolwalkCyanContent,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayerIconButton(
                                icon = Icons.Default.SkipPrevious,
                                contentDescription = "Sebelumnya",
                                enabled = state.canSkipPrevious,
                                onClick = onPrevious,
                            )
                            PlayerIconButton(
                                icon = Icons.Default.SkipNext,
                                contentDescription = "Berikutnya",
                                enabled = state.canSkipNext,
                                onClick = onNext,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onOpenBluetoothMusic,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    Icons.Default.BluetoothAudio,
                                    contentDescription = "Musik Bluetooth",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onBrowseClick,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Pengaturan Media",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumArtThumbnail(
    albumArtUri: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF142E38),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        if (albumArtUri.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1D5664), Color(0xFF0E2530)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = CoolwalkCyan.copy(alpha = 0.8f),
                    modifier = Modifier.size(34.dp),
                )
            }
        } else {
            val request = ImageRequest.Builder(context)
                .data(albumArtUri)
                .crossfade(true)
                .allowHardware(false)
                .build()
            SubcomposeAsyncImage(
                model = request,
                contentDescription = "Album art",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = CoolwalkCyan,
                        )
                    }
                },
                error = {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFF142E38)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = CoolwalkCyan.copy(alpha = 0.75f),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                },
            )
        }
    }
}

/**
 * Progress bar bergelombang (squiggly) bergaya Material You / Android Auto Coolwalk.
 */
@Composable
private fun WavyMediaProgressBar(
    progress: Float,
    isPlaying: Boolean,
    canSeek: Boolean,
    accentColor: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableFloatStateOf(-1f) }
    val shownProgress = if (dragFraction >= 0f) dragFraction else progress

    val infiniteTransition = rememberInfiniteTransition(label = "wavyPhase")
    val animatedPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )
    val phase = if (isPlaying) animatedPhase else 0f

    val interactionModifier = if (canSeek) {
        modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        if (dragFraction >= 0f) {
                            onSeekFraction(dragFraction)
                        }
                        dragFraction = -1f
                    },
                    onDragCancel = {
                        dragFraction = -1f
                    },
                )
            }
    } else {
        modifier
    }

    Canvas(modifier = interactionModifier) {
        val centerY = size.height / 2f
        val activeEndX = (size.width * shownProgress).coerceIn(0f, size.width)
        val strokePx = 3.dp.toPx()

        // Track belum diputar (garis lembut)
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(activeEndX, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Track sudah diputar (gelombang sinus halus saat memutar, lurus saat jeda)
        if (activeEndX > 1f) {
            val amplitude = if (isPlaying) 3.4.dp.toPx() else 0f
            val wavelength = 22.dp.toPx()
            val path = Path()
            val stepPx = 3f
            var x = 0f
            while (x <= activeEndX) {
                val angle = (x / wavelength) * (2f * PI.toFloat()) - phase
                val y = centerY + sin(angle) * amplitude
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += stepPx
            }
            val endAngle = (activeEndX / wavelength) * (2f * PI.toFloat()) - phase
            path.lineTo(activeEndX, centerY + sin(endAngle) * amplitude)

            drawPath(
                path = path,
                color = accentColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }

        // Titik indikator posisi
        val thumbRadius = 4.5.dp.toPx()
        val thumbX = if (size.width > thumbRadius * 2f) {
            activeEndX.coerceIn(thumbRadius, size.width - thumbRadius)
        } else {
            size.width / 2f
        }
        drawCircle(
            color = accentColor,
            radius = thumbRadius,
            center = Offset(thumbX, centerY),
        )
    }
}

@Composable
private fun PlayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScaleAnim",
    )
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(40.dp)
            .scale(scale),
        interactionSource = interactionSource,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(26.dp),
            tint = Color.White.copy(alpha = if (enabled) 0.95f else 0.30f),
        )
    }
}

@Composable
private fun rememberDisplayedPositionMs(state: MediaPlaybackState): Long {
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.isPlaying, state.positionMs, state.positionAnchorElapsedRealtimeMs, state.durationMs) {
        if (!state.isPlaying) {
            tick = 0L
            return@LaunchedEffect
        }
        while (isActive) {
            delay(500)
            tick = SystemClock.elapsedRealtime()
        }
    }
    return remember(
        state.positionMs,
        state.positionAnchorElapsedRealtimeMs,
        state.isPlaying,
        state.durationMs,
        tick,
    ) {
        if (!state.isPlaying) {
            state.positionMs.coerceAtLeast(0L)
        } else {
            val drift = SystemClock.elapsedRealtime() - state.positionAnchorElapsedRealtimeMs
            val extrapolated = state.positionMs + drift.coerceAtLeast(0L)
            if (state.durationMs > 0L) {
                extrapolated.coerceIn(0L, state.durationMs)
            } else {
                extrapolated.coerceAtLeast(0L)
            }
        }
    }
}

private fun formatTrackTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}

@Composable
private fun AppSourceIcon(packageName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val imageBitmap = remember(packageName) {
        if (packageName.isBlank()) return@remember null
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = 96, height = 96).asImageBitmap()
        }.getOrNull()
    }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            modifier = modifier,
            tint = Color.White.copy(alpha = 0.75f),
        )
    }
}
