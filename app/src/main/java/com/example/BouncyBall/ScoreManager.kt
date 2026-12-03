package com.example.BouncyBall

import android.content.Context
import android.content.SharedPreferences

class ScoreManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("BouncyBallPrefs", Context.MODE_PRIVATE)

    fun saveHighScore(score: Int) {
        val currentHighScore = getHighScore()
        if (score > currentHighScore) {
            prefs.edit().putInt("high_score", score).apply()
        }
    }

    fun getHighScore(): Int {
        return prefs.getInt("high_score", 0)
    }
}
