package com.example.BouncyBall

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class Coin(
    val id: Int,
    val position: Offset,
    val radius: Float = 25f,
    val color: Color = Color.Yellow
)
