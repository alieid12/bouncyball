package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class Ball(
    val id: Int,
    val position: Offset,
    val velocity: Offset,
    val radius: Float = 45f,
    val color: Color = Color.Red
)
