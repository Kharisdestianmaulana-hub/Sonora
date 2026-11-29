package com.sonora.music.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Built-in pastel seed colors defined in Design_System.md.
 */
object SonoraSeedColors {
    val MistBlue = Color(0xFF5C7699)
    val SoftSage = Color(0xFF52796F)
    val SoftLavender = Color(0xFF76629B)
    val DustyRose = Color(0xFFA46473)
}

enum class PastelPreset(val displayName: String, val seedColor: Color) {
    MIST_BLUE("Mist Blue", SonoraSeedColors.MistBlue),
    SOFT_SAGE("Soft Sage", SonoraSeedColors.SoftSage),
    SOFT_LAVENDER("Soft Lavender", SonoraSeedColors.SoftLavender),
    DUSTY_ROSE("Dusty Rose", SonoraSeedColors.DustyRose),
}

internal object AmoledSurfaceColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF000000)
    val SurfaceContainerLow = Color(0xFF0A0B0D)
    val SurfaceContainer = Color(0xFF121417)
}
