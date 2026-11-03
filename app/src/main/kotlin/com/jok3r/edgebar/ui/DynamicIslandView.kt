package com.jok3r.edgebar.ui

import android.graphics.Bitmap
import android.media.AudioManager
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class IslandState {
    COLLAPSED,
    EXPANDED_BATTERY,
    EXPANDED_NOTIFICATION,
    ACTIVE_MEDIA,
    EXPANDED_MEDIA,
    ACTIVE_CALL,
    ACTIVE_TIMER,
    EXPANDED_TIMER,
    ACTIVE_RINGER,
    EXPANDED_HEADSET
}

@Composable
fun AnimatedEqualizer(color: Color = Color(0xFF1DB954)) {
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")

    val h1 by infiniteTransition.animateFloat(
        initialValue = 4f, targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "h1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 15f, targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(290, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "h2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 6f, targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "h3"
    )
    val h4 by infiniteTransition.animateFloat(
        initialValue = 12f, targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "h4"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Box(modifier = Modifier.width(3.dp).height(h1.dp).background(color, RoundedCornerShape(1.5.dp)))
        Box(modifier = Modifier.width(3.dp).height(h2.dp).background(color, RoundedCornerShape(1.5.dp)))
        Box(modifier = Modifier.width(3.dp).height(h3.dp).background(color, RoundedCornerShape(1.5.dp)))
        Box(modifier = Modifier.width(3.dp).height(h4.dp).background(color, RoundedCornerShape(1.5.dp)))
    }
}

private fun formatTimerSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun DynamicIslandView(
    state: IslandState,
    batteryPercent: Int,
    isCharging: Boolean,
    notificationText: String,
    mediaTitle: String?,
    mediaArtist: String?,
    isPlaying: Boolean,
    hasActiveMedia: Boolean,
    albumArt: Bitmap? = null,
    timerSeconds: Int = 0,
    isTimerPaused: Boolean = false,
    ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    headsetName: String = "Auriculares Conectados",
    isLandscapeCutoutSide: Boolean = false,
    baseWidth: Int,
    baseHeight: Int,
    onClick: (isLeft: Boolean) -> Unit,
    onLongClick: () -> Unit = {},
    onPlayPauseClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onTimerPauseResume: () -> Unit = {},
    onTimerStop: () -> Unit = {}
) {
    // Si el móvil está girado en horizontal (pantalla completa) y la isla está en modo colapsado,
    // invertimos ancho y alto para acompañar exactamente el recorte vertical de la cámara en el borde lateral.
    val collapsedWidth = if (isLandscapeCutoutSide) baseHeight.dp else baseWidth.dp
    val collapsedHeight = if (isLandscapeCutoutSide) baseWidth.dp else baseHeight.dp

    val sizeModifier = when (state) {
        IslandState.COLLAPSED -> Modifier.width(collapsedWidth).height(collapsedHeight)
        IslandState.EXPANDED_BATTERY -> Modifier.width(240.dp).height(52.dp)
        IslandState.EXPANDED_NOTIFICATION -> Modifier.width(330.dp).height(68.dp)
        IslandState.ACTIVE_MEDIA -> Modifier.width((baseWidth + 68).dp).height(baseHeight.coerceAtLeast(36).dp)
        IslandState.EXPANDED_MEDIA -> Modifier.width(344.dp).height(152.dp)
        IslandState.ACTIVE_CALL -> Modifier.width((baseWidth + 64).dp).height(baseHeight.coerceAtLeast(36).dp)
        IslandState.ACTIVE_TIMER -> Modifier.width((baseWidth + 80).dp).height(baseHeight.coerceAtLeast(36).dp)
        IslandState.EXPANDED_TIMER -> Modifier.width(310.dp).height(112.dp)
        IslandState.ACTIVE_RINGER -> Modifier.width(220.dp).height(48.dp)
        IslandState.EXPANDED_HEADSET -> Modifier.width(265.dp).height(54.dp)
    }

    Box(
        modifier = Modifier
            .then(sizeModifier)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = 380f
                )
            )
            .clip(RoundedCornerShape(32.dp))
            .background(Color.Black)
            .pointerInput(state) {
                detectTapGestures(
                    onTap = { offset ->
                        val isLeft = offset.x < (size.width / 2f)
                        onClick(isLeft)
                    },
                    onLongPress = {
                        onLongClick()
                    }
                )
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            IslandState.COLLAPSED -> {
                // Píldora negra pura sobre la cámara perforada
            }

            IslandState.EXPANDED_BATTERY -> {
                val batteryColor = when {
                    isCharging -> Color(0xFF4CAF50)
                    batteryPercent <= 20 -> Color(0xFFFF5252)
                    else -> Color.White
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = when {
                                isCharging -> "Cargando"
                                batteryPercent <= 20 -> "Batería Baja"
                                else -> "Batería"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$batteryPercent%",
                            color = batteryColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Icono de batería estilo iOS
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.DarkGray)
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((batteryPercent / 100f).coerceIn(0.08f, 1f))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(batteryColor)
                            )
                        }
                    }
                }
            }

            IslandState.EXPANDED_NOTIFICATION -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF263238)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color(0xFF64B5F6),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = notificationText,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            IslandState.ACTIVE_MEDIA -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (albumArt != null) {
                        Image(
                            bitmap = albumArt.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(Color(0xFFE91E63), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    AnimatedEqualizer()
                }
            }

            IslandState.ACTIVE_CALL -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = "Llamada",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(18.dp)
                    )
                    AnimatedEqualizer(color = Color(0xFF4CAF50))
                }
            }

            IslandState.ACTIVE_TIMER -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Temporizador",
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatTimerSeconds(timerSeconds),
                        color = Color(0xFFFF9800),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            IslandState.EXPANDED_TIMER -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTimerPaused) "En pausa" else "Temporizador",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = formatTimerSeconds(timerSeconds),
                            color = Color(0xFFFF9800),
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onTimerPauseResume,
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0x33FF9800), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isTimerPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Pausar/Reanudar",
                                tint = Color(0xFFFF9800)
                            )
                        }
                        IconButton(
                            onClick = onTimerStop,
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0x33FF5252), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancelar",
                                tint = Color(0xFFFF5252)
                            )
                        }
                    }
                }
            }

            IslandState.ACTIVE_RINGER -> {
                val (icon, label, tint) = when (ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> Triple(Icons.Default.NotificationsOff, "Silencio", Color(0xFFFF5252))
                    AudioManager.RINGER_MODE_VIBRATE -> Triple(Icons.Default.Vibration, "Vibración", Color(0xFFFFB300))
                    else -> Triple(Icons.Default.NotificationsActive, "Sonido", Color(0xFF4CAF50))
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = label,
                        color = tint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            IslandState.EXPANDED_HEADSET -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E88E5).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Audio",
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = headsetName,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Conectado",
                                color = Color(0xFF4CAF50),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            IslandState.EXPANDED_MEDIA -> {
                Column(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (albumArt != null) {
                            Image(
                                bitmap = albumArt.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(Color(0xFFE91E63), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaTitle ?: "Reproduciendo",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mediaArtist ?: "Mantén pulsado para abrir app",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isPlaying) {
                            AnimatedEqualizer()
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPreviousClick) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = onPlayPauseClick) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        IconButton(onClick = onNextClick) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
    }
}
