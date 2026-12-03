package com.example.BouncyBall

import android.content.Context
import android.content.SharedPreferences

data class Achievement(val name: String, val description: String, val target: Int)

class AchievementManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("BouncyBallPrefs", Context.MODE_PRIVATE)

    val achievements = listOf(
        Achievement("Getting Started", "Reach 10 points", 10),
        Achievement("Bouncy Apprentice", "Reach 50 points", 50),
        Achievement("Bouncy Master", "Reach 150 points", 150),
        Achievement("Combo King", "Get a 5x combo", 5),
        Achievement("Combo Legend", "Get a 10x combo", 10),
        Achievement("Coin Collector", "Collect 10 coins in one run", 10)
    )

    fun getUnlockedAchievements(): Set<String> {
        return prefs.getStringSet("unlocked_achievements", emptySet()) ?: emptySet()
    }

    private fun unlockAchievement(achievementName: String) {
        val unlocked = getUnlockedAchievements().toMutableSet()
        if (unlocked.add(achievementName)) {
            prefs.edit().putStringSet("unlocked_achievements", unlocked).apply()
        }
    }

    fun checkAchievements(score: Int, maxCombo: Int) {
        achievements.forEach { achievement ->
            when (achievement.name) {
                "Getting Started", "Bouncy Apprentice", "Bouncy Master" -> {
                    if (score >= achievement.target) unlockAchievement(achievement.name)
                }
                "Combo King", "Combo Legend" -> {
                    if (maxCombo >= achievement.target) unlockAchievement(achievement.name)
                }
            }
        }
    }
    
    // Note: To check for Coin Collector, we'd need to pass coins collected in the current run
    fun checkCoinAchievement(coins: Int) {
        if (coins >= 10) unlockAchievement("Coin Collector")
    }
}
