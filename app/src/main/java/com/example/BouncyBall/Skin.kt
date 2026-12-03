package com.aihye.BouncyBall

import androidx.compose.ui.graphics.Color

data class Skin(
    val id: Int,
    val color: Color,
    val price: Int,
    var isUnlocked: Boolean = false
)
