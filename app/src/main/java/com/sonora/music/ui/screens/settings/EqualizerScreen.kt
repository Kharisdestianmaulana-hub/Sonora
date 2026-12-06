package com.sonora.music.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonora.music.player.EqualizerPresets
import com.sonora.music.ui.theme.LocalSonoraSpacing
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val spacing = LocalSonoraSpacing.current

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = "Equalizer & Audio",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::resetAudioEffects) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "Reset semua efek audio",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = spacing.spaceLg,
                end = spacing.spaceLg,
                top = spacing.spaceSm,
                bottom = spacing.space2xl,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Master Equalizer Toggle + Preset Pills
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Equalizer 5-Band",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Preset: ${settings.equalizerPreset}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.equalizerEnabled,
                                onCheckedChange = viewModel::setEqualizerEnabled,
                            )
                        }

                        val allPresetNames = EqualizerPresets.PRESETS.map { it.name } + "Custom"
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(allPresetNames) { presetName ->
                                val selected = settings.equalizerPreset == presetName
                                val preset = EqualizerPresets.PRESETS.firstOrNull { it.name == presetName }
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = preset != null) {
                                            if (preset != null) {
                                                viewModel.setEqualizerEnabled(true)
                                                viewModel.setEqualizerPreset(preset.name, preset.bandsMb)
                                            }
                                        },
                                ) {
                                    Text(
                                        text = presetName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 5-Band Vertical Graphic Equalizer + Live Curve
            item {
                val bands = settings.equalizerBandLevels
                val primaryColor = MaterialTheme.colorScheme.primary
                val trackBgColor = MaterialTheme.colorScheme.surfaceContainerLowest
                val eqAlpha = if (settings.equalizerEnabled) 1f else 0.45f

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(eqAlpha),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                    ) {
                        // Background response curve connecting the 5 bands
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                        ) {
                            if (bands.size == 5) {
                                val stepX = size.width / 4f
                                val points = bands.mapIndexed { idx, mb ->
                                    val norm = ((mb + 1200f) / 2400f).coerceIn(0f, 1f)
                                    val y = size.height * (1f - norm)
                                    Offset(idx * stepX, y)
                                }
                                val strokePath = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until points.lastIndex) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val cx = (p0.x + p1.x) / 2f
                                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                    }
                                }
                                val fillPath = Path().apply {
                                    addPath(strokePath)
                                    lineTo(points.last().x, size.height)
                                    lineTo(points.first().x, size.height)
                                    close()
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        0f to primaryColor.copy(alpha = 0.24f),
                                        1f to primaryColor.copy(alpha = 0.02f),
                                    ),
                                )
                                drawPath(
                                    path = strokePath,
                                    color = primaryColor.copy(alpha = 0.65f),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EqualizerPresets.BAND_LABELS.forEachIndexed { idx, freqLabel ->
                                val levelMb = bands.getOrElse(idx) { 0 }
                                val db = levelMb / 100f
                                val dbText = if (db >= 0f) {
                                    String.format(Locale.US, "+%.0f", db)
                                } else {
                                    String.format(Locale.US, "%.0f", db)
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "${dbText}dB",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (settings.equalizerEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                    )

                                    VerticalBandSlider(
                                        valueMb = levelMb,
                                        enabled = settings.equalizerEnabled,
                                        trackColor = trackBgColor,
                                        activeColor = primaryColor,
                                        onValueChange = { newMb ->
                                            viewModel.setEqualizerBandLevel(idx, newMb)
                                        },
                                        modifier = Modifier
                                            .height(160.dp)
                                            .width(40.dp),
                                    )

                                    Text(
                                        text = freqLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Bass Boost & Loudness Enhancer
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        EffectSliderBlock(
                            icon = Icons.Filled.Tune,
                            title = "Bass Boost",
                            valueBadge = "${(settings.bassBoostStrength / 10f).roundToInt()}%",
                            value = settings.bassBoostStrength / 1000f,
                            valueRange = 0f..1f,
                            onValueChange = { viewModel.setBassBoostStrength((it * 1000f).roundToInt()) },
                        )
                        EffectSliderBlock(
                            icon = Icons.Filled.VolumeUp,
                            title = "Penguat Suara (Loudness)",
                            valueBadge = "${(settings.loudnessGainLevel / 10f).roundToInt()}%",
                            value = settings.loudnessGainLevel / 1000f,
                            valueRange = 0f..1f,
                            onValueChange = { viewModel.setLoudnessGainLevel((it * 1000f).roundToInt()) },
                        )
                    }
                }
            }

            // 4. Playback Speed & Pitch
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        EffectSliderBlock(
                            icon = Icons.Filled.Speed,
                            title = "Kecepatan Putar",
                            valueBadge = String.format(Locale.US, "%.2fx", settings.playbackSpeed),
                            value = settings.playbackSpeed,
                            valueRange = 0.5f..2.0f,
                            onValueChange = viewModel::setPlaybackSpeed,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speedPreset ->
                                val selected = kotlin.math.abs(settings.playbackSpeed - speedPreset) < 0.03f
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .clickable { viewModel.setPlaybackSpeed(speedPreset) },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = "${speedPreset}x",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        EffectSliderBlock(
                            icon = Icons.Filled.GraphicEq,
                            title = "Pitch Audio",
                            valueBadge = String.format(Locale.US, "%.2fx", settings.playbackPitch),
                            value = settings.playbackPitch,
                            valueRange = 0.5f..1.5f,
                            onValueChange = viewModel::setPlaybackPitch,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalBandSlider(
    valueMb: Int,
    enabled: Boolean,
    trackColor: androidx.compose.ui.graphics.Color,
    activeColor: androidx.compose.ui.graphics.Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectVerticalDragGestures(
                onDragStart = { offset ->
                    val fraction = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                    val mb = (-1200f + fraction * 2400f).roundToInt().coerceIn(-1200, 1200)
                    onValueChange(mb)
                },
                onVerticalDrag = { change, _ ->
                    change.consume()
                    val fraction = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                    val mb = (-1200f + fraction * 2400f).roundToInt().coerceIn(-1200, 1200)
                    onValueChange(mb)
                },
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxHeight().width(18.dp)) {
            val trackW = 8.dp.toPx()
            val trackX = (size.width - trackW) / 2f
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(trackX, 0f),
                size = Size(trackW, size.height),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
            )
            val norm = ((valueMb + 1200f) / 2400f).coerceIn(0f, 1f)
            val thumbY = size.height * (1f - norm)
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(trackX, thumbY),
                size = Size(trackW, (size.height - thumbY).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
            )
            drawCircle(
                color = activeColor,
                radius = 9.dp.toPx(),
                center = Offset(size.width / 2f, thumbY),
            )
        }
    }
}

@Composable
private fun EffectSliderBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    valueBadge: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = valueBadge,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
