package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset

data class Obstacle(
    val position: Offset,
    val width: Float = 200f,
    val height: Float = 40f,
    val velocity: Offset = Offset(2f, 0f)
)
