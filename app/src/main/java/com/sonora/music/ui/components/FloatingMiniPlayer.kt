package com.sonora.music.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.sonora.music.domain.model.Song
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Floating M3 Expressive Pill Mini Player:
 * - 68dp height, CircleShape pill with wavy perimeter progress border
 * - Spinning ExpressiveFlowerShape artwork while playing
 * - Horizontal swipe for Next/Prev with haptic feedback
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun rememberPlayerSharedElementModifier(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return Modifier
    return with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ ->
                spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                )
            },
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun rememberPlayerSharedBoundsModifier(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return Modifier
    return with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ ->
                spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                )
            },
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FloatingMiniPlayer(
    song: Song?,
    isPlaying: Boolean,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onDismiss: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPreparing: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val haptic = LocalHapticFeedback.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "mini_player_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mini_wave_phase",
    )
    val artRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mini_art_rotation",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(68.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (dragY * 0.25f).coerceIn(-24f, 24f)
                }
                .clip(CircleShape)
                .clickable(enabled = song != null, onClick = onClick)
                .pointerInput(song?.videoId ?: "preparing") {
                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        },
                        onDragEnd = {
                            if (dragY < -55f && abs(dragY) > abs(dragX)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            } else if (dragY > 90f && dragY > abs(dragX)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            } else if (dragX < -80f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSkipNext()
                            } else if (dragX > 80f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSkipPrevious()
                            }
                            dragX = 0f
                            dragY = 0f
                        },
                        onDragCancel = {
                            dragX = 0f
                            dragY = 0f
                        },
                    )
                },
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val artKey = song?.videoId ?: "preparing"
                val sharedArtModifier = if (song != null) {
                    rememberPlayerSharedElementModifier(
                        key = "mini_to_full_art_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }
                val sharedTitleModifier = if (song != null) {
                    rememberPlayerSharedBoundsModifier(
                        key = "mini_to_full_title_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }
                val sharedArtistModifier = if (song != null) {
                    rememberPlayerSharedBoundsModifier(
                        key = "mini_to_full_artist_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }
                val sharedPrevModifier = if (song != null) {
                    rememberPlayerSharedElementModifier(
                        key = "mini_to_full_prev_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }
                val sharedPlayModifier = if (song != null) {
                    rememberPlayerSharedElementModifier(
                        key = "mini_to_full_play_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }
                val sharedNextModifier = if (song != null) {
                    rememberPlayerSharedElementModifier(
                        key = "mini_to_full_next_$artKey",
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .then(sharedArtModifier),
                ) {
                    Surface(
                        shape = remember { ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.075f) },
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = if (isPlaying || isPreparing) artRotation else 0f
                            },
                    ) {
                        if (!song?.thumbnailUrl.isNullOrBlank()) {
                            val context = LocalContext.current
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(song?.thumbnailUrl)
                                    .size(144)
                                    .build(),
                                contentDescription = song?.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = song?.title ?: "Menyiapkan acak lagu...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .then(sharedTitleModifier)
                            .then(if (isPlaying && song != null) Modifier.basicMarquee() else Modifier),
                    )
                    Text(
                        text = if (song == null && isPreparing) {
                            "Mengambil seluruh daftar lagu"
                        } else {
                            song?.artist.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = sharedArtistModifier,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onSkipPrevious,
                        enabled = song != null && !isPreparing,
                        modifier = Modifier
                            .size(34.dp)
                            .then(sharedPrevModifier),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Lagu sebelumnya",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        enabled = song != null && !isPreparing,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .size(42.dp)
                            .then(sharedPlayModifier),
                    ) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda lagu" else "Putar lagu",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onSkipNext,
                        enabled = song != null && !isPreparing,
                        modifier = Modifier
                            .size(34.dp)
                            .then(sharedNextModifier),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Lagu berikutnya",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        MiniPlayerWavyPerimeterProgress(
            positionMsFlow = positionMsFlow,
            durationMs = durationMs,
            isPlaying = isPlaying,
            wavePhase = wavePhase,
            activeColor = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MiniPlayerWavyPerimeterProgress(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    wavePhase: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Canvas(modifier = modifier) {
        val inset = 2.5.dp.toPx()
        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset
        if (right <= left || bottom <= top) return@Canvas

        val radius = (bottom - top) / 2f
        val basePath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                    cornerRadius = CornerRadius(radius, radius),
                ),
            )
        }

        // Subtle base perimeter track
        drawPath(
            path = basePath,
            color = trackColor,
            style = Stroke(width = 2.dp.toPx()),
        )

        if (progress <= 0.002f) return@Canvas

        val measure = PathMeasure()
        measure.setPath(basePath, forceClosed = true)
        val totalLength = measure.length
        if (totalLength <= 0f) return@Canvas

        val targetLength = totalLength * progress
        val stepPx = 4.dp.toPx().coerceAtLeast(4f)
        val amplitude = if (isPlaying) 2.2.dp.toPx() else 0.9.dp.toPx()
        val waveFreq = 0.16f
        val wavyPath = Path()

        var dist = 0f
        var started = false
        while (dist <= targetLength) {
            val pos = measure.getPosition(dist)
            val tan = measure.getTangent(dist)
            // Outward/inward normal vector (-tan.y, tan.x)
            val waveOffset = amplitude * sin(dist * waveFreq - wavePhase)
            val px = pos.x + (-tan.y) * waveOffset
            val py = pos.y + (tan.x) * waveOffset
            if (!started) {
                wavyPath.moveTo(px, py)
                started = true
            } else {
                wavyPath.lineTo(px, py)
            }
            if (dist == targetLength) break
            dist = (dist + stepPx).coerceAtMost(targetLength)
        }

        drawPath(
            path = wavyPath,
            color = activeColor,
            style = Stroke(
                width = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
