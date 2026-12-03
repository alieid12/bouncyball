package com.example.BouncyBall

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color

data class Skin(val name: String, val color: Color, val unlockScore: Int)

class SkinManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("BouncyBallPrefs", Context.MODE_PRIVATE)

    val skins = listOf(
        Skin("Red Flame", Color(0xFFFF4444), 0),
        Skin("Neon Blue", Color(0xFF00E5FF), 25),
        Skin("Emerald", Color(0xFF00C853), 75),
        Skin("Cyber Yellow", Color(0xFFFFEA00), 150),
        Skin("Purple Haze", Color(0xFFD500F9), 300),
        Skin("Golden Sun", Color(0xFFFFD600), 500)
    )

    fun getUnlockedSkins(): List<Skin> {
        val unlockedSkinsNames = prefs.getStringSet("unlocked_skins", setOf("Red Flame")) ?: setOf("Red Flame")
        return skins.filter { it.name in unlockedSkinsNames }
    }

    fun unlockSkins(score: Int) {
        val unlocked = getUnlockedSkins().toMutableList()
        val newlyUnlocked = skins.filter { it.unlockScore <= score && it.name !in unlocked.map { s -> s.name } }
        if (newlyUnlocked.isNotEmpty()) {
            val unlockedNames = unlocked.map { it.name }.toMutableSet()
            unlockedNames.addAll(newlyUnlocked.map { it.name })
            prefs.edit().putStringSet("unlocked_skins", unlockedNames).apply()
        }
    }

    fun setSelectedSkin(skinName: String) {
        prefs.edit().putString("selected_skin", skinName).apply()
    }

    fun getSelectedSkin(): Skin {
        val skinName = prefs.getString("selected_skin", "Red Flame")
        return skins.find { it.name == skinName } ?: skins.first()
    }
}
