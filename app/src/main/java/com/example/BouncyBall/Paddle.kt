package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class Paddle(
    var position: Offset,
    val width: Float = 200f,
    val height: Float = 40f,
    val color: Color = Color.Blue
)
