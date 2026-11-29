package com.sonora.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Material You Squiggly Progress Bar:
 * - Animated sine wave while playing
 * - Flattens smoothly over 250ms when paused
 * - Vertical pill thumb (4dp x 16dp)
 */
@Composable
fun SquigglyProgressBar(
    progress: Float,
    isPlaying: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = (if (isDragging) dragProgress else progress).coerceIn(0f, 1f)

    val amplitudeFraction by animateFloatAsState(
        targetValue = if (isPlaying && !isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "squigglyAmplitude",
    )

    val phase = if (isPlaying && !isDragging) {
        val infiniteTransition = rememberInfiniteTransition(label = "squigglyPhase")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        ).value
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeek(dragProgress)
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
    ) {
        val centerY = size.height / 2f
        val thumbWidth = 4.dp.toPx()
        val thumbHeight = 16.dp.toPx()
        val strokeWidth = 3.dp.toPx()
        val activeEndX = (size.width * displayProgress).coerceIn(0f, size.width)

        // Inactive track
        if (activeEndX < size.width) {
            drawLine(
                color = inactiveColor,
                start = Offset(activeEndX, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }

        // Active squiggly track
        if (activeEndX > 0f) {
            val maxAmplitude = 3.5.dp.toPx() * amplitudeFraction
            if (maxAmplitude <= 0.1f) {
                drawLine(
                    color = activeColor,
                    start = Offset(0f, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            } else {
                val wavelength = 24.dp.toPx()
                val step = 3.dp.toPx()
                val path = Path().apply {
                    moveTo(0f, centerY + maxAmplitude * sin(-phase))
                    var x = step
                    while (x <= activeEndX) {
                        val angle = (x / wavelength) * (2f * PI).toFloat() - phase
                        lineTo(x, centerY + maxAmplitude * sin(angle))
                        x += step
                    }
                    val endAngle = (activeEndX / wavelength) * (2f * PI).toFloat() - phase
                    lineTo(activeEndX, centerY + maxAmplitude * sin(endAngle))
                }
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        // Vertical pill thumb (4dp x 16dp)
        val thumbX = (activeEndX - thumbWidth / 2f).coerceIn(0f, size.width - thumbWidth)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbX, centerY - thumbHeight / 2f),
            size = Size(thumbWidth, thumbHeight),
            cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
        )
    }
}
