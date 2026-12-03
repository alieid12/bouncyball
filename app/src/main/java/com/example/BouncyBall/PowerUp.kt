package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset

enum class PowerUpType {
    SLOW_MOTION,
    SHIELD,
    DOUBLE_POINTS
}

data class PowerUp(
    val type: PowerUpType,
    val position: Offset,
    val radius: Float = 20f
)
