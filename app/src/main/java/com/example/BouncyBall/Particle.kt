package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset

data class Particle(
    val position: Offset,
    var radius: Float,
    var alpha: Float
)
