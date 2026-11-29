package com.sonora.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive segmented list item shape:
 * outer corners 20.dp on first/last item, inner corners 4.dp.
 */
fun expressiveSegmentedShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 20.dp,
    innerRadius: Dp = 4.dp,
): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(outerRadius)
        index == 0 -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius,
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius,
        )
        else -> RoundedCornerShape(innerRadius)
    }
}

/**
 * Connected button shape for horizontal M3 Expressive button groups:
 * outer ends are full pills, inner ends are 4.dp.
 */
fun expressiveConnectedShape(
    index: Int,
    count: Int,
    innerRadius: Dp = 6.dp,
): RoundedCornerShape {
    return when {
        count <= 1 -> CircleShape
        index == 0 -> RoundedCornerShape(
            topStart = 50.dp,
            bottomStart = 50.dp,
            topEnd = innerRadius,
            bottomEnd = innerRadius,
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            bottomStart = innerRadius,
            topEnd = 50.dp,
            bottomEnd = 50.dp,
        )
        else -> RoundedCornerShape(innerRadius)
    }
}

/**
 * Scalloped / 10-petal Material 3 Expressive flower shape for badges and hero icons.
 */
class ExpressiveFlowerShape(
    private val petals: Int = 10,
    private val amplitudeRatio: Float = 0.085f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(cx, cy) * (1f - amplitudeRatio)
        val amp = minOf(cx, cy) * amplitudeRatio
        val steps = petals * 12
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseRadius + amp * cos(petals * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Tactile spring-bouncy press scale modifier inspired by M3 Expressive motion physics.
 */
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "expressive_press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun ExpressiveConnectedButton(
    text: String,
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .height(42.dp)
            .expressivePressScale(interactionSource, pressedScale = 0.95f),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
fun ExpressiveSectionHeader(
    title: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/**
 * Material 3 Expressive Standard Slider (m3.material.io Sliders #1):
 * thick rounded track with gap around a tall vertical pill thumb and an end stop dot.
 */
@Composable
fun M3ExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                    onValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(frac)
                    },
                    onDragEnd = onValueChangeFinished,
                    onDragCancel = onValueChangeFinished,
                )
            },
    ) {
        val trackHeight = 14.dp.toPx()
        val trackTop = (size.height - trackHeight) / 2f
        val trackRadius = trackHeight / 2f
        val thumbWidth = 4.dp.toPx()
        val thumbHeight = 36.dp.toPx()
        val thumbGap = 6.dp.toPx()

        val usableWidth = (size.width - thumbWidth).coerceAtLeast(1f)
        val thumbCenterX = (thumbWidth / 2f) + clamped * usableWidth

        // Active track (left of thumb minus gap)
        val activeEnd = (thumbCenterX - thumbGap - thumbWidth / 2f).coerceAtLeast(0f)
        if (activeEnd > 2f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, trackTop),
                size = Size(activeEnd, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
            )
        }

        // Inactive track (right of thumb plus gap)
        val inactiveStart = (thumbCenterX + thumbGap + thumbWidth / 2f).coerceAtMost(size.width)
        val inactiveWidth = (size.width - inactiveStart).coerceAtLeast(0f)
        if (inactiveWidth > 2f) {
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(inactiveStart, trackTop),
                size = Size(inactiveWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
            )
            // End stop dot
            drawCircle(
                color = activeColor.copy(alpha = 0.75f),
                radius = 2.dp.toPx(),
                center = Offset(size.width - trackRadius, size.height / 2f),
            )
        }

        // Tall vertical pill thumb
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbCenterX - thumbWidth / 2f, (size.height - thumbHeight) / 2f),
            size = Size(thumbWidth, thumbHeight),
            cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
        )
    }
}

/**
 * Material 3 Expressive spinning flower loading indicator.
 */
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val transition = rememberInfiniteTransition(label = "expressive_loader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "expressive_loader_rot",
    )
    val flowerShape = remember { ExpressiveFlowerShape(petals = 8, amplitudeRatio = 0.11f) }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer { rotationZ = rotation }
                .clip(flowerShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        )
        Box(
            modifier = Modifier
                .size(size * 0.36f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}
