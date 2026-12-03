package com.example.BouncyBall

import android.content.Context
import androidx.compose.runtime.mutableStateOf

class SettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("BouncyBallPrefs", Context.MODE_PRIVATE)

    var isDarkTheme = mutableStateOf(prefs.getBoolean("isDarkTheme", false))
        private set

    fun toggleTheme() {
        isDarkTheme.value = !isDarkTheme.value
        prefs.edit().putBoolean("isDarkTheme", isDarkTheme.value).apply()
    }
}
