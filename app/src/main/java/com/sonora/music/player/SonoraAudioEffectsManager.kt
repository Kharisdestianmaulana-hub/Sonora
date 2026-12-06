package com.sonora.music.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import com.sonora.music.data.local.UserSettings
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Preset definition for the 5-band Equalizer (values in millibels, -1200..1200).
 */
data class EqPreset(
    val name: String,
    val bandsMb: List<Int>,
)

object EqualizerPresets {
    val BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    val PRESETS = listOf(
        EqPreset("Flat", listOf(0, 0, 0, 0, 0)),
        EqPreset("Bass Boost", listOf(750, 500, 100, 0, 150)),
        EqPreset("Pop", listOf(-150, 300, 550, 350, -100)),
        EqPreset("Rock", listOf(550, 300, -150, 350, 600)),
        EqPreset("Jazz", listOf(400, 200, -150, 250, 450)),
        EqPreset("Vocal", listOf(-250, 100, 550, 450, 150)),
    )
}

/**
 * Applies Android Equalizer, BassBoost, LoudnessEnhancer, and ExoPlayer PlaybackParameters
 * safely to the active ExoPlayer audio session.
 */
@Singleton
class SonoraAudioEffectsManager @Inject constructor() {

    private var boundSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    fun applyPlaybackParametersOnly(player: ExoPlayer, settings: UserSettings) {
        val speed = settings.playbackSpeed.coerceIn(0.5f, 2.0f)
        val pitch = settings.playbackPitch.coerceIn(0.5f, 1.5f)
        if (player.playbackParameters.speed != speed || player.playbackParameters.pitch != pitch) {
            player.playbackParameters = PlaybackParameters(speed, pitch)
        }
    }

    fun apply(player: ExoPlayer, settings: UserSettings) {
        applyPlaybackParametersOnly(player, settings)

        val sessionId = player.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        if (sessionId != boundSessionId) {
            releaseEffects()
            boundSessionId = sessionId
            equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
            bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
            loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        }

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.equalizerEnabled
                if (settings.equalizerEnabled) {
                    val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                    val range = eq.bandLevelRange
                    val minMb = range[0].toInt()
                    val maxMb = range[1].toInt()
                    for (bandIdx in 0 until numBands) {
                        val mappedIdx = ((bandIdx.toFloat() / numBands) * settings.equalizerBandLevels.size)
                            .toInt()
                            .coerceIn(0, settings.equalizerBandLevels.lastIndex)
                        val targetMb = settings.equalizerBandLevels[mappedIdx].coerceIn(minMb, maxMb)
                        eq.setBandLevel(bandIdx.toShort(), targetMb.toShort())
                    }
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                val active = settings.bassBoostStrength > 0
                bb.enabled = active
                if (active && bb.strengthSupported) {
                    bb.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        loudnessEnhancer?.let { le ->
            runCatching {
                val active = settings.loudnessGainLevel > 0
                le.enabled = active
                if (active) {
                    val gainMb = (settings.loudnessGainLevel / 1000f * 1500f).roundToInt()
                    le.setTargetGain(gainMb)
                }
            }
        }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        boundSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
