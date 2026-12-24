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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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

private val CoolwalkCyan = Color(0xFF18E0FF)
private val CoolwalkCyanContent = Color(0xFF001F28)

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
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0E2A33),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp)),
        ) {
            // Full-bleed album art background (ala kartu Spotify Android Auto Coolwalk)
            MediaBackgroundArt(albumArtUri = state.track.albumArtUri)

            // Scrim gradient teal/gelap agar teks & kontrol selalu terbaca jelas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFF0A2832).copy(alpha = 0.28f),
                            0.38f to Color(0xFF0A242E).copy(alpha = 0.56f),
                            0.72f to Color(0xFF081B24).copy(alpha = 0.84f),
                            1f to Color(0xFF06131A).copy(alpha = 0.94f),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // Banner izin akses notifikasi jika belum aktif
                AnimatedVisibility(
                    visible = !notificationListenerEnabled,
                    enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.95f),
                    exit = fadeOut(tween(200)) + scaleOut(tween(200)),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable { onOpenNotificationAccessSettings() },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Aktifkan akses notifikasi agar media terbaca",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onOpenNotificationAccessSettings,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                ),
                            ) {
                                Text("Aktifkan", fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Baris atas: ikon aplikasi sumber (kiri) + tombol Bluetooth & Pengaturan Media (kanan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.hasActiveSession) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppSourceIcon(
                                packageName = state.sourcePackageName,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = state.sourceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Media",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.30f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(onClick = onOpenBluetoothMusic, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Default.BluetoothAudio,
                                    contentDescription = "Musik Bluetooth",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.30f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(onClick = onBrowseClick, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Pengaturan Media",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Spacer fleksibel (atau lirik mini jika tersedia)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    if (lyricsState is LyricsState.Found) {
                        LyricsDisplay(
                            lyricsState = lyricsState,
                            positionMs = displayPosMs,
                            primaryTextColor = Color.White,
                            secondaryTextColor = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 4.dp),
                        )
                    }
                }

                // Judul lagu & artis + progress bar bergelombang
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.hasActiveSession) {
                        Text(
                            text = state.track.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.track.artist.isNotBlank()) {
                            Text(
                                text = state.track.artist,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(Modifier.height(4.dp))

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
                                .height(20.dp),
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenBluetoothMusic() },
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accentColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.BluetoothAudio,
                                        contentDescription = null,
                                        tint = CoolwalkCyanContent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Musik Bluetooth",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Putar audio dari HP atau Spotify",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Baris kontrol pemutaran ala Coolwalk: Tombol Pill Play/Pause di kiri, Prev & Next di kanan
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
                                .width(84.dp)
                                .height(46.dp)
                                .scale(playScale),
                            shape = RoundedCornerShape(16.dp),
                            color = accentColor,
                            shadowElevation = 6.dp,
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
                                            modifier = Modifier.size(28.dp),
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
                                            modifier = Modifier.size(28.dp),
                                            tint = CoolwalkCyanContent,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    }
                }
            }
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

        // Track belum diputar (garis lurus tipis)
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(activeEndX, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Track sudah diputar (gelombang sinus halus saat memutar, lurus saat jeda)
        if (activeEndX > 1f) {
            val amplitude = if (isPlaying) 3.2.dp.toPx() else 0f
            val wavelength = 20.dp.toPx()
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
    Box(
        modifier = Modifier
            .size(44.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (enabled) Color.White.copy(alpha = 0.08f) else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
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

@Composable
private fun MediaBackgroundArt(albumArtUri: String?) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        if (albumArtUri.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF144552),
                                Color(0xFF0D2B36),
                                Color(0xFF081C24),
                            ),
                        ),
                    ),
            )
        } else {
            val request = ImageRequest.Builder(context)
                .data(albumArtUri)
                .crossfade(true)
                .allowHardware(false)
                .build()
            SubcomposeAsyncImage(
                model = request,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0D2B36)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 2.5.dp,
                            color = CoolwalkCyan.copy(alpha = 0.7f),
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0D2B36)),
                    )
                },
            )
        }
    }
}
